package org.politisationpopulairefrancaise.server.agir.testimonies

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
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyStatuses
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.media.CaptureSource
import org.politisationpopulairefrancaise.core.media.MetadataStripper
import org.politisationpopulairefrancaise.core.media.PhotoPipeline
import org.politisationpopulairefrancaise.core.media.PhotoResult
import org.politisationpopulairefrancaise.core.media.Provenance
import org.politisationpopulairefrancaise.core.messaging.LocalMessagingSigner
import org.politisationpopulairefrancaise.core.publication.HeldStatus
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.team.HttpTeamTestimonyRemote
import org.politisationpopulairefrancaise.core.team.TeamReviewAnswer
import org.politisationpopulairefrancaise.core.team.TeamTestimonyApproval
import org.politisationpopulairefrancaise.server.TestDatabase
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeTestData
import org.politisationpopulairefrancaise.server.backoffice.MutableClock
import org.politisationpopulairefrancaise.server.backoffice.TeamAppLinks
import org.politisationpopulairefrancaise.server.backoffice.TeamRole
import org.politisationpopulairefrancaise.server.events.EventRepository
import org.politisationpopulairefrancaise.server.events.PublicationPolicy
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * The review of testimonies in the moderators' application (M5, AG-07): a session opened in the back-office, the
 * application's signed requests, decryption on the device only, publication of the public version, refusal with a reason.
 */
class TeamTestimonyReviewTest {
    private val clock = MutableClock(Instant.now())
    private val witness = LocalMessagingSigner(IdentityKeys.generate())
    private val moderation = LocalMessagingSigner(TestimonyRecipients.exampleModerationKeys())

    /** The moderator's application: its account key, linked to their team account and listed as an editorial key. */
    private val app = LocalEventSigner(IdentityKeys.generate())
    private val otherApp = LocalEventSigner(IdentityKeys.generate())
    private val policy = PublicationPolicy(setOf(app.publicKey.hex))
    private val directory = TestimonyFixtures.temporaryDirectory()
    private val store = TestimonyStore(TestDatabase.dataSource, directory)
    private val space = TestimonySpace(store, TestimonyFixtures.config(directory), EventRepository(TestDatabase.dataSource), policy, clock, TestimonyFixtures.RecordingTimestamping())
    private val links = TeamAppLinks(TestDatabase.dataSource)
    private val sessions = TestimonyReviewSessions(clock)
    private val journal = mutableListOf<Pair<String, String?>>()

    @BeforeTest
    fun emptyTables() = BackOfficeTestData.reset()

    private fun ApplicationTestBuilder.start() {
        val backOffice = BackOfficeTestData.backOffice(clock)
        application {
            install(ContentNegotiation) { json() }
            routing {
                testimonyApi(space, TestimonyFixtures.config(directory).maxFileBytes)
                teamTestimonyApi(
                    space, sessions, links,
                    actorOf = { backOffice.activeActor(it) },
                    journal = TestimonyReviewJournal { _, action, target, _, details -> journal += action to (details["outcome"] ?: target) },
                    publicUrl = null,
                    clock = clock,
                )
            }
        }
    }

    /** Each request has its own second, so that none is taken for a replay of another. */
    private fun remote(builder: ApplicationTestBuilder) = HttpTeamTestimonyRemote(builder.client, "http://localhost") {
        clock.advance(1.seconds)
        clock.instant().epochSecond
    }

    private fun send(builder: ApplicationTestBuilder, text: String, photo: Boolean): String = runBlocking {
        val prepared = if (photo) {
            val original = TestimonyFixtures.dirtyJpeg()
            assertIs<PhotoResult.Ready>(PhotoPipeline.prepare(original, Provenance.signWithOneTimeKey(original, "image/jpeg", CaptureSource.IMPORT), codec = null)).photo
        } else {
            null
        }
        val built = TestimonyComposer.build(
            TestimonyDraft(text, factDate = "2026-11-05", place = "[EXEMPLE] Place fictive", callAddress = "30023:${"a".repeat(64)}:appel-temoins", photo = prepared, charterAccepted = true),
            witness,
            TestimonyRecipients.EXAMPLE,
        )
        assertEquals(TestimonySendResult.Sent(built.id), ServerTestimonyTransport(builder.client, baseUrl = "").send(built.outgoing()))
        built.id
    }

