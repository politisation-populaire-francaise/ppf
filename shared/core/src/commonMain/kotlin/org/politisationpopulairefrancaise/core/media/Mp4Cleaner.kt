package org.politisationpopulairefrancaise.core.media

/**
 * Removes the metadata of an MP4 or QuickTime (MOV) video on the device, before anything is sent
 * (cahier des charges, section 7: EXIF, GPS, device model), without any video library.
 *
 * An MP4 file is a tree of boxes (ISO/IEC 14496-12): size on four bytes, type on four letters, then
 * the content. What tells where and when a video was shot, and with which phone, lives in a few
 * boxes that playback never needs:
 *
 * - `udta` (user data: `©xyz` GPS position of Android phones, `©mak`/`©mod` make and model, `©too`
 *   encoder, `©day` date...), anywhere in `moov` or a track;
 * - `meta` (QuickTime keys of iPhones: `com.apple.quicktime.location.ISO6709`, `make`, `model`,
 *   `software`, `creationdate`), at the top level, in `moov` or in a track;
 * - `uuid` (XMP packets and makers' private blocks), anywhere;
 * - the creation and modification dates of `mvhd`, `tkhd` and `mdhd`.
 *
 * The file is cleaned **in place, without changing its size**: each metadata box becomes a `free`
 * box (a box players skip by definition) filled with zeros, and the dates become zero. Moving or
 * shortening a box would shift the media data and break the chunk offsets (`stco`, `co64`) the
 * player uses to find the frames; keeping every size means no offset ever changes.
 */
object Mp4Cleaner {
    /** The boxes whose children are walked. Metadata in `stbl`, `dinf` and the sample entries is not personal. */
    private val CONTAINERS = setOf("moov", "trak", "mdia", "minf", "edts", "mvex", "moof", "traf")

    /** The boxes emptied wherever they are found. */
    private val METADATA = setOf("udta", "meta", "uuid", "XMP_")

    /** The boxes whose dates are set to zero. */
    private val DATED = setOf("mvhd", "tkhd", "mdhd")

    sealed interface Result {
        /** [durationSeconds] is read from `mvhd` (null when absent); [removed] counts the boxes emptied. */
        data class Cleaned(val durationSeconds: Long?, val removed: Int) : Result

        /** Not an MP4 or QuickTime file (WebM, AVI, a photo...), or its boxes are not readable. */
        data object NotMp4 : Result
    }

    /** True when [bytes] start with an `ftyp` box of a video (not a HEIF photo). */
    fun isMp4(bytes: ByteArray): Boolean =
        bytes.size >= 12 && bytes.ascii(4, 4) == "ftyp" && MediaSniffer.kindOf(bytes) == MediaKind.Video

    /** Cleans [bytes] in place. Nothing is changed when the result is [Result.NotMp4]. */
    fun clean(bytes: ByteArray): Result {
        if (!isMp4(bytes)) return Result.NotMp4
        val boxes = mutableListOf<Box>()
        if (!walk(bytes, 0, bytes.size.toLong(), depth = 0, into = boxes)) return Result.NotMp4
        var removed = 0
        var duration: Long? = null
        for (box in boxes) {
            when {
                box.type in METADATA -> {
                    neutralize(bytes, box)
                    removed++
                }
                box.type in DATED -> {
                    if (box.type == "mvhd") duration = durationOf(bytes, box)
                    zeroDates(bytes, box)
                }
            }
        }
        return Result.Cleaned(duration, removed)
    }

    /**
     * What a second reading still finds: the types of the metadata boxes left and whether a date is
     * left. Empty for a cleaned file. The server reads it again before accepting a video.
     */
    fun leftovers(bytes: ByteArray): List<String> {
        if (!isMp4(bytes)) return listOf("not_mp4")
        val boxes = mutableListOf<Box>()
        if (!walk(bytes, 0, bytes.size.toLong(), depth = 0, into = boxes)) return listOf("unreadable")
        return buildList {
            boxes.filter { it.type in METADATA }.forEach { add(it.type) }
            boxes.filter { it.type in DATED && hasDates(bytes, it) }.forEach { add(it.type + ":date") }
        }
    }

