package org.politisationpopulairefrancaise.web.decider.candidats

import io.ktor.server.html.respondHtml
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.html.ButtonType
import kotlinx.html.FlowContent
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.InputType
import kotlinx.html.ThScope
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.caption
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.li
import kotlinx.html.nav
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.tr
import kotlinx.html.ul
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.core.decider.reel.PersonSheet
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeCellState
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeComparator
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeComparison
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeMeasure
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeThemeBlock
import org.politisationpopulairefrancaise.web.PersonDataNotice
import org.politisationpopulairefrancaise.web.noIndex
import org.politisationpopulairefrancaise.web.siteLayout
import org.politisationpopulairefrancaise.web.voir.externalLink

/*
 * The comparator of the programmes on the site, readable without JavaScript: the candidates chosen in a form sent
 * by GET (two or more), then every measure of their programmes, theme by theme, one column per candidate in a
 * table that scrolls sideways on a narrow screen. A filter by theme (links), a search in the measures (a form),
 * « Non précisé dans le programme » where a programme says nothing, the source of every measure. Alphabetical order
 * of the data, fixed order of the themes: no score, no ranking.
 */

object ProgrammeLinks {
    const val PATH: String = CandidateLinks.COMPARE + "/programmes"
    const val THEME_PARAMETER: String = "t"
    const val QUERY_PARAMETER: String = "q"

    fun of(slugs: List<String>, theme: String? = null, query: String? = null): String {
        val parameters = slugs.map { "${CandidateLinks.CANDIDATE_PARAMETER}=$it" } +
            listOfNotNull(theme?.let { "$THEME_PARAMETER=$it" }, query?.takeIf { it.isNotBlank() }?.let { "$QUERY_PARAMETER=" + encode(it) })
        return PATH + if (parameters.isEmpty()) "" else "?" + parameters.joinToString("&")
    }

    private fun encode(text: String): String = java.net.URLEncoder.encode(text, Charsets.UTF_8)
}

/** The longest search kept: beyond, the words are cut (a search is never an essay). */
private const val MAX_QUERY: Int = 120

fun Route.programmePages(data: () -> DeciderData) {
    get(ProgrammeLinks.PATH) {
        call.noIndex()
        val current = data()
        val parameters = call.request.queryParameters
        val selected = current.selection(parameters.getAll(CandidateLinks.CANDIDATE_PARAMETER).orEmpty().toSet())
        // Two candidates to compare, or one to read all of their programme (from their sheet).
        val readable = selected.size >= ProgrammeComparator.MIN_CANDIDATES || (selected.size == 1 && selected[0].programme.measures.isNotEmpty())
        if (!readable) {
            call.respondHtml { pickerDocument(current, needTwo = true) }
            return@get
        }
        val theme = parameters[ProgrammeLinks.THEME_PARAMETER]?.takeIf { current.programmeThemes.theme(it) != null }
        val query = parameters[ProgrammeLinks.QUERY_PARAMETER].orEmpty().take(MAX_QUERY).trim()
        val comparison = ProgrammeComparator.compare(current, selected, theme, query)
        call.respondHtml { programmesDocument(current, comparison, theme) }
    }
}

