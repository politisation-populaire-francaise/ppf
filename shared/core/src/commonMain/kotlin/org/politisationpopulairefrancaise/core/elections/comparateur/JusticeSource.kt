package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * « Justice et probité » after the owner's decision of 12 November 2026 (contract, section 10.6: « on inscrit toutes
 * les condamnations, on met en évidence celle concernant les violences, les VSS etc, on inscrit même les accusations,
 * leur nombre etc tout ce qui est public »). The domains of the cases and the type « accusation publique » belong to
 * the block of the ballots (`core/elections/justice/`, to come); until they are delivered the comparator only knows
 * this small port. Facts listed and counted the same way for everyone; nothing ranks or sorts anyone.
 *
 * Legal limit that stays (code pénal, articles 133-11 and 133-16): an amnestied conviction, or one erased by
 * rehabilitation, is never recalled; the data base checks it before a conviction enters, never this code.
 */

/** The domain of a case or of an accusation, as the source gives it. */
enum class CaseDomain(val id: String) {
    VIOLENCE("violences"),
    SEXUAL_VIOLENCE("vss"),
    PROBITY("probite"),
    FUNCTIONS("fonctions"),
    OTHER("autres"),
}

/**
 * An accusation made publicly by identified persons, or reported by an identified press investigation. Always
 * « allégué », attributed exactly, with the public answer of the person concerned when there is one, what became of
 * it, and the presumption of innocence. Never a rumour without an identified source.
 */
data class PublicAccusation(
    val person: ContentAddress,
    val domain: CaseDomain?,
    /** What is alleged, in the words of the source. */
    val summary: String,
    val date: CivilDate,
    /** « selon … »: who makes the accusation or reports it, exactly. */
    val attribution: String,
    /** How many persons accuse, as the source gives it (« trois personnes », « 12 plaignantes »); null when it does not say. */
    val accusers: String?,
    /** The public answer of the person concerned, when there is one. */
    val response: String?,
    /** What became of it (complaint, investigation, dismissal, acquittal, conviction for false accusation…), when known. */
    val outcome: String?,
    val sources: List<Source>,
    val content: ContentAddress? = null,
)

interface JusticeSource {
    /** False while the domains of the cases are not published: the criteria by domain then say so, for everyone. */
    val domainsPublished: Boolean

    /** The domain of a case of « Voir »; null when it has none yet. */
    fun domainOf(case: Fact): CaseDomain?

    /** The public accusations against [candidate], most recent first; null while nothing of this kind is published, for anyone. */
    fun accusationsOf(candidate: ContentAddress): List<PublicAccusation>?

    companion object {
        val NONE: JusticeSource = object : JusticeSource {
            override val domainsPublished: Boolean = false
            override fun domainOf(case: Fact): CaseDomain? = null
            override fun accusationsOf(candidate: ContentAddress): List<PublicAccusation>? = null
        }
    }
}

/** Domains and accusations held in memory: the tests, and the adapter of the real model. */
class InMemoryJustice(
    private val domains: Map<ContentAddress, CaseDomain>,
    private val accusations: Map<ContentAddress, List<PublicAccusation>>,
) : JusticeSource {
    override val domainsPublished: Boolean = true
    override fun domainOf(case: Fact): CaseDomain? = domains[case.address]
    override fun accusationsOf(candidate: ContentAddress): List<PublicAccusation> =
        accusations[candidate].orEmpty().sortedByDescending { it.date }
}

/**
 * The numbers of a criterion of justice, counted the same way for everyone (owner's decision, section 10.6): final
 * convictions, procedures still going on, public accusations, and ends without a conviction (acquittals, dismissals,
 * no further action). Shown beside the list; never used to sort anyone.
 */
data class JusticeCounts(val convictions: Int, val ongoing: Int, val accusations: Int, val endedWithoutConviction: Int)
