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
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.server.TestDatabase
import org.politisationpopulairefrancaise.server.agir.AgendaFilter
import org.politisationpopulairefrancaise.server.agir.AgendaIndex
import org.politisationpopulairefrancaise.server.agir.AgirFixtures
import org.politisationpopulairefrancaise.server.events.StoreOutcome
import org.politisationpopulairefrancaise.server.groups.GroupIndex
import org.politisationpopulairefrancaise.server.groups.GroupKinds
import org.politisationpopulairefrancaise.server.urne.RevendicationUrnes
import org.politisationpopulairefrancaise.server.urne.UrneFixtures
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
    }

    /** A moderator reports [event] and [by] decides [action] on it; returns the id of the item. */
    private fun decide(event: SignedEvent, action: String, by: TeamActor = moderator): String {
        val filed = assertIs<TeamReportOutcome.Filed>(moderation.reportByTeam(other.accountId, event.id, ReportReason.OTHER, null))
        assertEquals(ActionOutcome.Done, reports.perform(filed.itemId.toString(), action, "[EXEMPLE] Motif", "autre".takeIf { action != "keep" }, by))
        return filed.itemId.toString()
    }

    private fun sql(statement: String) {
        TestDatabase.dataSource.connection.use { connection -> connection.createStatement().use { it.executeUpdate(statement) } }
    }

    private fun alert(address: String, level: AiLevel = AiLevel.ROUGE) = moderation.raise(AutomatedAlert(address, level, ReportReason.ILLEGAL, "outil-test"))

    @Test
    fun aDecisionToHideOrRemoveIsUndoneByAnAppealOnly() {
        val event = post()
        decide(event, "remove")
        assertNull(events.find(event.id))
        // No new report brings the content back to the queue: the team is refused, the case of a citizen is closed, a tool is told.
        assertEquals(TeamReportOutcome.Refused("already_withheld"), moderation.reportByTeam(other.accountId, event.id, ReportReason.OTHER, null))
        val case = userReport(addressOf(event), ReportReason.SPAM)
        assertEquals(0, reports.pendingCount())
        assertEquals(CaseStatus.CLOSED, contact.store().find(case)!!.status)
        assertEquals(AlertOutcome.AlreadyWithheld, alert(addressOf(event)))
        // Even an item left open by an older version of the server: « maintenir » does not undo the removal.
        val stray = UUID.randomUUID()
        sql("INSERT INTO moderation_item (id, content_address, created_at) VALUES ('$stray', '${addressOf(event)}', now())")
        assertEquals(ActionOutcome.Done, reports.perform(stray.toString(), "keep", null, null, other))
        assertNull(events.find(event.id), "keeping never undoes an earlier removal")
        // Purging the items never serves the content again.
        sql("DELETE FROM moderation_item")
        assertNull(events.find(event.id))
    }

    @Test
    fun aWithheldContentLeavesTheAgendaAndTheDirectoryOfRooms() = runBlocking {
        val agenda = AgendaIndex(TestDatabase.dataSource)
        val rooms = GroupIndex(TestDatabase.dataSource)
        val start = AgirFixtures.nowSeconds() + AgirFixtures.DAY
        val mobilization = with(AgirFixtures) { author.mobilization(mobilizationTags(start = start)) }.also { events.store(it) }
        val room = author.sign(
            kind = GroupKinds.METADATA,
            tags = listOf(
                listOf("d", "salon-exemple"),
                listOf("name", "[EXEMPLE] Collectif Logement"),
                listOf(GroupKinds.TERRITORY_TAG, "Lyon"),
                listOf(GroupKinds.CHARTER_TAG, GroupKinds.CHARTER_VERSION),
            ),
        ).also { events.store(it) }
        val window = AgendaFilter(from = start - 10, to = start + 10)
        assertEquals(listOf(mobilization), agenda.query(window))
        assertEquals(listOf(room), rooms.search(null, null, 10))
        decide(mobilization, "hide")
        decide(room, "hide")
        assertTrue(agenda.query(window).isEmpty(), "a hidden mobilization leaves the agenda")
        assertTrue(rooms.search(null, null, 10).isEmpty(), "a hidden room leaves the directory")
    }

    @Test
    fun onlyAHumanDecisionClosesTheBallotBoxOfADemand() {
        val boxes = RevendicationUrnes(TestDatabase.dataSource, UrneFixtures.service(clock), { it == author.publicKey.hex }, clock)
        val demand = runBlocking {
            author.sign(
                kind = Article.KIND,
                content = "## Pourquoi\n\n[EXEMPLE] Texte.",
                tags = listOf(listOf("d", "hopital"), listOf("title", "[EXEMPLE] Une revendication"), listOf(Article.TAG_TYPE, "revendication"), listOf(Article.TAG_STATUS, "en-debat")),
                createdAt = clock.instant().epochSecond - 60,
            )
        }.also { events.store(it) }
        assertEquals(1 to 0, boxes.reconcile())
        val masked = assertIs<AlertOutcome.Filed>(alert("${demand.kind}:${author.publicKey.hex}:hopital"))
        assertTrue(masked.masked)
        assertNull(events.find(demand.id))
        assertEquals(0 to 0, boxes.reconcile(), "the provisional mask of a tool never closes a box")
        assertEquals(ActionOutcome.Done, reports.perform(masked.itemId.toString(), "hide", "[EXEMPLE] Motif", "autre", moderator))
        assertEquals(0 to 1, boxes.reconcile(), "a hidden demand loses its box")
    }

    @Test
    fun anEncryptedExchangeNeverEntersTheQueueWhateverItsAddressSays() {
        val sealed = runBlocking { author.sign(kind = 1059, content = "[EXEMPLE] chiffré", tags = emptyList(), createdAt = clock.instant().epochSecond - 60) }.also { events.store(it) }
        assertEquals(TeamReportOutcome.Refused("encrypted"), moderation.reportByTeam(moderator.accountId, sealed.id, ReportReason.ILLEGAL, null))
        assertEquals(TeamReportOutcome.Refused("encrypted"), moderation.reportByTeam(moderator.accountId, "1059:${sealed.id}", ReportReason.ILLEGAL, null))
        assertEquals(TeamReportOutcome.Refused("bad_address"), moderation.reportByTeam(moderator.accountId, "1:${sealed.id}", ReportReason.ILLEGAL, null))
        assertEquals(AlertOutcome.NotAContent, alert("1:${sealed.id}"), "the kind of the address is not the kind of the content")
        assertEquals(AlertOutcome.Encrypted, alert("1059:${sealed.id}"))
        // A citizen: refused at once under its real kind; under another kind, or for a content that does not exist, the case never enters the queue.
        val draft = ContactFixtures.Draft(CaseNature.Ticket(TicketSubtype.REPORT), clock.instant())
        assertFalse(contact.create(draft.creation().copy(reportContent = "1059:${sealed.id}", reportReason = ReportReason.ILLEGAL.wire)) is CreateOutcome.Created)
        userReport("1:${sealed.id}", ReportReason.ILLEGAL)
        userReport("1:" + "a".repeat(64), ReportReason.SPAM)
        assertEquals(0, reports.pendingCount())
        assertTrue(alerts().isEmpty())
        assertNotNull(events.find(sealed.id))
    }

    private suspend fun article(text: String, createdAt: Long): SignedEvent =
        author.sign(kind = Article.KIND, content = text, tags = listOf(listOf("d", "billet"), listOf("title", "[EXEMPLE] Billet")), createdAt = createdAt)

    @Test
    fun oneContentHasOneAddressAndItsJudgedVersionStays() = runBlocking {
        val t = clock.instant().epochSecond
        val v1 = article("[EXEMPLE] Version 1", t - 100).also { events.store(it) }
        val stable = "${Article.KIND}:${author.publicKey.hex}:billet"
        // By its id, by `<kind>:<id>` and by its stable address: the same item, under the one canonical address.
        val first = assertIs<TeamReportOutcome.Filed>(moderation.reportByTeam(other.accountId, v1.id, ReportReason.OTHER, null))
        assertEquals(first, moderation.reportByTeam(other.accountId, "${Article.KIND}:${v1.id}", ReportReason.OTHER, null))
        assertEquals(first, moderation.reportByTeam(other.accountId, stable, ReportReason.OTHER, null))
        userReport("${Article.KIND}:${v1.id}", ReportReason.SPAM)
        assertEquals(1, reports.pendingCount())
        assertEquals(stable, moderation.find(first.itemId)!!.item.address)
        assertEquals(1, moderation.find(first.itemId)!!.tally.user, "the report of a citizen under another form joins the same item")
        assertEquals(TeamReportOutcome.Refused("bad_address"), moderation.reportByTeam(other.accountId, "1:${v1.id}", ReportReason.OTHER, null))
        // While the team examines it, its author cannot replace it (the judged version would be deleted).
        val v2 = article("[EXEMPLE] Version 2", t - 50)
        assertEquals(StoreOutcome.SUPERSEDED, events.store(v2))
        assertEquals(ActionOutcome.Done, reports.perform(first.itemId.toString(), "keep", null, null, moderator))
        assertEquals(StoreOutcome.STORED, events.store(v2))
        clock.now = clock.now.plusSeconds(600)
        // The team kept version 1, not version 2: a red alert masks the new version.
        val masked = assertIs<AlertOutcome.Filed>(alert(stable))
        assertTrue(masked.masked, "a decision to keep says nothing of a later version")
        assertNull(events.find(v2.id))
        assertEquals(StoreOutcome.SUPERSEDED, events.store(article("[EXEMPLE] Version 3", t - 10)), "a withheld version is not replaced")
        // Kept by a human: the same alert on the same version reopens nothing.
        assertEquals(ActionOutcome.Done, reports.perform(masked.itemId.toString(), "keep", null, null, moderator))
        assertNotNull(events.find(v2.id))
        assertEquals(AlertOutcome.Filed(masked.itemId, masked = false), alert(stable))
        assertEquals(0, reports.pendingCount())
        // A replaceable content (a profile) is withheld at its address, not at one version.
        val profile = author.sign(kind = 0, content = "{\"name\":\"[EXEMPLE] Pseudo\"}", tags = emptyList(), createdAt = t - 100).also { events.store(it) }
        val reported = assertIs<TeamReportOutcome.Filed>(moderation.reportByTeam(other.accountId, profile.id, ReportReason.OTHER, null))
        assertEquals("0:${author.publicKey.hex}", moderation.find(reported.itemId)!!.item.address)
        assertEquals(ActionOutcome.Done, reports.perform(reported.itemId.toString(), "hide", "[EXEMPLE] Motif", "autre", moderator))
        assertNull(events.find(profile.id))
        val renamed = author.sign(kind = 0, content = "{\"name\":\"[EXEMPLE] Autre pseudo\"}", tags = emptyList(), createdAt = t - 20)
        assertEquals(StoreOutcome.SUPERSEDED, events.store(renamed))
        assertNull(events.find(renamed.id))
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
        // The author of the contested decision cannot point the appeal at the decision of a colleague to examine it after all.
        val colleague = decide(post("[EXEMPLE] Un autre message."), "hide", by = other)
        assertEquals(ActionOutcome.Refused(ModerationTexts.OWN_DECISION), appeals.perform(number, "link", null, colleague, moderator))
        assertEquals(ActionOutcome.Refused(ModerationTexts.OWN_DECISION), appeals.perform(number, "overturn", "[EXEMPLE] Je me déjuge", null, moderator))
        assertEquals(ActionOutcome.Refused(ModerationTexts.OWN_DECISION), appeals.perform(number, "uphold", "[EXEMPLE] Je confirme", null, moderator))
        assertNull(events.find(event.id))
        assertIs<ActionOutcome.Refused>(appeals.perform(number, "overturn", " ", null, other), "an appeal is answered with a reason")
        assertEquals(ActionOutcome.Done, appeals.perform(number, "overturn", "[EXEMPLE] Propos rapportés, pas tenus", null, other))
        assertNotNull(events.find(event.id), "the content is given back")
        assertEquals(0, appeals.pendingCount())
        assertEquals(ActionOutcome.NotFound, appeals.perform(number, "uphold", "[EXEMPLE] Trop tard", null, other))
        assertNotNull(moderation.item(UUID.fromString(id))!!.overturnedAt)
        // Five years after its closing the claim is anonymised, and the examination of the appeal with it.
        sql("UPDATE contact_case SET status = 'closed', closed_at = '2020-01-01T00:00:00Z' WHERE number = '$number'")
        assertEquals(1, contact.store().anonymizeClosedClaims(clock.instant().minusSeconds(3600), clock.instant()))
        TestDatabase.dataSource.connection.use { connection ->
            connection.createStatement().use { statement ->
                val rows = statement.executeQuery("SELECT outcome, reason, linked_by, decided_by FROM moderation_appeal WHERE case_number = '$number'")
                assertTrue(rows.next())
                assertEquals("overturned", rows.getString(1))
                assertNull(rows.getString(2))
                assertNull(rows.getObject(3))
                assertNull(rows.getObject(4))
            }
        }
    }
}
