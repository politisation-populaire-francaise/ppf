package org.politisationpopulairefrancaise.core.social

import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.media.ImageCodec
import org.politisationpopulairefrancaise.core.media.ImageTransforms
import org.politisationpopulairefrancaise.core.media.MediaKind
import org.politisationpopulairefrancaise.core.media.MediaSniffer
import org.politisationpopulairefrancaise.core.media.MetadataStripper
import org.politisationpopulairefrancaise.core.media.Mp4Cleaner
import org.politisationpopulairefrancaise.core.media.PhotoPipeline
import org.politisationpopulairefrancaise.core.media.StripResult
import org.politisationpopulairefrancaise.core.signing.SignedEvent

/**
 * A video attached to a publication of the feed (kind 1), described by a NIP-92 `imeta` tag:
 * `["imeta", "url <address>", "m video/mp4", "x <sha256>", "size <bytes>", "duration <seconds>"]`.
 *
 * The file is named by its SHA-256 ([sha256]): any client finds it on its own server at
 * [SocialVideos.PATH]`/<sha256>` whatever the address written in `url`, which only helps other Nostr
 * clients. The file is cleaned on the device before it is hashed, so the hash is the one of what the
 * server stores and serves.
 */
data class VideoAttachment(
    val sha256: String,
    val mimeType: String,
    val size: Long,
    val durationSeconds: Long?,
    val url: String? = null,
) {
    /** A photo (`image/jpeg`) rather than a video: the same path, other limits (D-280). */
    val isImage: Boolean get() = mimeType.startsWith("image/")

    fun toTag(): List<String> = buildList {
        add("imeta")
        url?.let { add("url $it") }
        add("m $mimeType")
        add("x $sha256")
        add("size ${this@VideoAttachment.size}")
        durationSeconds?.let { add("duration $it") }
    }

    /**
     * The tags a publication carries for its video: the `imeta` description and an `x` tag with the
     * hash alone, which the server indexes (it indexes the first value of a tag only) to find the
     * publications that show a file.
     */
    fun tags(): List<List<String>> = listOf(toTag(), listOf("x", sha256))
}

/** The rules of the videos of the feed, the same on the device and on the server. */
object SocialVideos {
    /** Where the server receives and serves the files of the feed. */
    const val PATH: String = "/api/v1/social/media"

    /**
     * At most 60 MiB a video: a minute and a half of an ordinary phone video in 1080p, three minutes
     * in 720p. The server (4 GB of memory, 50 GB of disk, D-247) never holds a whole file in memory.
     */
    const val MAX_BYTES: Long = 60L * 1024 * 1024

    /** At most three minutes: the feed is for short videos; a longer one is cut by the author. */
    const val MAX_SECONDS: Long = 180

    /** The size of one piece of an upload: small enough for a weak connection to finish one, then resume. */
    const val CHUNK_BYTES: Int = 512 * 1024

    /** Photos of the feed: encoded again as JPEG on the device (no metadata survives), at most 4 MiB. */
    const val IMAGE_MIME: String = "image/jpeg"
    const val MAX_IMAGE_BYTES: Long = 4L * 1024 * 1024

    /** The types accepted: what the device cleans ([Mp4Cleaner]). WebM, AVI and others are refused with an explanation. */
    val MIME_TYPES: Set<String> = setOf("video/mp4", "video/quicktime")

    /** The type of a cleaned file, read from its `ftyp` brand: `qt  ` is QuickTime, everything else MP4. */
    fun mimeTypeOf(bytes: ByteArray): String =
        if (bytes.size >= 12 && bytes.decodeAscii(8, 4) == "qt  ") "video/quicktime" else "video/mp4"

    /** The videos of an event, in order; tags that are not complete, or not a video, are ignored. */
    fun attachments(event: SignedEvent): List<VideoAttachment> = event.tags.mapNotNull(::parse)

    fun firstVideo(event: SignedEvent): VideoAttachment? = attachments(event).firstOrNull { !it.isImage }

    fun firstImage(event: SignedEvent): VideoAttachment? = attachments(event).firstOrNull { it.isImage }

    /** The SHA-256 of every video an event names (its `x` fields of `imeta`), to check them on the server. */
    fun hashes(event: SignedEvent): List<String> = attachments(event).map { it.sha256 }

    /** True when the event is a publication of the feed with a video whose hash is also in an `x` tag (see [VideoAttachment.tags]). */
    fun hasIndexedVideo(event: SignedEvent): Boolean {
        val indexed = event.tagValues("x").toSet()
        return attachments(event).any { !it.isImage && it.sha256 in indexed }
    }

    /** Every file the publication names (video or photo) is also in an `x` tag. */
    fun hasIndexedMedia(event: SignedEvent): Boolean {
        val indexed = event.tagValues("x").toSet()
        return attachments(event).all { it.sha256 in indexed }
    }

