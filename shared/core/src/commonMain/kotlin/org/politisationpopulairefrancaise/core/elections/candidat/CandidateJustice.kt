package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/*
 * The tab « Affaires judiciaires » (owner's decisions of 12 November 2026, contract sections 10.4 and 10.6: « on
 * inscrit toutes les condamnations, on met en évidence celle concernant les violences, les VSS etc, on inscrit même
 * les accusations, leur nombre etc tout ce qui est public »), by the method M17 of the cahier fonctionnel.
 *
 * Every case carries a domain. The violences and the sexist and sexual violences come first, in their own section,
 * then probity and public money, the exercise of the functions, the other offences. Each section gives its numbers,
 * counted the same way for everyone; inside it, the final convictions, the procedures in course with their exact
 * stage, the public accusations (always « allégué », always attributed), then the acquittals, dismissals and cases
 * closed. The presumption of innocence is recalled. A conviction erased by an amnesty or a rehabilitation is not
 * there: the database does not record it (code pénal, articles 133-11 and 133-16).
 *
 * The domain and the type « accusation publique » belong to the ballots lot (`core/elections/justice/`, to come); the
 * sheet reads them through [CandidateJusticeSource] meanwhile.
 */

/** The domain of a judicial case or of a public accusation (contract, section 10.6). */
enum class JusticeDomain(val tagValue: String) {
    VIOLENCE("violences"),
    SEXUAL_VIOLENCE("violences-sexistes-et-sexuelles"),
    PROBITY("probite-et-argent-public"),
    OFFICE("exercice-des-fonctions"),
    OTHER("autres-infractions"),
    ;

