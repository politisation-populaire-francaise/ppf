package org.politisationpopulairefrancaise.web.elections

import io.ktor.http.HttpStatusCode
import io.ktor.server.html.respondHtml
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.html.HTML
import kotlinx.html.a
import kotlinx.html.h1
import kotlinx.html.li
import kotlinx.html.nav
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.span
import kotlinx.html.ul
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.web.SiteNavigation
import org.politisationpopulairefrancaise.web.siteLayout
import org.politisationpopulairefrancaise.web.voir.pageSection

/** A ballot of « Élections » on the site: its stable identifier and its label, as in the menu of the application. */
data class ElectionsScrutin(val id: String, val label: String)

/**
 * The stable addresses of « Élections » (owner's request of 12 November 2026). The identifiers of
 * the ballots are those of the application (`ElectionsScrutins`, `docs/integration/elections.md`).
 *
 * No address carries a choice of candidates or of criteria: what a person compares never reaches
 * the server (an interest in a candidate can reveal an opinion).
 */
object ElectionsLinks {
    const val HOME: String = "/elections"
    const val PRESIDENTIELLE: String = "presidentielle"

    /** The ballots a French citizen votes in, in the owner's order (from the most to the least important). */
    val scrutins: List<ElectionsScrutin> = listOf(
        ElectionsScrutin(PRESIDENTIELLE, "Élections présidentielles"),
        ElectionsScrutin("legislatives", "Élections législatives"),
        ElectionsScrutin("europeennes", "Élections européennes"),
        ElectionsScrutin("regionales", "Élections régionales"),
        ElectionsScrutin("departementales", "Élections départementales"),
        ElectionsScrutin("municipales", "Élections municipales"),
        ElectionsScrutin("outre-mer-etranger", "Outre-mer et Français de l’étranger"),
        ElectionsScrutin("referendums", "Référendums"),
    )

    fun scrutin(scrutin: ElectionsScrutin): String = "$HOME/${scrutin.id}"

    /** The comparator by theme and the electoral calendar already published under "Décider". */
    const val COMPARATOR_BY_THEME: String = "/decider#comparateur"
    const val CALENDAR: String = "/decider#calendrier"
}

/** The pages of « Élections »: its home and one page per ballot. Plain links, readable without script. */
fun Route.electionsPages() {
    get(ElectionsLinks.HOME) { call.respondHtml { electionsHomeDocument() } }
    get("${ElectionsLinks.HOME}/{id}") {
        val scrutin = ElectionsLinks.scrutins.firstOrNull { it.id == call.parameters["id"] }
        if (scrutin == null) call.respondHtml(HttpStatusCode.NotFound) { electionsNotFoundDocument() } else call.respondHtml { electionsScrutinDocument(scrutin) }
    }
}

/**
 * The home of « Élections »: the comparator to come, with what is already published, then the ballots in order.
 * Its blocks are the tinted cards of the rubric ([INFO_CARD]), as in the application (decision 10.2).
 */
fun HTML.electionsHomeDocument() {
    siteLayout(pageTitle = "Élections", currentSpace = Space.ELECTIONS) {
        h1 { +"Élections" }
        p(classes = "lead") { +"Comparer les candidats et suivre chaque scrutin où l’on vote en tant que citoyen français." }
        pageSection("comparateur", "Comparateur", classes = INFO_CARD) {
            p { +"Au moins deux candidats, une mesure à la fois : ce que disent leurs actes, sourcés, sans note ni classement." }
            // Both pages live in another rubric of the site: the link says which.
            ul(classes = "link-list") {
                li { a(href = SiteNavigation.COMPARE_PATH) { +"Comparer les candidats" } }
                li { a(href = SiteNavigation.ELECTIONS_PATH) { +"Tous les candidats" } }
                li { a(href = ElectionsLinks.CALENDAR) { +"Le calendrier électoral, dans Décider" } }
            }
        }
        pageSection("scrutins", "Les scrutins", classes = INFO_CARD) {
            ol(classes = "link-list") {
                ElectionsLinks.scrutins.forEach { scrutin -> li { a(href = ElectionsLinks.scrutin(scrutin)) { +scrutin.label } } }
            }
        }
    }
}

/** The page of a ballot, until its contents are published: what will be there, and what is already on the site. */
fun HTML.electionsScrutinDocument(scrutin: ElectionsScrutin) {
    siteLayout(pageTitle = scrutin.label, currentSpace = Space.ELECTIONS, currentPath = ElectionsLinks.scrutin(scrutin)) {
        nav(classes = "breadcrumb") {
            attributes["aria-label"] = "Fil d’Ariane"
            ol {
                li { a(href = ElectionsLinks.HOME) { +"Élections" } }
                li { span { attributes["aria-current"] = "page"; +scrutin.label } }
            }
        }
        h1 { +scrutin.label }
        p(classes = "notice") { +"Cette page arrive bientôt : l’essentiel du scrutin, ses dates clés et tous ses candidats, par ordre alphabétique." }
        ul(classes = "link-list") {
            li { a(href = ElectionsLinks.CALENDAR) { +"Le calendrier électoral, dans Décider" } }
            li { a(href = ElectionsLinks.HOME) { +"Tous les scrutins" } }
        }
    }
}

/** The class of the cards of information of « Élections » (`site.css`): a tinted background and a strong border. */
const val INFO_CARD: String = "info-card"

fun HTML.electionsNotFoundDocument() {
    siteLayout(pageTitle = "Page introuvable", currentSpace = Space.ELECTIONS) {
        h1 { +"Page introuvable" }
        p { +"Ce scrutin n’existe pas sur le site." }
        p { a(href = ElectionsLinks.HOME) { +"Tous les scrutins" } }
    }
}
