package org.politisationpopulairefrancaise.server.agir.testimonies

import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.install
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.routing.routing
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import kotlinx.coroutines.runBlocking
import org.politisationpopulairefrancaise.core.agir.testimonies.PublishedTestimony
import org.politisationpopulairefrancaise.core.agir.testimonies.ServerTestimonyTransport
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyComposer
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyDraft
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyReader
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyRecipients
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonySendResult
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyWithdrawResult
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyWithdrawal
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.media.CaptureSource
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.media.PhotoPipeline
import org.politisationpopulairefrancaise.core.media.PhotoResult
import org.politisationpopulairefrancaise.core.media.Provenance
import org.politisationpopulairefrancaise.core.messaging.LocalMessagingSigner
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.server.TestDatabase
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeTestData
import org.politisationpopulairefrancaise.server.backoffice.MutableClock
import org.politisationpopulairefrancaise.server.events.EventRepository
import org.politisationpopulairefrancaise.server.events.PublicationPolicy
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours

/**
 * Withdrawal of a testimony by its witness (AG-07): signed by a key derived from the witness's key for this testimony
 * only, refused for anybody else; a pending testimony is erased with its files, a published one stops being served
 * (content, photos), is listed as withdrawn and is never published again; still possible once the envelope is purged.
 */
class TestimonyWithdrawalTest {
    private val clock = MutableClock(Instant.now())
    private val witness = LocalMessagingSigner(IdentityKeys.generate())
    private val stranger = LocalMessagingSigner(IdentityKeys.generate())
    private val moderation = LocalMessagingSigner(TestimonyRecipients.exampleModerationKeys())
    private val editor = LocalEventSigner(IdentityKeys.generate())
    private val directory = TestimonyFixtures.temporaryDirectory()
    private val config = TestimonyFixtures.config(directory)
    private val events = EventRepository(TestDatabase.dataSource)
    private val space = TestimonySpace(TestimonyStore(TestDatabase.dataSource, directory), config, events, PublicationPolicy(setOf(editor.publicKey.hex)), clock, TestimonyFixtures.RecordingTimestamping())

    @BeforeTest
    fun emptyTables() = BackOfficeTestData.reset()

    private fun ApplicationTestBuilder.start() {
        application {
            install(ContentNegotiation) { json() }
            routing { testimonyApi(space, config.maxFileBytes) }
        }
    }

    private fun transport(builder: ApplicationTestBuilder) = ServerTestimonyTransport(builder.client, baseUrl = "")

    private fun send(builder: ApplicationTestBuilder, text: String): String = runBlocking {
        val original = TestimonyFixtures.dirtyJpeg()
        val photo = assertIs<PhotoResult.Ready>(PhotoPipeline.prepare(original, Provenance.signWithOneTimeKey(original, "image/jpeg", CaptureSource.IMPORT), codec = null)).photo
        val built = TestimonyComposer.build(TestimonyDraft(text, photo = photo, charterAccepted = true), witness, TestimonyRecipients.EXAMPLE)
        assertEquals(TestimonySendResult.Sent(built.id), transport(builder).send(built.outgoing()))
        built.id
    }

    /** What the moderator publishes: the text and the photo of the witness, signed by an editorial key. */
    private fun publish(id: String): String = runBlocking {
        val stored = assertNotNull(space.find(id))
        val opened = TestimonyReader.open(stored.envelope, moderation)
        val media = opened.media.single()
        val photo = TestimonyReader.decrypt(assertNotNull(space.encryptedFile(media.fileId)), media)
        val published = editor.sign(PublishedTestimony.unsigned(editor.publicKey, "[EXEMPLE] Récit publié", opened.text, photos = listOf(PublishedTestimony.Photo(photo))))
        assertIs<DecisionResult.Approved>(space.approve(id, published, listOf(photo)))
        published.id
    }

    @Test
    fun onlyTheWitnessWithdrawsAndAPendingTestimonyIsErasedWithItsFiles() = testApplication {
        start()
        val id = send(this, "[EXEMPLE] Un récit que son auteur retire avant la relecture.")
        val stored = assertNotNull(space.find(id))
        // The key declared is derived from the witness's key for this testimony: it is not the witness's own key.
        val declared = assertNotNull(stored.withdrawalKey)
        assertNotEquals(witness.publicKey.hex, declared)
        assertEquals(TestimonyWithdrawal.keysFor(witness, id)!!.publicKey.hex, declared)
        val files = stored.files
        assertTrue(files.isNotEmpty())

        // Somebody else, even knowing the number of the testimony, cannot withdraw it.
        assertEquals(TestimonyWithdrawResult.NotWithdrawable, transport(this).withdraw(id, stranger))
        assertNotNull(space.find(id))

        assertEquals(TestimonyWithdrawResult.Withdrawn, transport(this).withdraw(id, witness))
        assertNull(space.find(id))
        files.forEach { assertNull(space.encryptedFile(it)) }
        // Asking again changes nothing: there is nothing left.
        assertEquals(TestimonyWithdrawResult.Withdrawn, transport(this).withdraw(id, witness))
    }

    @Test
    fun aPublishedTestimonyStopsBeingServedAndIsNeverPublishedAgain() = testApplication {
        start()
        val id = send(this, "[EXEMPLE] Un récit publié puis retiré par son auteur.")
        val published = publish(id)
        val photoSha = assertNotNull(events.find(published)).tags.first { it.firstOrNull() == "imeta" }
            .first { it.startsWith("x ") }.removePrefix("x ")
        assertEquals(HttpStatusCode.OK, client.get("/api/v1/media/$photoSha").status)

        assertEquals(TestimonyWithdrawResult.Withdrawn, transport(this).withdraw(id, witness))
        assertNull(events.find(published))
        assertEquals(HttpStatusCode.NotFound, client.get("/api/v1/media/$photoSha").status)
        assertNull(space.publicMedia(photoSha))
        assertTrue(space.isWithdrawn(published))
        assertFalse(space.isWithdrawn(MediaDigest.sha256Hex(byteArrayOf(1))))
        assertTrue(published in assertNotNull(transport(this).withdrawnPublished()))
        assertTrue(client.get("/api/v1/testimonies/withdrawn").bodyAsText().contains(published))
    }

    @Test
    fun aPublishedTestimonyStaysWithdrawableAfterItsEnvelopeIsPurged() = testApplication {
        start()
        val id = send(this, "[EXEMPLE] Un récit publié il y a longtemps.")
        val published = publish(id)
        clock.advance(config.retention + 2.hours)
        space.purgeOnce()
        assertNull(space.find(id))
        assertNotNull(events.find(published))

        // Not by a stranger, then by the witness: the envelope is gone, the publication is withdrawn under its own id.
        assertEquals(TestimonyWithdrawResult.NotWithdrawable, transport(this).withdraw(id, stranger, published))
        assertNotNull(events.find(published))
        assertEquals(TestimonyWithdrawResult.Withdrawn, transport(this).withdraw(id, witness, published))
        assertNull(events.find(published))
        assertTrue(space.isWithdrawn(published))
    }
}
