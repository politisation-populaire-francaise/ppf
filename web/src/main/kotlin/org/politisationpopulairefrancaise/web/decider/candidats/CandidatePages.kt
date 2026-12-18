package org.politisationpopulairefrancaise.web.decider.candidats

import org.politisationpopulairefrancaise.core.decider.reel.*
import io.ktor.http.HttpStatusCode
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
import kotlinx.html.article
import kotlinx.html.blockQuote
import kotlinx.html.button
import kotlinx.html.caption
import kotlinx.html.div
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
import kotlinx.html.nav
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.time
import kotlinx.html.tr
import kotlinx.html.ul
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.agir.engagement.Engagement
import org.politisationpopulairefrancaise.web.PersonDataNotice
import org.politisationpopulairefrancaise.web.REPORT_PATH
import org.politisationpopulairefrancaise.web.SiteNavigation
import org.politisationpopulairefrancaise.web.noIndex
import org.politisationpopulairefrancaise.web.siteLayout
import org.politisationpopulairefrancaise.web.voir.externalLink

/** The stable addresses of the pages of the candidates. */
object CandidateLinks {
    const val ELECTIONS: String = SiteNavigation.ELECTIONS_PATH
    const val COMPARE: String = SiteNavigation.COMPARE_PATH
    const val CANDIDATES: String = "/decider/candidats"
    const val PARTIES: String = "/decider/partis"

    /** The parameters of the comparator: the candidates (repeated) and the measure shown. */
    const val CANDIDATE_PARAMETER: String = "c"
    const val MEASURE_PARAMETER: String = "m"
    const val FILTER_PARAMETER: String = "type"

    fun candidate(slug: String): String = "$CANDIDATES/$slug"

    fun acts(slug: String, measure: String, filter: ActFilter = ActFilter.ALL): String =
        "$CANDIDATES/$slug/actes/$measure" + if (filter == ActFilter.ALL) "" else "?$FILTER_PARAMETER=${filter.id}"

    fun party(slug: String): String = "$PARTIES/$slug"

    fun compare(slugs: List<String>, measure: String? = null): String {
        val parameters = slugs.map { "$CANDIDATE_PARAMETER=$it" } + listOfNotNull(measure?.let { "$MEASURE_PARAMETER=$it" })
        return COMPARE + if (parameters.isEmpty()) "" else "?" + parameters.joinToString("&")
    }
}

/**
 * The pages of the candidates (D-246): the view « Élections », the comparator (one measure at a time, one card
 * per candidate with the word of the verdict and its acts), every act of a candidate on a measure, the sheet of
 * a candidate and the page of a party. Every page shows data about named persons: it carries the visible line
 * « Rédigé par l'IA, en cours de relecture » with the day of the data and is kept out of the search engines.
 */
fun Route.candidatePages(data: () -> DeciderData) {
    get(CandidateLinks.ELECTIONS) {
        call.noIndex()
        val current = data()
        call.respondHtml { electionsDocument(current) }
    }
    get(CandidateLinks.COMPARE) {
        call.noIndex()
        val current = data()
        val asked = call.request.queryParameters.getAll(CandidateLinks.CANDIDATE_PARAMETER).orEmpty().toSet()
        val selected = current.selection(asked)
        val measure = current.acts.measure(call.request.queryParameters[CandidateLinks.MEASURE_PARAMETER]) ?: current.acts.measures.firstOrNull()
        call.respondHtml { if (selected.isEmpty() || measure == null) pickerDocument(current, asked.isNotEmpty()) else compareDocument(current, selected, measure) }
    }
    get("${CandidateLinks.CANDIDATES}/{slug}") {
        call.noIndex()
        val current = data()
        val person = current.person(call.parameters["slug"])
        if (person == null) call.respondHtml(HttpStatusCode.NotFound) { candidateNotFoundDocument() } else call.respondHtml { candidateDocument(current, person) }
    }
    get("${CandidateLinks.CANDIDATES}/{slug}/actes/{mesure}") {
        call.noIndex()
        val current = data()
        val person = current.person(call.parameters["slug"])
        val measure = current.acts.measure(call.parameters["mesure"])
        if (person == null || measure == null) {
            call.respondHtml(HttpStatusCode.NotFound) { candidateNotFoundDocument() }
        } else {
            val filter = ActFilter.fromId(call.request.queryParameters[CandidateLinks.FILTER_PARAMETER])
            call.respondHtml { actsDocument(current, person, measure, filter) }
        }
    }
    get("${CandidateLinks.PARTIES}/{slug}") {
        call.noIndex()
        val current = data()
        val party = current.party(call.parameters["slug"])
        if (party == null) call.respondHtml(HttpStatusCode.NotFound) { candidateNotFoundDocument() } else call.respondHtml { partyDocument(current, party) }
    }
    programmePages(data)
}

