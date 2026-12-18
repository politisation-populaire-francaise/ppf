package org.politisationpopulairefrancaise.server.social

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.media.Mp4Cleaner
import org.politisationpopulairefrancaise.core.publication.PublicationResult
import org.politisationpopulairefrancaise.core.publication.ServerPublicationPort
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.sign
import org.politisationpopulairefrancaise.core.social.SocialVideos
import org.politisationpopulairefrancaise.core.social.FeedInteractions
import org.politisationpopulairefrancaise.core.publication.FetchResult
import org.politisationpopulairefrancaise.core.publication.RemoteFilter
import org.politisationpopulairefrancaise.core.publication.TagFilter
import org.politisationpopulairefrancaise.core.social.UploadOutcome
import org.politisationpopulairefrancaise.core.social.VideoUploader
import org.politisationpopulairefrancaise.server.TEST_RELAY
import org.politisationpopulairefrancaise.server.TestDatabase
import org.politisationpopulairefrancaise.server.events.PublicationPolicy
import org.politisationpopulairefrancaise.server.module
import org.politisationpopulairefrancaise.server.testRevendications
import java.nio.file.Files
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The videos of the feed from end to end (D-280): pieces, publication, playback by ranges, refusals. */
class SocialMediaApiTest {
    private val author = LocalEventSigner(IdentityKeys.generate())
    private val folder = Files.createTempDirectory("ppf-test-videos")
    private val config = SocialMediaConfig(directory = folder)

    @BeforeTest
    fun emptyDatabase() = TestDatabase.reset()

    private fun ApplicationTestBuilder.start() {
        application { module(TestDatabase.dataSource, PublicationPolicy(emptySet()), TEST_RELAY, testRevendications(), socialMedia = config) }
    }

    /** A cleaned phone video of a few kilobytes (the boxes of a real file, a fake media part). */
    private fun video(): SocialVideos.Prepared {
        val bytes = phoneVideo() + ByteArray(3_000) { (it % 200).toByte() }.let { box("free", it) }
        return (SocialVideos.prepare(bytes) as SocialVideos.Preparation.Ready).video
    }

    @Test
    fun aVideoSentInPiecesIsServedOnceItsPublicationIsPublished() = testApplication {
        start()
        val port = ServerPublicationPort(client, "")
        val video = video()
        // Small pieces, as on a weak connection.
        assertEquals(UploadOutcome.Done, VideoUploader(port, chunkBytes = 1_000, wait = {}).upload(video, author))
        val url = "${SocialVideos.PATH}/${video.attachment.sha256}"
        // Received, but no publication shows it yet: not served.
        assertEquals(HttpStatusCode.NotFound, client.get(url).status)
        val note = author.sign(kind = EventKinds.TEXT_NOTE, content = "Rassemblement place Bellecour", tags = video.attachment.copy(url = url).tags())
        assertIs<PublicationResult.Accepted>(port.publish(note))
        val whole = client.get(url)
        assertEquals(HttpStatusCode.OK, whole.status)
        assertContentEquals(video.bytes, whole.bodyAsBytes())
        assertEquals("video/mp4", whole.headers[HttpHeaders.ContentType])
        // Players seek with ranges, including open ones.
        val part = client.get(url) { header(HttpHeaders.Range, "bytes=100-") }
        assertEquals(HttpStatusCode.PartialContent, part.status)
        assertEquals("bytes 100-${video.bytes.size - 1}/${video.bytes.size}", part.headers[HttpHeaders.ContentRange])
        assertContentEquals(video.bytes.copyOfRange(100, video.bytes.size), part.bodyAsBytes())
        // The site shows it in the view « Vidéos ».
        assertTrue(client.get("/fil/videos").bodyAsText().contains("src=\"$url\""))
        // Sending it again changes nothing: the server says it is complete.
        assertEquals(UploadOutcome.Done, VideoUploader(port, wait = {}).upload(video, author))
    }

    @Test
    fun aPublicationCannotAnnounceAVideoTheServerDoesNotHold() = testApplication {
        start()
        val video = video()
        val note = author.sign(kind = EventKinds.TEXT_NOTE, content = "", tags = video.attachment.tags())
        val response = client.post("/api/v1/events") {
            header(HttpHeaders.ContentType, "application/json")
            setBody(note.toJson())
        }
        assertEquals(HttpStatusCode.Conflict, response.status)
        assertTrue(response.bodyAsText().contains("missing_media"))
    }

