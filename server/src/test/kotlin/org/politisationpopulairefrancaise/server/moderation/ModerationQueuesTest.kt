package org.politisationpopulairefrancaise.server.moderation

import kotlinx.coroutines.runBlocking
import kotlinx.html.div
import kotlinx.html.stream.createHTML
import org.politisationpopulairefrancaise.core.contact.CaseNature
import org.politisationpopulairefrancaise.core.contact.CaseStatus
import org.politisationpopulairefrancaise.core.contact.ClaimMotif
import org.politisationpopulairefrancaise.core.contact.ContentReports
import org.politisationpopulairefrancaise.core.contact.ReportReason
import org.politisationpopulairefrancaise.core.contact.TicketSubtype
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.signing.sign
import org.politisationpopulairefrancaise.server.TestDatabase
import org.politisationpopulairefrancaise.server.backoffice.ActionOutcome
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeTestData
import org.politisationpopulairefrancaise.server.backoffice.MutableClock
import org.politisationpopulairefrancaise.server.backoffice.Permissions
import org.politisationpopulairefrancaise.server.backoffice.TeamActor
import org.politisationpopulairefrancaise.server.backoffice.TeamRole
import org.politisationpopulairefrancaise.server.contact.ContactFixtures
import org.politisationpopulairefrancaise.server.contact.CreateOutcome
import org.politisationpopulairefrancaise.server.events.EventRepository
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The queues `reports` and `appeals` over a real database: one item per content, the decisions and what they do, the alerts. */
class ModerationQueuesTest {
    private val clock = MutableClock(Instant.parse("2026-11-13T10:00:00Z"))
    private val events = EventRepository(TestDatabase.dataSource)
    private val contact = ContactFixtures.space(clock)
    private val backOffice = BackOfficeTestData.backOffice(clock)
    private val moderation = Moderation(TestDatabase.dataSource, clock) { title, level, link ->
        backOffice.postAlert(Moderation.REPORTS_QUEUE, title, level, Permissions.REPORTS_DECIDE, link).id
    }
    private val reports = ReportsQueue(moderation)
    private val appeals = AppealsQueue(moderation)
    private val author = LocalEventSigner(IdentityKeys.generate())
    private lateinit var moderator: TeamActor
    private lateinit var other: TeamActor

    @BeforeTest
    fun emptyTables() {
        BackOfficeTestData.reset()
        TestDatabase.dataSource.connection.use { connection -> connection.createStatement().use { it.executeUpdate("TRUNCATE moderation_item CASCADE") } }
        moderator = member("Modo")
        other = member("Autre modo")
    }

    /** A real account of the team (the cases and the alerts refer to it), with the role of moderator. */
    private fun member(pseudonym: String): TeamActor = TestDatabase.dataSource.connection.use { connection ->
        val id = BackOfficeTestData.accounts.create(connection, pseudonym, ByteArray(32).also { java.security.SecureRandom().nextBytes(it) }, null, clock.instant()).id
        TeamActor.of(id, pseudonym, setOf(TeamRole.MODERATOR), 2)
    }

    private fun post(text: String = "[EXEMPLE] Un message publié."): SignedEvent = runBlocking {
        author.sign(kind = 1, content = text, tags = emptyList(), createdAt = clock.instant().epochSecond - 60).also { events.store(it) }
    }

    private fun addressOf(event: SignedEvent): String = ContentReports.eventAddress(event.kind, event.id)

    private fun userReport(address: String, reason: ReportReason): String {
        val draft = ContactFixtures.Draft(CaseNature.Ticket(TicketSubtype.REPORT), clock.instant())
        assertIs<CreateOutcome.Created>(contact.create(draft.creation().copy(reportContent = address, reportReason = reason.wire)))
        return draft.number.display
    }

    private fun alerts() = backOffice.dashboard(moderator).alerts

    private fun html(itemId: String): String = createHTML().div { reports.render(itemId, this) }