private fun notice(data: DeciderData, person: PersonSheet? = null) = PersonDataNotice(person?.consultedOn ?: data.dataDate, data.isExample)

private const val NBSP: String = " "

private fun quoted(text: String): String = "«$NBSP$text$NBSP»"

private val VOWELS: Set<Char> = setOf('a', 'e', 'i', 'o', 'u', 'y', 'h', 'é', 'è', 'â', 'î', 'ô', 'û')

/** « du 3 mars 2025 », « d'avril 2022 », « de 2022 »: the date of an act after a noun, as precise as its source. */
internal fun ActDate.after(): String = when {
    day != null -> "du ${toFrench()}"
    month != null -> toFrench().let { if (it.first().lowercaseChar() in VOWELS) "d’$it" else "de $it" }
    else -> "de $year"
}

/** « Contredit son vote du 3 mars 2025 »: written from the kind and the date of the act contradicted, never more. */
internal fun contradictionLine(contradicted: CandidateAct): String {
    val noun = when (contradicted.kind) {
        ActKind.PROGRAMME -> "son programme"
        ActKind.VOTE -> "son vote"
        ActKind.SPEECH -> "son discours"
        ActKind.INTERVIEW -> "son interview"
        ActKind.OTHER -> "son acte"
    }
    return "Contredit $noun ${contradicted.date.after()}"
}

private fun FlowContent.actDate(date: ActDate?, precision: String? = null) {
    if (date == null) {
        +(precision ?: "Date non précisée par la source")
    } else {
        time {
            attributes["datetime"] = date.toIso()
            +date.toFrench()
        }
    }
}

private fun FlowContent.sourceLine(source: SourceRef, reference: String? = null) {
    p(classes = "act-source") {
        externalLink(source.url, source.title + (reference ?: source.page)?.let { ", $it" }.orEmpty())
        source.consultedOn?.let { span(classes = "muted") { +" Consulté le ${it.toFrench()}." } }
    }
}

/** One act of the comparator: its date, its kind, the position in a word, the short quotation or the neutral description, its source. */
private fun FlowContent.actRow(act: CandidateAct, record: MeasureRecord) {
    p(classes = "act-meta") {
        actDate(act.date)
        +" · ${act.name}"
        act.reference?.let { +" · $it" }
        +" · "
        span(classes = "act-position") { +act.position.label }
    }
    act.quote?.let { blockQuote { +quoted(it) } }
    act.description?.let { p(classes = "act-text") { +it } }
    record.contradicted(act)?.let { other -> p(classes = "contradiction") { +contradictionLine(other) } }
    sourceLine(act.source)
}

private fun FlowContent.personHead(person: PersonSheet, level: Int, line: String?, link: Boolean = true) {
    div(classes = "person-head") {
        span(classes = "avatar") {
            attributes["aria-hidden"] = "true"
            +person.initial
        }
        div {
            val name: FlowContent.() -> Unit = { if (link) a(href = CandidateLinks.candidate(person.slug)) { +person.name } else +person.name }
            when (level) {
                1 -> h1 { name() }
                2 -> h2 { name() }
                else -> h3 { name() }
            }
            line?.let { p { +it } }
        }
    }
}

private fun FlowContent.verdictWord(record: MeasureRecord) {
    p(classes = if (record.verdict == MeasureVerdict.CONTRADICTED) "verdict-word verdict-contradicted" else "verdict-word") { +record.verdict.label }
}

/** What the pages say when the server holds no sheet of candidates (PPF_DECIDER_DATA_DIR absent). */
internal const val NO_SHEETS_YET: String = "Les fiches des candidats et des partis sont chargées depuis les données du serveur de PPF. Elles ne sont pas encore publiées ici."

