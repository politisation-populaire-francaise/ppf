package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusationCatalog
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.Fact

/*
 * « Justice et probité » after the owner's decision of 12 November 2026 (contract, section 10.6: « on inscrit toutes
 * les condamnations, on met en évidence celle concernant les violences, les VSS etc, on inscrit même les accusations,
 * leur nombre etc tout ce qui est public »), read from the models of the ballots block (`core/elections/justice/`):
 * the domain of a case ([JusticeDomain.of]) and the public accusations ([PublicAccusationCatalog]). Facts listed and
 * counted the same way for everyone; nothing ranks or sorts anyone.
 *
 * Legal limit that stays (code pénal, articles 133-11 and 133-16): an amnestied conviction, or one erased by
 * rehabilitation, is never recalled; the data base checks it before a conviction enters, never this code.
 */

interface JusticeSource {
    /** False while no model of the domains is on the device: the criteria by domain then say so, for everyone. */
    val domainsPublished: Boolean

    /** The domain of a case of « Voir »; a case that says none is counted under « Autres infractions » (rule of the ballots block). */
    fun domainOf(case: Fact): JusticeDomain?

    /** The public accusations against [candidate], most recent first; null while nothing of this kind is published, for anyone. */
    fun accusationsOf(candidate: ContentAddress): List<PublicAccusation>?

    companion object {
        val NONE: JusticeSource = object : JusticeSource {
            override val domainsPublished: Boolean = false
            override fun domainOf(case: Fact): JusticeDomain? = null
            override fun accusationsOf(candidate: ContentAddress): List<PublicAccusation>? = null
        }
    }
}

/** The models of the ballots block, as the comparator reads them. */
class CatalogJustice(private val accusations: PublicAccusationCatalog) : JusticeSource {
    override val domainsPublished: Boolean = true
    override fun domainOf(case: Fact): JusticeDomain = JusticeDomain.of(case.article.event) ?: JusticeDomain.OTHER
    override fun accusationsOf(candidate: ContentAddress): List<PublicAccusation> = accusations.of(candidate)
}

/**
 * The numbers of a criterion of justice, counted the same way for everyone (owner's decision, section 10.6): final
 * convictions, procedures still going on, public accusations, and ends without a conviction (acquittals, dismissals,
 * no further action). Shown beside the list; never used to sort anyone. Disciplinary sanctions and decisions of the
 * judge of the election are counted apart ([nonPenal]): they are not criminal convictions.
 */
data class JusticeCounts(val convictions: Int, val ongoing: Int, val accusations: Int, val endedWithoutConviction: Int, val nonPenal: Int = 0)
