package org.politisationpopulairefrancaise.web

import kotlinx.html.FlowContent
import kotlinx.html.HTML
import kotlinx.html.HTMLTag
import kotlinx.html.LI
import kotlinx.html.MAIN
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.details
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.main
import kotlinx.html.meta
import kotlinx.html.nav
import kotlinx.html.p
import kotlinx.html.span
import kotlinx.html.summary
import kotlinx.html.title
import kotlinx.html.ul
import kotlinx.html.unsafe
import org.politisationpopulairefrancaise.core.AppInfo
import io.ktor.server.application.ApplicationCall
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.agir.engagement.Engagement
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.time.CivilDate

/** French labels of the spaces for the web site. */
val spaceLabels: Map<Space, String> = mapOf(
    // « Fil » is the first view of « Ensemble » since D-242; its stable id stays "fil".
    Space.FIL to "Fil",
    Space.EN_DIRECT to "En direct",
    Space.CARTE to "Carte",
    Space.MESSAGES to "Messages",
    Space.REVENDICATIONS to "Revendications",
    Space.VOIR to "Voir",
    Space.COMPRENDRE to "Comprendre",
    Space.AGIR to "Agir",
    Space.DECIDER to "Décider",
    Space.MON_ESPACE to "Mon espace",
    Space.APPELS to "Appels",
    Space.ELECTIONS to "Élections",
)

/** The preview of a shared link: the description, the image (absolute, on the main domain) and its alternative text. */
internal const val SHARE_DESCRIPTION = "S’informer, agir, décider, ensemble. Plateforme citoyenne indépendante, sans lien avec l’État ni le gouvernement."
internal const val SHARE_IMAGE = "https://politisation-populaire-francaise.org/static/og-image-1200x630.png"
internal const val SHARE_IMAGE_ALT = "Logo de Politisation Populaire Française : une Marianne coiffée du bonnet phrygien brandit le drapeau français au milieu d’une foule de citoyens et de musiciens."

/** The disclaimer under the menu of the application, word for word. */
internal const val NAV_DISCLAIMER = "Plateforme citoyenne indépendante, sans lien avec l’État ni le gouvernement."

/**
 * A short fingerprint of the stylesheet and of the icon sprite, added to their addresses (`?v=`): when one of
 * them changes, browsers and service workers fetch the new file at once instead of keeping an old copy under
 * the same address (the cause of the unstyled navigation seen on the staging site on 20 December 2026).
 */
internal val assetVersion: String by lazy {
    val digest = java.security.MessageDigest.getInstance("SHA-256")
    listOf("static/site.css", "static/icons.svg").forEach { path ->
        SiteLayoutAssets::class.java.classLoader.getResourceAsStream(path)?.use { digest.update(it.readBytes()) }
    }
    digest.digest().take(6).joinToString("") { "%02x".format(it) }
}

private object SiteLayoutAssets

/** An icon of the site sprite (the Lucide icons of the application), decorative: the text beside it says what it is. */
internal fun HTMLTag.icon(name: String, classes: String = "icon") {
    unsafe { +"<svg class=\"$classes\" aria-hidden=\"true\" focusable=\"false\"><use href=\"/static/icons.svg?v=$assetVersion#$name\"></use></svg>" }
}

/**
 * What a page that shows data about named persons says in a visible line (decision of the owner, 16 December
 * 2026, D-248: the demonstration is read by the circle of the lawyers before anything is public): who wrote
 * it, the day of the data and where to report an error. Such a page is also kept out of the search engines
 * (`noindex`, here and in the `X-Robots-Tag` header, see [noIndex]).
 */
class PersonDataNotice(
    val dataDate: CivilDate? = null,
    val example: Boolean = false,
    /** False only for a content a person of the team wrote: the line then never says the AI did. */
    val aiWritten: Boolean = true,
) {
    companion object {
        /** The notice of a signed content: its day and its origin, as the content itself declares them. */
        fun of(article: Article): PersonDataNotice =
            PersonDataNotice(CivilDate.fromEpochSeconds(article.event.createdAt), aiWritten = article.origin == ContentOrigin.AI_ASSISTED)
    }
}

/** The line of a page about named persons. */
internal const val PERSON_DATA_LINE: String = "Rédigé par l’IA, en cours de relecture"

/** Where an error is reported: the existing page of the reporting procedure. */
internal const val REPORT_PATH: String = "/signaler"

