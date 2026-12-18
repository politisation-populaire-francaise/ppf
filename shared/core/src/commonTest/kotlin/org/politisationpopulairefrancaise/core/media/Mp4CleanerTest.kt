package org.politisationpopulairefrancaise.core.media

import org.politisationpopulairefrancaise.core.media.Mp4Fixtures.MEDIA_DATA
import org.politisationpopulairefrancaise.core.media.Mp4Fixtures.contains
import org.politisationpopulairefrancaise.core.media.Mp4Fixtures.phoneVideo
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class Mp4CleanerTest {

    @Test
    fun removesThePositionTheModelTheKeysTheXmpAndTheDatesWithoutMovingTheMedia() {
        val video = phoneVideo()
        val size = video.size
        assertTrue(Mp4Cleaner.leftovers(video).isNotEmpty())
        val result = Mp4Cleaner.clean(video)
        assertEquals(Mp4Cleaner.Result.Cleaned(durationSeconds = 42, removed = 4), result)
        // Nothing of what tells where, when and with which phone is left.
        listOf("+48.8566", "Pixel 9", "com.apple.quicktime.location", "GPSLatitude", "©xyz", "©mod").forEach { assertFalse(contains(video, it), it) }
        assertEquals(emptyList(), Mp4Cleaner.leftovers(video))
        // Same size, same media data at the same place: every chunk offset of the file stays right.
        assertEquals(size, video.size)
        assertContentEquals(MEDIA_DATA, video.copyOfRange(size - MEDIA_DATA.size, size))
        // Cleaning again changes nothing.
        val again = video.copyOf()
        Mp4Cleaner.clean(again)
        assertContentEquals(video, again)
    }

    @Test
    fun readsTheDurationRoundedUp() {
        assertEquals(43, Mp4Cleaner.durationSeconds(phoneVideo(durationMillis = 42_001)))
        assertEquals(0, Mp4Cleaner.durationSeconds(phoneVideo(durationMillis = 0)))
    }

    @Test
    fun refusesWhatIsNotAnMp4OrIsBroken() {
        // WebM (Matroska signature), a JPEG, a HEIF photo, a truncated video.
        val webm = byteArrayOf(0x1A, 0x45, 0xDF.toByte(), 0xA3.toByte()) + ByteArray(40)
        assertEquals(Mp4Cleaner.Result.NotMp4, Mp4Cleaner.clean(webm))
        assertEquals(Mp4Cleaner.Result.NotMp4, Mp4Cleaner.clean(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()) + ByteArray(20)))
        val heif = Mp4Fixtures.box("ftyp", "heic".encodeToByteArray(), Mp4Fixtures.uint32(0))
        assertEquals(Mp4Cleaner.Result.NotMp4, Mp4Cleaner.clean(heif))
        val truncated = phoneVideo().let { it.copyOf(it.size - 10) }
        val before = truncated.copyOf()
        assertEquals(Mp4Cleaner.Result.NotMp4, Mp4Cleaner.clean(truncated))
        assertContentEquals(before, truncated) // nothing touched
    }

    @Test
    fun aBoxThatClaimsMoreThanTheFileIsRefused() {
        val forged = Mp4Fixtures.box("ftyp", "isom".encodeToByteArray(), Mp4Fixtures.uint32(0)) + Mp4Fixtures.uint32(0x7FFF_FFFF) + "moov".encodeToByteArray()
        assertEquals(Mp4Cleaner.Result.NotMp4, Mp4Cleaner.clean(forged))
        assertEquals(listOf("unreadable"), Mp4Cleaner.leftovers(forged))
    }
}