    @Test
    fun theReportsOfOneContentMakeOneItemAndOneAlert() {
        val event = post()
        userReport(addressOf(event), ReportReason.SPAM)
        assertEquals(1, reports.pendingCount())
        val first = reports.page(null, 10).items.single()
        assertEquals(2, first.level)
        userReport(addressOf(event), ReportReason.ILLEGAL)
        assertEquals(1, reports.pendingCount(), "a second report joins the same item")
        val item = reports.page(null, 10).items.single()
        assertEquals(first.id, item.id)
        assertEquals(5, item.level, "a report « illicite » comes first")
        assertEquals(clock.instant().epochSecond + 24 * 3600, item.deadline)
        assertTrue(item.summary.orEmpty().startsWith("2 (2 par des citoyens)"))
        assertEquals(1, alerts().size, "one alert per reported content, whatever the number of reports")
        assertEquals("/files/reports/${item.id}", alerts().single().link)
        // Another content, less urgent, comes after.
        val second = post("[EXEMPLE] Un autre message.")
        userReport(addressOf(second), ReportReason.SPAM)
        assertEquals(listOf(item.id), reports.page(null, 10).items.take(1).map { it.id })
        assertEquals(2, reports.pendingCount())
        assertEquals(2, alerts().size)
        val page = html(item.id)
        assertTrue(page.contains(author.publicKey.npub) && page.contains("[EXEMPLE] Un message publié."))
        assertEquals(listOf("keep", "hide", "remove"), reports.actions(item.id).map { it.id })
        assertTrue(reports.actions(item.id).last().sensitive && reports.actions(item.id).last().reasonRequired)
        assertEquals("reports.decide", reports.viewPermission)
    }

    @Test
    fun hidingStopsServingTheContentClosesTheCasesAndTheAlert() {
        val event = post()
        val case = userReport(addressOf(event), ReportReason.HATE)
        val id = reports.page(null, 10).items.single().id
        assertIs<ActionOutcome.Refused>(reports.perform(id, "hide", null, null, moderator), "a motive of the charter is required")
        assertIs<ActionOutcome.Refused>(reports.perform(id, "remove", " ", "haine", moderator), "a removal says why in words")
        assertNotNull(events.find(event.id))
        assertEquals(ActionOutcome.Done, reports.perform(id, "hide", null, "haine", moderator))
        assertNull(events.find(event.id), "a hidden content is not served any more")
        assertEquals(CaseStatus.CLOSED, contact.store().find(case)!!.status)
        assertTrue(alerts().isEmpty(), "the decision answers the alert")
        assertEquals(0, reports.pendingCount())
        assertEquals(ActionOutcome.AlreadyDecided, reports.perform(id, "keep", null, null, moderator))
        assertTrue(reports.actions(id).isEmpty())
        assertTrue(html(id).contains(ModerationTexts.DECIDED_HIDE))
        assertEquals(ActionOutcome.NotFound, reports.perform(UUID.randomUUID().toString(), "keep", null, null, moderator))
        // A new report of the same content opens a new item; keeping it serves the content again.
        assertIs<TeamReportOutcome.Filed>(moderation.reportByTeam(other.accountId, event.id, ReportReason.OTHER, "[EXEMPLE] À revoir"))
        val again = reports.page(null, 10).items.single().id
        assertTrue(again != id)
        assertEquals(ActionOutcome.Done, reports.perform(again, "keep", null, null, other))
        assertNotNull(events.find(event.id))
    }

    @Test
    fun aRedAlertMasksUntilTheHumanDecisionAndAnOrangeOneOnlyFlags() {
        val orange = post("[EXEMPLE] Message limite.")
        val red = post("[EXEMPLE] Message grave.")
        assertEquals(AlertOutcome.Encrypted, moderation.raise(AutomatedAlert("1059:${orange.id}", AiLevel.ROUGE, ReportReason.ILLEGAL, "outil-test")))
        assertEquals(AlertOutcome.NotAContent, moderation.raise(AutomatedAlert("pas une adresse", AiLevel.ROUGE, ReportReason.ILLEGAL, "outil-test")))
        val flagged = assertIs<AlertOutcome.Filed>(moderation.raise(AutomatedAlert(addressOf(orange), AiLevel.ORANGE, ReportReason.HATE, "outil-test")))
        assertFalse(flagged.masked)
        assertNotNull(events.find(orange.id), "orange never masks")
        val masked = assertIs<AlertOutcome.Filed>(moderation.raise(AutomatedAlert(addressOf(red), AiLevel.ROUGE, ReportReason.ILLEGAL, "outil-test")))
        assertTrue(masked.masked)
        assertNull(events.find(red.id), "red masks for a time")
        // The same alert again adds nothing: no second report, no second alert of the dashboard.
        moderation.raise(AutomatedAlert(addressOf(red), AiLevel.ROUGE, ReportReason.ILLEGAL, "outil-test"))
        assertEquals(2, alerts().size)
        val items = reports.page(null, 10).items
        assertEquals(masked.itemId.toString(), items.first().id, "the red alert comes first")
        assertTrue(items.first().summary.orEmpty().contains(ModerationTexts.AUTOMATED_SHORT))
        assertTrue(html(items.first().id).contains("Outil automatisé, alerte rouge"))
        assertEquals(1, moderation.find(masked.itemId)!!.tally.ai)
        // The human decides: kept, the content is served again, and a later red alert does not mask it any more.
        assertEquals(ActionOutcome.Done, reports.perform(masked.itemId.toString(), "keep", "[EXEMPLE] Citation d’un article de presse", null, moderator))
        assertNotNull(events.find(red.id))
        val later = assertIs<AlertOutcome.Filed>(moderation.raise(AutomatedAlert(addressOf(red), AiLevel.ROUGE, ReportReason.ILLEGAL, "outil-test")))
        assertFalse(later.masked)
        assertNotNull(events.find(red.id))
    }

