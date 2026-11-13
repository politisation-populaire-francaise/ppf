package org.politisationpopulairefrancaise.server.backoffice

import kotlinx.html.FlowContent
import kotlinx.html.HTML
import kotlinx.html.h1
import kotlinx.html.html
import kotlinx.html.p
import kotlinx.html.stream.createHTML
import java.io.File
import java.time.Instant
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * The pages of the back-office rendered without database nor server, with fictitious data ([EXEMPLE]): checks
 * the rules every page keeps (no inline style, no script but the passkey ceremony, permissions of the blocks)
 * and writes them with the stylesheet, the icons and the fonts into `server/build/backoffice-preview` (or
 * `PPF_BACKOFFICE_PREVIEW_DIR`), to be looked at through any static file server (the addresses stay `/static/...`).
 */
class BackOfficePreviewTest {
    private val now: Instant = Instant.parse("2026-11-13T09:30:00Z")

    private fun account(pseudonym: String, status: AccountStatus = AccountStatus.ACTIVE): TeamAccount =
        TeamAccount(UUID.nameUUIDFromBytes(pseudonym.toByteArray()), pseudonym, null, ByteArray(16), status, now.minusSeconds(86_400L * 20), null, null)

    private class ExampleQueue(override val id: String, override val title: String, override val viewPermission: String, private val items: List<QueueItem>) : BackOfficeQueue {
        override fun pendingCount(): Int = items.size
        override fun page(cursor: String?, limit: Int): QueuePage = QueuePage(items)
        override fun render(itemId: String, html: FlowContent) {
            html.h1 { +"[EXEMPLE] Rassemblement pour l’hôpital public" }
            html.p { +"[EXEMPLE] Départ à 14 heures devant la mairie. Cortège déclaré, parcours de deux kilomètres." }
        }

        override fun actions(itemId: String): List<QueueAction> = listOf(
            QueueAction("approve", "Approuver et publier", viewPermission, sensitive = true),
            QueueAction("reject", "Refuser", viewPermission, reasonRequired = true),
        )

        override fun perform(itemId: String, action: String, reason: String?, actor: TeamActor): ActionOutcome = ActionOutcome.Done
    }

    private val held = ExampleQueue(
        "agir.held",
        BackOfficeTexts.AGIR_HELD_TITLE,
        Permissions.queueDecide("agir.held"),
        listOf(
            QueueItem("a1", "[EXEMPLE] Rassemblement pour l’hôpital public", now.epochSecond - 7_200, now.epochSecond - 1_800, 4, "Mobilisation, Lyon"),
            QueueItem("a2", "[EXEMPLE] Appel à témoins, place de la gare", now.epochSecond - 3_600, now.epochSecond + 10_800, 5, "Appel à témoins, Lille"),
            QueueItem("a3", "[EXEMPLE] Réunion publique sur les transports", now.epochSecond - 600, now.epochSecond + 86_400 * 4, 2, "Mobilisation, Nantes"),
        ),
    )
    private val reports = ExampleQueue(
        BackOffice.REPORTS_QUEUE,
        "[EXEMPLE] Signalements de contenus",
        Permissions.REPORTS_DECIDE,
        listOf(QueueItem("r1", "[EXEMPLE] Publication signalée par 3 personnes", now.epochSecond - 900, now.epochSecond + 82_800, 3, "Motif : propos haineux")),
    )
    private val proposals = ExampleQueue("revendications.proposals", "[EXEMPLE] Revendications proposées", Permissions.queueDecide("revendications.proposals"), emptyList())

    private fun auth(pseudonym: String, vararg roles: TeamRole, queues: List<BackOfficeQueue> = emptyList(), approvals: Int = 0): Authenticated {
        val member = account(pseudonym)
        val actor = TeamActor.of(member.id, pseudonym, roles.toSet(), 2)
        val visible = queues.filter { actor.has(it.viewPermission) }
        return Authenticated(
            TeamSession("hash", member.id, now, now, now.plusSeconds(3_600), now),
            "token-of-the-preview",
            member,
            actor,
            2,
            if (actor.has(Permissions.CONTACT_TRIAGE)) listOf(SectionLink(sectionPath("contact"), "Échanges")) else emptyList(),
            NavCounts(visible.map { QueueCount(it, it.pendingCount()) }, approvals),
        )
    }

    private fun record(seq: Long, who: String, action: String): AuditRecord =
        AuditRecord(seq, now.epochSecond - seq * 400, null, who, action, "team_account", "0f3a", null, mapOf("credential" to "9c1e"), "00", "ab".repeat(32))

