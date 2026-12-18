package org.politisationpopulairefrancaise.server.social

import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.media.ImageFormat
import org.politisationpopulairefrancaise.core.media.MediaKind
import org.politisationpopulairefrancaise.core.media.MediaSniffer
import org.politisationpopulairefrancaise.core.media.MetadataStripper
import org.politisationpopulairefrancaise.core.media.Mp4Cleaner
import org.politisationpopulairefrancaise.core.social.SocialVideos
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.nio.file.StandardOpenOption
import java.security.MessageDigest
import java.time.Instant
import kotlin.io.path.exists
import kotlin.io.path.fileSize
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.isRegularFile
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

/**
 * Settings of the videos of the feed, read from the environment only:
 *
 * - PPF_SOCIAL_MEDIA_DIR: the folder of the files. Unset: the routes answer 503 (nothing is written elsewhere).
 * - PPF_SOCIAL_MEDIA_MAX_DISK_MB (10240): all the files together; beyond, `507 storage_full`. The server
 *   has 50 GB of disk (cahier des charges, 3.5); the database, the backups and the other files share it.
 * - PPF_SOCIAL_MEDIA_MAX_FILE_MB: one file, at most [SocialVideos.MAX_BYTES] (60 MiB) whatever is set.
 */
data class SocialMediaConfig(
    val directory: Path?,
    val maxDiskBytes: Long = DEFAULT_MAX_DISK_BYTES,
    val maxFileBytes: Long = SocialVideos.MAX_BYTES,
    /** An upload never finished, or a file no publication names, is deleted after this. */
    val orphanSeconds: Long = 24 * 3600,
    /** The origin the clients sign (`https://…`), to check the `u` of NIP-98; null in development (path only). */
    val publicUrl: String? = null,
) {
    companion object {
        const val DIRECTORY_VARIABLE: String = "PPF_SOCIAL_MEDIA_DIR"
        const val DEFAULT_MAX_DISK_BYTES: Long = 10_240L * 1024 * 1024

        fun fromEnvironment(env: (String) -> String? = System::getenv): SocialMediaConfig {
            fun megabytes(name: String) = env(name)?.trim()?.toLongOrNull()?.takeIf { it >= 1 }?.let { it * 1024 * 1024 }
            return SocialMediaConfig(
                directory = env(DIRECTORY_VARIABLE)?.trim()?.takeIf { it.isNotEmpty() }?.let { Path.of(it) },
                maxDiskBytes = megabytes("PPF_SOCIAL_MEDIA_MAX_DISK_MB") ?: DEFAULT_MAX_DISK_BYTES,
                maxFileBytes = (megabytes("PPF_SOCIAL_MEDIA_MAX_FILE_MB") ?: SocialVideos.MAX_BYTES).coerceAtMost(SocialVideos.MAX_BYTES),
                publicUrl = env("PPF_PUBLIC_URL")?.trim()?.trimEnd('/')?.takeIf { it.isNotEmpty() },
            )
        }
    }
}

/** What the store answers to a piece or a question. */
sealed interface MediaUpload {
    data class Progress(val received: Long, val complete: Boolean) : MediaUpload

    /** The piece does not start where the server stands: [received] says where to resume. */
    data class Mismatch(val received: Long) : MediaUpload

    data class Refused(val status: Int, val code: String, val message: String) : MediaUpload
}

/**
 * The files of the videos of the feed, on the disk of the server, named by their SHA-256:
 *
 * - `partial/<sha256>-<total>-<mp4|mov>.part`: an upload in progress, which grows piece by piece;
 * - `complete/<sha256>.<mp4|mov>`: a file received whole, whose hash and cleanliness were checked.
 *
 * Nothing else is kept: not who sent it, not when (beyond the date of the file, used to delete the
 * orphans), never an address. Who published the video is what the signed publication says.
 */
class SocialMediaStore(private val root: Path, private val config: SocialMediaConfig) {
    private val partial = root.resolve("partial").also { Files.createDirectories(it) }
    private val complete = root.resolve("complete").also { Files.createDirectories(it) }
    /** Pieces of one file are written one at a time (striped locks: a bounded number, whatever the number of files). */
    private val locks = Array(64) { Any() }

    /** One completed file at a time is read back in memory to be checked (60 MiB at most), never more. */
    private val checking = Any()

    fun state(sha256: String): MediaUpload.Progress? {
        if (!MediaDigest.isHex(sha256)) return null
        completeFile(sha256)?.let { return MediaUpload.Progress(it.fileSize(), true) }
        partialFile(sha256)?.let { return MediaUpload.Progress(it.fileSize(), false) }
        return null
    }

    /** The checked file and its type, or null. */
    fun file(sha256: String): Pair<Path, String>? {
        if (!MediaDigest.isHex(sha256)) return null
        val file = completeFile(sha256) ?: return null
        return file to when {
            file.name.endsWith(".mov") -> "video/quicktime"
            file.name.endsWith(".jpg") -> SocialVideos.IMAGE_MIME
            else -> "video/mp4"
        }
    }

