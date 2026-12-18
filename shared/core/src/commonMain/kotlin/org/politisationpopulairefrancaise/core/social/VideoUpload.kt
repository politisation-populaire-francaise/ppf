package org.politisationpopulairefrancaise.core.social

import kotlinx.coroutines.delay
import org.politisationpopulairefrancaise.core.signing.EventSigner

/** What the server answers about one upload. */
sealed interface UploadAnswer {
    /** [received] bytes are on the server; [complete] when the whole file arrived and was checked. */
    data class Progress(val received: Long, val complete: Boolean) : UploadAnswer

    /** The server refuses the file for good ([code]: `too_large`, `not_cleaned`, `unsupported_type`, `hash_mismatch`, `storage_full`...). */
    data class Refused(val code: String) : UploadAnswer

    /** No answer, a server error or a pause asked by the server: try again later from where it stopped. */
    data class Unreachable(val retryAfterSeconds: Long? = null) : UploadAnswer
}

/**
 * The side of the server that receives the videos of the feed (`/api/v1/social/media`), in pieces:
 * a weak connection that drops in the middle loses one piece, never the whole file.
 */
interface VideoUploadClient {
    /** How many bytes of [sha256] the server already has (0 when none, [UploadAnswer.Progress.complete] when all). */
    suspend fun uploadState(sha256: String): UploadAnswer

    /** Sends [chunk], which starts at [offset] of a file of [total] bytes, signed by [signer] (NIP-98). */
    suspend fun sendChunk(sha256: String, mimeType: String, offset: Long, total: Long, chunk: ByteArray, signer: EventSigner): UploadAnswer

    /** The address a player reads the file from. */
    fun videoUrl(sha256: String): String

    /** The bytes of a published photo (at most [SocialVideos.MAX_IMAGE_BYTES]); null when absent or unreachable. */
    suspend fun fetchMedia(sha256: String): ByteArray? = null
}

/** How an upload ended. */
sealed interface UploadOutcome {
    data object Done : UploadOutcome

    /** The connection dropped; [sent] bytes are on the server and the next attempt starts there. */
    data class Paused(val sent: Long, val total: Long) : UploadOutcome

    data class Refused(val code: String) : UploadOutcome
}

/**
 * Sends a prepared video piece by piece, asking the server first where it stands so that an upload
 * interrupted earlier (connection lost, application closed) restarts from the last piece received.
 * A piece that fails is sent again after a growing pause ([retryDelaysMillis]); after the last pause
 * the upload stops with [UploadOutcome.Paused] and the screen offers to resume.
 */
class VideoUploader(
    private val client: VideoUploadClient,
    private val chunkBytes: Int = SocialVideos.CHUNK_BYTES,
    private val retryDelaysMillis: List<Long> = listOf(1_000, 3_000, 8_000),
    private val wait: suspend (Long) -> Unit = { delay(it) },
) {
    suspend fun upload(
        video: SocialVideos.Prepared,
        signer: EventSigner,
        onProgress: (sent: Long, total: Long) -> Unit = { _, _ -> },
    ): UploadOutcome {
        val sha = video.attachment.sha256
        val total = video.bytes.size.toLong()
        var offset = when (val state = withRetries { client.uploadState(sha) }) {
            is UploadAnswer.Progress -> if (state.complete) return UploadOutcome.Done.also { onProgress(total, total) } else state.received
            is UploadAnswer.Refused -> return UploadOutcome.Refused(state.code)
            is UploadAnswer.Unreachable -> return UploadOutcome.Paused(0, total)
        }.coerceIn(0, total)
        onProgress(offset, total)
        while (offset < total) {
            val end = minOf(total, offset + chunkBytes)
            val chunk = video.bytes.copyOfRange(offset.toInt(), end.toInt())
            val start = offset
            when (val answer = withRetries { client.sendChunk(sha, video.attachment.mimeType, start, total, chunk, signer) }) {
                is UploadAnswer.Progress -> {
                    if (answer.complete) {
                        onProgress(total, total)
                        return UploadOutcome.Done
                    }
                    // The server says where it stands (after a piece received twice, or lost): continue from there.
                    offset = answer.received.coerceIn(0, total)
                }
                is UploadAnswer.Refused -> return UploadOutcome.Refused(answer.code)
                is UploadAnswer.Unreachable -> return UploadOutcome.Paused(offset, total)
            }
            onProgress(offset, total)
        }
        // Every byte was sent but the server did not confirm: ask once more.
        return when (val state = withRetries { client.uploadState(sha) }) {
            is UploadAnswer.Progress -> if (state.complete) UploadOutcome.Done else UploadOutcome.Paused(state.received, total)
            is UploadAnswer.Refused -> UploadOutcome.Refused(state.code)
            is UploadAnswer.Unreachable -> UploadOutcome.Paused(offset, total)
        }
    }

    private suspend fun withRetries(attempt: suspend () -> UploadAnswer): UploadAnswer {
        var answer = attempt()
        for (pause in retryDelaysMillis) {
            if (answer !is UploadAnswer.Unreachable) return answer
            wait(maxOf(pause, (answer.retryAfterSeconds ?: 0) * 1_000))
            answer = attempt()
        }
        return answer
    }
}
