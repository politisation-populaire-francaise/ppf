package org.politisationpopulairefrancaise.core.media

/**
 * Tiny MP4 files built box by box, with the metadata phones write: a GPS position and a phone model in
 * `udta`, iPhone keys in `meta`, an XMP packet in `uuid`, and dates. No real video: the media data is
 * a recognizable pattern, so a test sees whether it moved.
 */
object Mp4Fixtures {
    val MEDIA_DATA: ByteArray = ByteArray(64) { (it * 7 + 3).toByte() }

    fun box(type: String, vararg content: ByteArray): ByteArray {
        val body = content.fold(ByteArray(0)) { acc, part -> acc + part }
        return uint32(8L + body.size) + latin1(type) + body
    }

    fun uint32(value: Long): ByteArray = byteArrayOf((value shr 24).toByte(), (value shr 16).toByte(), (value shr 8).toByte(), value.toByte())

    /** `mvhd` version 0: dates, timescale 1000, [durationMillis]. */
    fun mvhd(durationMillis: Long, created: Long = 0xD5_6A_3B_10L): ByteArray =
        box("mvhd", byteArrayOf(0, 0, 0, 0), uint32(created), uint32(created + 5), uint32(1000), uint32(durationMillis), ByteArray(80))

    fun dated(type: String, created: Long = 0xD5_6A_3B_10L): ByteArray =
        box(type, byteArrayOf(0, 0, 0, 0), uint32(created), uint32(created + 5), ByteArray(16))

    /** A video of [durationMillis] with every kind of metadata; [brand] `isom` (MP4) or `qt  ` (QuickTime). */
    fun phoneVideo(durationMillis: Long = 42_000, brand: String = "isom"): ByteArray {
        val gps = box("©xyz", "+48.8566+002.3522/".encodeToByteArray())
        val model = box("©mod", "Pixel 9 Pro".encodeToByteArray())
        val appleKeys = box("meta", ByteArray(4), box("keys", "com.apple.quicktime.location.ISO6709".encodeToByteArray()))
        val track = box("trak", dated("tkhd"), box("mdia", dated("mdhd")), box("udta", model))
        val moov = box("moov", mvhd(durationMillis), box("udta", gps), appleKeys, track)
        val xmp = box("uuid", ByteArray(16) { 0xBE.toByte() }, "<x:xmpmeta>GPSLatitude</x:xmpmeta>".encodeToByteArray())
        return box("ftyp", brand.encodeToByteArray(), uint32(0), "isommp42".encodeToByteArray()) + moov + xmp + box("mdat", MEDIA_DATA)
    }

    /** One byte a character, as in the files: `©` is 0xA9. */
    fun latin1(text: String): ByteArray = ByteArray(text.length) { text[it].code.toByte() }

    fun contains(haystack: ByteArray, needle: String): Boolean {
        val n = latin1(needle)
        return (0..haystack.size - n.size).any { i -> n.indices.all { haystack[i + it] == n[it] } }
    }
}