fun HTML.programmesDocument(data: DeciderData, comparison: ProgrammeComparison, theme: String?) {
    val persons = comparison.persons
    val slugs = persons.map { it.slug }
    val query = comparison.query
    siteLayout(
        pageTitle = "Comparer les programmes",
        currentSpace = Space.DECIDER,
        currentPath = CandidateLinks.ELECTIONS,
        // The measures are the programmes' own words: only their sorting by theme is the AI's, said by the mention below.
        personData = PersonDataNotice(data.dataDate, data.isExample, aiWritten = false),
        wide = true,
    ) {
        p {
            a(href = CandidateLinks.COMPARE) { +"Changer de candidats" }
            if (data.acts.measures.isNotEmpty()) {
                +" · "
                a(href = CandidateLinks.compare(slugs)) { +"Voir les positions sur les mesures comparées" }
            }
        }
        h1 { +"Les programmes, thème par thème" }
        p(classes = "muted") {
            +"Le texte de chaque mesure est cité mot pour mot du programme du candidat, sans reformulation, avec sa source. "
            +"Seul le classement par thème et sous-thème est fait par l’IA, en cours de relecture. Ni note, ni classement : candidats par ordre alphabétique, thèmes dans un ordre fixe."
        }
        form(action = ProgrammeLinks.PATH, method = FormMethod.get, classes = "programme-search") {
            attributes["role"] = "search"
            slugs.forEach { input(type = InputType.hidden, name = CandidateLinks.CANDIDATE_PARAMETER) { value = it } }
            theme?.let { input(type = InputType.hidden, name = ProgrammeLinks.THEME_PARAMETER) { value = it } }
            label { htmlFor = "programme-q"; +"Chercher dans les mesures" }
            input(type = InputType.search, name = ProgrammeLinks.QUERY_PARAMETER) {
                id = "programme-q"
                value = query
                attributes["maxlength"] = MAX_QUERY.toString()
            }
            button(type = ButtonType.submit) { +"Chercher" }
            if (query.isNotEmpty()) {
                +" "
                a(href = ProgrammeLinks.of(slugs, theme)) { +"Effacer la recherche" }
            }
        }
        nav(classes = "sub-tabs") {
            attributes["aria-label"] = "Thèmes"
            ul {
                li { a(href = ProgrammeLinks.of(slugs, null, query)) { if (theme == null) attributes["aria-current"] = "page"; +"Tous les thèmes" } }
                comparison.themes.forEach { t ->
                    li { a(href = ProgrammeLinks.of(slugs, t.id, query)) { if (t.id == theme) attributes["aria-current"] = "page"; +t.title } }
                }
            }
        }
        if (query.isNotEmpty()) p(classes = "muted") { +"${comparison.shownCount} mesure${if (comparison.shownCount > 1) "s" else ""} avec « $query »." }
        when {
            comparison.nothingIntegrated -> p(classes = "notice") {
                +"Aucun des programmes choisis n’est encore intégré. Ils le seront dès que leurs documents auront été relus mesure par mesure."
            }
            comparison.blocks.isEmpty() -> p(classes = "notice") { +"Aucune mesure ne contient « $query »." }
            else -> comparison.blocks.forEach { themeSection(it, persons) }
        }
    }
}

private fun stateWords(state: ProgrammeCellState, count: Int): String = when (state) {
    ProgrammeCellState.MEASURES -> if (count == 1) "1 mesure" else "$count mesures"
    ProgrammeCellState.UNSPECIFIED -> "Non précisé dans le programme"
    ProgrammeCellState.NO_MATCH -> "Aucune mesure de ce thème avec ces mots"
    ProgrammeCellState.NOT_INTEGRATED -> "Programme pas encore intégré : rien n’en est déduit"
}

private fun FlowContent.themeSection(block: ProgrammeThemeBlock, persons: List<PersonSheet>) {
    section(classes = "programme-theme") {
        id = "theme-${block.theme.id}"
        h2 { +block.theme.title }
        div(classes = "table-scroll") {
            attributes["tabindex"] = "0"
            attributes["role"] = "region"
            attributes["aria-label"] = "${block.theme.title} : les mesures de chaque candidat"
            table(classes = "programme-table") {
                caption { +"${block.theme.title}, candidat par candidat et sous-thème par sous-thème" }
                thead {
                    tr {
                        th(scope = ThScope.col) { +"Sous-thème (classement par l’IA)" }
                        persons.forEachIndexed { i, person ->
                            th(scope = ThScope.col) {
                                a(href = CandidateLinks.candidate(person.slug)) { +person.name }
                                span(classes = "muted programme-state") { +stateWords(block.states[i], block.measuresOf(i).size) }
                            }
                        }
                    }
                }
                tbody {
                    block.rows.forEach { row ->
                        tr {
                            th(scope = ThScope.row) { +row.subtheme.title }
                            row.cells.forEachIndexed { i, measures ->
                                td {
                                    // The name above the cell when the table is stacked on a phone (site.css).
                                    attributes["data-label"] = persons[i].name
                                    if (measures.isNotEmpty()) ul(classes = "programme-measures") { measures.forEach { li { measure(it) } } }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun FlowContent.measure(m: ProgrammeMeasure) {
    // The text is the programme's own words, quoted as they are.
    p { id = "mesure-${m.id}"; +"« ${m.text} »" }
    m.costing?.let { c -> p { +"Chiffrage donné par le candidat : ${listOfNotNull(c.amount, c.detail).joinToString(", ")}" } }
    val s = m.source
    p(classes = "act-source") {
        externalLink(s.url, (s.publisher?.takeIf { it != s.title }?.let { "$it, " }.orEmpty()) + s.title + (s.page?.let { ", page $it" }.orEmpty()))
        s.consultedOn?.let { span(classes = "muted") { +" Consulté le ${it.toFrench()}." } }
    }
}
