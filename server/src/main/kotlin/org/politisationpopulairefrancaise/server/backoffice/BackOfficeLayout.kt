package org.politisationpopulairefrancaise.server.backoffice

import kotlinx.html.ButtonType
import kotlinx.html.FlowContent
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.InputType
import kotlinx.html.MAIN
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.form
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.nav
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.time
import kotlinx.html.title
import kotlinx.html.ul
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** A message shown at the top of a page after an action; [error] makes it an alert. */
data class Notice(val text: String, val error: Boolean = false)

/** One step of the breadcrumb above the title of a page. */
data class Crumb(val label: String, val href: String)

internal val BO_ZONE: ZoneId = ZoneId.of("Europe/Paris")
private val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH 'h' mm", Locale.FRENCH)
private val SHORT_DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH 'h' mm", Locale.FRENCH)
private val MACHINE: DateTimeFormatter = DateTimeFormatter.ISO_OFFSET_DATE_TIME

/** The permissions that open the team page. */
val TEAM_PERMISSIONS: List<String> = listOf(Permissions.TEAM_INVITE, Permissions.TEAM_GRANT, Permissions.TEAM_REVOKE, Permissions.TEAM_MANAGE_ADMINS)

/** The page of the roles and permissions, open to every member (it only describes the fixed roles). */
const val ROLES_PATH: String = "/equipe/roles"

/** The form of an invitation. */
const val INVITE_PATH: String = "/equipe/inviter"

/**
 * Common layout of the back-office pages (D-255): French, landmarks, skip link, self-hosted stylesheet; a
 * header with the member and the sign-out, a side navigation by groups (a menu folded behind a checkbox on
 * a phone, no JavaScript), the breadcrumb, then the page. The one script only on the pages of a key
 * ceremony ([script]). Never indexed. A page without member (sign-in, invitation) has no navigation.
 */
fun HTML.backOfficeLayout(
    pageTitle: String,
    auth: Authenticated?,
    current: String? = null,
    notice: Notice? = null,
    script: Boolean = false,
    crumbs: List<Crumb> = emptyList(),
    content: MAIN.() -> Unit,
) {
    lang = "fr"
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        meta(name = "color-scheme", content = "light dark")
        meta(name = "robots", content = "noindex, nofollow")
        title { +"$pageTitle | ${BackOfficeTexts.SITE_NAME}" }
        link(rel = "stylesheet", href = "/static/equipe.css")
        if (script) script(src = "/static/equipe.js") { attributes["defer"] = "defer" }
    }
    body(classes = if (auth == null) "bo-guest" else "bo-member") {
        a(href = "#contenu", classes = "skip-link") { +BackOfficeTexts.SKIP_LINK }
        header(classes = "bo-header") {
            a(href = "/", classes = "bo-title") {
                span(classes = "bo-mark") { attributes["aria-hidden"] = "true"; +BackOfficeTexts.MARK }
                span(classes = "bo-title-text") { +BackOfficeTexts.SITE_NAME }
            }
            if (auth != null) memberCorner(auth)
        }
        if (auth == null) {
            mainContent(null, pageTitle, current, notice, crumbs, content)
        } else {
            div(classes = "bo-shell") {
                div(classes = "bo-sidebar") { navigation(auth, current) }
                mainContent(auth, pageTitle, current, notice, crumbs, content)
            }
        }
        footer(classes = "bo-footer") {
            p { +BackOfficeTexts.FOOTER_PRIVACY }
            p { +BackOfficeTexts.FOOTER_JOURNAL }
        }
    }
}

private fun FlowContent.mainContent(auth: Authenticated?, pageTitle: String, current: String?, notice: Notice?, crumbs: List<Crumb>, content: MAIN.() -> Unit) {
    main {
        id = "contenu"
        attributes["tabindex"] = "-1"
        if (auth != null && current != "/") breadcrumb(crumbs, pageTitle)
        notice?.let { shown ->
            div(classes = if (shown.error) "bo-notice bo-notice-error" else "bo-notice") {
                attributes["role"] = if (shown.error) "alert" else "status"
                +shown.text
            }
        }
        content()
    }
}