    companion object {
        fun fromTag(value: String?): JusticeDomain? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/**
 * The sections of the tab, in their order: the violences and the sexist and sexual violences together and first,
 * then the others. The same four sections for everyone, each said empty when it is.
 */
enum class JusticeSection(val id: String, val domains: Set<JusticeDomain>) {
    VIOLENCE("violences-et-vss", setOf(JusticeDomain.VIOLENCE, JusticeDomain.SEXUAL_VIOLENCE)),
    PROBITY("probite-et-argent-public", setOf(JusticeDomain.PROBITY)),
    OFFICE("exercice-des-fonctions", setOf(JusticeDomain.OFFICE)),
    OTHER("autres-infractions", setOf(JusticeDomain.OTHER)),
    ;

    companion object {
        fun of(domain: JusticeDomain): JusticeSection = entries.first { domain in it.domains }
    }
}

/** Where a judicial case stands, in the four groups every section lists, in this order. */
enum class CaseOutcome {
    FINAL_CONVICTION,
    ONGOING,
    ENDED_WITHOUT_CONVICTION,
    ;

    companion object {
        fun of(stage: ProcedureStage): CaseOutcome = when {
            stage == ProcedureStage.FINAL_CONVICTION -> FINAL_CONVICTION
            stage.endedWithoutConviction -> ENDED_WITHOUT_CONVICTION
            else -> ONGOING
        }
    }
}

/** What became of a public accusation, as a source establishes it. */
enum class AccusationFollowUp(val tagValue: String) {
    COMPLAINT("plainte"),
    INVESTIGATION("enquete"),
    NO_FURTHER_ACTION("classement"),
    DISMISSAL("non-lieu"),
    ACQUITTAL("relaxe"),
    CONVICTION("condamnation"),
    /** The accuser was convicted of a slanderous denunciation (code pénal, article 226-10). */
    SLANDER_CONVICTION("condamnation-pour-denonciation-calomnieuse"),
    ;

    companion object {
        fun fromTag(value: String?): AccusationFollowUp? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/**
 * A public accusation (contract, section 10.6): made in public by identified persons, or reported by an identified
 * press investigation. Always « allégué », always attributed (« selon … »), with the number of persons who accuse as
 * the source gives it, the public answer of the person when there is one, and what became of it. Never a rumour
 * without an identified source; never an element of private life that is not an alleged or judged offence.
 */
data class PublicAccusation(
    val date: CivilDate,
    val domain: JusticeDomain,
    /** What is alleged, in neutral words, as the source reports it. */
    val allegation: String,
    /** Who says it: the exact attribution (« selon une enquête de … », « selon la plainte rendue publique de … »). */
    val according: String,
    /** The number of persons who accuse, as the source gives it; null when the source does not give a number. */
    val accusers: Int?,
    /** The public answer of the person, quoted, when there is one. */
    val response: String?,
    val responseSource: Source?,
    /** What became of the accusation, when a source says it. */
    val followUp: AccusationFollowUp?,
    val sources: List<Source>,
)

/** Where the sheet reads the domains of the cases and the public accusations. The same source for every candidate. */
interface CandidateJusticeSource {
    /** The domain of a judicial case of « Voir »; null when it is not given. */
    fun domainOf(case: Fact): JusticeDomain?

    /** The public accusations about [candidate], in any order. */
    fun accusationsOf(candidate: ContentAddress): List<PublicAccusation>

    /**
     * Until the ballots lot publishes its types: the domain written on the fact of « Voir » (`ppf-justice-domain`,
     * read here in the lot of the sheet), and no accusation.
     */
    object Provisional : CandidateJusticeSource {
        const val DOMAIN_TAG: String = "ppf-justice-domain"

        override fun domainOf(case: Fact): JusticeDomain? = JusticeDomain.fromTag(case.article.event.value(DOMAIN_TAG))

        override fun accusationsOf(candidate: ContentAddress): List<PublicAccusation> = emptyList()
    }
}

/** A judicial case of « Voir » with its domain; [domainGiven] is false when no domain was written (it is then said). */
data class JusticeCase(val fact: Fact, val domain: JusticeDomain, val domainGiven: Boolean) {
    val outcome: CaseOutcome? get() = fact.procedure?.let { CaseOutcome.of(it) }
}

/** The numbers of a section, counted the same way for everyone. Never added up into a total. */
data class JusticeCounts(val finalConvictions: Int, val ongoing: Int, val accusations: Int, val endedWithoutConviction: Int) {
    val isEmpty: Boolean get() = finalConvictions == 0 && ongoing == 0 && accusations == 0 && endedWithoutConviction == 0
}

/** One section of the tab: its cases by outcome and its accusations, the latest first. */
data class JusticeSectionContent(
    val section: JusticeSection,
    val finalConvictions: List<JusticeCase>,
    val ongoing: List<JusticeCase>,
    val accusations: List<PublicAccusation>,
    val endedWithoutConviction: List<JusticeCase>,
) {
    val counts: JusticeCounts get() = JusticeCounts(finalConvictions.size, ongoing.size, accusations.size, endedWithoutConviction.size)
}

/** The four sections of the tab, in their order, each one present even when empty. */
class JusticeBoard(val sections: List<JusticeSectionContent>) {
    fun of(section: JusticeSection): JusticeSectionContent = sections.first { it.section == section }

    val isEmpty: Boolean get() = sections.all { it.counts.isEmpty }

    companion object {
        /**
         * [cases] are the judicial cases of « Voir » about the person, the latest first. A case without a domain is
         * placed in « Autres infractions » and says that its domain is not given: nothing is guessed from its words.
         */
        fun build(cases: List<Fact>, accusations: List<PublicAccusation>, source: CandidateJusticeSource): JusticeBoard {
            val placed = cases.map { case ->
                val domain = source.domainOf(case)
                JusticeCase(case, domain ?: JusticeDomain.OTHER, domainGiven = domain != null)
            }
            val alleged = accusations.sortedWith(compareByDescending<PublicAccusation> { it.date }.thenBy { it.according })
            return JusticeBoard(
                JusticeSection.entries.map { section ->
                    val mine = placed.filter { it.domain in section.domains }
                    JusticeSectionContent(
                        section = section,
                        finalConvictions = mine.filter { it.outcome == CaseOutcome.FINAL_CONVICTION },
                        ongoing = mine.filter { it.outcome == CaseOutcome.ONGOING },
                        accusations = alleged.filter { it.domain in section.domains },
                        endedWithoutConviction = mine.filter { it.outcome == CaseOutcome.ENDED_WITHOUT_CONVICTION },
                    )
                },
            )
        }
    }
}