    private val queues = listOf(reports, held, proposals)
    private val superAdmin = auth("Claire", TeamRole.SUPER_ADMIN, queues = queues, approvals = 2)
    private val moderator = auth("Sacha", TeamRole.MODERATOR, queues = queues)

    private fun dashboard(member: Authenticated): Dashboard {
        val visible = queues.filter { member.actor.has(it.viewPermission) }
        val admin = TEAM_PERMISSIONS.any(member.actor::has)
        return Dashboard(
            queues = visible.map { QueueCount(it, it.pendingCount()) },
            priorities = listOf(
                PriorityItem(held, held.page(null, 10).items[0], overdue = true, nearDeadline = false),
                PriorityItem(held, held.page(null, 10).items[1], overdue = false, nearDeadline = true),
            ),
            alerts = if (admin) listOf(DashboardAlert(UUID(0, 1), "opendata", "[EXEMPLE] Import des données ouvertes refusé", 4, "/journal", Permissions.AUDIT_READ, now.minusSeconds(5_000), null, null)) else emptyList(),
            approvalsToDecide = member.nav.approvals,
            overdue = 1,
            nearDeadline = 1,
            reportsOpen = 1,
            recent = if (member.actor.has(Permissions.AUDIT_READ)) {
                listOf(record(1, "Claire", "auth.login"), record(2, "Sacha", "queue.agir.held.approve"), record(3, "Claire", "team.invitation_created"), record(4, "système", "team.role_expired"))
            } else {
                null
            },
            team = if (admin) {
                val temporary = account("Noor")
                TeamState(
                    6, 1, 2, listOf(account("Louison")),
                    listOf(ExpiringGrant(temporary, RoleGrant(UUID(0, 9), temporary.id, TeamRole.EDITOR, "all", null, now.minusSeconds(86_400 * 30), now.plusSeconds(86_400 * 3), null, null, GrantStatus.ACTIVE, null))),
                )
            } else {
                null
            },
        )
    }

    private fun grant(member: TeamAccount, role: TeamRole, status: GrantStatus = GrantStatus.ACTIVE, endsAt: Instant? = null): RoleGrant =
        RoleGrant(UUID.nameUUIDFromBytes((member.pseudonym + role.id).toByteArray()), member.id, role, "all", null, now.minusSeconds(86_400 * 12), endsAt, null, null, status, null)

    private val members: List<MemberLine> = listOf(
        account("Claire").let { MemberLine(it, listOf(grant(it, TeamRole.SUPER_ADMIN)), 2, now.minusSeconds(600)) },
        account("Sacha").let { MemberLine(it, listOf(grant(it, TeamRole.MODERATOR)), 2, now.minusSeconds(7_000)) },
        account("Noor").let { MemberLine(it, listOf(grant(it, TeamRole.EDITOR, endsAt = now.plusSeconds(86_400 * 3)), grant(it, TeamRole.ELECTED_CERTIFIER)), 3, now.minusSeconds(90_000)) },
        account("Louison").let { MemberLine(it, listOf(grant(it, TeamRole.MODERATOR)), 1, null) },
        account("Camille", AccountStatus.SUSPENDED).let { MemberLine(it, emptyList(), 2, now.minusSeconds(86_400 * 6)) },
    )

    private val invitation = TeamInvitation(UUID(0, 5), "Dominique", listOf(TeamRole.MODERATOR), null, null, false, null, now, now.plusSeconds(172_800))

    private fun render(page: HTML.() -> Unit): String = "<!DOCTYPE html>\n" + createHTML().html(block = page)