/** The value of the `robots` meta and of the `X-Robots-Tag` header of the pages about named persons. */
const val NO_INDEX: String = "noindex, nofollow"

/** Keeps the answer of this call out of the search engines; the page itself carries the same `robots` meta. */
fun ApplicationCall.noIndex() {
    response.headers.append("X-Robots-Tag", NO_INDEX)
}

private fun daysToElection(): Long =
    Engagement.PRESIDENTIAL_FIRST_ROUND.date.toEpochDays() -
        java.time.LocalDate.now(java.time.ZoneId.of("Europe/Paris")).toEpochDay()

/**
 * Common layout of every page, built like the application after the redesign of December 2026 (D-242 to
 * D-245): a top bar with the full menu (a `details` element, so that it opens without script), the logo and
 * the name (« PPF » on a narrow screen), the red AIDE button, the search and Mon espace; the main navigation
 * with the five rubrics, the same words in the same order as the application (a bar at the bottom of a phone,
 * a side bar on a computer); the views of the current rubric as plain text tabs. Self-hosted stylesheet and
 * icons only. The content goes in <main>.
 *
 * @param currentPath the address of the page when it is the view of a rubric that is not the home of its space
 * @param personData set on every page that shows data about named persons
 * @param wide true for the pages laid out in columns on a computer (homes, walls of cards)
 */
