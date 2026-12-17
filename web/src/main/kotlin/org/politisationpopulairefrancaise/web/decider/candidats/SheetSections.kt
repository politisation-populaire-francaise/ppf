package org.politisationpopulairefrancaise.web.decider.candidats

import kotlinx.html.FlowContent
import kotlinx.html.UL
import kotlinx.html.a
import kotlinx.html.details
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.id
import kotlinx.html.li
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.summary
import kotlinx.html.ul
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.core.decider.reel.PartySheet
import org.politisationpopulairefrancaise.core.decider.reel.PersonSheet
import org.politisationpopulairefrancaise.core.decider.reel.SourceRef
import org.politisationpopulairefrancaise.core.decider.reel.eurosText
import org.politisationpopulairefrancaise.core.decider.reel.groupedSources
import org.politisationpopulairefrancaise.core.decider.reel.numberText
import org.politisationpopulairefrancaise.core.decider.reel.plural
import org.politisationpopulairefrancaise.web.voir.externalLink

/*
 * The sections of the real sheets on the site (D-278): each one folded in a `details` element (no script), its
 * title and the line of what it holds always visible, its facts then its sources together, numbered, each fact
 * naming the number of its source. A part the file does not give is not written at all.
 */

/** The numbers of the sources of a section, by address. */
internal class SourceNotes(val sources: List<SourceRef>) {
    private val numbers = sources.mapIndexed { index, source -> source.url to index + 1 }.toMap()

    fun of(source: SourceRef?): Int? = source?.let { numbers[it.url] }
}

/** A folded section of a sheet; [open] for the one to read first. */
internal fun FlowContent.foldSection(
    id: String,
    title: String,
    summary: String?,
    sources: List<SourceRef> = emptyList(),
    open: Boolean = false,
    body: FlowContent.(SourceNotes) -> Unit,
) {
    section(classes = "sheet-section") {
        this.id = id
        details {
            if (open) attributes["open"] = "open"
            summary {
                h2 { +title }
                summary?.let { span(classes = "muted fold-line") { +it } }
            }
            val notes = SourceNotes(sources)
            body(notes)
            sourceNotes(sources)
        }
    }
}

/** The sources of a section, numbered, at its end. */
internal fun FlowContent.sourceNotes(sources: List<SourceRef>) {
    if (sources.isEmpty()) return
    h3(classes = "sources-title") { +"Sources" }
    ol(classes = "source-notes") {
        sources.forEach { source ->
            li {
                source.publisher?.let { +"$it : " }
                externalLink(source.url, source.title)
                source.consultedOn?.let { span(classes = "muted") { +" Consulté le ${it.toFrench()}." } }
            }
        }
    }
}

/** One fact: its title, its lines, and in quiet words its date and the number of its source. */
internal fun UL.noteFact(title: String?, lines: List<String?>, source: Int?, quiet: List<String?> = emptyList()) {
    li {
        title?.let { p { strong { +it } } }
        lines.filterNotNull().forEach { p { +it } }
        val muted = quiet.filterNotNull() + listOfNotNull(source?.let { "source $it" })
        if (muted.isNotEmpty()) p(classes = "muted") { +muted.joinToString(" · ") }
    }
}

// ---------------------------------------------------------------------------------------------
// The optional parts of the sheet of a person

internal fun FlowContent.careerSection(person: PersonSheet) {
    val career = person.details.career
    if (career.isEmpty()) return
    foldSection("parcours", "Parcours et mandats", plural(career.size, "étape", "étapes") + career.count { it.current }.takeIf { it > 0 }?.let { ", dont $it en cours" }.orEmpty(), groupedSources(career.map { it.source })) { notes ->
        ul(classes = "row-list") {
            career.forEach { step ->
                noteFact(listOfNotNull(step.title, step.place).joinToString(", "), emptyList(), notes.of(step.source), listOf(if (step.current) "En cours" + (step.period?.let { ", $it" }.orEmpty()) else step.period))
            }
        }
    }
}

internal fun FlowContent.moneySection(person: PersonSheet) {
    val hatvp = person.details.hatvp
    val accounts = person.details.campaignAccounts
    if (hatvp.isEmpty() && accounts.isEmpty()) {
        foldSection("argent", "Argent et intérêts", "Aucune déclaration officielle relevée à ce jour") { _ ->
            p(classes = "muted") { +"Aucune déclaration officielle relevée à ce jour (patrimoine, intérêts, comptes de campagne)." }
        }
        return
    }
    foldSection("argent", "Argent et intérêts", plural(hatvp.size + accounts.size, "élément publié", "éléments publiés"), groupedSources(hatvp.map { it.source } + accounts.map { it.source })) { notes ->
        if (hatvp.isNotEmpty()) {
            h3 { +"Déclarations à la HATVP" }
            ul(classes = "row-list") {
                hatvp.forEach { d ->
                    val dates = listOfNotNull(d.filedOn?.let { "déposée le ${it.toFrench()}" }, d.publishedOn?.let { "publiée le ${it.toFrench()}" }).joinToString(", ").ifEmpty { null }
                    noteFact(d.kindLabel, listOf(d.mandate), notes.of(d.source), listOf(dates))
                }
            }
        }
        if (accounts.isNotEmpty()) {
            h3 { +"Comptes de campagne" }
            ul(classes = "row-list") {
                accounts.forEach { a ->
                    noteFact(
                        listOfNotNull(a.election, a.year?.toString()).joinToString(", "),
                        listOf(a.spentEuros?.let { "Dépenses : ${eurosText(it)}" }, a.refundEuros?.let { "Remboursement : ${eurosText(it)}" }, a.decisionLabel),
                        notes.of(a.source),
                    )
                }
            }
        }
    }
}