private const val METHOD_LINE: String = "Chaque acte renvoie à sa source. Ordre alphabétique, aucune note, aucun classement."

// ---------------------------------------------------------------------------------------------
// Élections

/** The view « Élections » of Décider: the entry of the comparator and every person, in the order of the index. */
fun HTML.electionsDocument(data: DeciderData) {
    siteLayout(pageTitle = "Élections", currentSpace = Space.DECIDER, currentPath = CandidateLinks.ELECTIONS, personData = notice(data)) {
        h1 { +"Élections" }
        div(classes = "tint tint-blue") {
            p {
                span(classes = "meaning m-blue") { +"Présidentielle 2027" }
                +" · premier tour le ${Engagement.PRESIDENTIAL_FIRST_ROUND.date.toFrench()}"
                if (!Engagement.PRESIDENTIAL_FIRST_ROUND.confirmed) +" (date annoncée, à confirmer par le décret de convocation)"
            }
            p { a(href = CandidateLinks.COMPARE, classes = "button") { +"Comparer les candidats" } }
        }
        // Without the data of the server, no sheet at all rather than fictional ones.
        if (data.persons.isEmpty() && data.parties.isEmpty()) p(classes = "notice") { +NO_SHEETS_YET }
        CandidacyStatus.entries.forEach { status ->
            val persons = data.persons.filter { it.candidacy.status == status }
            if (persons.isEmpty()) return@forEach
            section {
                h2 { +(when (status) { CandidacyStatus.DECLARED -> "Candidatures déclarées"; CandidacyStatus.MENTIONED -> "Candidatures évoquées"; CandidacyStatus.WITHDRAWN -> "Candidatures retirées" } + " · ${persons.size}") }
                ul(classes = "row-list") {
                    persons.forEach { person ->
                        li {
                            personHead(person, level = 3, line = person.candidacy.label)
                            if (status == CandidacyStatus.DECLARED) p(classes = "muted") { +"Constitution Citoyenne et Démocratique : ${data.constitutionStatus(person).words.replaceFirstChar { it.lowercase() }}" }
                        }
                    }
                }
            }
        }
        if (data.parties.isNotEmpty()) {
            section {
                h2 { +"Partis · ${data.parties.size}" }
                ul(classes = "row-list") { data.parties.forEach { party -> li { a(href = CandidateLinks.party(party.slug)) { +party.name } } } }
            }
        }
        p { a(href = "/decider#calendrier") { +"Calendrier électoral" }; +" · "; a(href = "/agir/s-engager") { +"S’engager en politique" } }
        p(classes = "muted") { +"Ordre alphabétique, aucune note, aucun classement. PPF ne soutient aucun candidat." }
    }
}

// ---------------------------------------------------------------------------------------------
// Comparator

/** The choice of the candidates: a form sent by GET, without script. */
fun HTML.pickerDocument(data: DeciderData, nothingKnown: Boolean = false, needTwo: Boolean = false) {
    siteLayout(pageTitle = "Comparer les candidats", currentSpace = Space.DECIDER, currentPath = CandidateLinks.ELECTIONS, personData = notice(data)) {
        h1 { +"Comparer les candidats" }
        if (nothingKnown) p(classes = "notice") { +"Aucun des candidats demandés n’est dans les données. Choisissez-les dans la liste." }
        if (needTwo) p(classes = "notice") { +"Cochez au moins deux candidats pour comparer leurs programmes." }
        if (data.comparable.isEmpty() || (data.acts.measures.isEmpty() && data.programmeThemes.themes.isEmpty())) {
            p(classes = "muted") { +"Aucune donnée de comparaison publiée pour l’instant." }
            return@siteLayout
        }
        form(action = CandidateLinks.COMPARE, method = FormMethod.get, classes = "picker") {
            fieldSet {
                legend { +"Candidats déclarés, par ordre alphabétique" }
                ul(classes = "picker-list") {
                    data.comparable.forEach { person ->
                        li {
                            label {
                                input(type = InputType.checkBox, name = CandidateLinks.CANDIDATE_PARAMETER) { value = person.slug }
                                span { +person.name; person.candidacy.label?.let { span(classes = "muted") { +" · $it" } } }
                            }
                        }
                    }
                }
            }
            div(classes = "picker-actions") {
                if (data.programmeThemes.themes.isNotEmpty()) {
                    button(type = ButtonType.submit) {
                        attributes["formaction"] = ProgrammeLinks.PATH
                        +"Comparer les programmes"
                    }
                    +" "
                }
                if (data.acts.measures.isNotEmpty()) button(type = ButtonType.submit, classes = if (data.programmeThemes.themes.isNotEmpty()) "secondary" else null) { +"Comparer mesure par mesure" }
            }
        }
        if (data.programmeThemes.themes.isNotEmpty()) p(classes = "muted") { +"Comparer les programmes : toutes les mesures de chaque programme, thème par thème, pour deux candidats ou plus." }
        if (data.acts.measures.isNotEmpty()) p(classes = "muted") { +"Mesure par mesure : ${plural(data.acts.measures.size, "mesure", "mesures")}, une à la fois. $METHOD_LINE" }
    }
}

