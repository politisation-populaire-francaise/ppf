package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.PublicPerson
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields

/*
 * The mandates and the functions of a candidate, read again from the sheet of the person in « Voir » with the dates
 * as their source gives them (owner's decision of 12 November 2026, contract section 10.5: a year, a month or a day,
 * « rien n'est complété »). « Voir » reads a mandate only with full days: a mandate dated by its year alone would
 * there have no start and no end, and look current. The sheet of the candidate reads the same tags itself, in its
 * own lot, and leaves the files of « Voir » untouched.
 */

/**
 * One mandate of the person: the [mandate] of « Voir » (its title, its territory; its start and end as full days
 * when the source gives them, else the first and last day the partial dates may mean), the dates as the source gives
 * them, and the address of its source when the sheet names one (`ppf-mandate`, fifth field).
 */
data class CandidateMandate(val mandate: Mandate, val from: PartialDate?, val to: PartialDate?, val sourceUrl: String?) {
    val current: Boolean get() = to == null
}

/**
 * A function that is not an elective mandate (the presidency of a parliamentary group, of an association of elected
 * representatives…): its own line, apart from the mandates (contract, section 10.5). `ppf-function` = `title |
 * organisation | from | to | source kind | source name | source address`.
 */
data class PublicFunction(
    val title: String,
    val organisation: String?,
    val from: PartialDate?,
    val to: PartialDate?,
    val source: Source?,
) {
    val current: Boolean get() = to == null
}

object CandidateCareer {
    /** The tag of the functions that are not elective mandates. */
    const val FUNCTION: String = "ppf-function"

    /**
     * The mandates of [person], the current ones first, then the latest started first, as « Voir » orders them. A
     * mandate without a title, or with dates that cannot be read or are upside down, is left out.
     */
    fun mandatesOf(person: PublicPerson): List<CandidateMandate> =
        person.article.event.fields(VoirTags.MANDATE).mapNotNull { f ->
            val title = f.at(0) ?: return@mapNotNull null
            val from = f.at(2)?.let { PartialDate.parse(it) ?: return@mapNotNull null }
            val to = f.at(3)?.let { PartialDate.parse(it) ?: return@mapNotNull null }
            if (from != null && to != null && to.latest < from.earliest) return@mapNotNull null
            CandidateMandate(Mandate(title, f.at(1), from?.earliest, to?.latest), from, to, f.at(4)?.takeIf(VoirTags::isWebAddress))
        }.sortedWith(compareBy<CandidateMandate> { !it.current }.thenByDescending { it.from?.earliest })

    /** The functions of [person], the current ones first, then the latest started first. */
    fun functionsOf(person: PublicPerson): List<PublicFunction> =
        person.article.event.fields(FUNCTION).mapNotNull { f ->
            val title = f.at(0) ?: return@mapNotNull null
            val from = f.at(2)?.let { PartialDate.parse(it) ?: return@mapNotNull null }
            val to = f.at(3)?.let { PartialDate.parse(it) ?: return@mapNotNull null }
            if (from != null && to != null && to.latest < from.earliest) return@mapNotNull null
            val source = SourceKind.fromTag(f.at(4))?.let { kind -> f.at(5)?.let { Source(kind, it, f.at(6)?.takeIf(VoirTags::isWebAddress), null) } }
            PublicFunction(title, f.at(1), from, to, source)
        }.sortedWith(compareBy<PublicFunction> { !it.current }.thenByDescending { it.from?.earliest })
}