    fun receive(sha256: String, offset: Long, total: Long, mimeType: String, chunk: ByteArray): MediaUpload {
        if (!MediaDigest.isHex(sha256)) return refused(400, "bad_parameter", "The name of a file is its SHA-256 in lowercase hexadecimal.")
        val image = mimeType == SocialVideos.IMAGE_MIME
        if (mimeType !in SocialVideos.MIME_TYPES && !image) return refused(415, "unsupported_type", "Only MP4 and QuickTime videos and JPEG photos are accepted.")
        val max = if (image) SocialVideos.MAX_IMAGE_BYTES else config.maxFileBytes
        if (total < 1 || total > max) return refused(413, "too_large", "This file is at most $max bytes.")
        if (chunk.isEmpty() || chunk.size > SocialVideos.CHUNK_BYTES * 2) return refused(400, "bad_chunk", "A piece holds 1 to ${SocialVideos.CHUNK_BYTES * 2} bytes.")
        if (offset < 0 || offset + chunk.size > total) return refused(400, "bad_chunk", "The piece goes beyond the announced size.")
        synchronized(locks[sha256.substring(0, 2).toInt(16) % locks.size]) {
            run {
                completeFile(sha256)?.let { return MediaUpload.Progress(it.fileSize(), true) }
                val extension = when (mimeType) {
                    "video/quicktime" -> "mov"
                    SocialVideos.IMAGE_MIME -> "jpg"
                    else -> "mp4"
                }
                val existing = partialFile(sha256)
                val target = partial.resolve("$sha256-$total-$extension.part")
                if (existing != null && existing != target) {
                    return refused(409, "upload_conflict", "An upload of this file with another size or type is in progress.")
                }
                val received = existing?.fileSize() ?: 0L
                if (offset != received) return MediaUpload.Mismatch(received)
                if (existing == null && usedBytes() + total > config.maxDiskBytes) {
                    return refused(507, "storage_full", "The server has no room for more videos for now.")
                }
                Files.write(target, chunk, StandardOpenOption.CREATE, StandardOpenOption.APPEND, StandardOpenOption.WRITE)
                val now = received + chunk.size
                if (now < total) return MediaUpload.Progress(now, false)
                return finish(sha256, target, extension, total)
            }
        }
    }

    /** The whole file arrived: its hash, its type, its duration and the absence of metadata are checked before it is kept. */
    private fun finish(sha256: String, file: Path, extension: String, total: Long): MediaUpload = synchronized(checking) {
        val bytes = Files.readAllBytes(file)
        val image = extension == "jpg"
        val problem = when {
            bytes.size.toLong() != total -> "size_mismatch"
            sha256Hex(bytes) != sha256 -> "hash_mismatch"
            image && MediaSniffer.kindOf(bytes) != MediaKind.Image(ImageFormat.JPEG) -> "unsupported_type"
            image && !MetadataStripper.isClean(bytes) -> "not_cleaned"
            image -> null
            !Mp4Cleaner.isMp4(bytes) -> "unsupported_type"
            Mp4Cleaner.leftovers(bytes).isNotEmpty() -> "not_cleaned"
            (Mp4Cleaner.durationSeconds(bytes) ?: 0) > SocialVideos.MAX_SECONDS -> "too_long"
            else -> null
        }
        if (problem != null) {
            Files.deleteIfExists(file)
            return@synchronized when (problem) {
                "not_cleaned" -> refused(422, problem, "The video still carries metadata: it must be cleaned on the device before it is sent.")
                "too_long" -> refused(422, problem, "A video lasts at most ${SocialVideos.MAX_SECONDS} seconds.")
                "unsupported_type" -> refused(415, problem, "Only MP4 and QuickTime videos are accepted.")
                else -> refused(422, problem, "The file received does not match its SHA-256.")
            }
        }
        Files.move(file, complete.resolve("$sha256.$extension"), StandardCopyOption.ATOMIC_MOVE)
        MediaUpload.Progress(total, true)
    }

    /**
     * Deletes the uploads left unfinished and the files no publication names ([isReferenced]) after
     * [SocialMediaConfig.orphanSeconds]: a file whose publication was removed by moderation stays as
     * long as the publication is kept, never served ([SocialMediaApi]). Returns how many files went.
     */
    fun cleanup(now: Instant, isReferenced: (String) -> Boolean): Int {
        val limit = now.minusSeconds(config.orphanSeconds)
        var deleted = 0
        for (file in partial.listDirectoryEntries()) {
            if (file.isRegularFile() && file.getLastModifiedTime().toInstant().isBefore(limit) && Files.deleteIfExists(file)) deleted++
        }
        for (file in complete.listDirectoryEntries()) {
            val sha = file.name.substringBefore('.')
            if (file.isRegularFile() && file.getLastModifiedTime().toInstant().isBefore(limit) && !isReferenced(sha) && Files.deleteIfExists(file)) deleted++
        }
        return deleted
    }

    private fun usedBytes(): Long =
        (partial.listDirectoryEntries() + complete.listDirectoryEntries()).filter { it.isRegularFile() }.sumOf { it.fileSize() }

    private fun completeFile(sha256: String): Path? =
        listOf("mp4", "mov", "jpg").map { complete.resolve("$sha256.$it") }.firstOrNull { it.exists() }

    private fun partialFile(sha256: String): Path? =
        partial.listDirectoryEntries("$sha256-*.part").firstOrNull()

    private fun refused(status: Int, code: String, message: String) = MediaUpload.Refused(status, code, message)

    private fun sha256Hex(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