/** The pseudonym, the main role and the sign-out, at the right of the header. */
private fun FlowContent.memberCorner(auth: Authenticated) {
    val roles = auth.actor.roles.sortedBy { it.ordinal }
    div(classes = "bo-user") {
        div(classes = "bo-user-identity") {
            span(classes = "bo-user-name") { +auth.actor.pseudonym }
            span(classes = "bo-user-role") {
                +when (roles.size) {
                    0 -> BackOfficeTexts.HEADER_NO_ROLE
                    1 -> roles.first().label
                    else -> "${roles.first().label} ${BackOfficeTexts.HEADER_MORE_ROLES} ${roles.size - 1} ${BackOfficeTexts.HEADER_MORE_ROLES_END}"
                }
            }
        }
        form(action = "/deconnexion", method = FormMethod.post, classes = "bo-signout") {
            csrfField(auth)
            button(type = ButtonType.submit, classes = "bo-button-secondary") {
                icon("log-out")
                +BackOfficeTexts.SIGN_OUT
            }
        }
    }
}

private class NavEntry(val href: String, val label: String, val icon: String, val count: Int? = null, val prefix: Boolean = false)

private class NavGroup(val title: String?, val entries: List<NavEntry>)

private fun isEditorial(queue: BackOfficeQueue): Boolean = queue.id.startsWith("editorial.")

private fun isEditorial(section: SectionLink): Boolean =
    section.href.startsWith(sectionPath("editorial.")) || section.href == sectionPath("verifications")

/** « Mon application » (D-258) is about the member's own account, not about moderation. */
private fun isOwnAccount(section: SectionLink): Boolean = section.href == sectionPath(TeamAppLinkSection.ID)

/** The entries of the navigation [auth] may open, by groups; a group without entry is left out. */
private fun navGroups(auth: Authenticated): List<NavGroup> {
    val actor = auth.actor
    fun queueEntry(count: QueueCount): NavEntry {
        val icon = if (count.queue.id == BackOffice.REPORTS_QUEUE || count.queue.id == "appeals") "flag" else if (isEditorial(count.queue)) "newspaper" else "inbox"
        return NavEntry(queuePath(count.queue.id), count.queue.title, icon, count.pending)
    }
    val moderation = buildList {
        auth.nav.queues.filterNot { isEditorial(it.queue) }.forEach { add(queueEntry(it)) }
        add(NavEntry("/validations", BackOfficeTexts.NAV_APPROVALS, "list-checks", auth.nav.approvals))
        auth.sections.filterNot { isEditorial(it) || isOwnAccount(it) }.forEach { add(NavEntry(it.href, it.title, "messages-square", prefix = true)) }
        if (actor.has(Permissions.VALIDATION_SESSION_OPEN) || actor.has(Permissions.TEAM_REVOKE) || TeamRole.VALIDATOR in actor.roles) {
            add(NavEntry("/seances", BackOfficeTexts.NAV_SESSIONS, "vote"))
        }
    }
    val editorial = buildList {
        auth.sections.filter(::isEditorial).forEach { add(NavEntry(it.href, it.title, "pencil", prefix = true)) }
        auth.nav.queues.filter { isEditorial(it.queue) }.forEach { add(queueEntry(it)) }
    }
    val team = buildList {
        if (TEAM_PERMISSIONS.any(actor::has)) add(NavEntry("/equipe", BackOfficeTexts.NAV_TEAM, "users-round"))
        add(NavEntry(ROLES_PATH, BackOfficeTexts.NAV_ROLES, "shield-check"))
    }
    val security = buildList {
        if (actor.has(Permissions.AUDIT_READ)) add(NavEntry("/journal", BackOfficeTexts.NAV_JOURNAL, "scroll-text"))
        if (actor.has(Permissions.LEGAL_REQUISITION)) add(NavEntry("/requisitions", BackOfficeTexts.NAV_REQUISITIONS, "landmark"))
        if (actor.has(Permissions.PLATFORM_KEYS)) add(NavEntry(BackOffice.PLATFORM_PATH, BackOfficeTexts.NAV_PLATFORM_KEYS, "lock"))
    }
    val account = buildList {
        add(NavEntry("/cles", BackOfficeTexts.NAV_KEYS, "key-round"))
        auth.sections.filter(::isOwnAccount).forEach { add(NavEntry(it.href, it.title, "circle-user-round", prefix = true)) }
    }
    return listOf(
        NavGroup(null, listOf(NavEntry("/", BackOfficeTexts.NAV_DASHBOARD, "house"))),
        NavGroup(BackOfficeTexts.NAV_GROUP_MODERATION, moderation),
        NavGroup(BackOfficeTexts.NAV_GROUP_EDITORIAL, editorial),
        NavGroup(BackOfficeTexts.NAV_GROUP_TEAM, team),
        NavGroup(BackOfficeTexts.NAV_GROUP_SECURITY, security),
        NavGroup(BackOfficeTexts.NAV_GROUP_ACCOUNT, account),
    ).filter { it.entries.isNotEmpty() }
}