fun HTML.siteLayout(
    pageTitle: String,
    currentSpace: Space? = null,
    currentPath: String? = null,
    personData: PersonDataNotice? = null,
    wide: Boolean = false,
    content: MAIN.() -> Unit,
) {
    val rubric = SiteNavigation.rubricOf(currentSpace, currentPath)
    val view = rubric?.let { SiteNavigation.viewOf(it, currentSpace, currentPath) }
    val days = daysToElection()
    lang = "fr"
    head {
        meta(charset = "utf-8")
        meta(name = "viewport", content = "width=device-width, initial-scale=1")
        meta(name = "color-scheme", content = "light dark")
        meta(name = "description", content = "Politisation Populaire Française : s’informer, agir, décider, ensemble.")
        // Nothing is indexed for the moment (decision of the owner, 16 December 2026): to lift at the public opening.
        meta(name = "robots", content = NO_INDEX)
        title { +"$pageTitle | ${AppInfo.NAME}" }
        link(rel = "stylesheet", href = "/static/site.css?v=$assetVersion")
        link(rel = "manifest", href = "/static/manifest.webmanifest")
        // The official logo of PPF (design/identite/logo-officiel, D-187), served by our own server only: on a
        // white disc, readable on light and dark tabs; the icon of an iPhone home screen.
        link(rel = "icon", href = "/favicon.ico") { attributes["sizes"] = "16x16 32x32 48x48" }
        link(rel = "icon", href = "/static/favicon-32x32.png", type = "image/png") { attributes["sizes"] = "32x32" }
        link(rel = "apple-touch-icon", href = "/static/apple-touch-icon.png")
        meta(name = "theme-color") {
            attributes["content"] = "#ffffff"
            attributes["media"] = "(prefers-color-scheme: light)"
        }
        meta(name = "theme-color") {
            attributes["content"] = "#0F1220"
            attributes["media"] = "(prefers-color-scheme: dark)"
        }
        // The preview of a shared link (messaging, social networks): an image of our own domain.
        meta { attributes["property"] = "og:type"; attributes["content"] = "website" }
        meta { attributes["property"] = "og:site_name"; attributes["content"] = AppInfo.NAME }
        meta { attributes["property"] = "og:title"; attributes["content"] = "$pageTitle | ${AppInfo.NAME}" }
        meta { attributes["property"] = "og:description"; attributes["content"] = SHARE_DESCRIPTION }
        meta { attributes["property"] = "og:image"; attributes["content"] = SHARE_IMAGE }
        meta { attributes["property"] = "og:image:width"; attributes["content"] = "1200" }
        meta { attributes["property"] = "og:image:height"; attributes["content"] = "630" }
        meta { attributes["property"] = "og:image:alt"; attributes["content"] = SHARE_IMAGE_ALT }
        meta(name = "twitter:card", content = "summary_large_image")
    }
    body {
        a(href = "#contenu", classes = "skip-link") { +"Aller au contenu" }
        header(classes = "topbar") {
            // The full menu, at any moment (D-244): a details element, opened and closed without script.
            details(classes = "menu") {
                summary(classes = "menu-button") {
                    icon("menu")
                    span(classes = "menu-button-label") { +"Menu" }
                }
                nav(classes = "menu-panel") {
                    id = "menu"
                    attributes["aria-label"] = "Menu complet"
                    fullMenu(rubric, days, allOpen = false)
                }
            }
            a(href = "/", classes = "brand") {
                attributes["aria-label"] = "${AppInfo.NAME}, accueil"
                img(src = "/static/icon-192.png", alt = "", classes = "brand-logo") {
                    attributes["width"] = "36"
                    attributes["height"] = "36"
                }
                span(classes = "brand-name") { +AppInfo.NAME }
                span(classes = "brand-short") { +"PPF" }
            }
            div(classes = "top-actions") {
                a(href = SEARCH_PATH, classes = "top-icon") {
                    icon("search")
                    span(classes = "top-icon-label") { +"Rechercher" }
                }
                a(href = SiteNavigation.HELP_PATH, classes = "help-button") {
                    attributes["aria-label"] = "AIDE : urgence, avocat, numéros utiles"
                    +"AIDE"
                }
                a(href = SiteNavigation.MY_SPACE_PATH, classes = "top-icon") {
                    if (currentSpace == Space.MON_ESPACE) attributes["aria-current"] = "page"
                    icon(SiteNavigation.iconOf(Space.MON_ESPACE))
                    span(classes = "top-icon-label") { +spaceLabels.getValue(Space.MON_ESPACE) }
                }
            }
        }
        // The five rubrics, the same words in the same order as the application (D-242).
        nav(classes = "rubrics") {
            attributes["aria-label"] = "Navigation principale"
            ul {
                li(classes = "rubric-extra") {
                    a(href = SiteNavigation.ELECTIONS_PATH, classes = "rubric-link") {
                        if (currentPath == SiteNavigation.ELECTIONS_PATH) attributes["aria-current"] = "page"
                        icon("vote")
                        span(classes = "rubric-label") { +"Élections" }
                        if (days > 0) span(classes = "countdown") { +"J-$days" }
                    }
                }
                SiteNavigation.rubrics.forEach { item ->
                    li {
                        a(href = item.href, classes = "rubric-link") {
                            if (item == rubric) attributes["aria-current"] = if (view?.href == item.href) "page" else "true"
                            icon(item.icon)
                            span(classes = "rubric-label") { +item.label }
                        }
                    }
                }
                li(classes = "rubric-extra rubric-extra-first") {
                    a(href = SiteNavigation.MENU_PATH, classes = "rubric-link") {
                        icon("menu")
                        span(classes = "rubric-label") { +"Menu complet" }
                    }
                }
                li(classes = "rubric-extra") {
                    a(href = SiteNavigation.MY_SPACE_PATH, classes = "rubric-link") {
                        if (currentSpace == Space.MON_ESPACE) attributes["aria-current"] = "page"
                        icon(SiteNavigation.iconOf(Space.MON_ESPACE))
                        span(classes = "rubric-label") { +spaceLabels.getValue(Space.MON_ESPACE) }
                    }
                }
            }
            p(classes = "nav-disclaimer") { +NAV_DISCLAIMER }
        }
        div(classes = if (wide) "page page-wide" else "page") {
            if (rubric != null && rubric.views.isNotEmpty()) {
                nav(classes = "view-tabs") {
                    attributes["aria-label"] = "Vues de ${rubric.label}"
                    ul {
                        rubric.views.forEach { item ->
                            li {
                                val href = item.href
                                if (href == null) {
                                    span(classes = "tab-soon") { +item.label; span(classes = "soon") { +" · Bientôt" } }
                                } else {
                                    a(href = href) {
                                        if (item == view) attributes["aria-current"] = "page"
                                        +item.label
                                    }
                                }
                            }
                        }
                    }
                }
            }
            main(classes = if (wide) "wide" else null) {
                id = "contenu"
                if (personData != null) personDataLine(personData)
                content()
            }
            siteFooter()
        }
    }
}

/** The visible line of a page about named persons: origin, day of the data, and where to report an error. */
private fun FlowContent.personDataLine(notice: PersonDataNotice) {
    p(classes = "ai-notice") {
        if (notice.example) +"[EXEMPLE] Personnes et faits fictifs. "
        if (notice.aiWritten) +"$PERSON_DATA_LINE. " else +"En cours de relecture. "
        notice.dataDate?.let { +"Données du ${it.toFrench()}. " }
        a(href = REPORT_PATH) { +"Signaler une erreur" }
    }
}