    @Test
    fun aModeratorReportsAContentAndRecordsPharos() {
        val event = post()
        assertEquals(TeamReportOutcome.Refused("bad_address"), moderation.reportByTeam(moderator.accountId, "0".repeat(64), ReportReason.ILLEGAL, null))
        assertEquals(TeamReportOutcome.Refused("bad_reason"), moderation.reportByTeam(moderator.accountId, event.id, null, null))
        val filed = assertIs<TeamReportOutcome.Filed>(moderation.reportByTeam(moderator.accountId, event.id, ReportReason.ILLEGAL, "[EXEMPLE] Vu dans un salon"))
        val reported = moderation.find(filed.itemId)!!
        assertEquals(addressOf(event), reported.item.address)
        assertEquals(1, reported.tally.team)
        assertNotNull(events.find(event.id), "reporting hides nothing")
        assertEquals(1, alerts().size)
        assertFalse(moderation.recordPharos(filed.itemId, LocalDate.of(2026, 11, 14), "PH-2026-1", moderator.accountId), "not in the future")
        assertFalse(moderation.recordPharos(filed.itemId, LocalDate.of(2026, 11, 13), "numéro <script>", moderator.accountId))
        assertTrue(moderation.recordPharos(filed.itemId, LocalDate.of(2026, 11, 13), "PH-2026-1", moderator.accountId))
        assertEquals("PH-2026-1", moderation.find(filed.itemId)!!.item.pharosReference)
    }

    @Test
    fun anAppealIsNeverExaminedByTheMemberWhoDecided() {
        val event = post()
        userReport(addressOf(event), ReportReason.HATE)
        val id = reports.page(null, 10).items.single().id
        assertEquals(ActionOutcome.Done, reports.perform(id, "remove", "[EXEMPLE] Menaces", "harcelement", moderator))
        assertNull(events.find(event.id))
        // The author contests: a claim of M30, whose text the server cannot read.
        val draft = ContactFixtures.Draft(CaseNature.Claim(ClaimMotif.MODERATION_DECISION), clock.instant(), decisionAt = clock.instant().epochSecond - 3600)
        assertIs<CreateOutcome.Created>(contact.create(draft.creation()))
        val number = draft.number.display
        assertEquals(1, appeals.pendingCount())
        assertEquals(listOf("link"), appeals.actions(number).map { it.id })
        assertEquals(ActionOutcome.Refused(ModerationTexts.LINK_FIRST), appeals.perform(number, "overturn", "[EXEMPLE] Motif", null, other))
        assertEquals(ActionOutcome.Refused(ModerationTexts.OWN_DECISION), appeals.perform(number, "link", null, id, moderator))
        assertEquals(ActionOutcome.Done, appeals.perform(number, "link", null, id, other))
        assertEquals(moderator.accountId, contact.store().find(number)!!.decisionAuthor, "« Échanges » keeps the author away too")
        assertEquals(listOf("uphold", "overturn", "link"), appeals.actions(number).map { it.id })
        assertEquals(ActionOutcome.Refused(ModerationTexts.OWN_DECISION), appeals.perform(number, "overturn", "[EXEMPLE] Je me déjuge", null, moderator))
        assertEquals(ActionOutcome.Refused(ModerationTexts.OWN_DECISION), appeals.perform(number, "uphold", "[EXEMPLE] Je confirme", null, moderator))
        assertNull(events.find(event.id))
        assertIs<ActionOutcome.Refused>(appeals.perform(number, "overturn", " ", null, other), "an appeal is answered with a reason")
        assertEquals(ActionOutcome.Done, appeals.perform(number, "overturn", "[EXEMPLE] Propos rapportés, pas tenus", null, other))
        assertNotNull(events.find(event.id), "the content is given back")
        assertEquals(0, appeals.pendingCount())
        assertEquals(ActionOutcome.NotFound, appeals.perform(number, "uphold", "[EXEMPLE] Trop tard", null, other))
        assertNotNull(moderation.item(UUID.fromString(id))!!.overturnedAt)
    }
}