    @Test
    fun aVideoStillCarryingItsMetadataIsRefusedAndNothingIsKept() = testApplication {
        start()
        val port = ServerPublicationPort(client, "")
        val raw = phoneVideo()
        assertTrue(Mp4Cleaner.leftovers(raw).isNotEmpty())
        // A client that would skip the cleaning: the server reads the file again and refuses it.
        val unclean = SocialVideos.Prepared(raw, video().attachment.copy(sha256 = org.politisationpopulairefrancaise.core.media.MediaDigest.sha256Hex(raw), size = raw.size.toLong()))
        assertEquals(UploadOutcome.Refused("not_cleaned"), VideoUploader(port, wait = {}).upload(unclean, author))
        assertEquals(HttpStatusCode.NotFound, client.get("${SocialVideos.PATH}/${unclean.attachment.sha256}/upload").status)
    }

    @Test
    fun aPieceWithoutTheSignatureOfItsAuthorIsRefused() = testApplication {
        start()
        val video = video()
        val response = client.put("${SocialVideos.PATH}/${video.attachment.sha256}?offset=0&total=${video.bytes.size}&type=video%2Fmp4") { setBody(video.bytes) }
        assertEquals(HttpStatusCode.Unauthorized, response.status)
    }

    @Test
    fun theStoreResumesAndDeletesWhatIsLeftUnfinished() {
        val store = SocialMediaStore(folder, config)
        val video = video()
        val sha = video.attachment.sha256
        val total = video.bytes.size.toLong()
        assertEquals(MediaUpload.Progress(1_000, false), store.receive(sha, 0, total, "video/mp4", video.bytes.copyOf(1_000)))
        // A piece sent twice (the answer was lost on the way): the server says where it stands.
        assertEquals(MediaUpload.Mismatch(1_000), store.receive(sha, 0, total, "video/mp4", video.bytes.copyOf(1_000)))
        assertEquals(MediaUpload.Progress(1_000, false), store.state(sha))
        // The same file announced with another size is a conflict, not a second upload.
        assertIs<MediaUpload.Refused>(store.receive(sha, 1_000, total + 1, "video/mp4", ByteArray(10)))
        // A day later, the unfinished upload goes.
        assertEquals(1, store.cleanup(Instant.now().plusSeconds(config.orphanSeconds + 60)) { false })
        assertEquals(null, store.state(sha))
    }

    @Test
    fun likesAndCommentsGoThroughTheServerAndComeBackCounted() = testApplication {
        start()
        val port = ServerPublicationPort(client, "")
        val reader = LocalEventSigner(IdentityKeys.generate())
        val post = author.sign(kind = EventKinds.TEXT_NOTE, content = "Assemblée générale jeudi")
        assertIs<PublicationResult.Accepted>(port.publish(post))
        val like = reader.sign(kind = FeedInteractions.REACTION, content = "+", tags = FeedInteractions.likeTags(post))
        val authorLike = author.sign(kind = FeedInteractions.REACTION, content = "+", tags = FeedInteractions.likeTags(post))
        val comment = reader.sign(kind = EventKinds.TEXT_NOTE, content = "J’y serai", tags = FeedInteractions.commentTags(post))
        listOf(like, authorLike, comment).forEach { assertIs<PublicationResult.Accepted>(port.publish(it)) }
        // The author takes their like back.
        val takeBack = author.sign(kind = EventKinds.DELETION_REQUEST, content = "", tags = FeedInteractions.deletionTags(authorLike))
        assertIs<PublicationResult.Accepted>(port.publish(takeBack))
        // What a device pulls (the same kinds as the content library), then counts.
        val reactions = assertIs<FetchResult.Events>(port.fetch(RemoteFilter(kinds = listOf(FeedInteractions.REACTION)))).events
        val deletions = assertIs<FetchResult.Events>(port.fetch(RemoteFilter(kinds = listOf(EventKinds.DELETION_REQUEST)))).events
        assertEquals(mapOf(post.id to setOf(reader.publicKey.hex)), FeedInteractions.likers(reactions, deletions))
        val notes = assertIs<FetchResult.Events>(port.fetchByTags(listOf(TagFilter("e", post.id)), RemoteFilter(kinds = listOf(EventKinds.TEXT_NOTE)))).events
        assertEquals(mapOf(post.id to listOf(comment)), FeedInteractions.comments(notes))
    }