/**
 * The full menu (D-244): « Élections » first, the four rubrics and the map, « Mon espace » last. Each rubric
 * unfolds its lines (the views in bold, their pages under them); a line whose page is not built yet is
 * announced « Bientôt » and never hidden (D-210).
 */
internal fun FlowContent.fullMenu(current: NavRubric?, days: Long = daysToElection(), allOpen: Boolean) {
    a(href = SiteNavigation.ELECTIONS_PATH, classes = "menu-line menu-top") {
        icon("vote")
        span(classes = "menu-label") { +"Élections" }
        if (days > 0) span(classes = "countdown") { +"J-$days" }
    }
    SiteNavigation.rubrics.forEach { rubric ->
        if (rubric.lineCount == 1) {
            a(href = rubric.href, classes = "menu-line menu-top") {
                icon(rubric.icon)
                span(classes = "menu-label") { +rubric.label }
            }
        } else {
            details(classes = "menu-rubric") {
                if (allOpen || rubric == current) attributes["open"] = "open"
                summary(classes = "menu-line menu-top") {
                    icon(rubric.icon)
                    span(classes = "menu-label") { +rubric.label }
                    span(classes = "menu-count") { +"${rubric.lineCount}" }
                    icon("chevron-down", classes = "icon chevron")
                }
                ul(classes = "menu-lines") {
                    rubric.groups.forEach { group ->
                        li(classes = "menu-view") { menuEntry(group.label, group.href) }
                        group.links.forEach { link -> li(classes = "menu-sub") { menuEntry(link.label, link.href) } }
                    }
                }
            }
        }
    }
    a(href = SiteNavigation.MY_SPACE_PATH, classes = "menu-line menu-top") {
        icon(SiteNavigation.iconOf(Space.MON_ESPACE))
        span(classes = "menu-label") { +spaceLabels.getValue(Space.MON_ESPACE) }
    }
    p(classes = "nav-disclaimer") { +NAV_DISCLAIMER }
}

private fun LI.menuEntry(label: String, href: String?) {
    if (href == null) span(classes = "menu-soon") { +label; span(classes = "soon") { +" · Bientôt" } }
    else a(href = href) { +label }
}

/** The page of the full menu: the same lines, every rubric unfolded. */
fun HTML.menuDocument() {
    siteLayout(pageTitle = "Menu complet") {
        h1 { +"Menu complet" }
        nav(classes = "menu-page") {
            attributes["aria-label"] = "Toutes les pages"
            fullMenu(current = null, allOpen = true)
        }
    }
}

private fun FlowContent.siteFooter() {
    footer(classes = "site-footer") {
        div(classes = "footer-columns") {
            footerColumn("La plateforme", listOf(
                NavLink("Recevoir de l’aide", SiteNavigation.HELP_PATH),
                NavLink("Vérifier un contenu", "/verifier"),
                NavLink("Données ouvertes", "/donnees"),
                NavLink("Lire hors ligne", "/comprendre/hors-ligne"),
            ))
            footerColumn("PPF", listOf(
                NavLink("Transparence de PPF", "/transparence"),
                NavLink("Nos victoires", "/victoires"),
                NavLink("Espace presse", "/presse"),
                NavLink("Tableau de bord", "/tableau-de-bord"),
            ))
            footerColumn("Informations légales", LegalPages.ALL.map { NavLink(it.footerLabel, it.path) })
            footerColumn("Sécurité", listOf(
                NavLink("Signaler une faille de sécurité", "/securite"),
                NavLink("Réutiliser nos contenus", "/donnees#licence"),
            ))
        }
        div(classes = "footer-bottom") {
            p { +"$NAV_DISCLAIMER Aucun traceur, aucune ressource tierce : tout est hébergé par ${AppInfo.NAME}." }
            p { +"Textes et images de PPF : licence CC BY 4.0 ; données : Licence Ouverte 2.0. Version ${AppInfo.VERSION}." }
        }
    }
}

private fun FlowContent.footerColumn(title: String, links: List<NavLink>) {
    div(classes = "footer-column") {
        h2 { +title }
        ul { links.forEach { link -> li { a(href = link.href) { +link.label } } } }
    }
}
