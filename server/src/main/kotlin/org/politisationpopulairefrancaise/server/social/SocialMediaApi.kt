package org.politisationpopulairefrancaise.server.social

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.contentLength
import io.ktor.server.request.receiveChannel
import io.ktor.server.request.uri
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.get
import io.ktor.server.routing.put
import io.ktor.server.routing.route
import io.ktor.utils.io.readRemaining
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.io.readByteArray
import kotlinx.serialization.Serializable
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.social.SocialVideos
import org.politisationpopulairefrancaise.core.urne.Nip98
import org.politisationpopulairefrancaise.server.events.EventFilter
import org.politisationpopulairefrancaise.server.events.EventRepository
import org.politisationpopulairefrancaise.server.events.PublicationPolicy
import org.politisationpopulairefrancaise.server.relay.RateLimiter
import org.slf4j.Logger
import io.ktor.http.content.OutgoingContent
import io.ktor.utils.io.ByteWriteChannel
import io.ktor.utils.io.writeFully
import java.io.RandomAccessFile
import java.nio.file.Path
import java.nio.file.Files
import java.time.Instant
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours

/** `{"received","complete"}`, plus `error` and `message` on a refusal or a mismatch. */
@Serializable
data class MediaUploadState(val received: Long, val complete: Boolean, val error: String? = null, val message: String? = null)

/**
 * Limits of the uploads, per signing key (never per address): 240 pieces a minute (two hours of
 * video a day would need far more than any person sends), and a server-wide ceiling.
 */
class SocialMediaLimits(
    val perKey: RateLimiter = RateLimiter(240),
    val global: RateLimiter = RateLimiter(2_400, maxTrackedKeys = 1),
)

/**
 * The videos of the feed (D-280): received in pieces, kept on the disk of the server, served to the
 * players only while a publication that names them is served.
 *
 * - `GET /api/v1/social/media/{sha256}/upload`: `200 {"received","complete"}`, `404` before any piece.
 * - `PUT /api/v1/social/media/{sha256}?offset=&total=&type=`: one piece (raw bytes, at most
 *   [SocialVideos.CHUNK_BYTES] × 2), signed by its author (NIP-98: URL, method and hash of the piece).
 *   `200 {"received","complete":false}`, `201 {…,"complete":true}` once the whole file arrived and was
 *   checked; `409 offset_mismatch {"received"}` says where to resume; `401` `413` `415` `422` `429` `507`.
 * - `GET /api/v1/social/media/{sha256}`: the file, with `Range` (players seek), only when a served
 *   publication of the feed names it in its `imeta`; `404` otherwise (never published, or withheld by
 *   the moderation, D-250).
 *
 * Nothing of a request is logged or kept: no address, no key beyond the in-memory rate limit.
 */
