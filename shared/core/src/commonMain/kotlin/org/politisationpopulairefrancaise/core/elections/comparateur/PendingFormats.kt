package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * The criteria whose format the block of the ballots is still writing (contract, section 10.7: « Argent et intérêts »,
 * « Activité au Parlement », organisms and groups, disciplinary sanctions, the candidacy): one small port for all of
 * them, keyed by the stable identifier of the criterion. Each adapter of a real format plugs in here without touching
 * the screens; until then the cells say, the same for everyone, that PPF does not publish this yet.
 *
 * What the model never carries, by construction (section 10.7): no address, no name of a spouse or of the family, no
 * bank account, no name of a collaborator. And the comparator never sets a figure against a vote: no automatic link,
 * no word such as « conflit », no colour, nothing put forward.
 */

/** The state of a line, said in words in the cell (section 10.7). */
enum class EntryState {
    /** « Barème officiel »: the same amount for everyone holding the mandate. */
    OFFICIAL_SCALE,

    /** « Montant déclaré »: as the person declared it. */
    DECLARED_AMOUNT,

    /** « Néant déclaré »: the person declared nothing for this heading; shown like any other line. */
    NOTHING_DECLARED,

    /** « Déclaration non contrôlée par la HATVP »: a declaration of assets published before its check. */
    NOT_CHECKED_BY_HATVP,

    /** « Publication prévue au plus tard le … »: [PublishedEntry.date] is the day. */
    PUBLICATION_PLANNED,

    /** « Non public : la loi interdit sa diffusion ». */
    NOT_PUBLIC,

    /** « Consultable à la préfecture de … ; la loi interdit sa diffusion »: [PublishedEntry.place] is the prefecture. */
    AT_PREFECTURE,
}

/** One line of a pending format, copied without any change from its source, with its date and its link. */
data class PublishedEntry(
    /** What the line is (« Indemnité parlementaire nette », « Société d'exemple », « Propositions de loi déposées »). */
    val text: String,
    /** The value in words, as the source gives it (« 5 953,34 € nets par mois », « 120 parts, 3 % »); null when there is none. */
    val value: String? = null,
    /** The amount in cents when the line is an official amount: what « Seulement les différences » compares. */
    val amountCents: Long? = null,
    val state: EntryState? = null,
    /** The date of the line (the year of a revenue, the day of an update, the day a publication is planned). */
    val date: CivilDate? = null,
    /** The prefecture where a declaration can be consulted, for [EntryState.AT_PREFECTURE]. */
    val place: String? = null,
    val detail: String? = null,
    val sources: List<Source> = emptyList(),
    val url: String? = null,
)

interface PendingFormatsSource {
    /**
     * The lines of [criterion] (its stable identifier) for [candidate]: an empty list when the source has nothing for
     * this person; null while the format is not published, for anyone.
     */
    fun entriesOf(candidate: ContentAddress, criterion: String): List<PublishedEntry>?

    companion object {
        val NONE: PendingFormatsSource = object : PendingFormatsSource {
            override fun entriesOf(candidate: ContentAddress, criterion: String): List<PublishedEntry>? = null
        }
    }
}

/** Lines held in memory, by candidate and criterion: the tests, and the adapters of the real formats. */
class InMemoryPendingFormats(private val entries: Map<Pair<ContentAddress, String>, List<PublishedEntry>>, private val published: Set<String>) : PendingFormatsSource {
    override fun entriesOf(candidate: ContentAddress, criterion: String): List<PublishedEntry>? =
        if (criterion in published) entries[candidate to criterion].orEmpty() else null
}

/**
 * The rule of the declarations of assets (loi n° 2013-907, article 26 III): only what the HATVP itself published
 * online may be shown, and only as a link and a short quotation of the totals; for a member of Parliament or a local
 * elected person, never even one figure. Any amount that does not come from the site of the HATVP is dropped and the
 * line says « Non public : la loi interdit sa diffusion »; a state that is not a publication never carries a figure.
 */
object AssetsRule {
    private const val HATVP: String = "https://www.hatvp.fr/"

    fun apply(entry: PublishedEntry): PublishedEntry {
        val published = entry.state == EntryState.NOT_CHECKED_BY_HATVP || entry.state == EntryState.DECLARED_AMOUNT
        val fromHatvp = entry.url?.startsWith(HATVP) == true
        return when {
            published && fromHatvp -> entry
            entry.state == EntryState.AT_PREFECTURE || entry.state == EntryState.PUBLICATION_PLANNED -> entry.copy(value = null, amountCents = null)
            else -> entry.copy(value = null, amountCents = null, state = EntryState.NOT_PUBLIC)
        }
    }
}
