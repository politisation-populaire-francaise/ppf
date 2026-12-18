package org.politisationpopulairefrancaise.core.social

import kotlinx.coroutines.test.runTest
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.media.Mp4Cleaner
import org.politisationpopulairefrancaise.core.media.Mp4Fixtures
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

class SocialVideoTest {
    private val signer = LocalEventSigner(IdentityKeys.generate())

    @Test
    fun preparingCleansFirstThenNamesTheFileByTheHashOfWhatIsSent() {
        val bytes = Mp4Fixtures.phoneVideo(brand = "qt  ")
        val ready = assertIs<SocialVideos.Preparation.Ready>(SocialVideos.prepare(bytes)).video
        assertEquals(emptyList(), Mp4Cleaner.leftovers(ready.bytes))
        assertEquals(MediaDigest.sha256Hex(ready.bytes), ready.attachment.sha256)
        assertEquals("video/quicktime", ready.attachment.mimeType)
        assertEquals(42, ready.attachment.durationSeconds)
        assertEquals(bytes.size.toLong(), ready.attachment.size)
    }

    @Test
    fun preparingRefusesWhatCannotBeSent() {
        assertEquals(SocialVideos.Preparation.Refused(SocialVideos.Refusal.EMPTY), SocialVideos.prepare(ByteArray(0)))
        assertEquals(SocialVideos.Preparation.Refused(SocialVideos.Refusal.NOT_MP4), SocialVideos.prepare(ByteArray(100) { 1 }))
        assertEquals(SocialVideos.Preparation.Refused(SocialVideos.Refusal.TOO_LONG), SocialVideos.prepare(Mp4Fixtures.phoneVideo(durationMillis = 181_000)))
        assertEquals(SocialVideos.Preparation.Refused(SocialVideos.Refusal.TOO_LARGE), SocialVideos.prepare(ByteArray((SocialVideos.MAX_BYTES + 1).toInt())))
    }

    @Test
    fun thePublicationCarriesAnImetaTagAndTheIndexedHash() = runTest {
        val video = (SocialVideos.prepare(Mp4Fixtures.phoneVideo()) as SocialVideos.Preparation.Ready).video
        val attachment = video.attachment.copy(url = "https://example.org/api/v1/social/media/${video.attachment.sha256}")
        val event = signer.sign(kind = EventKinds.TEXT_NOTE, content = "Rassemblement", tags = attachment.tags())
        assertEquals(attachment, SocialVideos.firstVideo(event))
        assertTrue(SocialVideos.hasIndexedVideo(event))
        assertEquals(listOf(attachment.sha256), event.tagValues("x"))
        // An imeta without its x tag is not indexed; a PNG (photos leave as JPEG) or a malformed one is refused.
        val unindexed = signer.sign(kind = EventKinds.TEXT_NOTE, content = "", tags = listOf(attachment.toTag()))
        assertEquals(false, SocialVideos.hasIndexedVideo(unindexed))
        assertEquals(null, SocialVideos.parse(listOf("imeta", "m image/png", "x ${attachment.sha256}", "size 10")))
        assertEquals(null, SocialVideos.parse(listOf("imeta", "m video/mp4", "x nothex", "size 10")))
    }

    /** A server that keeps the pieces in memory and drops the connection when told to. */
    private class FakeServer(var failures: Int = 0, val failAt: Set<Long> = emptySet()) : VideoUploadClient {
        val received = mutableListOf<Byte>()
        var complete = false
        val offsets = mutableListOf<Long>()
        private val failedOnce = mutableSetOf<Long>()

        override suspend fun uploadState(sha256: String): UploadAnswer =
            if (failures-- > 0) UploadAnswer.Unreachable() else UploadAnswer.Progress(received.size.toLong(), complete)

        override suspend fun sendChunk(sha256: String, mimeType: String, offset: Long, total: Long, chunk: ByteArray, signer: EventSigner): UploadAnswer {
            offsets += offset
            if (offset in failAt && failedOnce.add(offset)) return UploadAnswer.Unreachable()
            if (offset != received.size.toLong()) return UploadAnswer.Progress(received.size.toLong(), false)
            received += chunk.toList()
            complete = received.size.toLong() == total
            return UploadAnswer.Progress(received.size.toLong(), complete)
        }

        override fun videoUrl(sha256: String): String = "https://example.org/$sha256"
    }

    private fun prepared(size: Int = 2_500): SocialVideos.Prepared {
        val bytes = ByteArray(size) { (it % 251).toByte() }
        return SocialVideos.Prepared(bytes, VideoAttachment(MediaDigest.sha256Hex(bytes), "video/mp4", size.toLong(), 3))
    }

    @Test
    fun aPieceLostOnAWeakConnectionIsSentAgainAndTheFileArrivesWhole() = runTest {
        val video = prepared()
        val server = FakeServer(failAt = setOf(1_000L))
        val waits = mutableListOf<Long>()
        val progress = mutableListOf<Long>()
        val outcome = VideoUploader(server, chunkBytes = 500, wait = { waits += it }).upload(video, signer) { sent, _ -> progress += sent }
        assertEquals(UploadOutcome.Done, outcome)
        assertEquals(video.bytes.toList(), server.received)
        assertEquals(listOf(1_000L), waits)
        assertEquals(2_500L, progress.last())
    }

    @Test
    fun anUploadStoppedEarlierResumesWhereTheServerStopped() = runTest {
        val video = prepared()
        val server = FakeServer()
        server.received += video.bytes.copyOf(1_500).toList()
        val outcome = VideoUploader(server, chunkBytes = 500, wait = {}).upload(video, signer)
        assertEquals(UploadOutcome.Done, outcome)
        // The first 1 500 bytes were never sent again.
        assertEquals(listOf(1_500L, 2_000L), server.offsets)
        assertEquals(video.bytes.toList(), server.received)
    }

    @Test
    fun withoutAnyAnswerTheUploadPausesAndSaysHowFarItWent() = runTest {
        val video = prepared()
        val server = FakeServer(failAt = setOf(500L))
        // Every attempt at 500 fails: a server that never answers this piece.
        val stubborn = object : VideoUploadClient by server {
            override suspend fun sendChunk(sha256: String, mimeType: String, offset: Long, total: Long, chunk: ByteArray, signer: EventSigner): UploadAnswer =
                if (offset == 500L) UploadAnswer.Unreachable() else server.sendChunk(sha256, mimeType, offset, total, chunk, signer)
        }
        val outcome = VideoUploader(stubborn, chunkBytes = 500, wait = {}).upload(video, signer)
        assertEquals(UploadOutcome.Paused(500, 2_500), outcome)
        // Unreachable from the start: paused at zero.
        assertEquals(UploadOutcome.Paused(0, 2_500), VideoUploader(FakeServer(failures = 10), wait = {}).upload(video, signer))
    }

    @Test
    fun aRefusalOfTheServerIsFinal() = runTest {
        val refusing = object : VideoUploadClient {
            override suspend fun uploadState(sha256: String) = UploadAnswer.Progress(0, false)
            override suspend fun sendChunk(sha256: String, mimeType: String, offset: Long, total: Long, chunk: ByteArray, signer: EventSigner) = UploadAnswer.Refused("not_cleaned")
            override fun videoUrl(sha256: String) = ""
        }
        assertEquals(UploadOutcome.Refused("not_cleaned"), VideoUploader(refusing, wait = {}).upload(prepared(), signer))
    }
}