    @Test
    fun aModeratorReadsOnTheDevicePublishesTheCleanVersionAndRefusesWithAReason() = testApplication {
        start()
        val remote = remote(this)
        val first = send(this, "[EXEMPLE] Vers 18 h, la sortie de la rue fictive était fermée par un cordon.", photo = true)
        val second = send(this, "[EXEMPLE] Un second récit, sans photo, que l’équipe refusera.", photo = false)
        val bo = BackOfficeTestData.backOffice(clock)
        val member = BackOfficeTestData.member(bo, "Camille", listOf(TeamRole.MODERATOR))

        // Without a session, nothing: the application learns no more than « open a session ».
        assertEquals(TeamReviewAnswer.NoSession, remote.pending(app))
        links.set(member.account.id, app.publicKey.hex, clock.instant())
        assertEquals(TeamReviewAnswer.NoSession, remote.pending(app))
        sessions.open(member.account.id, app.publicKey.hex)
        // Another application of the same person, or of anybody, still gets nothing.
        assertEquals(TeamReviewAnswer.NoSession, remote.pending(otherApp))

        val pending = assertIs<TeamReviewAnswer.Ok<List<org.politisationpopulairefrancaise.core.team.TeamPendingTestimony>>>(remote.pending(app)).value
        assertEquals(setOf(first, second), pending.map { it.id }.toSet())
        val item = pending.single { it.id == first }
        // The device opens the envelope with the moderation key, which never travels.
        val opened = TestimonyReader.open(item.envelope, moderation)
        val media = opened.media.single()
        val encrypted = assertIs<TeamReviewAnswer.Ok<ByteArray>>(remote.file(app, media.fileId)).value
        val photo = TestimonyReader.decrypt(encrypted, media)
        assertTrue(MetadataStripper.isClean(photo))
        assertIs<TeamReviewAnswer.Refused>(remote.file(app, "e".repeat(64)))

        // A version signed by a key that is not editorial is refused; the one of the moderator's application is published.
        val stranger = LocalEventSigner(IdentityKeys.generate())
        val forged = stranger.sign(PublishedTestimony.unsigned(stranger.publicKey, "[EXEMPLE] Sortie fermée", opened.text, photos = listOf(PublishedTestimony.Photo(photo))))
        assertEquals("refused", assertIs<TeamReviewAnswer.Refused>(remote.approve(app, first, TeamTestimonyApproval.of(forged, listOf(photo)))).code)
        val published = app.sign(
            PublishedTestimony.unsigned(app.publicKey, "[EXEMPLE] Sortie fermée", opened.text, opened.factDate, place = opened.place, callAddress = opened.callAddress, photos = listOf(PublishedTestimony.Photo(photo))),
        )
        val approved = assertIs<TeamReviewAnswer.Ok<org.politisationpopulairefrancaise.core.team.TeamTestimonyDecision>>(remote.approve(app, first, TeamTestimonyApproval.of(published, listOf(photo)))).value
        assertEquals("approved", approved.status)
        assertEquals(published.id, approved.publishedId)
        assertEquals("already_decided", assertIs<TeamReviewAnswer.Refused>(remote.approve(app, first, TeamTestimonyApproval.of(published, listOf(photo)))).code)

        // A refusal needs a reason, shown to the witness.
        assertEquals("reason_required", assertIs<TeamReviewAnswer.Refused>(remote.reject(app, second, " ")).code)
        assertEquals("rejected", assertIs<TeamReviewAnswer.Ok<org.politisationpopulairefrancaise.core.team.TeamTestimonyDecision>>(remote.reject(app, second, "[EXEMPLE] Récit sans date ni lieu vérifiable.")).value.status)

        val states = assertIs<TestimonyStatuses.Known>(ServerTestimonyTransport(client, baseUrl = "").statuses(listOf(first, second))).states.associateBy { it.id }
        assertEquals(HeldStatus.APPROVED, states.getValue(first).status)
        assertEquals(published.id, states.getValue(first).published)
        assertEquals(HeldStatus.REJECTED, states.getValue(second).status)
        assertEquals("[EXEMPLE] Récit sans date ni lieu vérifiable.", states.getValue(second).reason)
        // Nothing left to review; every reading and decision is in the journal.
        assertEquals(emptyList(), assertIs<TeamReviewAnswer.Ok<List<org.politisationpopulairefrancaise.core.team.TeamPendingTestimony>>>(remote.pending(app)).value)
        assertEquals(listOf("listed", "file_read", "approve", "approve", "approve", "reject", "listed"), journal.map { it.first })
        assertEquals(listOf("refused", "approved", "already_decided"), journal.filter { it.first == "approve" }.map { it.second })
    }

    @Test
    fun theSectionOfTheBackOfficeIsAccepted() {
        // The back-office refuses to start with a section whose id is not a dotted lowercase identifier.
        BackOfficeTestData.backOffice(clock).sections.register(TestimonyReviewSection(links, sessions))
    }

    @Test
    fun theSessionEndsWithItsTimeTheLinkOrTheAccount() = testApplication {
        start()
        val remote = remote(this)
        send(this, "[EXEMPLE] Un récit pour vérifier la fin de la séance de relecture.", photo = false)
        val bo = BackOfficeTestData.backOffice(clock)
        val member = BackOfficeTestData.member(bo, "Camille", listOf(TeamRole.MODERATOR))
        links.set(member.account.id, app.publicKey.hex, clock.instant())
        sessions.open(member.account.id, app.publicKey.hex)
        assertIs<TeamReviewAnswer.Ok<*>>(remote.pending(app))

        // Two hours later, it is over.
        clock.advance(2.hours + 1.minutes)
        assertEquals(TeamReviewAnswer.NoSession, remote.pending(app))

        // The link moved to another application: the session of the first one stops.
        sessions.open(member.account.id, app.publicKey.hex)
        links.set(member.account.id, otherApp.publicKey.hex, clock.instant())
        assertEquals(TeamReviewAnswer.NoSession, remote.pending(app))

        // An emergency cut stops it too.
        links.set(member.account.id, app.publicKey.hex, clock.instant())
        sessions.open(member.account.id, app.publicKey.hex)
        bo.operatorCut("Camille", null)
        assertEquals(TeamReviewAnswer.NoSession, remote.pending(app))

        // A member without the permission of the queue never reviews, even with a session.
        val editor = BackOfficeTestData.member(bo, "Sacha", listOf(TeamRole.EDITOR))
        links.set(editor.account.id, otherApp.publicKey.hex, clock.instant())
        sessions.open(editor.account.id, otherApp.publicKey.hex)
        assertEquals(TeamReviewAnswer.NoSession, remote.pending(otherApp))
        assertNotNull(sessions) // The sessions are only in memory: nothing else to clean.
    }
}
