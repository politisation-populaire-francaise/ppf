package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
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
     * One party or movement the person belonged to: `party | name | from | to | source kind | source name | source
     * address | nature | parliamentary organ`.
     * - `party`: the address of the sheet of the party in « Voir », or its identifier alone, or empty without a sheet;
     * - `name`: required without a sheet;
     * - `from`, `to`: a year (`2019`), a month (`2019-06`) or a day (`2019-06-01`), as the source gives it; `to` is
     *   empty while the person is still a member;
     * - `nature`: `parti` (by default) or `mouvement` (no sheet of party: shown as text, with its source);
     * - `parliamentary organ`: the identifier of the same party in the history of the assemblies (`an:PO…`,
     *   `senat-grp:…`, `pe-org:…`), to tie the votes of the party to this membership.
     */
    const val PARTY_MEMBERSHIP = "ppf-party-membership"

    /**
     * The same, as the database of the rubric writes it on a sheet of « Voir » (`membership:`, decision A11):
     * `party slug (empty without a sheet) | name | from | to | source address | nature | identifier`; `nature` is
     * `parti`, `ancien-parti` (no longer files accounts under this name) or `mouvement`; `identifier` (`cnccfp:<code>`)
     * is kept in the data and not shown. The source is the line of the sheet with the same address, when there is one.
     */
    const val MEMBERSHIP = "ppf-membership"
}

/** How precisely a source dates something. */
enum class DatePrecision { YEAR, MONTH, DAY }

/** How precisely [PartialDate] dates something: a year alone stays a year. */
val PartialDate.precision: DatePrecision
    get() = when {
        month == null -> DatePrecision.YEAR
        day == null -> DatePrecision.MONTH
        else -> DatePrecision.DAY
    }

/** A party that files accounts and has a sheet in « Voir », or another movement, named with its source and without a sheet. */
enum class MembershipKind(val tagValue: String) {
    PARTY("parti"),
    MOVEMENT("mouvement"),

    /** A party that no longer files accounts under this name (UMP, RPR, Front national…): named as text, without a link. */
    FORMER_PARTY("ancien-parti"),
    ;

    companion object {
        fun fromTag(value: String?): MembershipKind? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/**
 * One party or movement a person belonged to, with the period and its source (owner's decision of 12 November 2026:
 * « la liste des partis qu'il a rejoints au fil de sa carrière, du plus récent au plus ancien »). A party is named
 * by the address of its sheet in « Voir » when it has one ([party]), and always by its [name]; a movement never has
 * a link.
 */
data class PartyMembership(
    val party: ContentAddress?,
    val name: String,
    val from: PartialDate?,
    /** Null while the person is still a member. */
    val to: PartialDate?,
    val source: Source?,
    val kind: MembershipKind = MembershipKind.PARTY,
    /** The identifier of the same party in the history of the assemblies, when the sheet gives it. */
    val organ: String? = null,
) {
    val current: Boolean get() = to == null

    /** True when the person was a member on [date]; an unknown start counts as « since always ». */
    fun covers(date: CivilDate): Boolean = (from == null || date >= from.earliest) && (to == null || date <= to.latest)
}

/** The parties of a person, the current one first, then from the latest to the oldest. */
class PartyHistory(val memberships: List<PartyMembership>) {
    val current: PartyMembership? get() = memberships.firstOrNull { it.current }

    /** The parties the person left, the latest first. */
    val previous: List<PartyMembership> get() = memberships.filterNot { it.current }

    val isEmpty: Boolean get() = memberships.isEmpty()

    /** The membership tied to a party of the history of the assemblies, when the sheet names its organ. */
    fun ofOrgan(organ: String): PartyMembership? = memberships.firstOrNull { it.organ == organ }

    companion object {
        val EMPTY = PartyHistory(emptyList())

        /**
         * Reads the memberships written on the sheet of [person]. The party the sheet itself names (the link of
         * « Voir ») is always there: when no membership names it, it is added as the current one, with dates
         * unknown (said so, never guessed). A line that cannot be read is left out.
         */
        fun of(person: PublicPerson, voir: VoirCatalog): PartyHistory {
            val written = person.article.event.fields(CandidateSheetTags.PARTY_MEMBERSHIP).mapNotNull { parse(it, voir) } +
                person.article.event.fields(CandidateSheetTags.MEMBERSHIP).mapNotNull { parseDatabase(it, person, voir) }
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
            val kind = f.at(7)?.let { MembershipKind.fromTag(it) ?: return null } ?: MembershipKind.PARTY
            val named = f.at(0)?.let { text -> addressOf(text, voir) ?: return null }
            val name = f.at(1) ?: named?.let { voir.party(it)?.name } ?: return null
            val from = f.at(2)?.let { PartialDate.parse(it) ?: return null }
            val to = f.at(3)?.let { PartialDate.parse(it) ?: return null }
            if (from != null && to != null && to.latest < from.earliest) return null
            val source = SourceKind.fromTag(f.at(4))?.let { sourceKind ->
                f.at(5)?.let { Source(sourceKind, it, f.at(6)?.takeIf(VoirTags::isWebAddress), null) }
            }
            // A movement has no sheet of party: it is never a link, whatever the line says.
            return PartyMembership(named.takeIf { kind == MembershipKind.PARTY }, name, from, to, source, kind, f.at(8))
        }

        /** A line `membership:` of the database (see [CandidateSheetTags.MEMBERSHIP]); null when it cannot be read. */
        private fun parseDatabase(f: List<String?>, person: PublicPerson, voir: VoirCatalog): PartyMembership? {
            val kind = f.at(5)?.takeIf { it.isNotBlank() }?.let { MembershipKind.fromTag(it) ?: return null } ?: MembershipKind.PARTY
            val named = f.at(0)?.takeIf { it.isNotBlank() }?.let { text -> addressOf(text.trim(), voir) ?: return null }
            val name = f.at(1)?.takeIf { it.isNotBlank() } ?: named?.let { voir.party(it)?.name } ?: return null
            val from = f.at(2)?.takeIf { it.isNotBlank() }?.let { PartialDate.parse(it) ?: return null }
            val to = f.at(3)?.takeIf { it.isNotBlank() }?.let { PartialDate.parse(it) ?: return null }
            if (from != null && to != null && to.latest < from.earliest) return null
            val url = f.at(4)?.trim()?.takeIf(VoirTags::isWebAddress)
            val source = url?.let { address -> person.sources.firstOrNull { it.url == address } ?: Source(SourceKind.MEDIA, hostOf(address), address, null) }
            return PartyMembership(named.takeIf { kind == MembershipKind.PARTY }, name, from, to, source, kind)
        }

        private fun hostOf(url: String): String = url.removePrefix("https://").substringBefore('/').removePrefix("www.")

        /** A full address, or the identifier of a party of the catalog; null for anything else. */
        private fun addressOf(text: String, voir: VoirCatalog): ContentAddress? =
            if (':' in text) runCatching { ContentAddress.parse(text) }.getOrNull() else voir.parties.firstOrNull { it.address.identifier == text }?.address

        private val FAR_PAST = CivilDate(1, 1, 1)

        /** The current party first, then the latest to join first; the same day, by name. */
        private val ORDER: Comparator<PartyMembership> = compareBy<PartyMembership> { !it.current }
            .thenByDescending { it.to?.latest ?: it.from?.earliest ?: FAR_PAST }
            .thenByDescending { it.from?.earliest ?: FAR_PAST }
            .thenBy { FrenchText.fold(it.name.removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()) }
    }
}
