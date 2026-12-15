package org.politisationpopulairefrancaise.core.elections.justice

import org.politisationpopulairefrancaise.core.voir.ProcedureStage

/**
 * The figures of one section or one domain of the tab « Affaires judiciaires » (section 10.6), counted the same way
 * for everyone. The screens show them with the cases and the accusations themselves, never alone, and never as a
 * total, a rate or a rank.
 */
data class JusticeCount(
    /** Cases at the stage « condamnation définitive ». */
    val finalConvictions: Int = 0,
    /** Cases still under way: investigation, indictment, trial, first-instance conviction, appeal. Presumption of innocence. */
    val ongoingProcedures: Int = 0,
    /** Public accusations, whatever followed them. */
    val publicAccusations: Int = 0,
    /** Cases ended without a conviction: acquittals, dismissals, no further action. */
    val endedWithoutConviction: Int = 0,
    /** Disciplinary sanctions and decisions of the judge of the election: never criminal convictions. */
    val nonPenalDecisions: Int = 0,
) {
    operator fun plus(other: JusticeCount): JusticeCount = JusticeCount(
        finalConvictions + other.finalConvictions,
        ongoingProcedures + other.ongoingProcedures,
        publicAccusations + other.publicAccusations,
        endedWithoutConviction + other.endedWithoutConviction,
        nonPenalDecisions + other.nonPenalDecisions,
    )

    val isEmpty: Boolean get() = this == JusticeCount()
}

/**
 * The figures of one person, by section and by domain: every section and every domain is present, with zeros when
 * nothing is published, so that the same block is shown for everyone and an empty block is said empty.
 *
 * The rule, the same for all and published with the figures:
 * - each case of « Voir » counts once, at the stage of its procedure: a conviction under appeal is a procedure under
 *   way, not a final conviction;
 * - each public accusation counts once, as an accusation, whatever followed it, even when a case of « Voir » followed
 *   it (that case is counted too, at its own stage): the two figures say two different things;
 * - the number of persons who accuse, given by a source, is shown with its accusation, never added up;
 * - a case without a domain is counted under « Autres infractions » ([unclassifiedCases] says how many).
 */
data class JusticeSummary(
    val bySection: Map<JusticeSection, JusticeCount>,
    val byDomain: Map<JusticeDomain, JusticeCount>,
    /** Cases of « Voir » whose domain is not said: counted under « Autres infractions », to be classified by the team. */
    val unclassifiedCases: Int,
) {
    fun of(section: JusticeSection): JusticeCount = bySection.getValue(section)

    fun of(domain: JusticeDomain): JusticeCount = byDomain.getValue(domain)

    companion object {
        fun of(cases: List<JusticeCase>, accusations: List<PublicAccusation>): JusticeSummary {
            val byDomain = JusticeDomain.entries.associateWith { JusticeCount() }.toMutableMap()
            cases.forEach { case ->
                val domain = case.domain ?: JusticeDomain.OTHER
                byDomain[domain] = byDomain.getValue(domain) + countOf(case.stage)
            }
            accusations.forEach { accusation ->
                byDomain[accusation.domain] = byDomain.getValue(accusation.domain) + JusticeCount(publicAccusations = 1)
            }
            val bySection = JusticeSection.entries.associateWith { section ->
                section.domains.fold(JusticeCount()) { sum, domain -> sum + byDomain.getValue(domain) }
            }
            return JusticeSummary(bySection, byDomain, unclassifiedCases = cases.count { it.domain == null })
        }

        /** One case at [stage]. */
        fun countOf(stage: ProcedureStage): JusticeCount = when {
            !stage.penal -> JusticeCount(nonPenalDecisions = 1)
            stage == ProcedureStage.FINAL_CONVICTION -> JusticeCount(finalConvictions = 1)
            stage.endedWithoutConviction -> JusticeCount(endedWithoutConviction = 1)
            else -> JusticeCount(ongoingProcedures = 1)
        }
    }
}