fun Route.socialMediaApi(
    store: SocialMediaStore?,
    repository: EventRepository?,
    config: SocialMediaConfig,
    limits: SocialMediaLimits = SocialMediaLimits(),
    now: () -> Long = { Instant.now().epochSecond },
) {
    route(SocialVideos.PATH + "/{sha256}") {
        get("upload") {
            store ?: return@get call.unavailable()
            val sha = call.parameters["sha256"].orEmpty()
            if (!MediaDigest.isHex(sha)) return@get call.respond(HttpStatusCode.BadRequest, MediaUploadState(0, false, "bad_parameter", "Not a SHA-256."))
            call.response.header(HttpHeaders.CacheControl, "no-store")
            val state = withContext(Dispatchers.IO) { store.state(sha) }
                ?: return@get call.respond(HttpStatusCode.NotFound, MediaUploadState(0, false, "not_found", "Nothing received for this file."))
            call.respond(MediaUploadState(state.received, state.complete))
        }
        put {
            store ?: return@put call.unavailable()
            val sha = call.parameters["sha256"].orEmpty()
            val offset = call.request.queryParameters["offset"]?.toLongOrNull()
            val total = call.request.queryParameters["total"]?.toLongOrNull()
            val type = call.request.queryParameters["type"].orEmpty()
            if (!MediaDigest.isHex(sha) || offset == null || total == null) {
                return@put call.respond(HttpStatusCode.BadRequest, MediaUploadState(0, false, "bad_parameter", "Expected the SHA-256, offset and total."))
            }
            val max = SocialVideos.CHUNK_BYTES * 2L
            val declared = call.request.contentLength()
            if (declared != null && declared > max) return@put call.respond(HttpStatusCode.PayloadTooLarge, MediaUploadState(0, false, "bad_chunk", "A piece is at most $max bytes."))
            if (limits.global.tryAcquire("*") is RateLimiter.Outcome.Limited) return@put call.limited()
            val chunk = call.receiveChannel().readRemaining(max + 1).readByteArray()
            if (chunk.size > max) return@put call.respond(HttpStatusCode.PayloadTooLarge, MediaUploadState(0, false, "bad_chunk", "A piece is at most $max bytes."))
            val path = call.request.uri
            val matches: (String) -> Boolean = { u -> config.publicUrl?.let { u == it + path } ?: (u.substringAfter("://").substringAfter('/', "").let { "/$it" } == path) }
            val author = when (val result = Nip98.verify(call.request.headers[HttpHeaders.Authorization], matches, "PUT", chunk, now())) {
                is Nip98.Result.Valid -> result.pubkey
                is Nip98.Result.Invalid -> return@put call.respond(HttpStatusCode.Unauthorized, MediaUploadState(0, false, result.reason, "Each piece is signed by its author (NIP-98)."))
            }
            if (limits.perKey.tryAcquire(author) is RateLimiter.Outcome.Limited) return@put call.limited()
            when (val outcome = withContext(Dispatchers.IO) { store.receive(sha, offset, total, type, chunk) }) {
                is MediaUpload.Progress -> call.respond(
                    if (outcome.complete) HttpStatusCode.Created else HttpStatusCode.OK,
                    MediaUploadState(outcome.received, outcome.complete),
                )
                is MediaUpload.Mismatch -> call.respond(HttpStatusCode.Conflict, MediaUploadState(outcome.received, false, "offset_mismatch", "Resume from the received bytes."))
                is MediaUpload.Refused -> call.respond(HttpStatusCode.fromValue(outcome.status), MediaUploadState(0, false, outcome.code, outcome.message))
            }
        }
        get {
            store ?: return@get call.unavailable()
            val sha = call.parameters["sha256"].orEmpty()
            val found = withContext(Dispatchers.IO) { store.file(sha)?.takeIf { repository != null && isPublished(repository, sha) } }
                ?: return@get call.respond(HttpStatusCode.NotFound, MediaUploadState(0, false, "not_found", "No published video with this SHA-256."))
            val (file, mime) = found
            val size = Files.size(file)
            call.response.header(HttpHeaders.AcceptRanges, "bytes")
            // Named by its content, it never changes; "private": a video withheld later must not stay in a shared cache.
            call.response.header(HttpHeaders.CacheControl, "private, max-age=86400")
            val rangeHeader = call.request.headers[HttpHeaders.Range]
            if (rangeHeader == null) {
                // A whole file is streamed from the disk, never loaded in memory.
                call.respond(io.ktor.server.http.content.LocalPathContent(file, ContentType.parse(mime)))
                return@get
            }
            val range = mediaRange(rangeHeader, size)
            when {
                range == null -> call.respond(HttpStatusCode.BadRequest)
                range.isEmpty() -> {
                    call.response.header(HttpHeaders.ContentRange, "bytes */$size")
                    call.respond(HttpStatusCode.RequestedRangeNotSatisfiable)
                }
                else -> {
                    call.response.header(HttpHeaders.ContentRange, "bytes ${range.first}-${range.last}/$size")
                    call.respond(FileRangeContent(file, range, ContentType.parse(mime)))
                }
            }
        }
    }
}

/** A publication of the feed that names the file and that the server still serves (not withheld, not removed). */
internal fun isPublished(repository: EventRepository, sha256: String): Boolean =
    repository.query(EventFilter(kinds = listOf(EventKinds.TEXT_NOTE), tags = mapOf("x" to listOf(sha256)), limit = 5))
        .any { event -> sha256 in SocialVideos.hashes(event) }

/**
 * A publication that names a video must come after the video: the server refuses it while the file
 * is not complete here (`409 missing_media`), so that no one sees a publication whose video never comes.
 */
