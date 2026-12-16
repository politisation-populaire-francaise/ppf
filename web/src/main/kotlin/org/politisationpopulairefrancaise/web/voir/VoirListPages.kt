package org.politisationpopulairefrancaise.web.voir

import io.ktor.server.html.respondHtml
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.html.HTML
import kotlinx.html.a
import kotlinx.html.article
import kotlinx.html.div
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.li
import kotlinx.html.p
import kotlinx.html.ul
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.web.decider.candidats.CandidateLinks
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirItem
import org.politisationpopulairefrancaise.core.voir.VoirLinks
import org.politisationpopulairefrancaise.web.PersonDataNotice
import org.politisationpopulairefrancaise.web.noIndex
import org.politisationpopulairefrancaise.web.siteLayout

/** The list pages of "Voir": the parties and the public persons, leading to their existing sheets. */
object VoirListLinks {
    const val PARTIES: String = "${VoirLinks.HOME}/partis"
    const val PERSONS: String = "${VoirLinks.HOME}/personnes"
}

/**
 * The lists of parties and persons. With the real data of the server ([real], PPF_DECIDER_DATA_DIR, D-277, D-278),
 * they list the real parties and persons and lead to their real sheets; the [EXEMPLE] sheets of "Voir" stay one link
 * away (`?demonstration`) where examples are loaded (the tests: the site bundles none, D-279). Without real data, the
 * [EXEMPLE] sheets as before.
 */
fun Route.voirListPages(source: VoirSource, real: (() -> DeciderData)? = null) {
    get(VoirListLinks.PARTIES) {
        call.noIndex()
        // No sheet at all (no directory of data on the server) counts as no real data.
        val data = real?.invoke()?.takeIf { !it.isExample && (it.persons.isNotEmpty() || it.parties.isNotEmpty()) }
        val catalog = source.catalog()
        // The site bundles no fictional sheet (D-279): the demonstration exists only where examples are loaded.
        val examples = catalog.parties.isNotEmpty()
        if (data != null && (!examples || !call.request.queryParameters.contains(DEMONSTRATION))) {
            call.respondHtml { realPartiesDocument(data, demonstration = examples) }
        } else {
            call.respondHtml { partiesDocument(catalog, backToReal = data != null) }
        }
    }
    get(VoirListLinks.PERSONS) {
        call.noIndex()
        // No sheet at all (no directory of data on the server) counts as no real data.
        val data = real?.invoke()?.takeIf { !it.isExample && (it.persons.isNotEmpty() || it.parties.isNotEmpty()) }
        val catalog = source.catalog()
        // The site bundles no fictional sheet (D-279): the demonstration exists only where examples are loaded.
        val examples = catalog.persons.isNotEmpty()
        if (data != null && (!examples || !call.request.queryParameters.contains(DEMONSTRATION))) {
            call.respondHtml { realPersonsDocument(data, demonstration = examples) }
        } else {
            call.respondHtml { personsDocument(catalog, backToReal = data != null) }
        }
    }
}

/** The parameter that shows the [EXEMPLE] lists beside the real ones. */
const val DEMONSTRATION: String = "demonstration"

private fun realNotice(data: DeciderData) = PersonDataNotice(data.dataDate, data.isExample)

/** The real parties, alphabetical (order of the index), each with its leaders today when the file names them. */
fun HTML.realPartiesDocument(data: DeciderData, demonstration: Boolean = true) {
    siteLayout(pageTitle = "Partis politiques", currentSpace = Space.VOIR, personData = realNotice(data)) {
        h1 { +"Partis politiques" }
        p(classes = "muted") { +"Fiches identiques pour tous, par ordre alphabétique. Aucun score, aucun classement." }
        if (data.parties.isEmpty()) p(classes = "muted") { +"Aucune fiche de parti publiée pour l’instant." }
        ul(classes = "row-list") {
            data.parties.forEach { party ->
                li {
                    h2 {
                        a(href = CandidateLinks.party(party.slug)) {
                            +party.name
                            party.details.acronym?.takeIf { it != party.name }?.let { +" ($it)" }
                        }
                    }
                    val line = listOfNotNull(
                        party.details.currentLeaders.joinToString(", ") { it.name }.ifEmpty { null }?.let { "Direction : $it" },
                        when (party.members.size) { 0 -> null; 1 -> "1 personne rattachée"; else -> "${party.members.size} personnes rattachées" },
                    ).joinToString(" · ")
                    if (line.isNotEmpty()) p(classes = "muted") { +line }
                }
            }
        }
        p { a(href = VoirListLinks.PERSONS) { +"Tous les responsables politiques" } }
        if (demonstration) p { a(href = "${VoirListLinks.PARTIES}?$DEMONSTRATION") { +"Voir la démonstration [EXEMPLE]" } }
    }
}