    fun parse(tag: List<String>): VideoAttachment? {
        if (tag.firstOrNull() != "imeta") return null
        val fields = tag.drop(1).mapNotNull { entry ->
            val space = entry.indexOf(' ')
            if (space <= 0) null else entry.substring(0, space) to entry.substring(space + 1)
        }.toMap()
        val mime = fields["m"] ?: return null
        if (mime !in MIME_TYPES && mime != IMAGE_MIME) return null
        val sha = fields["x"]?.takeIf(MediaDigest::isHex) ?: return null
        val size = fields["size"]?.toLongOrNull()?.takeIf { it in 1..(if (mime == IMAGE_MIME) MAX_IMAGE_BYTES else MAX_BYTES) } ?: return null
        return VideoAttachment(sha, mime, size, fields["duration"]?.toLongOrNull()?.takeIf { it >= 0 }, fields["url"])
    }

    /** Why a chosen file cannot be sent, checked on the device before anything leaves it. */
    enum class Refusal { NOT_MP4, TOO_LARGE, TOO_LONG, EMPTY, NOT_IMAGE }

    /** A video ready to leave: cleaned, measured, named by the SHA-256 of its cleaned bytes. */
    class Prepared(val bytes: ByteArray, val attachment: VideoAttachment)

    sealed interface Preparation {
        data class Ready(val video: Prepared) : Preparation
        data class Refused(val reason: Refusal) : Preparation
    }

    /**
     * Cleans the chosen [bytes] in place ([Mp4Cleaner]) and checks the limits. The original
     * metadata never leaves the device: what is hashed and sent is the cleaned file.
     */
    fun prepare(bytes: ByteArray): Preparation {
        if (bytes.isEmpty()) return Preparation.Refused(Refusal.EMPTY)
        if (bytes.size > MAX_BYTES) return Preparation.Refused(Refusal.TOO_LARGE)
        val cleaned = Mp4Cleaner.clean(bytes) as? Mp4Cleaner.Result.Cleaned ?: return Preparation.Refused(Refusal.NOT_MP4)
        if ((cleaned.durationSeconds ?: 0) > MAX_SECONDS) return Preparation.Refused(Refusal.TOO_LONG)
        val attachment = VideoAttachment(
            sha256 = MediaDigest.sha256Hex(bytes),
            mimeType = mimeTypeOf(bytes),
            size = bytes.size.toLong(),
            durationSeconds = cleaned.durationSeconds,
        )
        return Preparation.Ready(Prepared(bytes, attachment))
    }

    /**
     * A photo for the feed: turned upright, reduced to [ImageTransforms.MAX_PUBLISHED_SIDE] and encoded
     * again as JPEG by the platform's [codec], then checked clean ([MetadataStripper.isClean]): nothing
     * of the original file (EXIF, GPS, phone model) survives. Without a codec (iOS for now), refused.
     */
    fun prepareImage(original: ByteArray, codec: ImageCodec?): Preparation {
        if (original.isEmpty()) return Preparation.Refused(Refusal.EMPTY)
        if (original.size > PhotoPipeline.MAX_ORIGINAL_BYTES) return Preparation.Refused(Refusal.TOO_LARGE)
        val kind = MediaSniffer.kindOf(original)
        if (kind !is MediaKind.Image && kind != MediaKind.Heif) return Preparation.Refused(Refusal.NOT_IMAGE)
        codec ?: return Preparation.Refused(Refusal.NOT_IMAGE)
        val upright = PhotoPipeline.preview(original, codec, ImageTransforms.MAX_PUBLISHED_SIDE) ?: return Preparation.Refused(Refusal.NOT_IMAGE)
        val encoded = runCatching { codec.encodeJpeg(upright, PhotoPipeline.JPEG_QUALITY) }.getOrNull() ?: return Preparation.Refused(Refusal.NOT_IMAGE)
        val cleaned = (MetadataStripper.strip(encoded, keepOrientation = false) as? StripResult.Clean)?.image?.bytes ?: return Preparation.Refused(Refusal.NOT_IMAGE)
        if (!MetadataStripper.isClean(cleaned)) return Preparation.Refused(Refusal.NOT_IMAGE)
        if (cleaned.size > MAX_IMAGE_BYTES) return Preparation.Refused(Refusal.TOO_LARGE)
        return Preparation.Ready(Prepared(cleaned, VideoAttachment(MediaDigest.sha256Hex(cleaned), IMAGE_MIME, cleaned.size.toLong(), null)))
    }

    private fun ByteArray.decodeAscii(at: Int, length: Int): String =
        (at until at + length).map { (this[it].toInt() and 0xFF).toChar() }.joinToString("")
}