internal fun FlowContent.resultsSection(person: PersonSheet) {
    val results = person.details.electionResults
    if (results.isEmpty()) return
    foldSection("resultats", "Résultats aux élections passées", plural(results.size, "résultat officiel", "résultats officiels"), groupedSources(results.map { it.source })) { notes ->
        ul(classes = "row-list") {
            results.forEach { r ->
                val figures = listOfNotNull(r.votes?.let { "${numberText(it)} voix" }, r.share?.let { "$it\u00A0% des suffrages exprimés" }).joinToString(", ").ifEmpty { null }
                noteFact(r.title, listOf(r.territory, figures, r.outcome), notes.of(r.source), listOf(r.date.toFrench()))
            }
        }
    }
}

internal fun FlowContent.pollsSection(person: PersonSheet) {
    val polls = person.details.polls
    if (polls.isEmpty()) return
    foldSection("sondages", "Sondages publiés", plural(polls.size, "sondage", "sondages"), groupedSources(polls.map { it.source })) { notes ->
        p(classes = "muted") { +"Qui a fait le sondage, pour qui, quand et auprès de combien de personnes, d’après sa notice à la Commission des sondages. Les chiffres sont dans la notice : aucun n’est repris ici, ni moyenne ni classement." }
        person.details.pollsNote?.let { p(classes = "muted") { +it } }
        ul(classes = "row-list") {
            polls.forEach { poll ->
                noteFact(
                    poll.institute,
                    listOf(poll.sponsor?.let { "Pour $it" }, "Terrain ${poll.fieldwork}", poll.sample?.let { "Échantillon : ${numberText(it)} personnes" }),
                    notes.of(poll.source),
                    listOf(poll.notice?.let { "notice n° $it" }),
                )
            }
        }
    }
}

internal fun FlowContent.pressSection(person: PersonSheet) {
    val press = person.details.press
    if (press.isEmpty()) return
    foldSection("presse", "Revue de presse", plural(press.size, "article", "articles")) { _ ->
        p(classes = "muted") { +"Titre, média et date de chaque article, avec son lien. Le texte des articles n’est pas reproduit." }
        ul(classes = "row-list") {
            press.forEach { article ->
                li {
                    p { externalLink(article.url, article.title) }
                    p(classes = "muted") { +listOfNotNull(article.medium, article.date?.toFrench()).joinToString(" · ") }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The optional parts of the sheet of a party

internal fun FlowContent.leadersSection(data: DeciderData, party: PartySheet) {
    val leaders = party.details.leaders
    if (leaders.isEmpty()) return
    foldSection("direction", "Direction", party.details.currentLeaders.joinToString(", ") { it.name }.ifEmpty { null }, groupedSources(leaders.map { it.source }), open = true) { notes ->
        listOf(party.details.currentLeaders to null, party.details.formerLeaders to "Avant").forEach { (list, heading) ->
            if (list.isEmpty()) return@forEach
            heading?.let { h3 { +it } }
            ul(classes = "row-list") {
                list.forEach { leader ->
                    li {
                        p {
                            val sheet = leader.slug?.let(data::person)
                            if (sheet != null) a(href = CandidateLinks.candidate(sheet.slug)) { strong { +leader.name } } else strong { +leader.name }
                        }
                        p(classes = "muted") { +listOfNotNull(leader.role, leader.period, notes.of(leader.source)?.let { "source $it" }).joinToString(" · ") }
                    }
                }
            }
        }
    }
}

internal fun FlowContent.electedSection(party: PartySheet) {
    val elected = party.details.elected
    if (elected.isEmpty()) return
    foldSection("elus", "Élus", elected.joinToString(" · ") { "${it.count} ${it.mandate.lowercase()}" }, groupedSources(elected.map { it.source })) { notes ->
        ul(classes = "row-list") { elected.forEach { e -> noteFact("${e.count} ${e.mandate.lowercase()}", listOf(e.group), notes.of(e.source), listOf(e.on?.let { "au ${it.toFrench()}" })) } }
    }
}

internal fun FlowContent.financesSection(party: PartySheet) {
    val finances = party.details.finances
    if (finances.isEmpty()) return
    val last = finances.first()
    val line = listOfNotNull("Exercice ${last.year}", last.publicFundingEuros?.let { "aide publique : ${eurosText(it)}" }).joinToString(" · ")
    foldSection("finances", "Comptes et aide publique", line, groupedSources(finances.map { it.source })) { notes ->
        ul(classes = "row-list") {
            finances.forEach { f ->
                noteFact(
                    "Exercice ${f.year}",
                    listOf(
                        f.publicFundingEuros?.let { "Aide publique : ${eurosText(it)}" },
                        f.incomeEuros?.let { "Recettes : ${eurosText(it)}" },
                        f.spendingEuros?.let { "Dépenses : ${eurosText(it)}" },
                        f.donationsEuros?.let { "Dons : ${eurosText(it)}" },
                        f.membershipEuros?.let { "Cotisations : ${eurosText(it)}" },
                    ),
                    notes.of(f.source),
                )
            }
        }
    }
}

internal fun FlowContent.bodiesSection(party: PartySheet) {
    val bodies = party.details.bodies
    if (bodies.isEmpty()) return
    foldSection("instances", "Instances", bodies.joinToString(", ") { it.name }, groupedSources(bodies.map { it.source })) { notes ->
        ul(classes = "row-list") { bodies.forEach { b -> noteFact(b.name, listOf(b.role), notes.of(b.source)) } }
    }
}
