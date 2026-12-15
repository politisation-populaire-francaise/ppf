package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * « Dans la presse » (owner's words of 12 November 2026: « et on affiche sa réputation publique »; contract,
 * section 10.5): under the figures of a criterion, the identified press mentions about the person and this
 * criterion, by the method M17: the medium, the date, the address, a short and exact quotation, attributed to its
 * author. PPF adds no adjective and no label; the same block for everyone, an empty block said empty. The type of
 * content « mention de presse » belongs to the block of the ballots; until it is delivered the comparator only
 * knows this small port.
 */

/** One press mention. The exact title stays in the data; the screens show the medium and the date. */
data class PressMention(
    val medium: String,
    val date: CivilDate,
    val url: String,
    /** A short and exact quotation, in the words of the medium. */
    val quote: String,
    val title: String? = null,
)

interface PressMentionsSource {
    /**
     * The mentions about [candidate] for the criterion [criterion], most recent first; an empty list when none was
     * found; null when nothing of this kind is published yet, for anyone.
     */
    fun mentionsOf(candidate: ContentAddress, criterion: String): List<PressMention>?

    companion object {
        val NONE: PressMentionsSource = object : PressMentionsSource {
            override fun mentionsOf(candidate: ContentAddress, criterion: String): List<PressMention>? = null
        }
    }
}
