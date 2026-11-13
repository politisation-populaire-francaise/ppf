package org.politisationpopulairefrancaise.server.backoffice

import kotlinx.html.ButtonType
import kotlinx.html.FlowContent
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.InputType
import kotlinx.html.TD
import kotlinx.html.a
import kotlinx.html.article
import kotlinx.html.button
import kotlinx.html.caption
import kotlinx.html.code
import kotlinx.html.dd
import kotlinx.html.details
import kotlinx.html.div
import kotlinx.html.dl
import kotlinx.html.dt
import kotlinx.html.fieldSet
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.legend
import kotlinx.html.li
import kotlinx.html.noScript
import kotlinx.html.ol
import kotlinx.html.option
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.select
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.summary
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.textArea
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.tr
import kotlinx.html.ul
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

// The layout, the navigation and the small shared pieces (icon, badge, dates) are in BackOfficeLayout.kt.

/** The status line a ceremony script writes into (polite live region). */
private fun FlowContent.ceremonyStatus(id: String) {
    p(classes = "bo-ceremony-status") {
        this.id = id
        attributes["role"] = "status"
        attributes["aria-live"] = "polite"
    }
}

/** A button that starts a key ceremony; the script reads what to do from its data attributes. */
private fun FlowContent.ceremonyButton(kind: String, label: String, statusId: String, extra: Map<String, String> = emptyMap()) {
    button(type = ButtonType.button, classes = "bo-button") {
        attributes["data-ceremony"] = kind
        attributes["data-status"] = statusId
        attributes["data-msg-working"] = BackOfficeTexts.CEREMONY_WORKING
        attributes["data-msg-failed"] = BackOfficeTexts.CEREMONY_FAILED
        attributes["data-msg-unsupported"] = BackOfficeTexts.CEREMONY_UNSUPPORTED
        extra.forEach { (key, value) -> attributes["data-$key"] = value }
        icon("key-round")
        +label
    }
    ceremonyStatus(statusId)
    noScript { p(classes = "bo-hint") { +BackOfficeTexts.NOSCRIPT } }
}

/** A table cell that repeats its column heading on a phone, where the table folds into cards. */
private fun kotlinx.html.TR.cell(heading: String, block: TD.() -> Unit) {
    td {
        attributes["data-label"] = heading
        block()
    }
}

// Sign-in and invitation --------------------------------------------------------------------------

fun HTML.signInPage(notice: Notice?) {
    backOfficeLayout(BackOfficeTexts.SIGN_IN_TITLE, null, notice = notice, script = true) {
        h1 { +BackOfficeTexts.SIGN_IN_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.SIGN_IN_PRIVATE }
        section {
            p { +BackOfficeTexts.SIGN_IN_INTRO }
            ceremonyButton("signin", BackOfficeTexts.SIGN_IN_BUTTON, "ppf-signin-status")
            p(classes = "bo-hint") { +BackOfficeTexts.SIGN_IN_HELP }
        }
    }
}

fun HTML.enrolPage(invitation: TeamInvitation, token: String) {
    backOfficeLayout(BackOfficeTexts.ENROL_TITLE, null, script = true) {
        h1 { +BackOfficeTexts.ENROL_TITLE }
        section {
            p { +BackOfficeTexts.ENROL_INTRO }
            p(classes = "bo-pseudonym") { strong { +invitation.pseudonym } }
            p { +BackOfficeTexts.ENROL_EXPLAIN }
            label {
                htmlFor = "ppf-key-name"
                +BackOfficeTexts.ENROL_KEY_NAME
            }
            input(type = InputType.text, name = "name") {
                id = "ppf-key-name"
                maxLength = KeyNames.MAX_LENGTH.toString()
                value = BackOfficeTexts.DEFAULT_KEY_NAME
                attributes["autocomplete"] = "off"
            }
            ceremonyButton("enrol", BackOfficeTexts.ENROL_BUTTON, "ppf-enrol-status", mapOf("invitation" to token, "name-field" to "ppf-key-name"))
            p(classes = "bo-hint") { +BackOfficeTexts.ENROL_BACKUP }
        }
    }
}

fun HTML.messagePage(title: String, text: String, auth: Authenticated? = null) {
    backOfficeLayout(title, auth) {
        h1 { +title }
        section {
            p { +text }
            p { a(href = "/", classes = "bo-button-secondary") { icon("arrow-left"); +BackOfficeTexts.BACK_HOME } }
        }
    }
}

/**
 * The confirmation of a sensitive action: the posted fields are kept in a hidden form, sent again once
 * the script has verified the key (POST to the same address, with the same anti-forgery token).
 */
fun HTML.confirmPage(auth: Authenticated, action: String, fields: List<Pair<String, String>>) {
    backOfficeLayout(BackOfficeTexts.CONFIRM_TITLE, auth, script = true) {
        h1 { +BackOfficeTexts.CONFIRM_TITLE }
        section {
            p { +BackOfficeTexts.CONFIRM_TEXT }
            p(classes = "bo-hint") { +BackOfficeTexts.CONFIRM_WHY }
            form(action = action, method = FormMethod.post) {
                id = "ppf-confirm-form"
                fields.forEach { (name, value) -> input(type = InputType.hidden, name = name) { this.value = value } }
            }
            ceremonyButton("confirm", BackOfficeTexts.CONFIRM_BUTTON, "ppf-confirm-status", mapOf("csrf" to auth.csrf, "form" to "ppf-confirm-form"))
            p { a(href = "/") { +BackOfficeTexts.CONFIRM_CANCEL } }
        }
    }
}

// Dashboard -------------------------------------------------------------------------------------------

/**
 * The administrative dashboard (D-256): alerts first, the figures, what to handle first, the share of each
 * queue, the recent activity of the team, the state of the team and the shortcuts. [dashboard] already
 * holds only what the member may see; the blocks without data are left out.
 */