    private fun pages(): Map<String, String> = linkedMapOf(
        "tableau-de-bord" to render { dashboardPage(superAdmin, dashboard(superAdmin), null) },
        "tableau-de-bord-moderateur" to render { dashboardPage(moderator, dashboard(moderator), null) },
        "equipe" to render { teamPage(superAdmin, members, listOf(invitation), null) },
        "inviter" to render { invitePage(superAdmin, null) },
        "invitation-creee" to render { invitationIssuedPage(superAdmin, invitation, "https://equipe.example.invalid/invitation/EXEMPLE-de-lien-a-usage-unique") },
        "membre" to render {
            val member = members[2]
            memberPage(superAdmin, member.account, member.roles + grant(member.account, TeamRole.MODERATOR, GrantStatus.REVOKED), emptyList(), null)
        },
        "roles" to render { rolesPage(superAdmin, queues.associate { it.viewPermission to it.title }) },
        "file" to render { queuePage(moderator, held, held.page(null, 50), Notice(BackOfficeTexts.notice("done")!!), now) },
        "file-vide" to render { queuePage(moderator, proposals, proposals.page(null, 50), null, now) },
        "element" to render { queueItemPage(moderator, held, "a1", held.actions("a1"), null) },
        "journal" to render {
            journalPage(superAdmin, (1L..6L).map { record(it, if (it % 2 == 0L) "Sacha" else "Claire", if (it % 3 == 0L) "team.role_granted" else "auth.login") }, JournalForm(), AuditChain.Check.Intact(6, "ab".repeat(32)), AuditHead(6, "ab".repeat(32), now.epochSecond), null, null)
        },
        "cles" to render { keysPage(moderator, listOf(KeyInfo(UUID(0, 2), "Clé principale", now.minusSeconds(86_400 * 12), now.minusSeconds(600), "A1B2 C3D4 E5F6 0718"), KeyInfo(UUID(0, 3), "Clé de secours", now.minusSeconds(86_400 * 11), null, "9A8B 7C6D 5E4F 3021")), null) },
        "connexion" to render { signInPage(null) },
        "confirmation" to render { confirmPage(moderator, "/files/agir.held/a1", listOf("action" to "approve")) },
    )

    @Test
    fun everyPageKeepsTheRulesOfTheBase() {
        val rendered = pages()
        rendered.forEach { (name, html) ->
            assertTrue(html.contains("<html lang=\"fr\""), name)
            assertFalse(html.contains("style="), "no inline style in $name")
            assertFalse(Regex("<script(?![^>]*src=\"/static/equipe.js\")").containsMatchIn(html), "no script but the passkey ceremony in $name")
            assertFalse(html.contains("http://") || html.contains("//cdn"), "nothing from a third party in $name")
            assertFalse(html.contains("—"), "no em dash in $name")
        }
        // The navigation is grouped, shows what waits and marks the current page with the address first.
        val dashboard = rendered.getValue("tableau-de-bord")
        listOf(BackOfficeTexts.NAV_GROUP_MODERATION, BackOfficeTexts.NAV_GROUP_TEAM, BackOfficeTexts.NAV_GROUP_SECURITY, BackOfficeTexts.NAV_GROUP_ACCOUNT)
            .forEach { assertTrue(dashboard.contains(it), it) }
        assertTrue(dashboard.contains("<a href=\"/\" aria-current=\"page\">"))
        assertTrue(dashboard.contains("<span class=\"bo-count\">3<span class=\"bo-sr-only\"> ${BackOfficeTexts.NAV_PENDING}</span></span>"))
        // Each block of the dashboard only for who holds its permission.
        val forModerator = rendered.getValue("tableau-de-bord-moderateur")
        listOf(BackOfficeTexts.RECENT_TITLE, BackOfficeTexts.TEAM_STATE_TITLE, BackOfficeTexts.SHORTCUT_INVITE, "href=\"/journal\"", "href=\"/equipe\"")
            .forEach { assertTrue(dashboard.contains(it), it); assertFalse(forModerator.contains(it), "not for a moderator: $it") }
        assertTrue(forModerator.contains(BackOfficeTexts.STAT_REPORTS))
        // The matrix comes from the roles themselves: a moderator never manages the team, a super administrator never opens a session.
        val roles = rendered.getValue("roles")
        TeamRole.entries.forEach { assertTrue(roles.contains(it.label), it.id) }
        assertTrue(roles.contains(BackOfficeTexts.permission(Permissions.TEAM_MANAGE_ADMINS)))
        assertFalse(roles.contains("queue.agir.held.decide"), "a French label for every known permission")
    }

    @Test
    fun everyPermissionOfARoleHasAFrenchLabelAndEveryRoleADescription() {
        TeamRole.entries.forEach { role ->
            assertTrue(BackOfficeTexts.roleDescription(role).isNotBlank(), role.id)
            role.permissions.forEach { assertTrue(BackOfficeTexts.permission(it) != it, "no French label for $it") }
        }
    }

    @Test
    fun writesThePreviews() {
        val target = System.getenv("PPF_BACKOFFICE_PREVIEW_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: File("build/backoffice-preview")
        val static = File(target, "static").apply { mkdirs() }
        File("src/main/resources/backoffice").copyRecursively(static, overwrite = true)
        File("../web/src/main/resources/static/fonts").takeIf { it.isDirectory }?.copyRecursively(File(static, "fonts"), overwrite = true)
        pages().forEach { (name, html) -> File(target, "$name.html").writeText(html) }
    }
}