/** How many acts of a card are shown before « Voir ses N actes ». */
private const val CARD_ACTS: Int = 3

/**
 * The result (D-246): one measure at a time; for each candidate, one card with the word of the verdict and the
 * acts (date, kind, short quotation, position, source), the contradictions flagged; then the other measures in a
 * table of words. Alphabetical order, no score, no ranking.
 */
fun HTML.compareDocument(data: DeciderData, selected: List<PersonSheet>, measure: ActMeasure) {
    val catalog = data.acts
    val slugs = selected.map { it.slug }
    val index = catalog.measures.indexOf(measure)
    siteLayout(pageTitle = "Comparaison : ${measure.title}", currentSpace = Space.DECIDER, currentPath = CandidateLinks.ELECTIONS, personData = notice(data), wide = true) {
        p { a(href = CandidateLinks.COMPARE) { +"Changer de candidats" } }
        h1 { +"Votre comparaison" }
        nav(classes = "sub-tabs") {
            attributes["aria-label"] = "Thèmes"
            ul {
                catalog.shownThemes.forEach { theme ->
                    li {
                        a(href = CandidateLinks.compare(slugs, catalog.measures.first { it.theme == theme.id }.id)) {
                            if (theme.id == measure.theme) attributes["aria-current"] = "page"
                            +theme.title
                        }
                    }
                }
            }
        }
        section {
            p(classes = "kicker") { +"Mesure ${index + 1} sur ${catalog.measures.size} · ${catalog.theme(measure.theme)?.title.orEmpty()}" }
            h2 { +measure.title }
            data.propositions[measure.id]?.let { p(classes = "muted") { +"Proposition comparée : $it" } }
            div(classes = "object-grid") {
                selected.forEach { person ->
                    val record = catalog.record(person.slug, measure)
                    val uncounted = data.uncountedActs(person, measure)
                    article(classes = "object-card") {
                        div(classes = "object-body") {
                            personHead(person, level = 3, line = record.summary)
                            verdictWord(record)
                            if (record.acts.isEmpty()) {
                                p { +"Aucun programme publié, aucun vote, aucune déclaration qui prenne parti sur cette mesure." }
                                data.dataDate?.let { p(classes = "muted") { +"Dernière recherche le ${it.toFrench()}." } }
                                p { +"Vous avez une source ? "; a(href = REPORT_PATH) { +"Proposer une source" } }
                            } else {
                                ul(classes = "act-list") { record.acts.take(CARD_ACTS).forEach { act -> li { actRow(act, record) } } }
                            }
                            val total = record.acts.size + uncounted.size
                            if (record.acts.size > CARD_ACTS || uncounted.isNotEmpty()) {
                                p { a(href = CandidateLinks.acts(person.slug, measure.id), classes = "more-link") { +"Voir ses ${plural(total, "acte", "actes")}" } }
                            }
                        }
                    }
                }
            }
            nav(classes = "measure-nav") {
                attributes["aria-label"] = "Mesure précédente et suivante"
                catalog.measures.getOrNull(index - 1)?.let { previous -> a(href = CandidateLinks.compare(slugs, previous.id)) { +"Mesure précédente : ${previous.title}" } }
                catalog.measures.getOrNull(index + 1)?.let { next -> a(href = CandidateLinks.compare(slugs, next.id)) { +"Mesure suivante : ${next.title}" } }
            }
        }
        val others = catalog.measures.filter { it != measure }
        if (others.isNotEmpty()) {
            section {
                h2 { +"Les autres mesures" }
                div(classes = "table-scroll") {
                    attributes["tabindex"] = "0"
                    attributes["role"] = "region"
                    attributes["aria-label"] = "Les autres mesures, candidat par candidat"
                    table {
                        caption { +"Ce que disent les actes de chaque candidat, en un mot" }
                        thead { tr { th(scope = ThScope.col) { +"Mesure" }; selected.forEach { person -> th(scope = ThScope.col) { +person.name } } } }
                        tbody {
                            others.forEach { other ->
                                tr {
                                    th(scope = ThScope.row) { a(href = CandidateLinks.compare(slugs, other.id)) { +other.title } }
                                    selected.forEach { person ->
                                        val record = catalog.record(person.slug, other)
                                        td {
                                            +record.verdict.label
                                            if (record.verdict == MeasureVerdict.CONTRADICTED) +" : ${record.forCount} pour, ${record.againstCount} contre"
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        p(classes = "muted") { +METHOD_LINE }
    }
}

// ---------------------------------------------------------------------------------------------
// Every act of a candidate on a measure

fun HTML.actsDocument(data: DeciderData, person: PersonSheet, measure: ActMeasure, filter: ActFilter = ActFilter.ALL) {
    val record = data.acts.record(person.slug, measure)
    val uncounted = data.uncountedActs(person, measure).filter { filter.accepts(it.kind) }
    siteLayout(pageTitle = "${person.name} : ${measure.title}", currentSpace = Space.DECIDER, currentPath = CandidateLinks.ELECTIONS, personData = notice(data, person)) {
        p { a(href = CandidateLinks.candidate(person.slug)) { +"Fiche de ${person.name}" } }
        personHead(person, level = 1, line = measure.title, link = false)
        p(classes = if (record.verdict == MeasureVerdict.CONTRADICTED) "verdict-word verdict-contradicted" else "verdict-word") {
            +record.verdict.label
            if (record.acts.isNotEmpty()) +" : ${record.forCount} pour, ${record.againstCount} contre"
        }
        data.propositions[measure.id]?.let { p(classes = "muted") { +"Proposition comparée : $it" } }
        nav(classes = "sub-tabs") {
            attributes["aria-label"] = "Types d’actes"
            ul {
                ActFilter.entries.forEach { item ->
                    li {
                        a(href = CandidateLinks.acts(person.slug, measure.id, item)) {
                            if (item == filter) attributes["aria-current"] = "page"
                            +item.label
                        }
                    }
                }
            }
        }
        val acts = record.acts.filter { filter.accepts(it.kind) }
        section {
            h2 { +plural(acts.size, "acte qui prend position", "actes qui prennent position") }
            if (acts.isEmpty()) p(classes = "muted") { +"Aucun acte de ce type relevé à ce jour." }
            ul(classes = "act-list") { acts.forEach { act -> li { actRow(act, record) } } }
        }
        if (uncounted.isNotEmpty()) {
            section {
                h2 { +"Autres actes relevés, sans position sur la mesure" }
                p(classes = "muted") { +"Une autre proposition sur le même sujet, un vote de procédure ou sur un texte plus large : rien n’en est déduit pour ou contre la mesure." }
                ul(classes = "act-list") { uncounted.forEach { act -> li { personActRow(act, data, showMeasure = false) } } }
            }
        }
        p(classes = "muted") { +"Faits sourcés, sans commentaire. $METHOD_LINE" }
    }
}

/** One act of the sheet of a person: also those the comparator does not count. */
private fun FlowContent.personActRow(act: PersonAct, data: DeciderData, showMeasure: Boolean = true) {
    p(classes = "act-meta") {
        actDate(act.date, act.datePrecision)
        +" · ${act.kind.label}"
        if (showMeasure) data.acts.measure(act.measure)?.let { +" · ${it.title}" }
        +" · "
        span(classes = "act-position") { +act.position.label }
    }
    act.quote?.let { blockQuote { +quoted(it) } }
    act.description?.let { p(classes = "act-text") { +it } }
    act.ballot?.let { ballot ->
        p(classes = "act-text") {
            +listOfNotNull(
                ballot.number?.let { "Scrutin n° $it" },
                ballot.assembly,
                ballot.subject,
                act.vote?.let { "a voté : $it" },
                ballot.result?.let { "résultat : $it" },
            ).joinToString(" · ")
        }
    }
    act.nuance?.let { p(classes = "muted") { +it } }
    act.context?.let { p(classes = "muted") { +it.replaceFirstChar { c -> c.uppercase() } } }
    sourceLine(act.source)
}

// ---------------------------------------------------------------------------------------------
// The sheet of a candidate

private val PROGRAMME_WORDS: Map<String, String> = mapOf(
    "moins-de-10-points-releves" to "Moins de dix points relevés à ce jour.",
    "publie-non-releve" to "Un programme est publié ; ses points ne sont pas encore relevés.",
    "non-releve" to "Aucun point relevé à ce jour : cela ne dit pas qu’aucun programme n’existe.",
    "sans-objet" to "Candidature retirée : programme non relevé.",
)

/**
 * The sheet (D-246): the status of the Constitution Citoyenne et Démocratique at the top, the programme in ten
 * points at least, the votes, the words, justice with the status of the procedure and the presumption of
 * innocence, money, the party. The same sections in the same order for everyone (method M17).
 */
fun HTML.candidateDocument(data: DeciderData, person: PersonSheet) {
    val status = data.constitutionStatus(person)
    val points = data.programmePoints(person)
    val votes = person.acts.filter { it.kind == ActKind.VOTE }
    val words = person.acts.filter { it.kind != ActKind.VOTE && it.kind != ActKind.PROGRAMME }
    val details = person.details
    siteLayout(pageTitle = person.name, currentSpace = Space.DECIDER, currentPath = CandidateLinks.ELECTIONS, personData = notice(data, person)) {
        p { a(href = CandidateLinks.ELECTIONS) { +"Tous les candidats" } }
        // The essential at the top: name, role, party, candidacy and its date.
        val statusLine = person.candidacy.status.label + (person.candidacy.declaredOn?.let { " le ${it.toFrench()}" } ?: "")
        personHead(person, level = 1, line = listOfNotNull(details.headline ?: person.candidacy.label, statusLine).joinToString(" · "), link = false)
        person.party?.let { party ->
            p { +"Parti : "; if (data.party(party.slug) != null) a(href = CandidateLinks.party(party.slug)) { +party.name } else +party.name }
        }
        details.website?.let { p { externalLink(it, "Site officiel") } }
        // The answer to the Constitution, very visible, with the same words for everyone.
        section(classes = if (status is ConstitutionStatus.Signed) "constitution-status is-signed" else "constitution-status") {
            id = "constitution"
            h2 { +"Constitution Citoyenne et Démocratique" }
            p(classes = "status-word") { +status.words }
            status.detail?.let { p { +it } }
            p { a(href = "/decider#pacte") { +"Lire la Constitution Citoyenne et Démocratique" } }
        }
        val measures = person.programme.measures
        // All the measures of the programme, quoted word for word, take the place of the old ten points.
        if (measures.isNotEmpty()) foldSection("programme", "Son programme", plural(measures.size, "mesure citée mot pour mot", "mesures citées mot pour mot"), emptyList(), open = true) { _ ->
            p(classes = "muted") { +"Chaque mesure est citée mot pour mot du programme, avec sa source ; seul le classement par thème est fait par l’IA, en cours de relecture." }
            ul {
                data.programmeThemes.themes.forEach { t ->
                    val n = measures.count { it.theme == t.id }
                    if (n > 0) li { a(href = ProgrammeLinks.of(listOf(person.slug), t.id, "")) { +t.title }; +" : ${plural(n, "mesure", "mesures")}" }
                }
            }
            p { a(href = ProgrammeLinks.of(listOf(person.slug), null, "")) { +"Lire toutes ses mesures, thème par thème" } }
        } else {
        val programmeLine = if (points.isEmpty()) "aucun point relevé à ce jour" else plural(points.size, "point relevé", "points relevés")
        foldSection("programme", if (points.size >= Programme.MIN_POINTS) "Son programme en ${points.size} points" else "Son programme", programmeLine, groupedSources(points.map { it.source }), open = true) { notes ->
            if (points.size < Programme.MIN_POINTS) p(classes = "notice") { +(PROGRAMME_WORDS[person.programme.statusId] ?: "Moins de dix points relevés à ce jour.") }
            person.programme.note?.let { p(classes = "muted") { +it } }
            if (points.isNotEmpty()) {
                ol(classes = "programme-points") {
                    points.forEach { point ->
                        li {
                            p { point.theme?.let { span(classes = "muted") { +"$it · " } }; strong { +quoted(point.title) } }
                            point.detail?.let { p { +it } }
                            point.quote?.let { blockQuote { +quoted(it) } }
                            notes.of(point.source)?.let { p(classes = "muted") { +"source $it" } }
                        }
                    }
                }
            }
        }
        }
        foldSection("votes", "Ses votes au Parlement", if (votes.isEmpty()) "aucun vote relevé" else plural(votes.size, "vote relevé", "votes relevés")) { _ ->
            if (votes.isEmpty()) p(classes = "muted") { +"Aucun vote relevé à ce jour. Sans mandat parlementaire, il n’y a pas de vote à relever." }
            ul(classes = "act-list") { votes.forEach { act -> li { personActRow(act, data) } } }
        }
        val contradictedMeasures = data.acts.measures.filter { measure -> data.acts.record(person.slug, measure).let { it.verdict == MeasureVerdict.CONTRADICTED } }
        val wordsLine = listOfNotNull(
            if (words.isEmpty()) "aucune déclaration relevée" else plural(words.size, "déclaration ou acte", "déclarations ou actes"),
            contradictedMeasures.size.takeIf { it > 0 }?.let { "s’est contredit sur " + plural(it, "mesure", "mesures") },
            person.contradictedStatements.size.takeIf { it > 0 }?.let { plural(it, "déclaration contredite par les faits", "déclarations contredites par les faits") },
        ).joinToString(" · ")
        foldSection("paroles", "Paroles et actes", wordsLine) { _ ->
            if (words.isEmpty() && person.contradictedStatements.isEmpty()) p(classes = "muted") { +"Aucune déclaration relevée à ce jour." }
            ul(classes = "act-list") { words.forEach { act -> li { personActRow(act, data) } } }
            if (contradictedMeasures.isNotEmpty()) {
                h3 { +"S’est contredit sur ${plural(contradictedMeasures.size, "mesure", "mesures")}" }
                ul(classes = "row-list") { contradictedMeasures.forEach { measure -> li { a(href = CandidateLinks.acts(person.slug, measure.id)) { +measure.title } } } }
            }
            person.contradictedStatements.forEach { statement ->
                article(classes = "tint") {
                    h3 { span(classes = "contradiction") { +"Déclaration contredite par les faits" } }
                    p(classes = "act-meta") { actDate(statement.date); statement.context?.let { +" · $it" } }
                    blockQuote { +quoted(statement.quote) }
                    p { strong { +"Le fait : " }; +statement.fact }
                    statement.checkedBy?.let { p(classes = "muted") { +"Vérification : $it" } }
                    sourceLine(statement.source)
                }
            }
        }
        careerSection(person)
        val justiceLine = when {
            person.justice.isEmpty() -> "aucune procédure relevée"
            else -> plural(person.justice.size, "procédure", "procédures") + person.justice.count { !it.final }.takeIf { it > 0 }?.let { ", dont $it non définitive" + if (it > 1) "s" else "" }.orEmpty()
        }
        foldSection("justice", "Justice", justiceLine, groupedSources(person.justice.flatMap { c -> c.steps.map { it.source } })) { notes ->
            if (person.justice.isEmpty()) p(classes = "muted") { +"Aucune procédure relevée à ce jour dans les décisions et communiqués officiels." }
            person.justice.forEach { case ->
                article(classes = "justice-case") {
                    h3 { +case.title }
                    p { strong { +"Statut de la procédure : " }; +case.statusLabel; +(if (case.final) " · décision définitive" else " · décision non définitive") }
                    case.alleged?.let { p { strong { +"Faits reprochés : " }; +it } }
                    if (!case.final) p(classes = "notice presumption") { strong { +"Présomption d’innocence. " }; +(case.presumption ?: "Aucune décision définitive n’a été rendue : la personne est présumée innocente.") }
                    ol(classes = "act-list") {
                        case.steps.forEach { step ->
                            li {
                                p(classes = "act-meta") { actDate(step.date); step.court?.let { +" · $it" }; if (step.official) +" · source officielle"; notes.of(step.source)?.let { +" · source $it" } }
                                p(classes = "act-text") { +step.description }
                            }
                        }
                    }
                }
            }
            person.justiceNote?.let { p(classes = "muted") { +it } }
        }
        moneySection(person)
        resultsSection(person)
        pollsSection(person)
        pressSection(person)
        val party = person.party
        foldSection("parti", "Son parti", party?.name ?: "aucun parti relevé") { _ ->
            if (party == null) p(classes = "muted") { +"Aucun parti relevé." }
            else p { if (data.party(party.slug) != null) a(href = CandidateLinks.party(party.slug)) { +party.name } else +party.name }
        }
        if (person.candidacy.sources.isNotEmpty() || person.unverified.isNotEmpty()) {
            foldSection("sources", "Sources de la candidature", listOfNotNull(person.candidacy.sources.size.takeIf { it > 0 }?.let { plural(it, "source", "sources") }, person.unverified.size.takeIf { it > 0 }?.let { "$it non vérifié" + if (it > 1) "s" else "" }).joinToString(" · "), groupedSources(person.candidacy.sources)) { _ ->
                if (person.unverified.isNotEmpty()) {
                    h3 { +"Ce qui n’a pas pu être vérifié" }
                    ul { person.unverified.forEach { li { +it } } }
                }
            }
        }
        if (person.candidacy.status == CandidacyStatus.DECLARED) p { a(href = CandidateLinks.COMPARE, classes = "button") { +"Comparer avec un autre candidat" } }
        p(classes = "muted") { +"Fiche identique pour tous. Faits sourcés, sans commentaire, aucune note, aucun classement." }
    }
}

// ---------------------------------------------------------------------------------------------
// A party

fun HTML.partyDocument(data: DeciderData, party: PartySheet) {
    val details = party.details
    siteLayout(pageTitle = party.name, currentSpace = Space.DECIDER, currentPath = CandidateLinks.ELECTIONS, personData = notice(data)) {
        p { a(href = org.politisationpopulairefrancaise.web.voir.VoirListLinks.PARTIES) { +"Tous les partis" }; +" · "; a(href = CandidateLinks.ELECTIONS) { +"Tous les candidats" } }
        h1 { +party.name; details.acronym?.takeIf { it != party.name }?.let { +" ($it)" } }
        val head = listOfNotNull(
            details.currentLeaders.joinToString(", ") { "${it.name} (${it.role.replaceFirstChar { c -> c.lowercase() }})" }.ifEmpty { null }?.let { "Direction : $it" },
            details.foundedOn?.let { "Fondé en ${it.toFrench()}" },
        )
        head.forEach { p { +it } }
        details.website?.let { p { externalLink(it, "Site officiel") } }
        details.presentation?.let { p(classes = "en-bref") { +it } }
        leadersSection(data, party)
        foldSection("membres", "Personnes rattachées", if (party.members.isEmpty()) "aucune personne relevée" else plural(party.members.size, "personne", "personnes"), open = details.leaders.isEmpty()) { _ ->
            if (party.members.isEmpty()) p(classes = "muted") { +"Aucune personne relevée." }
            ul(classes = "row-list") {
                party.members.forEach { member ->
                    li {
                        if (data.person(member.slug) != null) a(href = CandidateLinks.candidate(member.slug)) { +member.name } else +member.name
                        val detail = listOfNotNull(member.role, member.status?.label).joinToString(" · ")
                        if (detail.isNotEmpty()) span(classes = "muted") { +" · $detail" }
                    }
                }
            }
        }
        electedSection(party)
        financesSection(party)
        bodiesSection(party)
        if (party.sources.isNotEmpty()) {
            section {
                h2 { +"Sources" }
                party.sources.forEach { sourceLine(it) }
            }
        }
        p(classes = "muted") { +"Fiche identique pour tous les partis. Faits sourcés, aucune note, aucun classement." }
    }
}

fun HTML.candidateNotFoundDocument() {
    siteLayout(pageTitle = "Page introuvable", currentSpace = Space.DECIDER, currentPath = CandidateLinks.ELECTIONS) {
        h1 { +"Page introuvable" }
        p { +"Cette fiche n’existe pas ou n’est plus publiée." }
        p { a(href = CandidateLinks.ELECTIONS) { +"Tous les candidats" } }
    }
}