/** The real persons, in the order of the index, with their role and their party. */
fun HTML.realPersonsDocument(data: DeciderData, demonstration: Boolean = true) {
    siteLayout(pageTitle = "Responsables politiques", currentSpace = Space.VOIR, personData = realNotice(data)) {
        h1 { +"Responsables politiques" }
        p(classes = "muted") { +"Fiches identiques pour tous, par ordre alphabétique. Aucun score, aucun classement." }
        if (data.persons.isEmpty()) p(classes = "muted") { +"Aucune fiche publiée pour l’instant." }
        ul(classes = "row-list") {
            data.persons.forEach { person ->
                li {
                    h2 { a(href = CandidateLinks.candidate(person.slug)) { +person.name } }
                    p(classes = "muted") { +listOfNotNull(person.details.headline, person.party?.name ?: "Sans parti", person.candidacy.status.label).joinToString(" · ") }
                }
            }
        }
        p { a(href = VoirListLinks.PARTIES) { +"Les partis politiques" } }
        if (demonstration) p { a(href = "${VoirListLinks.PERSONS}?$DEMONSTRATION") { +"Voir la démonstration [EXEMPLE]" } }
    }
}

/** The notice of a list of sheets: the day of the most recent one; written by the AI as soon as one of them is. */
private fun listNotice(articles: List<org.politisationpopulairefrancaise.core.editorial.Article>): PersonDataNotice = PersonDataNotice(
    dataDate = articles.maxOfOrNull { it.event.createdAt }?.let { org.politisationpopulairefrancaise.core.time.CivilDate.fromEpochSeconds(it) },
    aiWritten = articles.isEmpty() || articles.any { it.origin == org.politisationpopulairefrancaise.core.editorial.ContentOrigin.AI_ASSISTED },
)

fun HTML.partiesDocument(catalog: VoirCatalog, backToReal: Boolean = false) {
    siteLayout(pageTitle = "Partis politiques", currentSpace = Space.VOIR, personData = listNotice(catalog.parties.map { it.article })) {
        if (backToReal) p { a(href = VoirListLinks.PARTIES) { +"Revenir aux vraies fiches" } }
        h1 { +"Partis politiques" }
        p(classes = "muted") { +"Fiches identiques pour tous, par ordre alphabétique." }
        val parties = catalog.parties.sortedBy { FrenchText.fold(it.name) }
        if (parties.isEmpty()) p(classes = "muted") { +"Aucune fiche de parti publiée pour l’instant." }
        div(classes = "card-grid") {
            parties.forEach { party ->
                article(classes = "card") {
                    h2(classes = "card-title") {
                        a(href = VoirLinks.pathOf(VoirItem.OfParty(party))) {
                            +party.name
                            party.acronym?.takeIf { it.isNotBlank() && it != party.name }?.let { +" ($it)" }
                        }
                    }
                    party.article.summary?.let { p { +it } }
                    val members = catalog.membersOf(party.address).size
                    if (members > 0) p(classes = "muted") { +(if (members == 1) "1 responsable public avec une fiche" else "$members responsables publics avec une fiche") }
                }
            }
        }
        p { a(href = VoirListLinks.PERSONS) { +"Tous les responsables publics" } }
    }
}

fun HTML.personsDocument(catalog: VoirCatalog, backToReal: Boolean = false) {
    siteLayout(pageTitle = "Responsables publics", currentSpace = Space.VOIR, personData = listNotice(catalog.persons(null).map { it.article })) {
        if (backToReal) p { a(href = VoirListLinks.PERSONS) { +"Revenir aux vraies fiches" } }
        h1 { +"Responsables publics" }
        p(classes = "muted") { +"Fiches identiques pour tous, par ordre alphabétique." }
        val persons = catalog.persons(null).sortedBy { FrenchText.fold(it.name) }
        if (persons.isEmpty()) p(classes = "muted") { +"Aucune fiche publiée pour l’instant." }
        div(classes = "card-grid") { persons.forEach { personCard(it, catalog, level = 2) } }
        p { a(href = VoirListLinks.PARTIES) { +"Les partis politiques" } }
    }
}
