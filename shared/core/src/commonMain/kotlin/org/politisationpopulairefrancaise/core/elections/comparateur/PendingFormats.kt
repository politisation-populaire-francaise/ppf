package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.elections.argent.ActivityCount
import org.politisationpopulairefrancaise.core.elections.argent.AllowanceItem
import org.politisationpopulairefrancaise.core.elections.argent.Amount
import org.politisationpopulairefrancaise.core.elections.argent.AssetCategory
import org.politisationpopulairefrancaise.core.elections.argent.AssetDeclaration
import org.politisationpopulairefrancaise.core.elections.argent.CampaignAccounts
import org.politisationpopulairefrancaise.core.elections.argent.DeclaredIncome
import org.politisationpopulairefrancaise.core.elections.argent.DeclaredMeeting
import org.politisationpopulairefrancaise.core.elections.argent.Deport
import org.politisationpopulairefrancaise.core.elections.argent.Directorship
import org.politisationpopulairefrancaise.core.elections.argent.Gift
import org.politisationpopulairefrancaise.core.elections.argent.Holding
import org.politisationpopulairefrancaise.core.elections.argent.Loan
import org.politisationpopulairefrancaise.core.elections.argent.ParliamentaryActivity
import org.politisationpopulairefrancaise.core.elections.argent.PartyFlow
import org.politisationpopulairefrancaise.core.elections.argent.ReconversionOpinion
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * The criteria read from the formats of the ballots block (contract, section 10.7: « Argent et intérêts », « Activité
 * au Parlement »; and the organisms, groups, disciplinary sanctions and the candidacy, whose formats are still to come):
 * one small port for all of them, keyed by the stable identifier of the criterion. [MoneyFormats] reads the money
 * models (`core/elections/argent/`); a criterion it does not know says, the same for everyone, that PPF does not
 * publish this yet.
 *
 * What the models never carry, by construction (section 10.7): no address, no name of a spouse or of the family, no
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

    /** « Déclaration non contrôlée par la HATVP »: a declaration published before its check. */
    NOT_CHECKED_BY_HATVP,

    /** « Publication prévue au plus tard le … »: [PublishedEntry.date] is the day. */
    PUBLICATION_PLANNED,

    /** « Non public : la loi interdit sa diffusion ». */
    NOT_PUBLIC,

    /** « Consultable à la préfecture de … ; la loi interdit sa diffusion »: [PublishedEntry.place] is the prefecture. */
    AT_PREFECTURE,
}

/** The record of the ballots block a line was copied from, so that the screens word it with their own texts. */
sealed interface EntryOrigin {
    data class Allowance(val item: AllowanceItem) : EntryOrigin
    data class Income(val income: DeclaredIncome) : EntryOrigin
    data class Director(val directorship: Directorship) : EntryOrigin
    data class Shares(val holding: Holding) : EntryOrigin
    data class AssetTotal(val category: AssetCategory, val amount: Amount) : EntryOrigin
    data class Recusal(val deport: Deport) : EntryOrigin
    data class Present(val gift: Gift) : EntryOrigin
    data class Meeting(val meeting: DeclaredMeeting) : EntryOrigin
    data class Reconversion(val opinion: ReconversionOpinion) : EntryOrigin
    data class Campaign(val accounts: CampaignAccounts) : EntryOrigin
    data class PartyLoan(val loan: Loan) : EntryOrigin
    data class Flow(val flow: PartyFlow) : EntryOrigin
    data class Activity(val count: ActivityCount, val activity: ParliamentaryActivity) : EntryOrigin
}

/** One line, copied without any change from its source, with its date and its link. */
data class PublishedEntry(
    /** What the line is, as the source names it (a label of a scale, a company, an activity, a subject). */
    val text: String,
    /** The value as the source gives it; the screens word it from [origin] when there is one. */
    val value: String? = null,
    /** The amount in cents when the line is an official amount: what « Seulement les différences » compares. */
    val amountCents: Long? = null,
    val state: EntryState? = null,
    /** The day of the line, when it has one; never completed from a year or a month. */
    val date: CivilDate? = null,
    /** The year of the line, when the source gives a year only (a revenue). */
    val year: Int? = null,
    /** The prefecture where a declaration can be consulted, for [EntryState.AT_PREFECTURE]. */
    val place: String? = null,
    val detail: String? = null,
    val sources: List<Source> = emptyList(),
    val url: String? = null,
    val origin: EntryOrigin? = null,
)

/** The lines of one criterion for one person, and the day the register was read when it is a register (« Rien de déclaré au … »). */
data class PendingResult(val entries: List<PublishedEntry>, val readOn: CivilDate? = null)

interface PendingFormatsSource {
    /**
     * The lines of [criterion] (its stable identifier) for [candidate]: an empty result when the source has nothing for
     * this person; null while the format is not published, for anyone.
     */
    fun entriesOf(candidate: ContentAddress, criterion: String): PendingResult?

    companion object {
        val NONE: PendingFormatsSource = object : PendingFormatsSource {
            override fun entriesOf(candidate: ContentAddress, criterion: String): PendingResult? = null
        }
    }
}

/** Lines held in memory, by candidate and criterion: the tests, and the formats still to come. */
class InMemoryPendingFormats(private val entries: Map<Pair<ContentAddress, String>, List<PublishedEntry>>, private val published: Set<String>) : PendingFormatsSource {
    override fun entriesOf(candidate: ContentAddress, criterion: String): PendingResult? =
        if (criterion in published) PendingResult(entries[candidate to criterion].orEmpty()) else null
}

/** Several sources, the first that knows the criterion answers. */
class CombinedPendingFormats(private val sources: List<PendingFormatsSource>) : PendingFormatsSource {
    override fun entriesOf(candidate: ContentAddress, criterion: String): PendingResult? =
        sources.firstNotNullOfOrNull { it.entriesOf(candidate, criterion) }
}

/**
 * The rule of the declarations of assets (loi n° 2013-907, article 26 III): only what the HATVP itself published
 * online may be shown, and only as a link and the totals by category; for a member of Parliament or a local elected
 * person, never even one figure. The money model already refuses such a declaration; this rule is the second lock:
 * any amount that does not come from a page of the HATVP is dropped and the line says « Non public : la loi interdit
 * sa diffusion »; a state that is not a publication never carries a figure.
 */
object AssetsRule {
    fun apply(entry: PublishedEntry): PublishedEntry {
        val published = entry.state == EntryState.NOT_CHECKED_BY_HATVP || entry.state == EntryState.DECLARED_AMOUNT
        val fromHatvp = entry.url?.let { AssetDeclaration.isHatvpPage(it) } == true
        return when {
            published && fromHatvp -> entry
            entry.state == EntryState.AT_PREFECTURE || entry.state == EntryState.PUBLICATION_PLANNED -> entry.copy(value = null, amountCents = null, origin = null)
            else -> entry.copy(value = null, amountCents = null, origin = null, state = EntryState.NOT_PUBLIC)
        }
    }
}