fun socialMediaRefusal(store: SocialMediaStore?): (SignedEvent) -> PublicationPolicy.Decision.Refused? = { event ->
    val hashes = if (event.kind == EventKinds.TEXT_NOTE) SocialVideos.hashes(event) else emptyList()
    when {
        hashes.isEmpty() -> null
        store == null -> PublicationPolicy.Decision.Refused(503, "media_unavailable", "This server does not receive videos.")
        hashes.size > 1 -> PublicationPolicy.Decision.Refused(400, "too_many_videos", "A publication carries one video or one photo.")
        !SocialVideos.hasIndexedMedia(event) -> PublicationPolicy.Decision.Refused(400, "video_not_indexed", "The hash of the video is repeated in an x tag.")
        hashes.any { store.state(it)?.complete != true } -> PublicationPolicy.Decision.Refused(409, "missing_media", "Send the video before the publication that shows it.")
        else -> null
    }
}

/** Deletes the unfinished uploads and the orphan files every [interval]; the task lives and dies with the application. */
fun SocialMediaStore.startCleanup(scope: CoroutineScope, repository: EventRepository?, interval: Duration = 1.hours, log: Logger) {
    if (repository == null || !interval.isPositive()) return
    scope.launch(Dispatchers.IO) {
        while (isActive) {
            delay(interval)
            runCatching { cleanup(Instant.now()) { sha -> isPublished(repository, sha) } }
                .onSuccess { if (it > 0) log.info("Videos of the feed: $it orphan file(s) deleted.") }
                .onFailure { log.warn("Videos of the feed: cleanup failed (${it.javaClass.simpleName}).") }
        }
    }
}

private suspend fun RoutingCall.unavailable() =
    respond(HttpStatusCode.ServiceUnavailable, MediaUploadState(0, false, "media_unavailable", "This server does not receive videos."))

private suspend fun RoutingCall.limited() {
    response.headers.append(HttpHeaders.RetryAfter, "30")
    respond(HttpStatusCode.TooManyRequests, MediaUploadState(0, false, "rate_limited", "Too many pieces; the upload resumes in a moment."))
}

/**
 * The single range of a `Range` header within a file of [size] bytes (`bytes=10-20`, `bytes=10-`,
 * `bytes=-20`); null when malformed or multiple, empty when it starts beyond the end (416). Unlike
 * the tiles, any length is served: the range is streamed from the disk.
 */
internal fun mediaRange(header: String, size: Long): LongRange? {
    val spec = header.trim().takeIf { it.startsWith("bytes=") }?.removePrefix("bytes=")?.trim() ?: return null
    if (',' in spec) return null
    val dash = spec.indexOf('-')
    if (dash < 0) return null
    val startText = spec.substring(0, dash).trim()
    val endText = spec.substring(dash + 1).trim()
    return if (startText.isEmpty()) {
        val suffix = endText.toLongOrNull()?.takeIf { it > 0 } ?: return null
        maxOf(0, size - suffix) until size
    } else {
        val start = startText.toLongOrNull()?.takeIf { it >= 0 } ?: return null
        if (start >= size) return LongRange.EMPTY
        val end = if (endText.isEmpty()) size - 1 else (endText.toLongOrNull()?.takeIf { it >= start } ?: return null)
        start..minOf(end, size - 1)
    }
}

/** A part of a file, read from the disk by blocks of 64 KiB as the client takes it. */
private class FileRangeContent(private val file: Path, private val range: LongRange, override val contentType: ContentType) : OutgoingContent.WriteChannelContent() {
    override val status: HttpStatusCode = HttpStatusCode.PartialContent
    override val contentLength: Long = range.last - range.first + 1

    override suspend fun writeTo(channel: ByteWriteChannel) {
        val buffer = ByteArray(64 * 1024)
        RandomAccessFile(file.toFile(), "r").use { raf ->
            withContext(Dispatchers.IO) { raf.seek(range.first) }
            var left = contentLength
            while (left > 0) {
                val read = withContext(Dispatchers.IO) { raf.read(buffer, 0, minOf(buffer.size.toLong(), left).toInt()) }
                if (read < 0) break
                channel.writeFully(buffer, 0, read)
                left -= read
            }
        }
    }
}