fun HTML.dashboardPage(auth: Authenticated, dashboard: Dashboard, notice: Notice?) {
    val actor = auth.actor
    backOfficeLayout(BackOfficeTexts.DASHBOARD_TITLE, auth, current = "/", notice = notice) {
        h1 { +BackOfficeTexts.DASHBOARD_TITLE }
        p(classes = "bo-lead") { +"${BackOfficeTexts.DASHBOARD_HELLO} ${actor.pseudonym}. ${BackOfficeTexts.DASHBOARD_LEAD}" }
        if (actor.needsBackupKey) {
            div(classes = "bo-notice bo-notice-warning") {
                p { +BackOfficeTexts.BACKUP_KEY_MISSING }
                p { a(href = "/cles") { +BackOfficeTexts.BACKUP_KEY_LINK } }
            }
        }
        if (dashboard.alerts.isNotEmpty()) {
            section(classes = "bo-danger") {
                attributes["aria-labelledby"] = "bo-alerts"
                h2 { id = "bo-alerts"; icon("bell"); +" ${BackOfficeTexts.ALERTS_TITLE}" }
                ul(classes = "bo-list") {
                    dashboard.alerts.forEach { alert ->
                        li(classes = "bo-level-${alert.level}") {
                            p {
                                badge("${BackOfficeTexts.LEVEL} ${alert.level} / 5", levelTone(alert.level))
                                +" "
                                strong { +alert.title }
                            }
                            p(classes = "bo-meta") { span { dateTime(alert.createdAt) } }
                            form(action = "/alertes/${alert.id}/fermeture", method = FormMethod.post) {
                                csrfField(auth)
                                alert.link?.let { link -> a(href = link, classes = "bo-button") { +BackOfficeTexts.ALERT_OPEN } }
                                button(type = ButtonType.submit, classes = "bo-button-secondary") { +BackOfficeTexts.ALERT_DISMISS }
                            }
                        }
                    }
                }
            }
        }
        ul(classes = "bo-stats") {
            if (dashboard.queues.isNotEmpty()) {
                stat(BackOfficeTexts.STAT_PENDING, dashboard.pendingTotal, BackOfficeTexts.STAT_PENDING_HINT, "inbox", href = "#bo-queues")
                stat(BackOfficeTexts.STAT_OVERDUE, dashboard.overdue, BackOfficeTexts.STAT_OVERDUE_HINT, "triangle-exclamation-point", tone = if (dashboard.overdue > 0) "danger" else "calm", href = "#bo-priorities")
                stat(BackOfficeTexts.STAT_NEAR, dashboard.nearDeadline, BackOfficeTexts.STAT_NEAR_HINT, "clock", tone = if (dashboard.nearDeadline > 0) "warning" else "calm", href = "#bo-priorities")
            }
            stat(BackOfficeTexts.STAT_APPROVALS, dashboard.approvalsToDecide, BackOfficeTexts.STAT_APPROVALS_HINT, "list-checks", tone = if (dashboard.approvalsToDecide > 0) "warning" else null, href = "/validations")
            if (actor.has(Permissions.REPORTS_DECIDE)) {
                val plugged = dashboard.reportsOpen != null
                stat(
                    BackOfficeTexts.STAT_REPORTS,
                    dashboard.reportsOpen ?: 0,
                    if (plugged) BackOfficeTexts.STAT_REPORTS_HINT else BackOfficeTexts.STAT_REPORTS_UNPLUGGED,
                    "flag",
                    tone = if ((dashboard.reportsOpen ?: 0) > 0) "danger" else null,
                    href = if (plugged) queuePath(BackOffice.REPORTS_QUEUE) else null,
                )
            }
        }
        if (dashboard.queues.isNotEmpty()) {
            section {
                attributes["aria-labelledby"] = "bo-priorities"
                h2 { id = "bo-priorities"; +BackOfficeTexts.PRIORITIES_TITLE }
                if (dashboard.priorities.isEmpty()) {
                    emptyState(BackOfficeTexts.PRIORITIES_EMPTY)
                } else {
                    ul(classes = "bo-list") {
                        dashboard.priorities.forEach { priority ->
                            li {
                                p {
                                    a(href = itemPath(priority.queue.id, priority.item.id)) { +priority.item.title }
                                    +" "
                                    if (priority.overdue) badge(BackOfficeTexts.OVERDUE, "danger")
                                    if (priority.nearDeadline) badge(BackOfficeTexts.NEAR_DEADLINE, "warning")
                                }
                                p(classes = "bo-meta") { span { +priority.queue.title } }
                                itemFacts(priority.item)
                            }
                        }
                    }
                }
            }
        }
        div(classes = "bo-columns") {
            section(classes = "bo-card") {
                attributes["aria-labelledby"] = "bo-queues"
                h2 { id = "bo-queues"; +BackOfficeTexts.QUEUES_TITLE }
                if (dashboard.queues.isEmpty()) {
                    emptyState(BackOfficeTexts.QUEUES_EMPTY, "inbox")
                } else {
                    val largest = dashboard.queues.maxOf { it.pending ?: 0 }.coerceAtLeast(1)
                    ul(classes = "bo-bars") {
                        dashboard.queues.forEach { count ->
                            li {
                                a(href = queuePath(count.queue.id)) { +count.queue.title }
                                strong {
                                    +when (val pending = count.pending) {
                                        null -> BackOfficeTexts.QUEUE_UNAVAILABLE
                                        0 -> BackOfficeTexts.PENDING_COUNT_ZERO
                                        else -> pending.toString()
                                    }
                                }
                                val pending = count.pending ?: 0
                                val steps = if (pending == 0) 0 else ((pending * 10 + largest - 1) / largest).coerceIn(1, 10)
                                span(classes = "bo-bar") {
                                    attributes["aria-hidden"] = "true"
                                    span(classes = "bo-bar-fill bo-w-$steps")
                                }
                            }
                        }
                    }
                }
            }
            dashboard.recent?.let { recent ->
                section(classes = "bo-card") {
                    attributes["aria-labelledby"] = "bo-recent"
                    div(classes = "bo-card-head") {
                        h2 { id = "bo-recent"; +BackOfficeTexts.RECENT_TITLE }
                        a(href = "/journal") { +BackOfficeTexts.RECENT_ALL }
                    }
                    if (recent.isEmpty()) {
                        emptyState(BackOfficeTexts.RECENT_EMPTY, "scroll-text")
                    } else {
                        ul(classes = "bo-list") {
                            recent.forEach { record ->
                                li {
                                    p { strong { +actionLabel(record.action) } }
                                    p(classes = "bo-meta") {
                                        span { +record.actorLabel }
                                        span { shortDateTime(record.recordedAt) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        div(classes = "bo-columns") {
            dashboard.team?.let { team ->
                section(classes = "bo-card") {
                    attributes["aria-labelledby"] = "bo-team-state"
                    div(classes = "bo-card-head") {
                        h2 { id = "bo-team-state"; +BackOfficeTexts.TEAM_STATE_TITLE }
                        a(href = "/equipe") { +BackOfficeTexts.TEAM_STATE_OPEN }
                    }
                    dl(classes = "bo-facts") {
                        dt { +BackOfficeTexts.TEAM_STATE_ACTIVE }
                        dd { strong { +team.activeMembers.toString() } }
                        dt { +BackOfficeTexts.TEAM_STATE_INVITATIONS }
                        dd { strong { +team.pendingInvitations.toString() } }
                        if (team.suspendedMembers > 0) {
                            dt { +BackOfficeTexts.TEAM_STATE_SUSPENDED }
                            dd { badge(team.suspendedMembers.toString(), "warning") }
                        }
                        dt { +BackOfficeTexts.TEAM_STATE_NO_BACKUP }
                        dd {
                            if (team.withoutBackupKey.isEmpty()) +BackOfficeTexts.TEAM_STATE_NONE
                            team.withoutBackupKey.forEachIndexed { index, account ->
                                if (index > 0) +", "
                                a(href = memberPath(account.id)) { +account.pseudonym }
                            }
                        }
                        dt { +BackOfficeTexts.TEAM_STATE_EXPIRING }
                        dd {
                            if (team.expiringGrants.isEmpty()) +BackOfficeTexts.TEAM_STATE_NONE
                            team.expiringGrants.forEach { expiring ->
                                div {
                                    a(href = memberPath(expiring.account.id)) { +expiring.account.pseudonym }
                                    +" : ${expiring.grant.role.label}, ${BackOfficeTexts.MEMBER_GRANT_UNTIL} "
                                    expiring.grant.endsAt?.let { shortDateTime(it) }
                                }
                            }
                        }
                    }
                }
            }
            section(classes = "bo-card") {
                attributes["aria-labelledby"] = "bo-shortcuts"
                h2 { id = "bo-shortcuts"; +BackOfficeTexts.SHORTCUTS_TITLE }
                ul(classes = "bo-shortcuts") {
                    if (actor.has(Permissions.TEAM_INVITE)) li { a(href = INVITE_PATH, classes = "bo-button") { icon("plus"); +BackOfficeTexts.SHORTCUT_INVITE } }
                    if (actor.has(Permissions.AUDIT_READ)) li { a(href = "/journal", classes = "bo-button-secondary") { icon("scroll-text"); +BackOfficeTexts.RECENT_ALL } }
                    li { a(href = ROLES_PATH, classes = "bo-button-secondary") { icon("shield-check"); +BackOfficeTexts.SHORTCUT_ROLES } }
                    li { a(href = "/cles", classes = "bo-button-secondary") { icon("key-round"); +BackOfficeTexts.SHORTCUT_KEYS } }
                }
            }
        }
    }
}

/** One figure of the dashboard: a card, a link when [href] leads to the detail. */
private fun kotlinx.html.UL.stat(label: String, value: Int, hint: String, iconName: String, tone: String? = null, href: String? = null) {
    val classes = if (tone == null) "bo-stat" else "bo-stat bo-stat-$tone"
    fun FlowContent.inside() {
        span(classes = "bo-stat-label") { icon(iconName); +label }
        span(classes = "bo-stat-value") { +value.toString() }
        span(classes = "bo-stat-hint") { +hint }
    }
    li {
        if (href == null) div(classes = classes) { inside() } else a(href = href, classes = classes) { inside() }
    }
}

private fun levelTone(level: Int): String = when {
    level >= 5 -> "danger"
    level == 4 -> "warning"
    else -> "muted"
}

/** French label of an action of the journal, or its identifier when no simple label exists. */
private fun actionLabel(action: String): String = BackOfficeTexts.action(action) ?: when {
    action.startsWith("queue.") -> "${BackOfficeTexts.JOURNAL_ACTION_QUEUE} ($action)"
    action.startsWith("section.") -> "${BackOfficeTexts.JOURNAL_ACTION_SECTION} ($action)"
    else -> action
}

private fun FlowContent.itemFacts(item: QueueItem) {
    item.summary?.let { summary -> p(classes = "bo-summary") { +summary } }
    if (item.receivedAt == null && item.deadline == null && item.level == null) return
    dl(classes = "bo-facts") {
        item.receivedAt?.let { received -> dt { +BackOfficeTexts.RECEIVED }; dd { dateTime(received) } }
        item.deadline?.let { deadline -> dt { +BackOfficeTexts.DEADLINE }; dd { dateTime(deadline) } }
        item.level?.let { level -> dt { +BackOfficeTexts.LEVEL }; dd { +"$level / 5" } }
    }
}

fun queuePath(queueId: String): String = "/files/$queueId"

fun itemPath(queueId: String, itemId: String): String = "/files/$queueId/" + java.net.URLEncoder.encode(itemId, Charsets.UTF_8)

fun memberPath(accountId: UUID): String = "/equipe/membres/$accountId"

// Queues ------------------------------------------------------------------------------------------------

fun HTML.queuePage(auth: Authenticated, queue: BackOfficeQueue, page: QueuePage, notice: Notice?, now: Instant = Instant.now()) {
    val pending = auth.nav.queues.firstOrNull { it.queue.id == queue.id }?.pending
    backOfficeLayout(queue.title, auth, current = queuePath(queue.id), notice = notice) {
        h1 { +queue.title }
        pending?.let { count -> p(classes = "bo-lead") { +"$count ${BackOfficeTexts.QUEUE_LEAD_COUNT}" } }
        section {
            if (page.items.isEmpty()) {
                emptyState(BackOfficeTexts.QUEUE_EMPTY)
            } else {
                div(classes = "bo-table") {
                    table(classes = "bo-table-stack") {
                        caption(classes = "bo-sr-only") { +queue.title }
                        thead {
                            tr {
                                listOf(BackOfficeTexts.QUEUE_ITEM, BackOfficeTexts.RECEIVED, BackOfficeTexts.DEADLINE, BackOfficeTexts.LEVEL)
                                    .forEach { heading -> th { attributes["scope"] = "col"; +heading } }
                            }
                        }
                        tbody {
                            page.items.forEach { item ->
                                tr {
                                    th {
                                        attributes["scope"] = "row"
                                        a(href = itemPath(queue.id, item.id)) { +item.title }
                                        item.summary?.let { summary -> span(classes = "bo-summary bo-block") { +summary } }
                                    }
                                    cell(BackOfficeTexts.RECEIVED) { item.receivedAt?.let { shortDateTime(it) } }
                                    cell(BackOfficeTexts.DEADLINE) {
                                        val deadline = item.deadline
                                        if (deadline == null) {
                                            +BackOfficeTexts.NO_DEADLINE
                                        } else {
                                            shortDateTime(deadline)
                                            +" "
                                            val left = deadline - now.epochSecond
                                            if (left < 0) badge(BackOfficeTexts.OVERDUE, "danger") else if (left <= BackOffice.NEAR_DEADLINE_SECONDS) badge(BackOfficeTexts.NEAR_DEADLINE, "warning")
                                        }
                                    }
                                    cell(BackOfficeTexts.LEVEL) { item.level?.let { level -> badge("$level / 5", levelTone(level)) } }
                                }
                            }
                        }
                    }
                }
            }
            page.nextCursor?.let { cursor ->
                p {
                    a(href = queuePath(queue.id) + "?curseur=" + java.net.URLEncoder.encode(cursor, Charsets.UTF_8), classes = "bo-button-secondary") {
                        +BackOfficeTexts.QUEUE_NEXT
                    }
                }
            }
        }
    }
}

/** The actions that take something away are shown as dangerous; the others as the main button. */
private val DANGER_ACTION_PREFIXES: List<String> = listOf("reject", "refuse", "remove", "delete", "ban", "revoke", "withdraw", "hide", "block")

private fun actionButtonClass(action: QueueAction): String =
    if (DANGER_ACTION_PREFIXES.any { action.id.startsWith(it) }) "bo-button-danger" else "bo-button"

/** The detail of an item: its content at the left, the decision panel at the right on a computer, below on a phone. */
fun HTML.queueItemPage(auth: Authenticated, queue: BackOfficeQueue, itemId: String, actions: List<QueueAction>, notice: Notice?) {
    backOfficeLayout(BackOfficeTexts.ITEM_CRUMB, auth, current = queuePath(queue.id), notice = notice, crumbs = listOf(Crumb(queue.title, queuePath(queue.id)))) {
        p { a(href = queuePath(queue.id)) { icon("arrow-left"); +" ${BackOfficeTexts.QUEUE_BACK}" } }
        div(classes = "bo-split") {
            article(classes = "bo-item") {
                attributes["aria-label"] = BackOfficeTexts.ITEM_CONTENT
                queue.render(itemId, this)
            }
            section(classes = "bo-card bo-aside") {
                attributes["aria-labelledby"] = "bo-actions"
                h2 { id = "bo-actions"; +BackOfficeTexts.ITEM_ACTIONS }
                val allowed = actions.filter { auth.actor.has(it.permission) }
                if (allowed.isEmpty()) p { +BackOfficeTexts.ITEM_NO_ACTION }
                allowed.forEachIndexed { index, action ->
                    form(action = itemPath(queue.id, itemId), method = FormMethod.post, classes = "bo-action") {
                        csrfField(auth)
                        input(type = InputType.hidden, name = "action") { value = action.id }
                        action.choice?.let { choice -> choiceField(choice, "bo-choice-$index") }
                        if (action.reasonAllowed) {
                            val fieldId = "bo-reason-$index"
                            label {
                                htmlFor = fieldId
                                +"${BackOfficeTexts.REASON_LABEL} (${if (action.reasonRequired) BackOfficeTexts.REASON_REQUIRED_HINT else BackOfficeTexts.REASON_OPTIONAL_HINT})"
                            }
                            textArea(rows = "3") {
                                id = fieldId
                                name = "motif"
                                maxLength = AuditEntry.MAX_REASON_LENGTH.toString()
                                attributes["aria-describedby"] = "$fieldId-hint"
                                if (action.reasonRequired) required = true
                            }
                            p(classes = "bo-hint") {
                                id = "$fieldId-hint"
                                +BackOfficeTexts.REASON_PERMANENT_HINT
                            }
                        }
                        if (action.twoPerson) p(classes = "bo-hint") { +BackOfficeTexts.TWO_PERSON_HINT }
                        if (action.sensitive) p(classes = "bo-hint") { +BackOfficeTexts.SENSITIVE_HINT }
                        button(type = ButtonType.submit, classes = actionButtonClass(action)) { +action.label }
                    }
                }
            }
        }
    }
}

/** The value an action asks (QueueChoice): radio buttons for one of the options, a short field otherwise; no JavaScript. */
internal fun FlowContent.choiceField(choice: QueueChoice, fieldId: String) {
    when (choice) {
        is QueueChoice.OneOf -> fieldSet {
            legend { +choice.label }
            choice.options.forEachIndexed { index, option ->
                div(classes = "bo-check") {
                    input(type = InputType.radio, name = "choix") {
                        id = "$fieldId-$index"
                        value = option.value
                        required = true
                    }
                    label { htmlFor = "$fieldId-$index"; +option.label }
                }
            }
        }
        is QueueChoice.Text -> {
            label { htmlFor = fieldId; +choice.label }
            input(type = InputType.text, name = "choix") {
                id = fieldId
                required = true
                maxLength = choice.maxLength.toString()
                attributes["autocomplete"] = "off"
                attributes["aria-describedby"] = "$fieldId-hint"
            }
            p(classes = "bo-hint") {
                id = "$fieldId-hint"
                +BackOfficeTexts.CHOICE_TEXT_HINT
            }
        }
    }
}

// Team --------------------------------------------------------------------------------------------------

private fun statusLabel(status: AccountStatus): String = when (status) {
    AccountStatus.ACTIVE -> BackOfficeTexts.STATUS_ACTIVE
    AccountStatus.SUSPENDED -> BackOfficeTexts.STATUS_SUSPENDED
    AccountStatus.REMOVED -> BackOfficeTexts.STATUS_REMOVED
}

private fun FlowContent.statusBadge(status: AccountStatus) = badge(
    statusLabel(status),
    when (status) {
        AccountStatus.ACTIVE -> "success"
        AccountStatus.SUSPENDED -> "warning"
        AccountStatus.REMOVED -> "muted"
    },
)

private fun FlowContent.roleBadges(roles: List<TeamRole>) {
    if (roles.isEmpty()) {
        +BackOfficeTexts.TEAM_NO_ROLE
    } else {
        span(classes = "bo-badges") { roles.forEach { role -> badge(role.label, if (role.isAdministration) "danger" else null) } }
    }
}

/** One member line of the team page: the account, its live roles, how many keys it has and when one last served. */
data class MemberLine(val account: TeamAccount, val roles: List<RoleGrant>, val keys: Int? = null, val lastUsed: Instant? = null)

/** The filters of the team page, read from the address (`role`, `etat`); null means everything. */
data class TeamFilter(val role: TeamRole? = null, val status: AccountStatus? = null) {
    fun matches(line: MemberLine): Boolean =
        (role == null || line.roles.any { it.role == role }) && (status == null || line.account.status == status)

    val isEmpty: Boolean get() = role == null && status == null
}

fun HTML.teamPage(
    auth: Authenticated,
    members: List<MemberLine>,
    invitations: List<TeamInvitation>,
    notice: Notice?,
    filter: TeamFilter = TeamFilter(),
    total: Int = members.size,
) {
    backOfficeLayout(BackOfficeTexts.TEAM_TITLE, auth, current = "/equipe", notice = notice) {
        h1 { +BackOfficeTexts.TEAM_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.TEAM_LEAD }
        div(classes = "bo-page-actions") {
            if (auth.actor.has(Permissions.TEAM_INVITE)) a(href = INVITE_PATH, classes = "bo-button") { icon("plus"); +BackOfficeTexts.INVITE_PAGE_TITLE }
            a(href = ROLES_PATH, classes = "bo-button-secondary") { icon("shield-check"); +BackOfficeTexts.NAV_ROLES }
        }
        section {
            attributes["aria-labelledby"] = "bo-members"
            h2 { id = "bo-members"; +BackOfficeTexts.TEAM_MEMBERS }
            form(action = "/equipe", method = FormMethod.get, classes = "bo-filters") {
                attributes["role"] = "search"
                attributes["aria-label"] = BackOfficeTexts.TEAM_FILTER_TITLE
                div(classes = "bo-field") {
                    label { htmlFor = "bo-filter-role"; +BackOfficeTexts.TEAM_FILTER_ROLE }
                    select {
                        id = "bo-filter-role"
                        name = "role"
                        option { value = ""; +BackOfficeTexts.TEAM_FILTER_ALL_ROLES }
                        TeamRole.entries.forEach { role -> option { value = role.id; selected = filter.role == role; +role.label } }
                    }
                }
                div(classes = "bo-field") {
                    label { htmlFor = "bo-filter-status"; +BackOfficeTexts.TEAM_FILTER_STATUS }
                    select {
                        id = "bo-filter-status"
                        name = "etat"
                        option { value = ""; +BackOfficeTexts.TEAM_FILTER_ALL_STATUS }
                        AccountStatus.entries.forEach { status -> option { value = status.column; selected = filter.status == status; +statusLabel(status) } }
                    }
                }
                div(classes = "bo-filters-actions") {
                    button(type = ButtonType.submit, classes = "bo-button-secondary") { icon("search"); +BackOfficeTexts.TEAM_FILTER_BUTTON }
                    if (!filter.isEmpty) a(href = "/equipe") { +BackOfficeTexts.TEAM_FILTER_RESET }
                }
            }
            if (!filter.isEmpty) p(classes = "bo-hint") { attributes["role"] = "status"; +"${members.size} ${BackOfficeTexts.TEAM_SHOWN} $total." }
            if (members.isEmpty()) {
                emptyState(BackOfficeTexts.TEAM_EMPTY, "users-round")
            } else {
                div(classes = "bo-table") {
                    table(classes = "bo-table-stack") {
                        caption(classes = "bo-sr-only") { +BackOfficeTexts.TEAM_MEMBERS }
                        thead {
                            tr {
                                listOf(
                                    BackOfficeTexts.TEAM_PSEUDONYM, BackOfficeTexts.TEAM_ROLES, BackOfficeTexts.TEAM_STATUS,
                                    BackOfficeTexts.TEAM_KEYS, BackOfficeTexts.TEAM_LAST_USE, BackOfficeTexts.TEAM_SINCE,
                                ).forEach { heading -> th { attributes["scope"] = "col"; +heading } }
                            }
                        }
                        tbody {
                            members.forEach { member ->
                                tr {
                                    th {
                                        attributes["scope"] = "row"
                                        a(href = memberPath(member.account.id)) { +member.account.pseudonym }
                                    }
                                    cell(BackOfficeTexts.TEAM_ROLES) { roleBadges(member.roles.map { it.role }) }
                                    cell(BackOfficeTexts.TEAM_STATUS) { statusBadge(member.account.status) }
                                    cell(BackOfficeTexts.TEAM_KEYS) {
                                        member.keys?.let { keys ->
                                            +keys.toString()
                                            if (keys < 2 && member.account.status == AccountStatus.ACTIVE) {
                                                +" "
                                                badge(BackOfficeTexts.TEAM_ONE_KEY, "warning")
                                            }
                                        }
                                    }
                                    cell(BackOfficeTexts.TEAM_LAST_USE) { member.lastUsed?.let { shortDateTime(it) } ?: +BackOfficeTexts.TEAM_NEVER }
                                    cell(BackOfficeTexts.TEAM_SINCE) { shortDateTime(member.account.createdAt) }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (auth.actor.has(Permissions.TEAM_INVITE) && invitations.isNotEmpty()) {
            section {
                attributes["aria-labelledby"] = "bo-invitations"
                h2 { id = "bo-invitations"; +BackOfficeTexts.INVITATIONS_PENDING }
                ul(classes = "bo-list") {
                    invitations.forEach { invitation ->
                        li {
                            p {
                                strong { +invitation.pseudonym }
                                +" "
                                roleBadges(invitation.proposedRoles)
                            }
                            p(classes = "bo-meta") {
                                span {
                                    +"${BackOfficeTexts.INVITATION_EXPIRES} "
                                    dateTime(invitation.expiresAt)
                                }
                            }
                            if (!invitation.bootstrap) {
                                form(action = "/equipe/invitations/${invitation.id}/retrait", method = FormMethod.post) {
                                    csrfField(auth)
                                    button(type = ButtonType.submit, classes = "bo-button-secondary bo-button-quiet-danger") { +BackOfficeTexts.INVITATION_WITHDRAW }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** « Inviter un membre », on one page: who, which roles (each with what it allows), an optional end date. */
fun HTML.invitePage(auth: Authenticated, notice: Notice?) {
    val proposable = ROLES_BY_REACH.filter { auth.actor.has(it.grantPermission) }
    backOfficeLayout(BackOfficeTexts.INVITE_PAGE_TITLE, auth, current = "/equipe", notice = notice, crumbs = listOf(Crumb(BackOfficeTexts.TEAM_TITLE, "/equipe"))) {
        h1 { +BackOfficeTexts.INVITE_PAGE_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.INVITE_LEAD }
        form(action = "/equipe/invitations", method = FormMethod.post) {
            csrfField(auth)
            section(classes = "bo-card") {
                attributes["aria-labelledby"] = "bo-invite-who"
                h2 { id = "bo-invite-who"; +BackOfficeTexts.INVITE_WHO }
                label { htmlFor = "bo-invite-pseudonym"; +BackOfficeTexts.INVITE_PSEUDONYM }
                input(type = InputType.text, name = "pseudonyme") {
                    id = "bo-invite-pseudonym"
                    required = true
                    maxLength = Pseudonyms.MAX_LENGTH.toString()
                    attributes["autocomplete"] = "off"
                    attributes["aria-describedby"] = "bo-invite-pseudonym-hint"
                }
                p(classes = "bo-hint") { id = "bo-invite-pseudonym-hint"; +BackOfficeTexts.INVITE_PSEUDONYM_HINT }
            }
            if (proposable.isNotEmpty()) {
                section(classes = "bo-card") {
                    fieldSet {
                        legend { +BackOfficeTexts.INVITE_ROLES }
                        p(classes = "bo-hint") { +BackOfficeTexts.INVITE_ROLES_HINT }
                        proposable.forEach { role ->
                            div(classes = "bo-choice") {
                                input(type = InputType.checkBox, name = "roles") {
                                    id = "bo-invite-role-${role.id}"
                                    value = role.id
                                    attributes["aria-describedby"] = "bo-invite-role-${role.id}-hint"
                                }
                                label { htmlFor = "bo-invite-role-${role.id}"; +role.label }
                                p(classes = "bo-hint") { id = "bo-invite-role-${role.id}-hint"; +BackOfficeTexts.roleDescription(role) }
                            }
                        }
                    }
                    p { a(href = ROLES_PATH) { +BackOfficeTexts.SHORTCUT_ROLES } }
                }
            }
            section(classes = "bo-card") {
                attributes["aria-labelledby"] = "bo-invite-options"
                h2 { id = "bo-invite-options"; +BackOfficeTexts.INVITE_OPTIONS }
                endDateField("bo-invite-end", BackOfficeTexts.INVITE_END, BackOfficeTexts.INVITE_END_HINT)
                if (TeamRole.VALIDATOR in proposable) organisationField("bo-invite-organisation")
            }
            p(classes = "bo-hint") { +BackOfficeTexts.SENSITIVE_HINT }
            button(type = ButtonType.submit, classes = "bo-button") { icon("plus"); +BackOfficeTexts.INVITE_BUTTON }
            a(href = "/equipe", classes = "bo-button-secondary") { +BackOfficeTexts.INVITE_CANCEL }
        }
    }
}

private fun FlowContent.organisationField(fieldId: String) {
    label { htmlFor = fieldId; +BackOfficeTexts.INVITE_ORGANISATION }
    input(type = InputType.text, name = "organisation") {
        id = fieldId
        maxLength = "100"
        attributes["autocomplete"] = "off"
        attributes["spellcheck"] = "false"
    }
}

private fun FlowContent.endDateField(fieldId: String, text: String, hint: String? = null) {
    label { htmlFor = fieldId; +text }
    input(type = InputType.date, name = "fin") {
        id = fieldId
        if (hint != null) attributes["aria-describedby"] = "$fieldId-hint"
    }
    if (hint != null) p(classes = "bo-hint") { id = "$fieldId-hint"; +hint }
}

/** The invitation just created: its link, shown once, set apart to be copied, and what happens next. */
fun HTML.invitationIssuedPage(auth: Authenticated, invitation: TeamInvitation, link: String) {
    backOfficeLayout(BackOfficeTexts.INVITE_ISSUED_TITLE, auth, current = "/equipe", crumbs = listOf(Crumb(BackOfficeTexts.TEAM_TITLE, "/equipe"))) {
        h1 { +BackOfficeTexts.INVITE_ISSUED_TITLE }
        div(classes = "bo-notice") {
            attributes["role"] = "status"
            +"${BackOfficeTexts.INVITE_ISSUED_LEAD} "
            strong { +invitation.pseudonym }
            +"."
        }
        section {
            div(classes = "bo-copy") {
                label { htmlFor = "bo-invitation-link"; icon("copy"); +" ${BackOfficeTexts.INVITE_LINK_LABEL}" }
                input(type = InputType.text, name = "lien") {
                    id = "bo-invitation-link"
                    value = link
                    readonly = true
                    attributes["spellcheck"] = "false"
                    attributes["aria-describedby"] = "bo-invitation-link-hint"
                }
                p(classes = "bo-error") { id = "bo-invitation-link-hint"; +BackOfficeTexts.INVITE_ISSUED_WARNING }
            }
            dl(classes = "bo-facts") {
                dt { +BackOfficeTexts.INVITE_ISSUED_ROLES }
                dd { roleBadges(invitation.proposedRoles) }
                dt { +BackOfficeTexts.INVITE_ISSUED_EXPIRES }
                dd { dateTime(invitation.expiresAt) }
            }
            h2 { +BackOfficeTexts.INVITE_ISSUED_NEXT }
            ol(classes = "bo-steps") {
                li { +BackOfficeTexts.INVITE_ISSUED_STEP_1 }
                li { +BackOfficeTexts.INVITE_ISSUED_STEP_2 }
                if (invitation.proposedRoles.isNotEmpty()) li { +BackOfficeTexts.INVITE_ISSUED_STEP_3 }
            }
            a(href = "/equipe", classes = "bo-button") { +BackOfficeTexts.INVITE_BACK }
            a(href = INVITE_PATH, classes = "bo-button-secondary") { +BackOfficeTexts.INVITE_ANOTHER }
        }
    }
}

private fun grantStatusLabel(grant: RoleGrant): String = when (grant.status) {
    GrantStatus.ACTIVE -> BackOfficeTexts.MEMBER_GRANT_ACTIVE
    GrantStatus.EXPIRED -> BackOfficeTexts.MEMBER_GRANT_EXPIRED
    GrantStatus.REVOKED -> BackOfficeTexts.MEMBER_GRANT_REVOKED
    GrantStatus.SUSPENDED -> BackOfficeTexts.MEMBER_GRANT_SUSPENDED
}

private fun grantTone(grant: RoleGrant): String = when (grant.status) {
    GrantStatus.ACTIVE -> "success"
    GrantStatus.SUSPENDED -> "warning"
    else -> "muted"
}

/**
 * The page of a member: who they are, their current roles, asking for a role, the history, then the two
 * dangerous actions, kept apart and explained (the emergency cut can be undone, the removal cannot).
 */
fun HTML.memberPage(auth: Authenticated, account: TeamAccount, grants: List<RoleGrant>, keys: List<KeyInfo>, notice: Notice?) {
    val actor = auth.actor
    val live = grants.filter { it.status == GrantStatus.ACTIVE }
    backOfficeLayout(account.pseudonym, auth, current = "/equipe", notice = notice, crumbs = listOf(Crumb(BackOfficeTexts.TEAM_TITLE, "/equipe"))) {
        h1 { +account.pseudonym }
        section {
            dl(classes = "bo-facts") {
                dt { +BackOfficeTexts.TEAM_STATUS }
                dd { statusBadge(account.status) }
                dt { +BackOfficeTexts.TEAM_ROLES }
                dd { roleBadges(live.map { it.role }) }
                dt { +BackOfficeTexts.TEAM_SINCE }
                dd { dateTime(account.createdAt) }
                dt { +BackOfficeTexts.MEMBER_KEYS }
                dd {
                    +keys.size.toString()
                    if (keys.size < 2 && account.status == AccountStatus.ACTIVE) {
                        +" "
                        badge(BackOfficeTexts.TEAM_ONE_KEY, "warning")
                    }
                }
            }
            if (account.id == actor.accountId) p(classes = "bo-hint") { +BackOfficeTexts.MEMBER_SELF }
        }
        if (account.status == AccountStatus.SUSPENDED) {
            div(classes = "bo-notice bo-notice-warning") { +BackOfficeTexts.MEMBER_SUSPENDED }
            if (actor.has(Permissions.TEAM_REVOKE) || actor.has(Permissions.TEAM_MANAGE_ADMINS)) {
                section {
                    attributes["aria-labelledby"] = "bo-member-keys"
                    h2 { id = "bo-member-keys"; +BackOfficeTexts.MEMBER_KEYS }
                    if (keys.isEmpty()) p { +BackOfficeTexts.MEMBER_KEYS_NONE }
                    ul(classes = "bo-list") {
                        keys.forEach { key ->
                            li {
                                p {
                                    strong { +key.name }
                                    +" : ${BackOfficeTexts.KEYS_CREATED} "
                                    dateTime(key.createdAt)
                                }
                                fingerprint(key)
                                form(action = "/equipe/membres/${account.id}/cles/${key.id}/suppression", method = FormMethod.post) {
                                    csrfField(auth)
                                    button(type = ButtonType.submit, classes = "bo-button-secondary bo-button-quiet-danger") { +BackOfficeTexts.MEMBER_KEY_DELETE }
                                }
                            }
                        }
                    }
                }
            }
            if (actor.has(Permissions.TEAM_MANAGE_ADMINS)) {
                section {
                    attributes["aria-labelledby"] = "bo-reinstate"
                    h2 { id = "bo-reinstate"; +BackOfficeTexts.MEMBER_REINSTATE_TITLE }
                    p { +BackOfficeTexts.MEMBER_REINSTATE_TEXT }
                    form(action = "/equipe/membres/${account.id}/reintegration", method = FormMethod.post) {
                        csrfField(auth)
                        reasonField("bo-reinstate-reason", required = false)
                        button(type = ButtonType.submit, classes = "bo-button") { +BackOfficeTexts.MEMBER_REINSTATE_BUTTON }
                    }
                }
            }
        }
        val requestable = TeamRole.entries.filter { actor.has(it.grantPermission) }
        val mayRequest = account.status == AccountStatus.ACTIVE && requestable.isNotEmpty() && account.id != actor.accountId
        div(classes = "bo-columns") {
            section(classes = "bo-card") {
                attributes["aria-labelledby"] = "bo-live-grants"
                h2 { id = "bo-live-grants"; +BackOfficeTexts.MEMBER_ACTIVE_ROLES }
                if (live.isEmpty()) p { +BackOfficeTexts.MEMBER_NO_ACTIVE_ROLE }
                ul(classes = "bo-list") {
                    live.forEach { grant ->
                        li {
                            p {
                                badge(grant.role.label, if (grant.role.isAdministration) "danger" else null)
                            }
                            p(classes = "bo-meta") {
                                span {
                                    +"${BackOfficeTexts.TEAM_SINCE.lowercase()} "
                                    dateTime(grant.grantedAt)
                                }
                                span {
                                    grant.endsAt?.let { end ->
                                        +"${BackOfficeTexts.MEMBER_GRANT_UNTIL} "
                                        dateTime(end)
                                    } ?: +BackOfficeTexts.MEMBER_GRANT_NO_END
                                }
                            }
                            p(classes = "bo-hint") { +BackOfficeTexts.roleDescription(grant.role) }
                            grant.organisationPubkey?.let { organisation ->
                                p(classes = "bo-hint") {
                                    +"${BackOfficeTexts.MEMBER_GRANT_ORGANISATION} "
                                    code { +organisation.take(16) }
                                    +"…"
                                }
                            }
                            val revokePermission = if (grant.role.isAdministration) Permissions.TEAM_MANAGE_ADMINS else Permissions.TEAM_REVOKE
                            if (actor.has(revokePermission) && account.status == AccountStatus.ACTIVE) {
                                form(action = "/equipe/membres/${account.id}/roles/${grant.id}/retrait", method = FormMethod.post) {
                                    csrfField(auth)
                                    reasonField("bo-revoke-${grant.id}", required = false)
                                    button(type = ButtonType.submit, classes = "bo-button-secondary bo-button-quiet-danger") { +BackOfficeTexts.MEMBER_REVOKE_ROLE }
                                }
                            }
                        }
                    }
                }
            }
            if (mayRequest) {
                section(classes = "bo-card") {
                    attributes["aria-labelledby"] = "bo-request"
                    h2 { id = "bo-request"; +BackOfficeTexts.MEMBER_REQUEST_ROLE }
                    form(action = "/equipe/membres/${account.id}/roles", method = FormMethod.post) {
                        csrfField(auth)
                        label { htmlFor = "bo-request-role"; +BackOfficeTexts.MEMBER_ROLE }
                        select {
                            id = "bo-request-role"
                            name = "role"
                            requestable.forEach { role -> option { value = role.id; +role.label } }
                        }
                        p(classes = "bo-hint") { a(href = ROLES_PATH) { +BackOfficeTexts.SHORTCUT_ROLES } }
                        if (TeamRole.VALIDATOR in requestable) organisationField("bo-request-organisation")
                        endDateField("bo-request-end", BackOfficeTexts.INVITE_END)
                        reasonField("bo-request-reason", required = false)
                        p(classes = "bo-hint") { +BackOfficeTexts.TWO_PERSON_HINT }
                        button(type = ButtonType.submit, classes = "bo-button") { +BackOfficeTexts.MEMBER_REQUEST_BUTTON }
                    }
                }
            }
        }
        if (grants.isNotEmpty()) {
            section {
                attributes["aria-labelledby"] = "bo-grants"
                h2 { id = "bo-grants"; +BackOfficeTexts.MEMBER_HISTORY }
                div(classes = "bo-table") {
                    table(classes = "bo-table-stack") {
                        caption(classes = "bo-sr-only") { +BackOfficeTexts.MEMBER_HISTORY }
                        thead {
                            tr {
                                listOf(BackOfficeTexts.MEMBER_ROLE, BackOfficeTexts.MEMBER_GRANT_STATE, BackOfficeTexts.TEAM_SINCE, BackOfficeTexts.MEMBER_GRANT_END)
                                    .forEach { heading -> th { attributes["scope"] = "col"; +heading } }
                            }
                        }
                        tbody {
                            grants.forEach { grant ->
                                tr {
                                    th { attributes["scope"] = "row"; +grant.role.label }
                                    cell(BackOfficeTexts.MEMBER_GRANT_STATE) { badge(grantStatusLabel(grant), grantTone(grant)) }
                                    cell(BackOfficeTexts.TEAM_SINCE) { shortDateTime(grant.grantedAt) }
                                    cell(BackOfficeTexts.MEMBER_GRANT_END) {
                                        (grant.closedAt ?: grant.endsAt)?.let { shortDateTime(it) } ?: +BackOfficeTexts.MEMBER_GRANT_NO_END
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        if (account.status != AccountStatus.REMOVED && (actor.has(Permissions.TEAM_REVOKE) || actor.has(Permissions.TEAM_MANAGE_ADMINS))) {
            h2 { icon("triangle-exclamation-point"); +" ${BackOfficeTexts.MEMBER_DANGER_ZONE}" }
            p(classes = "bo-lead") { +BackOfficeTexts.MEMBER_DANGER_LEAD }
            div(classes = "bo-columns") {
                if (account.status == AccountStatus.ACTIVE) {
                    section(classes = "bo-card bo-danger") {
                        attributes["aria-labelledby"] = "bo-cut"
                        h3 { id = "bo-cut"; +BackOfficeTexts.MEMBER_CUT_TITLE }
                        p { +BackOfficeTexts.MEMBER_CUT_TEXT }
                        form(action = "/equipe/membres/${account.id}/coupure", method = FormMethod.post) {
                            csrfField(auth)
                            reasonField("bo-cut-reason", required = false)
                            button(type = ButtonType.submit, classes = "bo-button-danger") { icon("ban"); +BackOfficeTexts.MEMBER_CUT_BUTTON }
                        }
                    }
                }
                section(classes = "bo-card bo-danger") {
                    attributes["aria-labelledby"] = "bo-remove"
                    h3 { id = "bo-remove"; +BackOfficeTexts.MEMBER_REMOVE_TITLE }
                    p { +BackOfficeTexts.MEMBER_REMOVE_TEXT }
                    form(action = "/equipe/membres/${account.id}/retrait", method = FormMethod.post) {
                        csrfField(auth)
                        reasonField("bo-remove-reason", required = false)
                        button(type = ButtonType.submit, classes = "bo-button-danger") { icon("x"); +BackOfficeTexts.MEMBER_REMOVE_BUTTON }
                    }
                }
            }
        }
    }
}

private fun FlowContent.reasonField(fieldId: String, required: Boolean) {
    label {
        htmlFor = fieldId
        +"${BackOfficeTexts.REASON_LABEL} (${if (required) BackOfficeTexts.REASON_REQUIRED_HINT else BackOfficeTexts.REASON_OPTIONAL_HINT})"
    }
    input(type = InputType.text, name = "motif") {
        id = fieldId
        maxLength = AuditEntry.MAX_REASON_LENGTH.toString()
        attributes["aria-describedby"] = "$fieldId-hint"
        if (required) this.required = true
    }
    p(classes = "bo-hint") {
        id = "$fieldId-hint"
        +BackOfficeTexts.REASON_PERMANENT_HINT
    }
}

// Roles and permissions (D-257) -------------------------------------------------------------------------

/** The roles in the order of the page: from the plain moderator to the super administrator. */
internal val ROLES_BY_REACH: List<TeamRole> = TeamRole.entries.sortedBy {
    when (it) {
        TeamRole.SUPER_ADMIN -> 2
        TeamRole.ADMIN -> 1
        else -> 0
    }
}

/** Whether a member holding only [role] (with a backup key) has [permission]: the same rule as the base. */
private fun holds(role: TeamRole, permission: String): Boolean = TeamActor.of(UUID(0, 0), "", setOf(role), 2).has(permission)

/**
 * « Rôles et permissions », read-only: a card per role, then the matrix roles × permissions, both computed
 * from [TeamRole] and [Permissions]. [queueTitles] gives, for the view permission of each plugged queue,
 * the title its pole chose (a queue plugged later appears without touching this page).
 */
fun HTML.rolesPage(auth: Authenticated, queueTitles: Map<String, String>, notice: Notice? = null) {
    val permissions = (TeamRole.entries.flatMap { it.permissions } + Permissions.TEAM_MANAGE_ADMINS + queueTitles.keys).distinct()
    val byGroup = permissions.groupBy(BackOfficeTexts::permissionGroup)
    fun label(permission: String) = BackOfficeTexts.permission(permission, queueTitles[permission])
    backOfficeLayout(BackOfficeTexts.ROLES_TITLE, auth, current = ROLES_PATH, notice = notice) {
        h1 { +BackOfficeTexts.ROLES_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.ROLES_LEAD }
        h2 { +BackOfficeTexts.ROLES_CARDS_TITLE }
        ul(classes = "bo-role-cards") {
            ROLES_BY_REACH.forEach { role ->
                val held = permissions.filter { holds(role, it) }
                li {
                    div(classes = "bo-card") {
                        h3 {
                            icon(if (role.isAdministration) "shield-check" else "user")
                            +role.label
                            if (role in auth.actor.roles) badge(BackOfficeTexts.ROLES_YOURS, "success")
                        }
                        p { +BackOfficeTexts.roleDescription(role) }
                        p(classes = "bo-hint") { +(if (role.isAdministration) BackOfficeTexts.ROLES_GRANTED_BY_SUPER else BackOfficeTexts.ROLES_GRANTED_BY_ADMINS) }
                        details {
                            summary { +"${BackOfficeTexts.ROLES_DETAILS} (${held.size} ${BackOfficeTexts.ROLES_COUNT})" }
                            ul { held.forEach { permission -> li { +label(permission) } } }
                        }
                    }
                }
            }
        }
        section {
            attributes["aria-labelledby"] = "bo-matrix"
            h2 { id = "bo-matrix"; +BackOfficeTexts.ROLES_MATRIX_TITLE }
            p(classes = "bo-hint") { +BackOfficeTexts.ROLES_MATRIX_HINT }
            div(classes = "bo-table") {
                attributes["tabindex"] = "0"
                attributes["role"] = "region"
                attributes["aria-labelledby"] = "bo-matrix"
                table(classes = "bo-matrix") {
                    thead {
                        tr {
                            th { attributes["scope"] = "col"; +BackOfficeTexts.ROLES_PERMISSION }
                            ROLES_BY_REACH.forEach { role -> th { attributes["scope"] = "col"; +role.label } }
                        }
                    }
                    BackOfficeTexts.PERMISSION_GROUPS.forEach { group ->
                        val rows = byGroup[group].orEmpty()
                        if (rows.isNotEmpty()) {
                            tbody {
                                tr(classes = "bo-matrix-group") {
                                    th {
                                        attributes["scope"] = "colgroup"
                                        attributes["colspan"] = (ROLES_BY_REACH.size + 1).toString()
                                        +group
                                    }
                                }
                                rows.forEach { permission ->
                                    tr {
                                        th { attributes["scope"] = "row"; +label(permission) }
                                        ROLES_BY_REACH.forEach { role ->
                                            td {
                                                if (holds(role, permission)) {
                                                    span(classes = "bo-yes") { icon("circle-check") }
                                                    span(classes = "bo-sr-only") { +BackOfficeTexts.ROLES_YES }
                                                } else {
                                                    span(classes = "bo-sr-only") { +BackOfficeTexts.ROLES_NO }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// Approvals ---------------------------------------------------------------------------------------------

fun HTML.approvalsPage(auth: Authenticated, approvals: List<PendingApproval>, pseudonyms: Map<UUID, String>, notice: Notice?) {
    backOfficeLayout(BackOfficeTexts.APPROVALS_TITLE, auth, current = "/validations", notice = notice) {
        h1 { +BackOfficeTexts.APPROVALS_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.APPROVALS_INTRO }
        section {
            if (approvals.isEmpty()) emptyState(BackOfficeTexts.APPROVALS_EMPTY)
            ul(classes = "bo-list") {
                approvals.forEach { approval ->
                    li {
                        h2(classes = "bo-item-title") { +describe(approval, pseudonyms) }
                        p(classes = "bo-meta") {
                            span {
                                +"${BackOfficeTexts.APPROVAL_REQUESTED_BY} ${pseudonyms[approval.requestedBy] ?: BackOfficeTexts.ACTOR_UNKNOWN} ${BackOfficeTexts.APPROVAL_ON} "
                                dateTime(approval.requestedAt)
                            }
                            span {
                                +"${BackOfficeTexts.APPROVAL_EXPIRES} "
                                dateTime(approval.expiresAt)
                            }
                        }
                        val reasonLabel = if (approval.action == BackOffice.ACTION_REQUISITION) BackOfficeTexts.REQUISITION_REFERENCE_SHORT else BackOfficeTexts.REASON_LABEL
                        approval.reason?.let { reason -> p { +"$reasonLabel : $reason" } }
                        if (approval.requestedBy == auth.actor.accountId) {
                            p(classes = "bo-hint") { +BackOfficeTexts.APPROVAL_YOURS }
                            form(action = "/validations/${approval.id}/annulation", method = FormMethod.post) {
                                csrfField(auth)
                                button(type = ButtonType.submit, classes = "bo-button-secondary") { +BackOfficeTexts.APPROVAL_CANCEL }
                            }
                        } else {
                            form(action = "/validations/${approval.id}/accord", method = FormMethod.post, classes = "bo-inline") {
                                csrfField(auth)
                                button(type = ButtonType.submit, classes = "bo-button") { icon("circle-check"); +BackOfficeTexts.APPROVAL_APPROVE }
                            }
                            form(action = "/validations/${approval.id}/refus", method = FormMethod.post, classes = "bo-inline") {
                                csrfField(auth)
                                reasonField("bo-refuse-${approval.id}", required = false)
                                button(type = ButtonType.submit, classes = "bo-button-secondary bo-button-quiet-danger") { +BackOfficeTexts.APPROVAL_REFUSE }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun describe(approval: PendingApproval, pseudonyms: Map<UUID, String>): String {
    fun account(id: String?): String = id?.let { runCatching { UUID.fromString(it) }.getOrNull() }?.let(pseudonyms::get) ?: BackOfficeTexts.ACTOR_UNKNOWN
    val role = approval.payload["role"]?.let(TeamRole::fromId)?.label ?: approval.payload["role"].orEmpty()
    return when (approval.action) {
        BackOffice.ACTION_GRANT -> "${BackOfficeTexts.APPROVAL_GRANT} « $role » ${BackOfficeTexts.APPROVAL_TO} ${account(approval.targetId)}"
        BackOffice.ACTION_REVOKE -> "${BackOfficeTexts.APPROVAL_REVOKE} « $role » ${BackOfficeTexts.APPROVAL_TO} ${account(approval.payload["account"])}"
        BackOffice.ACTION_REMOVE -> "${BackOfficeTexts.APPROVAL_REMOVE} : ${account(approval.targetId)}"
        BackOffice.ACTION_REINSTATE -> "${BackOfficeTexts.APPROVAL_REINSTATE} : ${account(approval.targetId)}"
        BackOffice.ACTION_REQUISITION -> "${BackOfficeTexts.APPROVAL_REQUISITION} (${describeSearch(RequisitionSearch.of(approval.payload))})"
        else -> "${BackOfficeTexts.APPROVAL_QUEUE} ${approval.payload["queue"].orEmpty()} : ${approval.payload["action"].orEmpty()} (${approval.payload["item"].orEmpty()})"
    }
}

/** The search of a requisition in words: key, content, period (Paris days, end included). */
private fun describeSearch(search: RequisitionSearch?): String {
    if (search == null) return BackOfficeTexts.REQUISITION_SEARCH_GONE
    val day = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH)
    return listOfNotNull(
        search.pubkey?.let { "${BackOfficeTexts.REQUISITION_KEY_SHORT} $it" },
        search.eventId?.let { "${BackOfficeTexts.REQUISITION_EVENT_SHORT} $it" },
        "${BackOfficeTexts.REQUISITION_PERIOD_FROM} ${day.format(search.from.atZone(BO_ZONE))} ${BackOfficeTexts.REQUISITION_PERIOD_UNTIL} " +
            day.format(search.until.minusSeconds(1).atZone(BO_ZONE)),
    ).joinToString(", ")
}

// Judicial requisitions (legal register, D-077) ---------------------------------------------------------

/**
 * The requisitions of the last 30 days and the form of a new one (`legal.requisition`). The answer of an
 * approved requisition is offered to the person who asked and to the one who approved, once.
 */
fun HTML.requisitionsPage(auth: Authenticated, requisitions: List<PendingApproval>, pseudonyms: Map<UUID, String>, now: Instant, notice: Notice?) {
    fun who(id: UUID?): String = id?.let(pseudonyms::get) ?: BackOfficeTexts.ACTOR_UNKNOWN
    backOfficeLayout(BackOfficeTexts.REQUISITIONS_TITLE, auth, current = "/requisitions", notice = notice) {
        h1 { +BackOfficeTexts.REQUISITIONS_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.REQUISITIONS_INTRO }
        div(classes = "bo-notice bo-notice-info") { +BackOfficeTexts.REQUISITIONS_CONTENT }
        section {
            attributes["aria-labelledby"] = "bo-requisitions-ready"
            h2 { id = "bo-requisitions-ready"; +BackOfficeTexts.REQUISITIONS_READY }
            p(classes = "bo-hint") { +BackOfficeTexts.REQUISITIONS_READY_TEXT }
            val ready = requisitions.filter { LegalRequisitions.mayDownload(it, auth.actor.accountId, now) }
            if (ready.isEmpty()) p { +BackOfficeTexts.REQUISITIONS_READY_NONE }
            ul(classes = "bo-list") {
                ready.forEach { requisition ->
                    li {
                        h3(classes = "bo-item-title") { +"${BackOfficeTexts.REQUISITION_REFERENCE_SHORT} : ${requisition.reason.orEmpty()}" }
                        p { +"${BackOfficeTexts.REQUISITION_SEARCH} : ${describeSearch(RequisitionSearch.of(requisition.payload))}" }
                        p(classes = "bo-meta") {
                            span {
                                +"${BackOfficeTexts.APPROVAL_REQUESTED_BY} ${who(requisition.requestedBy)}, ${BackOfficeTexts.REQUISITION_APPROVED_BY} ${who(requisition.decidedBy)} ${BackOfficeTexts.APPROVAL_ON} "
                                requisition.decidedAt?.let { dateTime(it) }
                            }
                        }
                        form(action = "/requisitions/${requisition.id}/reponse", method = FormMethod.post) {
                            csrfField(auth)
                            p(classes = "bo-hint") { +BackOfficeTexts.SENSITIVE_HINT }
                            button(type = ButtonType.submit, classes = "bo-button") { +BackOfficeTexts.REQUISITION_DOWNLOAD }
                        }
                    }
                }
            }
        }
        section {
            attributes["aria-labelledby"] = "bo-requisition-new"
            h2 { id = "bo-requisition-new"; +BackOfficeTexts.REQUISITIONS_FORM_TITLE }
            form(action = "/requisitions", method = FormMethod.post) {
                csrfField(auth)
                div(classes = "bo-field") {
                    label { htmlFor = "bo-requisition-reference"; +BackOfficeTexts.REQUISITION_REFERENCE }
                    input(type = InputType.text, name = "reference") {
                        id = "bo-requisition-reference"
                        required = true
                        maxLength = AuditEntry.MAX_REASON_LENGTH.toString()
                        attributes["aria-describedby"] = "bo-requisition-reference-hint"
                        attributes["autocomplete"] = "off"
                    }
                    p(classes = "bo-hint") { id = "bo-requisition-reference-hint"; +BackOfficeTexts.REQUISITION_REFERENCE_HINT }
                }
                fieldSet {
                    legend { +BackOfficeTexts.REQUISITION_SEARCH }
                    p(classes = "bo-hint") { id = "bo-requisition-search-hint"; +BackOfficeTexts.REQUISITION_SEARCH_HINT }
                    requisitionField("bo-requisition-key", "cle", BackOfficeTexts.REQUISITION_KEY, InputType.text, required = false)
                    requisitionField("bo-requisition-event", "evenement", BackOfficeTexts.REQUISITION_EVENT, InputType.text, required = false)
                    requisitionField("bo-requisition-from", "du", BackOfficeTexts.REQUISITION_FROM, InputType.date, required = true)
                    requisitionField("bo-requisition-until", "au", BackOfficeTexts.REQUISITION_UNTIL, InputType.date, required = true)
                }
                p(classes = "bo-hint") { +BackOfficeTexts.REQUISITION_TWO_PERSON }
                button(type = ButtonType.submit, classes = "bo-button") { +BackOfficeTexts.REQUISITION_SUBMIT }
            }
        }
        section {
            attributes["aria-labelledby"] = "bo-requisitions-history"
            h2 { id = "bo-requisitions-history"; +BackOfficeTexts.REQUISITIONS_HISTORY }
            if (requisitions.isEmpty()) emptyState(BackOfficeTexts.REQUISITIONS_NONE, "landmark")
            ul(classes = "bo-list") {
                requisitions.forEach { requisition ->
                    li {
                        h3(classes = "bo-item-title") { +"${BackOfficeTexts.REQUISITION_REFERENCE_SHORT} : ${requisition.reason.orEmpty()}" }
                        dl(classes = "bo-facts") {
                            dt { +BackOfficeTexts.REQUISITION_STATE }
                            dd {
                                +BackOfficeTexts.requisitionState(LegalRequisitions.state(requisition, now))
                                val operations = requisition.payload["operations"]
                                val found = requisition.payload["pseudonyms"]
                                if (operations != null && found != null) +" ($operations, $found ${BackOfficeTexts.REQUISITION_ANSWERED_ROWS})"
                            }
                            dt { +BackOfficeTexts.REQUISITION_SEARCH }
                            dd { +describeSearch(RequisitionSearch.of(requisition.payload)) }
                            dt { +BackOfficeTexts.APPROVAL_REQUESTED_BY }
                            dd {
                                +"${who(requisition.requestedBy)} ${BackOfficeTexts.APPROVAL_ON} "
                                dateTime(requisition.requestedAt)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun FlowContent.requisitionField(fieldId: String, name: String, text: String, type: InputType, required: Boolean) {
    div(classes = "bo-field") {
        label { htmlFor = fieldId; +text }
        input(type = type, name = name) {
            id = fieldId
            maxLength = "100"
            if (required) this.required = true
            attributes["aria-describedby"] = "bo-requisition-search-hint"
            attributes["autocomplete"] = "off"
            attributes["spellcheck"] = "false"
        }
    }
}

// Journal -----------------------------------------------------------------------------------------------

/** The filters of the journal as typed (kept to fill the form again and build the links). */
data class JournalForm(
    val from: String = "",
    val until: String = "",
    val account: String = "",
    val action: String = "",
    val target: String = "",
) {
    val isEmpty: Boolean get() = listOf(from, until, account, action, target).all { it.isEmpty() }

    fun query(beforeSeq: Long? = null): String {
        val parts = listOf("du" to from, "au" to until, "compte" to account, "action" to action, "objet" to target)
            .filter { it.second.isNotEmpty() }
            .map { (key, value) -> key + "=" + java.net.URLEncoder.encode(value, Charsets.UTF_8) } +
            listOfNotNull(beforeSeq?.let { "avant=$it" })
        return if (parts.isEmpty()) "" else "?" + parts.joinToString("&")
    }
}

fun HTML.journalPage(auth: Authenticated, records: List<AuditRecord>, form: JournalForm, chain: AuditChain.Check, head: AuditHead?, notice: Notice?, olderThan: Long?) {
    backOfficeLayout(BackOfficeTexts.JOURNAL_TITLE, auth, current = "/journal", notice = notice) {
        h1 { +BackOfficeTexts.JOURNAL_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.JOURNAL_INTRO }
        section {
            attributes["aria-labelledby"] = "bo-journal-integrity"
            h2 { id = "bo-journal-integrity"; +BackOfficeTexts.JOURNAL_INTEGRITY }
            when (chain) {
                is AuditChain.Check.Intact -> p(classes = "bo-notice") {
                    attributes["role"] = "status"
                    +"${BackOfficeTexts.JOURNAL_CHAIN_OK} (${chain.lines} ${BackOfficeTexts.JOURNAL_LINES})."
                }
                is AuditChain.Check.Broken -> p(classes = "bo-notice bo-notice-error") {
                    attributes["role"] = "alert"
                    +"${BackOfficeTexts.JOURNAL_CHAIN_BROKEN} ${chain.seq} (${chain.problem})."
                }
                is AuditChain.Check.Truncated -> p(classes = "bo-notice bo-notice-error") {
                    attributes["role"] = "alert"
                    +"${BackOfficeTexts.JOURNAL_TRUNCATED} ${chain.found}, ${BackOfficeTexts.JOURNAL_TRUNCATED_EXPECTED} ${chain.expected}."
                }
            }
            head?.let { last ->
                p(classes = "bo-hint") {
                    +"${BackOfficeTexts.JOURNAL_HEAD} ${last.seq}, ${BackOfficeTexts.JOURNAL_HEAD_HASH} "
                    code { +last.hash }
                    +" ("
                    dateTime(last.recordedAt)
                    +")."
                }
            }
        }
        section {
            attributes["aria-labelledby"] = "bo-journal-filters"
            h2 { id = "bo-journal-filters"; +BackOfficeTexts.JOURNAL_FILTERS }
            form(action = "/journal", method = FormMethod.get, classes = "bo-filters") {
                attributes["role"] = "search"
                filterField("bo-from", "du", BackOfficeTexts.JOURNAL_FROM, form.from, InputType.date)
                filterField("bo-until", "au", BackOfficeTexts.JOURNAL_UNTIL, form.until, InputType.date)
                filterField("bo-action", "action", BackOfficeTexts.JOURNAL_ACTION, form.action, InputType.text)
                filterField("bo-account", "compte", BackOfficeTexts.JOURNAL_ACCOUNT, form.account, InputType.text)
                filterField("bo-target", "objet", BackOfficeTexts.JOURNAL_OBJECT, form.target, InputType.text)
                div(classes = "bo-filters-actions") {
                    button(type = ButtonType.submit, classes = "bo-button") { icon("search"); +BackOfficeTexts.JOURNAL_FILTER_BUTTON }
                    if (!form.isEmpty) a(href = "/journal") { +BackOfficeTexts.JOURNAL_FILTER_RESET }
                    a(href = "/journal.json" + form.query()) { +BackOfficeTexts.JOURNAL_EXPORT }
                }
            }
        }
        section {
            if (records.isEmpty()) {
                emptyState(BackOfficeTexts.JOURNAL_EMPTY, "scroll-text")
            } else {
                div(classes = "bo-table") {
                    table {
                        caption(classes = "bo-sr-only") { +BackOfficeTexts.JOURNAL_TITLE }
                        thead {
                            tr {
                                listOf(
                                    BackOfficeTexts.JOURNAL_NUMBER, BackOfficeTexts.JOURNAL_DATE, BackOfficeTexts.JOURNAL_WHO, BackOfficeTexts.JOURNAL_WHAT,
                                    BackOfficeTexts.JOURNAL_TARGET, BackOfficeTexts.JOURNAL_REASON, BackOfficeTexts.JOURNAL_DETAILS,
                                ).forEach { heading -> th { attributes["scope"] = "col"; +heading } }
                            }
                        }
                        tbody {
                            records.forEach { record ->
                                tr {
                                    th { attributes["scope"] = "row"; +record.seq.toString() }
                                    td { shortDateTime(record.recordedAt) }
                                    td { +record.actorLabel }
                                    td {
                                        BackOfficeTexts.action(record.action)?.let { strong { +it } }
                                        code(classes = "bo-action-code") { +record.action }
                                    }
                                    td { record.targetType?.let { +"$it " }; record.targetId?.let { code { +it } } }
                                    td { record.reason?.let { +it } }
                                    td { +record.details.entries.joinToString(", ") { "${it.key} = ${it.value}" } }
                                }
                            }
                        }
                    }
                }
            }
            olderThan?.let { before -> p { a(href = "/journal" + form.query(before), classes = "bo-button-secondary") { +BackOfficeTexts.JOURNAL_OLDER } } }
        }
    }
}

private fun FlowContent.filterField(fieldId: String, name: String, text: String, current: String, type: InputType) {
    div(classes = "bo-field") {
        label { htmlFor = fieldId; +text }
        input(type = type, name = name) {
            id = fieldId
            value = current
            maxLength = "100"
            attributes["autocomplete"] = "off"
        }
    }
}

// Keys --------------------------------------------------------------------------------------------------

fun HTML.keysPage(auth: Authenticated, keys: List<KeyInfo>, notice: Notice?) {
    backOfficeLayout(BackOfficeTexts.KEYS_TITLE, auth, current = "/cles", notice = notice, script = true) {
        h1 { +BackOfficeTexts.KEYS_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.KEYS_INTRO }
        if (keys.size < 2) div(classes = "bo-notice bo-notice-warning") { +BackOfficeTexts.BACKUP_KEY_MISSING }
        section {
            attributes["aria-labelledby"] = "bo-my-keys"
            h2 { id = "bo-my-keys"; +BackOfficeTexts.KEYS_LIST_TITLE }
            ul(classes = "bo-list") {
                keys.forEach { key ->
                    li {
                        p {
                            icon("key-round")
                            +" "
                            strong { +key.name }
                        }
                        p(classes = "bo-meta") {
                            span {
                                +"${BackOfficeTexts.KEYS_CREATED} "
                                dateTime(key.createdAt)
                            }
                            span { key.lastUsedAt?.let { used -> +"${BackOfficeTexts.KEYS_USED} "; dateTime(used) } ?: +BackOfficeTexts.KEYS_NEVER_USED }
                        }
                        fingerprint(key)
                        if (keys.size > 1) {
                            form(action = "/cles/${key.id}/suppression", method = FormMethod.post) {
                                csrfField(auth)
                                button(type = ButtonType.submit, classes = "bo-button-secondary bo-button-quiet-danger") { +BackOfficeTexts.KEYS_DELETE }
                            }
                        }
                    }
                }
            }
            p(classes = "bo-hint") { +BackOfficeTexts.KEYS_FINGERPRINT_HINT }
        }
        section {
            attributes["aria-labelledby"] = "bo-add-key"
            h2 { id = "bo-add-key"; +BackOfficeTexts.KEYS_ADD_TITLE }
            label { htmlFor = "ppf-new-key-name"; +BackOfficeTexts.KEYS_ADD_NAME }
            input(type = InputType.text, name = "name") {
                id = "ppf-new-key-name"
                maxLength = KeyNames.MAX_LENGTH.toString()
                value = BackOfficeTexts.DEFAULT_BACKUP_KEY_NAME
                attributes["autocomplete"] = "off"
            }
            p(classes = "bo-hint") { +BackOfficeTexts.SENSITIVE_HINT }
            ceremonyButton("add-key", BackOfficeTexts.KEYS_ADD_BUTTON, "ppf-add-key-status", mapOf("csrf" to auth.csrf, "name-field" to "ppf-new-key-name"))
        }
        section(classes = "bo-danger") {
            attributes["aria-labelledby"] = "bo-self-cut"
            h2 { id = "bo-self-cut"; +BackOfficeTexts.KEYS_SELF_CUT_TITLE }
            p { +BackOfficeTexts.KEYS_SELF_CUT_TEXT }
            form(action = "/coupure", method = FormMethod.post) {
                csrfField(auth)
                button(type = ButtonType.submit, classes = "bo-button-danger") { icon("ban"); +BackOfficeTexts.KEYS_SELF_CUT_BUTTON }
            }
        }
    }
}

/**
 * The short fingerprint of a passkey ([org.politisationpopulairefrancaise.core.platform.PasskeyFingerprint]),
 * the one the owner's phone shows before signing the team list (D-141).
 */
private fun FlowContent.fingerprint(key: KeyInfo) {
    p(classes = "bo-fingerprint") {
        +"${BackOfficeTexts.KEYS_FINGERPRINT} : "
        code { +(key.fingerprint ?: BackOfficeTexts.KEYS_FINGERPRINT_UNKNOWN) }
    }
}

// Validation sessions -----------------------------------------------------------------------------------

fun HTML.sessionsPage(auth: Authenticated, own: ValidationSession?, open: List<ValidationSession>, pseudonyms: Map<UUID, String>, notice: Notice?) {
    backOfficeLayout(BackOfficeTexts.SESSIONS_TITLE, auth, current = "/seances", notice = notice) {
        h1 { +BackOfficeTexts.SESSIONS_TITLE }
        p(classes = "bo-lead") { +BackOfficeTexts.SESSIONS_INTRO }
        if (TeamRole.VALIDATOR in auth.actor.roles) {
            section {
                if (own != null) {
                    h2 { +BackOfficeTexts.SESSIONS_CURRENT }
                    sessionFacts(own)
                    form(action = "/seances/${own.id}/fermeture", method = FormMethod.post) {
                        csrfField(auth)
                        button(type = ButtonType.submit, classes = "bo-button-secondary") { +BackOfficeTexts.SESSIONS_CLOSE }
                    }
                } else if (auth.actor.has(Permissions.VALIDATION_SESSION_OPEN)) {
                    h2 { +BackOfficeTexts.SESSIONS_OPEN_TITLE }
                    form(action = "/seances", method = FormMethod.post) {
                        csrfField(auth)
                        label { htmlFor = "bo-session-key"; +BackOfficeTexts.SESSIONS_KEY }
                        input(type = InputType.text, name = "cle") {
                            id = "bo-session-key"
                            required = true
                            maxLength = "100"
                            attributes["autocomplete"] = "off"
                            attributes["spellcheck"] = "false"
                        }
                        label { htmlFor = "bo-session-max"; +BackOfficeTexts.SESSIONS_MAX }
                        input(type = InputType.number, name = "plafond") {
                            id = "bo-session-max"
                            min = "1"
                            max = ValidationSessions.MAX_VALIDATIONS.toString()
                            value = ValidationSessions.MAX_VALIDATIONS.toString()
                        }
                        label { htmlFor = "bo-session-hours"; +BackOfficeTexts.SESSIONS_HOURS }
                        input(type = InputType.number, name = "heures") {
                            id = "bo-session-hours"
                            min = "1"
                            max = ValidationSessions.MAX_DURATION.inWholeHours.toString()
                            value = ValidationSessions.DEFAULT_DURATION.inWholeHours.toString()
                        }
                        p(classes = "bo-hint") { +BackOfficeTexts.SENSITIVE_HINT }
                        button(type = ButtonType.submit, classes = "bo-button") { +BackOfficeTexts.SESSIONS_OPEN_BUTTON }
                    }
                }
            }
        }
        if (auth.actor.has(Permissions.TEAM_REVOKE)) {
            section {
                attributes["aria-labelledby"] = "bo-all-sessions"
                h2 { id = "bo-all-sessions"; +BackOfficeTexts.SESSIONS_ALL }
                if (open.isEmpty()) emptyState(BackOfficeTexts.SESSIONS_NONE, "vote")
                ul(classes = "bo-list") {
                    open.forEach { session ->
                        li {
                            h3 { +(pseudonyms[session.accountId] ?: BackOfficeTexts.ACTOR_UNKNOWN) }
                            sessionFacts(session)
                            form(action = "/seances/${session.id}/revocation", method = FormMethod.post) {
                                csrfField(auth)
                                reasonField("bo-session-revoke-${session.id}", required = false)
                                button(type = ButtonType.submit, classes = "bo-button-danger") { +BackOfficeTexts.SESSIONS_REVOKE }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun FlowContent.sessionFacts(session: ValidationSession) {
    dl(classes = "bo-facts") {
        dt { +BackOfficeTexts.SESSIONS_WEEK }
        dd { +session.week }
        dt { +BackOfficeTexts.SESSIONS_COUNT }
        dd { +"${session.validations} / ${session.maxValidations}" }
        dt { +BackOfficeTexts.SESSIONS_UNTIL }
        dd { dateTime(session.expiresAt) }
    }
}
