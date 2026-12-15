package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.justice.JusticeCount
import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.elections.justice.JusticeSection
import org.politisationpopulairefrancaise.core.elections.justice.JusticeSummary
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.elections.justice.JusticeCase as DomainCase

/*
 * The tab « Affaires judiciaires » (owner's decisions of 12 November 2026, contract sections 10.4 and 10.6: « on
 * inscrit toutes les condamnations, on met en évidence celle concernant les violences, les VSS etc, on inscrit même
 * les accusations, leur nombre etc tout ce qui est public »), by the method M17 of the cahier fonctionnel.
 *
 * The domains, the sections, the public accusations and their numbers are those of the ballots lot
 * (`core/elections/justice/`): the sheet arranges them for its tab and computes nothing of its own. In each section,
 * the final convictions, the procedures in course with their exact stage, the public accusations (always « allégué »,
 * always attributed), then the acquittals, dismissals and cases closed. The presumption of innocence is recalled. A
 * conviction erased by an amnesty or a rehabilitation is not there: the database does not record it.
 */

/** Where a judicial case stands, in the groups every section lists, in this order. */
enum class CaseOutcome {
    FINAL_CONVICTION,
    ONGOING,
    ENDED_WITHOUT_CONVICTION,

    /** A disciplinary sanction or a decision of the judge of the election: not a criminal conviction. */
    NON_PENAL,
    ;

    companion object {
        fun of(stage: ProcedureStage): CaseOutcome = when {
            !stage.penal -> NON_PENAL
            stage == ProcedureStage.FINAL_CONVICTION -> FINAL_CONVICTION
            stage.endedWithoutConviction -> ENDED_WITHOUT_CONVICTION
            else -> ONGOING
        }
    }
}

/** A judicial case of « Voir » with its domain; [domain] is null when the content does not say it (the screen then says so). */
data class CandidateCase(val fact: Fact, val domain: JusticeDomain?) {
    val outcome: CaseOutcome? get() = fact.procedure?.let { CaseOutcome.of(it) }
    val section: JusticeSection get() = JusticeSection.of(domain)
}

/** One section of the tab: its numbers (from the summary of the ballots lot), its cases by outcome and its accusations. */
data class JusticeSectionContent(
    val section: JusticeSection,
    val counts: JusticeCount,
    val finalConvictions: List<CandidateCase>,
    val ongoing: List<CandidateCase>,
    val accusations: List<PublicAccusation>,
    val endedWithoutConviction: List<CandidateCase>,
    /** Disciplinary sanctions and decisions of the judge of the election, listed apart: never criminal convictions. */
    val nonPenal: List<CandidateCase> = emptyList(),
)

/** The four sections of the tab, in their order (the violences first), each one present even when empty. */
class JusticeBoard(val sections: List<JusticeSectionContent>, val summary: JusticeSummary) {
    fun of(section: JusticeSection): JusticeSectionContent = sections.first { it.section == section }

    val isEmpty: Boolean get() = sections.all { it.counts.isEmpty }

    companion object {
        /**
         * [cases] are the judicial cases of « Voir » about the person, the latest first; [accusations] the public
         * accusations against them. A case without a domain is placed in « Autres infractions » and says that its
         * domain is not given: nothing is guessed from its words.
         */
        fun build(cases: List<Fact>, accusations: List<PublicAccusation>): JusticeBoard {
            val placed = cases.mapNotNull { fact -> DomainCase.of(fact)?.let { CandidateCase(fact, it.domain) } }
            val summary = JusticeSummary.of(cases.mapNotNull { DomainCase.of(it) }, accusations)
            return JusticeBoard(
                sections = JusticeSection.ORDER.map { section ->
                    val mine = placed.filter { it.section == section }
                    JusticeSectionContent(
                        section = section,
                        counts = summary.of(section),
                        finalConvictions = mine.filter { it.outcome == CaseOutcome.FINAL_CONVICTION },
                        ongoing = mine.filter { it.outcome == CaseOutcome.ONGOING },
                        accusations = accusations.filter { it.section == section },
                        endedWithoutConviction = mine.filter { it.outcome == CaseOutcome.ENDED_WITHOUT_CONVICTION },
                        nonPenal = mine.filter { it.outcome == CaseOutcome.NON_PENAL },
                    )
                },
                summary = summary,
            )
        }
    }
}
