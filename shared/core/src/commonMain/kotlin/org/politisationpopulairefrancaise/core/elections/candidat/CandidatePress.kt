package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * « Dans la presse » (owner's words of 12 November 2026: « et on affiche sa réputation publique »; contract, section
 * 10.5): under the figures of the participation, identified mentions of the press, each one attributed (medium,
 * date, link) with a short, exact quotation. PPF adds no adjective and no label of its own; the same block for
 * everyone, said empty when it is. The method is M17 of the cahier fonctionnel.
 *
 * The type of content « mention de presse » belongs to the ballots lot (to come); the sheet reads it through
 * [CandidatePressSource] meanwhile.
 */

/** One mention of the press about a person and a criterion. The screens show the medium and the date; the title stays in the data. */
data class PressMention(
    /** The medium, as it names itself. */
    val media: String,
    val date: CivilDate,
    /** The exact title of the article: kept, not shown. */
    val title: String,
    /** The page of the article (https). */
    val url: String,
    /** A short, exact quotation of the article. */
    val quote: String,
)

/** Where the sheet reads the mentions of the press. The same source for every candidate. */
interface CandidatePressSource {
    /** The mentions about [candidate] for [criterion] ([PARTICIPATION]…), in any order; empty when none is held. */
    fun mentionsOf(candidate: ContentAddress, criterion: String): List<PressMention>

    /** No mention is integrated yet: the block says so, in the same words for everyone. */
    object None : CandidatePressSource {
        override fun mentionsOf(candidate: ContentAddress, criterion: String): List<PressMention> = emptyList()
    }

    companion object {
        /** The criterion of the mentions shown under the participation in the public ballots. */
        const val PARTICIPATION: String = "participation"
    }
}
