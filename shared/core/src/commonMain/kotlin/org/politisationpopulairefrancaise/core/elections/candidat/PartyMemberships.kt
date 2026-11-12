package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.PublicPerson
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.partyAddress

/**
 * The tags the sheet of a candidate reads on the sheet of a person of « Voir », beside those « Voir » reads itself.
 * They are read here, in the lot of the sheet, so that the files of « Voir » stay untouched; the signing tool has
 * to write them (header `party-membership:` of the Markdown contents).
 */
object CandidateSheetTags {
    /**
     * One party the person belonged to: `party | name | from | to | source kind | source name | source address`.
     * `party` is the address of the sheet of the party in « Voir », or its identifier alone, or empty when the party
     * has no sheet; `name` is required without a sheet; `to` is empty while the person is still a member.
     */
    const val PARTY_MEMBERSHIP = "ppf-party-membership"
}

/**
 * One party a person belonged to, with the period and its source (owner's decision of 12 November 2026: « la liste
 * des partis qu'il a rejoints au fil de sa carrière, du plus récent au plus ancien »). The party is named by the
 * address of its sheet in « Voir » when it has one ([party]), and always by its [name].
 */
data class PartyMembership(
    val party: ContentAddress?,
    val name: String,
    val from: CivilDate?,
    /** Null while the person is still a member. */
    val to: CivilDate?,
    val source: Source?,
) {
    val current: Boolean get() = to == null

    /** True when the person was a member on [date]; an unknown start counts as « since always ». */
    fun covers(date: CivilDate): Boolean = (from == null || date >= from) && (to == null || date <= to)
}

/** The parties of a person, the current one first, then from the latest to the oldest. */
class PartyHistory(val memberships: List<PartyMembership>) {
    val current: PartyMembership? get() = memberships.firstOrNull { it.current }

    /** The parties the person left, the latest first. */
    val previous: List<PartyMembership> get() = memberships.filterNot { it.current }

    val isEmpty: Boolean get() = memberships.isEmpty()

    companion object {
        val EMPTY = PartyHistory(emptyList())

        /**
         * Reads the memberships written on the sheet of [person]. The party the sheet itself names (the link of
         * « Voir ») is always there: when no membership names it, it is added as the current one, with dates
         * unknown (said so, never guessed). A line that cannot be read is left out.
         */
        fun of(person: PublicPerson, voir: VoirCatalog): PartyHistory {
            val written = person.article.event.fields(CandidateSheetTags.PARTY_MEMBERSHIP).mapNotNull { parse(it, voir) }
            val linked = person.partyAddress
            val all = if (linked == null || written.any { it.party == linked }) {
                written
            } else {
                val name = voir.party(linked)?.name ?: linked.identifier
                listOf(PartyMembership(linked, name, from = null, to = null, source = null)) + written
            }
            return PartyHistory(all.distinct().sortedWith(ORDER))
        }

        private fun parse(f: List<String?>, voir: VoirCatalog): PartyMembership? {
            val party = f.at(0)?.let { text -> addressOf(text, voir) ?: return null }
            val name = f.at(1) ?: party?.let { voir.party(it)?.name } ?: return null
            val fromText = f.at(2)
            val toText = f.at(3)
            val from = fromText?.let { CivilDate.parseIso(it) ?: return null }
            val to = toText?.let { CivilDate.parseIso(it) ?: return null }
            if (from != null && to != null && to < from) return null
            val source = SourceKind.fromTag(f.at(4))?.let { kind ->
                f.at(5)?.let { Source(kind, it, f.at(6)?.takeIf(VoirTags::isWebAddress), null) }
            }
            return PartyMembership(party, name, from, to, source)
        }

        /** A full address, or the identifier of a party of the catalog; null for anything else. */
        private fun addressOf(text: String, voir: VoirCatalog): ContentAddress? =
            if (':' in text) runCatching { ContentAddress.parse(text) }.getOrNull() else voir.parties.firstOrNull { it.address.identifier == text }?.address

        private val FAR_PAST = CivilDate(1, 1, 1)

        /** The current party first, then the latest to join first; the same day, by name. */
        private val ORDER: Comparator<PartyMembership> = compareBy<PartyMembership> { !it.current }
            .thenByDescending { it.to ?: it.from ?: FAR_PAST }
            .thenByDescending { it.from ?: FAR_PAST }
            .thenBy { FrenchText.fold(it.name.removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()) }
    }
}