    @Test
    fun aProfileAndARelayGoThroughTheServerAndTheSiteShowsThePageOfTheAccount() = testApplication {
        start()
        val port = ServerPublicationPort(client, "")
        val reader = LocalEventSigner(IdentityKeys.generate())
        val post = author.sign(kind = EventKinds.TEXT_NOTE, content = "Assemblée générale jeudi")
        val profile = reader.sign(kind = EventKinds.METADATA, content = org.politisationpopulairefrancaise.core.social.SocialProfile.content("[EXEMPLE] Camille", "Je relaie les AG du quartier."))
        val own = reader.sign(kind = EventKinds.TEXT_NOTE, content = "Ma première publication")
        val relay = reader.sign(kind = FeedInteractions.REPOST, content = "", tags = FeedInteractions.repostTags(post))
        listOf(post, profile, own, relay).forEach { assertIs<PublicationResult.Accepted>(port.publish(it)) }

        val page = client.get(org.politisationpopulairefrancaise.web.profilePath(reader.publicKey.hex)).bodyAsText()
        assertTrue("[EXEMPLE] Camille" in page)
        assertTrue("Je relaie les AG du quartier." in page)
        assertTrue("Ma première publication" in page)
        // The relayed publication, with a link to the page of its author.
        assertTrue("Assemblée générale jeudi" in page && "Relayé" in page)
        assertTrue(org.politisationpopulairefrancaise.web.profilePath(author.publicKey.hex) in page)
        // Taken back, the relay leaves the page.
        assertIs<PublicationResult.Accepted>(port.publish(reader.sign(kind = EventKinds.DELETION_REQUEST, content = "", tags = FeedInteractions.deletionTags(relay))))
        assertFalse("Assemblée générale jeudi" in client.get(org.politisationpopulairefrancaise.web.profilePath(reader.publicKey.hex)).bodyAsText())
        assertEquals(io.ktor.http.HttpStatusCode.NotFound, client.get("/fil/profil/pas-une-cle").status)
    }

    @Test
    fun aFolderTheServerCannotWriteInClosesTheVideosNotTheServer() = testApplication {
        // A file where the folder should be: nothing can be created inside.
        val blocked = Files.createTempFile("ppf-not-a-folder", ".txt")
        application { module(TestDatabase.dataSource, PublicationPolicy(emptySet()), TEST_RELAY, testRevendications(), socialMedia = SocialMediaConfig(directory = blocked)) }
        assertEquals(HttpStatusCode.OK, client.get("/health").status)
        assertEquals(HttpStatusCode.ServiceUnavailable, client.get("${SocialVideos.PATH}/${"a".repeat(64)}/upload").status)
    }

    @Test
    fun rangesAreReadLikeBrowsersSendThem() {
        assertEquals(0L..99L, mediaRange("bytes=0-99", 1_000))
        assertEquals(900L..999L, mediaRange("bytes=900-", 1_000))
        assertEquals(990L..999L, mediaRange("bytes=-10", 1_000))
        assertTrue(mediaRange("bytes=2000-", 1_000)!!.isEmpty())
        assertEquals(null, mediaRange("bytes=0-1,5-6", 1_000))
    }

    private fun box(type: String, vararg content: ByteArray): ByteArray {
        val body = content.fold(ByteArray(0)) { acc, part -> acc + part }
        val size = 8 + body.size
        return byteArrayOf((size shr 24).toByte(), (size shr 16).toByte(), (size shr 8).toByte(), size.toByte()) +
            ByteArray(4) { type[it].code.toByte() } + body
    }

    /** The same shape as the fixture of shared/core (not visible from here): metadata a phone writes, and dates. */
    private fun phoneVideo(): ByteArray {
        fun u32(v: Long) = byteArrayOf((v shr 24).toByte(), (v shr 16).toByte(), (v shr 8).toByte(), v.toByte())
        val mvhd = box("mvhd", ByteArray(4), u32(0xD56A3B10), u32(0xD56A3B15), u32(1000), u32(12_000), ByteArray(80))
        val moov = box("moov", mvhd, box("udta", box("©xyz", "+48.8566+002.3522/".encodeToByteArray())))
        return box("ftyp", "isom".encodeToByteArray(), u32(0), "isommp42".encodeToByteArray()) + moov + box("mdat", ByteArray(64) { 7 })
    }
}