/**
 * The side navigation. On a phone it is folded behind a checkbox and its label (« Menu »): it opens
 * without JavaScript, by touch or with the space bar; on a computer it is always shown.
 */
private fun FlowContent.navigation(auth: Authenticated, current: String?) {
    input(type = InputType.checkBox, classes = "bo-menu-toggle") {
        id = "bo-menu-toggle"
        attributes["aria-controls"] = "bo-nav"
    }
    label(classes = "bo-menu-button") {
        htmlFor = "bo-menu-toggle"
        icon("menu")
        +BackOfficeTexts.NAV_MENU
    }
    nav(classes = "bo-nav") {
        id = "bo-nav"
        attributes["aria-label"] = BackOfficeTexts.NAV_LABEL
        navGroups(auth).forEachIndexed { index, group ->
            val headingId = "bo-nav-group-$index"
            group.title?.let { title -> p(classes = "bo-nav-heading") { id = headingId; +title } }
            ul {
                if (group.title != null) attributes["aria-labelledby"] = headingId
                group.entries.forEach { entry ->
                    li {
                        // The address first, then the mark of the current page: nothing else on the link itself.
                        a(href = entry.href) {
                            if (entry.href == current || (entry.prefix && current?.startsWith(entry.href + "/") == true)) attributes["aria-current"] = "page"
                            icon(entry.icon)
                            span(classes = "bo-nav-label") { +entry.label }
                            entry.count?.takeIf { it > 0 }?.let { count -> pendingCount(count) }
                        }
                    }
                }
            }
        }
    }
}

/** A count of waiting items beside a label; the words « en attente » are read by a screen reader only. */
internal fun FlowContent.pendingCount(count: Int) {
    span(classes = "bo-count") {
        +count.toString()
        span(classes = "bo-sr-only") { +" ${BackOfficeTexts.NAV_PENDING}" }
    }
}

private fun FlowContent.breadcrumb(crumbs: List<Crumb>, pageTitle: String) {
    nav(classes = "bo-crumbs") {
        attributes["aria-label"] = BackOfficeTexts.CRUMBS_LABEL
        ol {
            (listOf(Crumb(BackOfficeTexts.NAV_DASHBOARD, "/")) + crumbs).forEach { crumb -> li { a(href = crumb.href) { +crumb.label } } }
            li { span { attributes["aria-current"] = "page"; +pageTitle } }
        }
    }
}

/** A Lucide icon (self-hosted file, drawn by the stylesheet), always decorative: the text beside it says the same. */
fun FlowContent.icon(name: String, large: Boolean = false) {
    span(classes = "bo-icon bo-icon-$name" + if (large) " bo-icon-large" else "") { attributes["aria-hidden"] = "true" }
}

/** A small label of state; [tone] is `danger`, `warning`, `success`, `muted` or null for the brand colour. */
fun FlowContent.badge(text: String, tone: String? = null) {
    span(classes = if (tone == null) "bo-badge" else "bo-badge bo-badge-$tone") { +text }
}

/** A welcoming empty state: an icon and one sentence. */
fun FlowContent.emptyState(text: String, iconName: String = "circle-check") {
    div(classes = "bo-empty") {
        icon(iconName)
        p { +text }
    }
}

fun FlowContent.csrfField(auth: Authenticated) {
    input(type = InputType.hidden, name = Csrf.FIELD) { value = auth.csrf }
}

fun FlowContent.dateTime(instant: Instant) {
    val moment = instant.atZone(BO_ZONE)
    time {
        attributes["datetime"] = MACHINE.format(moment)
        +DATE_TIME.format(moment)
    }
}

fun FlowContent.dateTime(epochSeconds: Long) = dateTime(Instant.ofEpochSecond(epochSeconds))

/** A shorter date for the cells of a table (« 7 nov. 2026, 11 h 00 »). */
fun FlowContent.shortDateTime(instant: Instant) {
    val moment = instant.atZone(BO_ZONE)
    time {
        attributes["datetime"] = MACHINE.format(moment)
        +SHORT_DATE_TIME.format(moment)
    }
}

fun FlowContent.shortDateTime(epochSeconds: Long) = shortDateTime(Instant.ofEpochSecond(epochSeconds))