    /** The duration of the video in whole seconds, rounded up, from `mvhd`; null when unreadable. */
    fun durationSeconds(bytes: ByteArray): Long? {
        if (!isMp4(bytes)) return null
        val boxes = mutableListOf<Box>()
        if (!walk(bytes, 0, bytes.size.toLong(), depth = 0, into = boxes)) return null
        return boxes.firstOrNull { it.type == "mvhd" }?.let { durationOf(bytes, it) }
    }

    /** A box: where it starts, where its content starts, where it ends (exclusive). */
    private class Box(val type: String, val start: Long, val contentStart: Long, val end: Long)

    /** Reads the boxes between [from] and [to]; false when a size does not fit (a truncated or forged file). */
    private fun walk(bytes: ByteArray, from: Long, to: Long, depth: Int, into: MutableList<Box>): Boolean {
        if (depth > 12) return false
        var offset = from
        while (offset < to) {
            if (to - offset < 8) return to - offset == 0L || depth > 0 && allZero(bytes, offset, to)
            val small = readUInt32(bytes, offset)
            val type = bytes.ascii(offset.toInt() + 4, 4)
            var header = 8L
            val size = when (small) {
                0L -> to - offset // to the end of the enclosing box
                1L -> {
                    if (to - offset < 16) return false
                    header = 16L
                    readUInt64(bytes, offset + 8)
                }
                else -> small
            }
            if (size < header || offset + size > to) return false
            val box = Box(type, offset, offset + header, offset + size)
            into += box
            if (type in CONTAINERS && type !in METADATA) {
                if (!walk(bytes, box.contentStart, box.end, depth + 1, into)) return false
            }
            offset += size
        }
        return true
    }

    /** The box becomes `free` and its content zeros; its size, hence every offset of the file, stays. */
    private fun neutralize(bytes: ByteArray, box: Box) {
        val typeAt = box.start.toInt() + 4
        "free".forEachIndexed { i, c -> bytes[typeAt + i] = c.code.toByte() }
        for (i in box.contentStart.toInt() until box.end.toInt()) bytes[i] = 0
    }

    /** Version 0: creation and modification on 4 bytes each after version and flags; version 1: 8 bytes each. */
    private fun zeroDates(bytes: ByteArray, box: Box) {
        val c = box.contentStart.toInt()
        val width = if (bytes.getOrNull(c)?.toInt() == 1) 8 else 4
        val end = c + 4 + 2 * width
        if (end > box.end) return
        for (i in c + 4 until end) bytes[i] = 0
    }

    private fun hasDates(bytes: ByteArray, box: Box): Boolean {
        val c = box.contentStart.toInt()
        val width = if (bytes.getOrNull(c)?.toInt() == 1) 8 else 4
        val end = c + 4 + 2 * width
        if (end > box.end) return false
        return (c + 4 until end).any { bytes[it].toInt() != 0 }
    }

    private fun durationOf(bytes: ByteArray, mvhd: Box): Long? {
        val c = mvhd.contentStart
        val v1 = bytes.getOrNull(c.toInt())?.toInt() == 1
        val timescaleAt = c + if (v1) 20 else 12
        val durationAt = timescaleAt + 4
        if (durationAt + (if (v1) 8 else 4) > mvhd.end) return null
        val timescale = readUInt32(bytes, timescaleAt)
        if (timescale <= 0) return null
        val units = if (v1) readUInt64(bytes, durationAt) else readUInt32(bytes, durationAt)
        if (units < 0) return null
        return (units + timescale - 1) / timescale
    }

    private fun allZero(bytes: ByteArray, from: Long, to: Long): Boolean = (from.toInt() until to.toInt()).all { bytes[it].toInt() == 0 }

    private fun readUInt32(bytes: ByteArray, at: Long): Long {
        val i = at.toInt()
        return ((bytes[i].toLong() and 0xFF) shl 24) or ((bytes[i + 1].toLong() and 0xFF) shl 16) or
            ((bytes[i + 2].toLong() and 0xFF) shl 8) or (bytes[i + 3].toLong() and 0xFF)
    }

    /** A 64-bit size; one beyond what a ByteArray can hold reads as negative and is refused by the caller. */
    private fun readUInt64(bytes: ByteArray, at: Long): Long = (readUInt32(bytes, at) shl 32) or readUInt32(bytes, at + 4)

    private fun ByteArray.ascii(at: Int, length: Int): String =
        if (at + length > size) "" else (at until at + length).map { (this[it].toInt() and 0xFF).toChar() }.joinToString("")
}
