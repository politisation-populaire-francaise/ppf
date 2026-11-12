package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.comparateur.CellLine
import org.politisationpopulairefrancaise.core.elections.comparateur.EntryState
import org.politisationpopulairefrancaise.core.elections.comparateur.JusticeCounts
import org.politisationpopulairefrancaise.core.elections.comparateur.PublishedEntry
import org.politisationpopulairefrancaise.core.elections.justice.JusticeDomain
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonCell
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonPeriod
import org.politisationpopulairefrancaise.core.elections.comparateur.Criterion
import org.politisationpopulairefrancaise.core.elections.comparateur.CriterionFamily
import org.politisationpopulairefrancaise.core.elections.comparateur.CriterionKind
import org.politisationpopulairefrancaise.core.elections.comparateur.EmptyReason
import org.politisationpopulairefrancaise.core.elections.comparateur.LineMark
import org.politisationpopulairefrancaise.core.elections.comparateur.ProgrammeDomain
import org.politisationpopulairefrancaise.core.elections.comparateur.VoteCounts
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FinancingKind
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PromiseStatus
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.decider.label
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.themeLabel
import org.politisationpopulairefrancaise.ui.voir.euros
import org.politisationpopulairefrancaise.ui.voir.label
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/** Test tags of the comparator of « Élections ». */
object ElectionsComparatorTags {
    const val PAGE = "elections-comparator"
    const val STEP_WHO = "elections-comparator-who"
    const val STEP_WHAT = "elections-comparator-what"
    const val STEP_RESULT = "elections-comparator-result"
    const val SEARCH = "elections-comparator-search"
    const val SELECT_ALL = "elections-comparator-select-all"
    const val CONTINUE = "elections-comparator-continue"
    const val COMPARE = "elections-comparator-compare"
    const val RESUME = "elections-comparator-resume"
    const val MODIFY = "elections-comparator-modify"
    const val MODIFY_CRITERIA = "elections-comparator-modify-criteria"
    const val ONLY_DIFFERENCES = "elections-comparator-only-differences"
    const val FACE_TO_FACE = "elections-comparator-face-to-face"
    const val FACE_LEFT = "elections-comparator-face-left"
    const val FACE_RIGHT = "elections-comparator-face-right"
    const val SIDE_LEFT = "left"
    const val SIDE_RIGHT = "right"
    const val FROZEN = "elections-comparator-frozen"
    const val FAILED = "elections-comparator-failed"
    const val RETRY = "elections-comparator-retry"
    const val MISSING = "elections-comparator-missing"
    const val MISSING_NEXT = "elections-comparator-missing-next"
    const val FAMILIES_MENU = "elections-comparator-families-menu"
    const val RUBRICS_MENU = "elections-comparator-rubrics-menu"
    const val PUBLISHED_ON = "elections-comparator-published-on"
    const val FACE_HEADER = "elections-comparator-face-header"
    const val PORTRAITS_NONE = "elections-comparator-portraits-none"
    const val NEXT_FAMILY = "elections-comparator-next-family"
    const val TO_CRITERIA = "elections-comparator-to-criteria"
    const val COLUMNS = "elections-comparator-columns"
    const val COLUMNS_PREVIOUS = "elections-comparator-columns-previous"
    const val COLUMNS_NEXT = "elections-comparator-columns-next"
    const val TABLE = "elections-comparator-table"
    const val DETAIL = "elections-comparator-detail"
    const val DETAIL_CLOSE = "elections-comparator-detail-close"
    const val DETAIL_SHEET = "elections-comparator-detail-sheet"
    const val PANE_HINT = "elections-comparator-pane-hint"
    const val DETAIL_PARTY = "elections-comparator-detail-party"
    const val CRITERIA_SEARCH = "elections-comparator-criteria-search"
    const val PRESS = "elections-comparator-press"
    const val TREND = "elections-comparator-trend"
    const val TREND_TABLE = "elections-comparator-trend-table"
    const val TREND_TABLE_TOGGLE = "elections-comparator-trend-table-toggle"
    const val TREND_DETAIL = "elections-comparator-trend-detail"
    fun trendPeriod(id: String) = "elections-comparator-trend-period-$id"
    fun faceChoice(side: String, candidate: String) = "elections-comparator-face-$side-$candidate"
    fun familyChoice(id: String) = "elections-comparator-family-choice-$id"
    fun rubricChoice(id: String) = "elections-comparator-rubric-choice-$id"

    /** The one line of a card (or of a line of the table) whose cells are all empty for the same reason. */
    fun sameForAll(criterion: String) = "elections-comparator-same-$criterion"
    fun expandDomain(id: String) = "elections-comparator-expand-domain-$id"
    fun paneTab(index: Int) = "elections-comparator-pane-tab-$index"
    fun precisions(id: String) = "elections-comparator-precisions-$id"
    fun rubric(id: String) = "elections-comparator-rubric-$id"
    fun party(candidate: String) = "elections-comparator-party-$candidate"
    fun scrutin(id: String) = "elections-comparator-scrutin-$id"
    fun candidate(id: String) = "elections-comparator-candidate-$id"
    fun family(id: String) = "elections-comparator-family-$id"
    fun expand(id: String) = "elections-comparator-expand-$id"
    fun domain(id: String) = "elections-comparator-domain-$id"
    fun criterion(id: String) = "elections-comparator-criterion-$id"
    fun period(id: String) = "elections-comparator-period-$id"
    fun shown(id: String) = "elections-comparator-shown-$id"
    fun card(criterion: String) = "elections-comparator-card-$criterion"
    fun cell(candidate: String, criterion: String) = "elections-comparator-cell-$candidate-$criterion"
}

internal val CriterionFamily.label: StringResource
    get() = when (this) {
        CriterionFamily.PROGRAMME -> Res.string.elections_cmp_family_programme
        CriterionFamily.RESULTS -> Res.string.elections_cmp_family_results
        CriterionFamily.PARLIAMENT_VOTES -> Res.string.elections_cmp_family_votes
        CriterionFamily.WORDS_AND_ACTS -> Res.string.elections_cmp_family_words
        CriterionFamily.JUSTICE -> Res.string.elections_cmp_family_justice
        CriterionFamily.MONEY -> Res.string.elections_cmp_family_money
        CriterionFamily.CANDIDACY -> Res.string.elections_cmp_family_candidacy
        CriterionFamily.PARTY -> Res.string.elections_cmp_family_party
        CriterionFamily.CAREER -> Res.string.elections_cmp_family_career
        CriterionFamily.PACTE -> Res.string.elections_cmp_family_pacte
        CriterionFamily.POPULARITY -> Res.string.elections_cmp_family_popularity
    }

/** The one line that says how to read a family, the same for every candidate; null when it needs none. */
internal val CriterionFamily.note: StringResource?
    get() = when (this) {
        CriterionFamily.PARLIAMENT_VOTES -> Res.string.elections_cmp_note_votes
        CriterionFamily.WORDS_AND_ACTS -> Res.string.elections_cmp_note_words
        CriterionFamily.JUSTICE -> Res.string.elections_cmp_note_justice
        CriterionFamily.MONEY -> Res.string.elections_cmp_note_money
        CriterionFamily.CANDIDACY -> Res.string.elections_cmp_note_candidacy
        CriterionFamily.PARTY -> Res.string.elections_cmp_note_party
        CriterionFamily.POPULARITY -> Res.string.elections_cmp_note_popularity
        else -> null
    }

internal val ProgrammeDomain.label: StringResource
    get() = when (this) {
        ProgrammeDomain.SOCIAL -> Res.string.elections_cmp_domain_social
        ProgrammeDomain.ECONOMY -> Res.string.elections_cmp_domain_economy
        ProgrammeDomain.ENVIRONMENT -> Res.string.elections_cmp_domain_environment
        ProgrammeDomain.INSTITUTIONS -> Res.string.elections_cmp_domain_institutions
        ProgrammeDomain.WORLD -> Res.string.elections_cmp_domain_world
        ProgrammeDomain.TERRITORIES -> Res.string.elections_cmp_domain_territories
        ProgrammeDomain.OTHER -> Res.string.elections_cmp_domain_other
    }

internal val ComparisonPeriod.label: StringResource
    get() = when (this) {
        ComparisonPeriod.ONE_YEAR -> Res.string.elections_cmp_period_1
        ComparisonPeriod.FIVE_YEARS -> Res.string.elections_cmp_period_5
        ComparisonPeriod.TEN_YEARS -> Res.string.elections_cmp_period_10
        ComparisonPeriod.ALL -> Res.string.elections_cmp_period_all
    }

/** The words of a criterion: those of the interface, the theme of the demands wall, or the title of the measure. */
@Composable
internal fun criterionLabel(criterion: Criterion): String = when (criterion.kind) {
    // The words of the catalog; a theme it does not know keeps the words of the demands wall.
    CriterionKind.PROGRAMME_THEME -> criterion.label ?: themeLabel(criterion.key.orEmpty())
    CriterionKind.PROGRAMME_SUBTHEME -> criterion.label ?: criterion.key.orEmpty()
    CriterionKind.OWN_VOTES_FOR -> stringResource(Res.string.elections_cmp_own_votes_for)
    CriterionKind.OWN_VOTES_ABSTENTION -> stringResource(Res.string.elections_cmp_own_votes_abstention)
    CriterionKind.OWN_VOTES_NOT_VOTING -> stringResource(Res.string.elections_cmp_own_votes_not_voting)
    CriterionKind.OWN_VOTES_IN_CHAMBER -> stringResource(
        when (criterion.key) {
            "an" -> Res.string.elections_cmp_votes_an
            "senat" -> Res.string.elections_cmp_votes_senat
            else -> Res.string.elections_cmp_votes_pe
        },
    )
    CriterionKind.OWN_VOTES_OF_KIND -> stringResource(
        when (criterion.key) {
            "SPS" -> Res.string.elections_cmp_votes_solemn
            "MOC" -> Res.string.elections_cmp_votes_censure
            else -> Res.string.elections_cmp_votes_ordinary
        },
    )
    CriterionKind.PROMISES_OF_STATUS -> stringResource(
        when (PromiseStatus.fromTag(criterion.key)) {
            PromiseStatus.KEPT -> Res.string.elections_cmp_promises_kept
            PromiseStatus.IN_PROGRESS -> Res.string.elections_cmp_promises_in_progress
            PromiseStatus.ABANDONED -> Res.string.elections_cmp_promises_abandoned
            PromiseStatus.CONTRARY, null -> Res.string.elections_cmp_promises_contrary
        },
    )
    CriterionKind.PUBLIC_STATEMENTS -> stringResource(Res.string.elections_cmp_public_statements)
    // The exact words of the stage, the same as on the sheets of « Voir ».
    CriterionKind.CASES_AT_STAGE -> ProcedureStage.fromTag(criterion.key)?.let { stringResource(it.label) } ?: criterion.key.orEmpty()
    CriterionKind.CASES_IN_DOMAINS -> stringResource(
        when (criterion.key) {
            JusticeDomain.PROBITY.tagValue -> Res.string.elections_cmp_probity
            JusticeDomain.DUTIES.tagValue -> Res.string.elections_cmp_functions
            JusticeDomain.OTHER.tagValue -> Res.string.elections_cmp_other_offences
            JusticeDomain.VIOLENCE.tagValue -> Res.string.elections_cmp_domain_violence
            JusticeDomain.SEXUAL_VIOLENCE.tagValue -> Res.string.elections_cmp_domain_vss
            else -> Res.string.elections_cmp_violence
        },
    )
    CriterionKind.PUBLIC_ACCUSATIONS -> stringResource(Res.string.elections_cmp_accusations)
    CriterionKind.ASSETS_DECLARATION -> stringResource(Res.string.elections_cmp_assets)
    CriterionKind.LOBBYING -> stringResource(Res.string.elections_cmp_lobbying)
    CriterionKind.PUBLIC_MONEY -> stringResource(Res.string.elections_cmp_public_money)
    CriterionKind.CAMPAIGN_ACCOUNTS -> stringResource(Res.string.elections_cmp_campaign_accounts)
    CriterionKind.PARTY_CURRENT -> stringResource(Res.string.elections_cmp_party_current)
    CriterionKind.PARTY_ROLE -> stringResource(Res.string.elections_cmp_party_role)
    CriterionKind.PARTY_HISTORY -> stringResource(Res.string.elections_cmp_party_history)
    CriterionKind.PARTY_ACCOUNTS -> stringResource(Res.string.elections_cmp_party_accounts)
    CriterionKind.PARTY_EUROPEAN -> stringResource(Res.string.elections_cmp_party_european)
    CriterionKind.PARTY_PROMISES -> stringResource(Res.string.elections_cmp_party_promises)
    CriterionKind.PARTY_CASES -> stringResource(Res.string.elections_cmp_party_cases)
    CriterionKind.CURRENT_FUNCTION -> stringResource(Res.string.elections_cmp_current_function)
    CriterionKind.CURRENT_MANDATES -> stringResource(Res.string.elections_cmp_current_mandates)
    CriterionKind.PAST_MANDATES -> stringResource(Res.string.elections_cmp_past_mandates)
    CriterionKind.PACTE_MEASURE -> criterion.label ?: criterion.key.orEmpty()
    CriterionKind.RESULT_PRESIDENTIAL_FIRST_ROUND -> stringResource(Res.string.elections_cmp_result_first)
    CriterionKind.RESULT_PRESIDENTIAL_SECOND_ROUND -> stringResource(Res.string.elections_cmp_result_second)
    CriterionKind.RESULT_OTHER_ELECTIONS -> stringResource(Res.string.elections_cmp_result_other)
    CriterionKind.OWN_VOTES -> stringResource(Res.string.elections_cmp_own_votes)
    CriterionKind.OWN_VOTES_AGAINST -> stringResource(Res.string.elections_cmp_own_votes_against)
    CriterionKind.PARTICIPATION -> stringResource(Res.string.elections_cmp_participation)
    CriterionKind.PRESENCE_AND_DELEGATIONS -> stringResource(Res.string.elections_cmp_presence)
    CriterionKind.PARTY_VOTES -> stringResource(Res.string.elections_cmp_party_votes)
    CriterionKind.PROMISES -> stringResource(Res.string.elections_cmp_promises)
    CriterionKind.CONTRADICTED_STATEMENTS -> stringResource(Res.string.elections_cmp_contradicted)
    CriterionKind.POSITION_CHANGES -> stringResource(Res.string.elections_cmp_position_changes)
    CriterionKind.WORDS_AND_VOTES -> stringResource(Res.string.elections_cmp_words_and_votes)
    CriterionKind.ONGOING_PROCEDURES -> stringResource(Res.string.elections_cmp_ongoing)
    CriterionKind.FINAL_CONVICTIONS -> stringResource(Res.string.elections_cmp_convictions)
    CriterionKind.ACQUITTALS_AND_DISMISSALS -> stringResource(Res.string.elections_cmp_acquittals)
    CriterionKind.INTERESTS_DECLARATION -> stringResource(Res.string.elections_cmp_interests_link)
    CriterionKind.PARLIAMENT_ACTIVITY -> stringResource(Res.string.elections_cmp_activity)
    CriterionKind.DISCIPLINARY_SANCTIONS -> stringResource(Res.string.elections_cmp_sanctions)
    CriterionKind.MANDATE_ALLOWANCE -> stringResource(Res.string.elections_cmp_mandate_allowance)
    CriterionKind.FUNCTION_ALLOWANCES -> stringResource(Res.string.elections_cmp_function_allowances)
    CriterionKind.MANDATE_MEANS -> stringResource(Res.string.elections_cmp_mandate_means)
    CriterionKind.DECLARED_INCOME -> stringResource(Res.string.elections_cmp_declared_income)
    CriterionKind.DIRECTORSHIPS -> stringResource(Res.string.elections_cmp_directorships)
    CriterionKind.SHAREHOLDINGS -> stringResource(Res.string.elections_cmp_shareholdings)
    CriterionKind.RECUSALS -> stringResource(Res.string.elections_cmp_recusals)
    CriterionKind.GIFTS -> stringResource(Res.string.elections_cmp_gifts)
    CriterionKind.DECLARED_MEETINGS -> stringResource(Res.string.elections_cmp_declared_meetings)
    CriterionKind.HATVP_OPINIONS -> stringResource(Res.string.elections_cmp_hatvp_opinions)
    CriterionKind.PARTY_LOANS -> stringResource(Res.string.elections_cmp_party_loans)
    CriterionKind.PARLIAMENTARY_RESERVE -> stringResource(Res.string.elections_cmp_parliamentary_reserve)
    CriterionKind.MANAGEMENT_MANDATE -> stringResource(Res.string.elections_cmp_management_mandate)
    CriterionKind.EXTRA_PARLIAMENTARY_BODIES -> stringResource(Res.string.elections_cmp_extra_parliamentary)
    CriterionKind.FRIENDSHIP_GROUPS -> stringResource(Res.string.elections_cmp_friendship_groups)
    CriterionKind.CANDIDACY_DECLARATION -> stringResource(Res.string.elections_cmp_candidacy_declaration)
    CriterionKind.OFFICIAL_LIST -> stringResource(Res.string.elections_cmp_official_list)
    CriterionKind.ENDORSEMENTS -> stringResource(Res.string.elections_cmp_endorsements)
    CriterionKind.SPONSORSHIPS -> stringResource(Res.string.elections_cmp_sponsorships)
    CriterionKind.CAMPAIGN_TEAM -> stringResource(Res.string.elections_cmp_campaign_team)
    CriterionKind.PARTY_FINANCING -> stringResource(Res.string.elections_cmp_party_financing)
    CriterionKind.PARTY_PUBLIC_AID -> stringResource(Res.string.elections_cmp_party_aid)
    CriterionKind.PARTY_SEATS -> stringResource(Res.string.elections_cmp_party_seats)
    CriterionKind.POLLS_FIRST_ROUND -> stringResource(Res.string.elections_cmp_polls_first)
    CriterionKind.POLLS_SECOND_ROUND -> stringResource(Res.string.elections_cmp_polls_second)
    CriterionKind.POLLS_OTHER_HYPOTHESES -> stringResource(Res.string.elections_cmp_polls_other)
    CriterionKind.POLLS_POPULARITY -> stringResource(Res.string.elections_cmp_polls_barometer)
}

/**
 * Why a cell is empty, in words: the same sentence for everyone. The day of « rien de publié » and of « aucun
 * sondage » is the day of the comparison, said once under the commands of the result, not in every cell.
 */
@Composable
internal fun emptyText(cell: ComparisonCell): String = when (cell.empty) {
    EmptyReason.NOTHING_PUBLISHED, null -> stringResource(Res.string.elections_cmp_empty_nothing)
    EmptyReason.NO_PARLIAMENT_MANDATE -> stringResource(Res.string.elections_cmp_empty_no_mandate)
    EmptyReason.NO_PARTY -> stringResource(Res.string.elections_cmp_empty_no_party)
    EmptyReason.NO_PARTY_IN_HISTORY -> stringResource(Res.string.elections_cmp_empty_no_party_history)
    EmptyReason.HISTORY_NOT_ON_DEVICE -> stringResource(Res.string.elections_cmp_empty_no_history)
    EmptyReason.DID_NOT_RUN -> stringResource(Res.string.elections_cmp_empty_did_not_run)
    EmptyReason.NOT_COLLECTED_YET -> stringResource(Res.string.elections_cmp_empty_not_collected)
    EmptyReason.NOT_SENT -> stringResource(Res.string.elections_cmp_empty_not_sent)
    EmptyReason.NO_MANDATE_IN_CHAMBER -> stringResource(Res.string.elections_cmp_empty_no_chamber)
    EmptyReason.NOT_IN_OFFICIAL_DATA -> stringResource(Res.string.elections_cmp_empty_not_in_data)
    EmptyReason.ONLY_MINISTERS -> stringResource(Res.string.elections_cmp_empty_only_ministers)
    EmptyReason.NOTHING_DECLARED -> stringResource(Res.string.elections_cmp_empty_nothing_declared, cell.asOf?.toFrenchShort().orEmpty())
    EmptyReason.NO_POLL -> stringResource(Res.string.elections_cmp_empty_no_poll)
    EmptyReason.MASKED_BEFORE_VOTE -> stringResource(Res.string.elections_cmp_empty_masked)
}

/** The four numbers of a vote, always in the same sentence. */
@Composable
internal fun countsText(counts: VoteCounts): String =
    stringResource(Res.string.elections_cmp_counts, counts.inFavour, counts.against, counts.abstention, counts.notVoting)

/**
 * The numbers of a cell of justice: the four of them for a domain (the same sentence for everyone, zeros included),
 * the one that names the criterion otherwise.
 */
@Composable
internal fun justiceCountText(cell: ComparisonCell, counts: JusticeCounts): String {
    val stage = ProcedureStage.fromTag(cell.criterion.key)
    return when {
        cell.criterion.kind == CriterionKind.CASES_IN_DOMAINS -> listOfNotNull(
            stringResource(Res.string.elections_cmp_justice_counts, counts.convictions, counts.ongoing, counts.accusations, counts.endedWithoutConviction),
            // Disciplinary sanctions and decisions of the judge of the election: said apart, never counted as convictions.
            counts.nonPenal.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.candidat_justice_non_penal_count, it, it) },
        ).joinToString(" ; ")
        cell.criterion.kind == CriterionKind.FINAL_CONVICTIONS -> pluralStringResource(Res.plurals.elections_cmp_count_convictions, counts.convictions, counts.convictions)
        cell.criterion.kind == CriterionKind.PUBLIC_ACCUSATIONS -> pluralStringResource(Res.plurals.elections_cmp_count_accusations, counts.accusations, counts.accusations)
        cell.criterion.kind == CriterionKind.ACQUITTALS_AND_DISMISSALS || stage?.endedWithoutConviction == true ->
            pluralStringResource(Res.plurals.elections_cmp_count_ended, counts.endedWithoutConviction, counts.endedWithoutConviction)
        else -> pluralStringResource(Res.plurals.elections_cmp_count_ongoing, counts.ongoing, counts.ongoing)
    }
}

/** The state of a line of a pending format, in the words of section 10.7 of the contract. */
@Composable
internal fun entryStateText(entry: PublishedEntry): String? = when (entry.state) {
    null -> null
    EntryState.OFFICIAL_SCALE -> stringResource(Res.string.elections_cmp_state_official_scale)
    EntryState.DECLARED_AMOUNT -> stringResource(Res.string.elections_cmp_state_declared)
    EntryState.NOTHING_DECLARED -> stringResource(Res.string.elections_cmp_state_nothing)
    EntryState.NOT_CHECKED_BY_HATVP -> stringResource(Res.string.elections_cmp_state_not_checked)
    EntryState.PUBLICATION_PLANNED -> stringResource(Res.string.elections_cmp_state_planned, entry.date?.toFrench().orEmpty())
    EntryState.NOT_PUBLIC -> stringResource(Res.string.elections_cmp_state_not_public)
    EntryState.AT_PREFECTURE -> entry.place?.let { stringResource(Res.string.elections_cmp_state_prefecture, it) } ?: stringResource(Res.string.elections_cmp_state_prefecture_unknown)
}

/** « Position la plus nombreuse : contre », « Élus partagés » at a tie, nothing when nobody voted. */
@Composable
internal fun leadingText(counts: VoteCounts): String? = when {
    counts.total == 0 -> null
    else -> counts.mostNumerous?.let { stringResource(Res.string.elections_cmp_leading, stringResource(it.label)) } ?: stringResource(Res.string.elections_cmp_leading_tied)
}

/** "27,85" for 2 785 hundredths of a percent: two decimals always, like the official results. */
internal fun shareText(hundredths: Int): String = "${hundredths / 100},${(hundredths % 100).toString().padStart(2, '0')}"

/** What a line carries beside its words, in words: the status of a promise, a vote, the stage of a procedure… */
@Composable
internal fun markText(mark: LineMark?): String? = when (mark) {
    null -> null
    is LineMark.Promise -> stringResource(mark.status.label)
    is LineMark.Vote -> stringResource(Res.string.elections_cmp_vote, stringResource(mark.position.label))
    is LineMark.Procedure -> stringResource(mark.stage.label)
    // The four numbers first, then the computed words they give (never the words alone).
    is LineMark.PartyBallot -> listOfNotNull(countsText(mark.counts), leadingText(mark.counts)).joinToString(" · ")
    // The short value is the two raw numbers in a sentence; the rates and the rest are in the detail.
    is LineMark.ParticipationRate -> null
    is LineMark.Presence -> null
    is LineMark.Result -> listOfNotNull(
        mark.result.shareOfExpressed?.let { stringResource(Res.string.elections_cmp_share, shareText(it)) },
        mark.result.votes?.let { stringResource(Res.string.elections_cmp_votes_cast, FrenchNumbers.format(it.toDouble())) },
    ).joinToString(" · ")
    is LineMark.Answer -> stringResource(mark.status.label)
    is LineMark.Financing -> stringResource(if (mark.kind == FinancingKind.ASSOCIATION) Res.string.voir_party_financing_association else Res.string.voir_party_financing_agent)
    is LineMark.PublicAid -> stringResource(Res.string.elections_cmp_aid, euros(mark.amountCents), mark.year)
    is LineMark.Seats -> stringResource(Res.string.elections_cmp_seats, stringResource(mark.chamber.label), mark.count)
    LineMark.OfficialLink -> stringResource(Res.string.elections_cmp_official_link)
    is LineMark.PartyIdentity -> listOfNotNull(mark.acronym, mark.founded?.let { stringResource(Res.string.elections_cmp_founded, it.toFrench()) }).joinToString(" · ").ifEmpty { null }
    LineMark.PartyLeader -> stringResource(Res.string.elections_cmp_party_leader)
    is LineMark.Membership -> datesText(mark.from, mark.to)
    is LineMark.Mandate -> datesText(mark.start, mark.end)
    LineMark.EuropeanParty -> stringResource(Res.string.elections_cmp_european_party)
    LineMark.EuropeanGroup -> stringResource(Res.string.elections_cmp_european_group)
    // The value as the source gives it, then its state in words.
    is LineMark.Entry -> listOfNotNull(entryValue(mark.entry), entryStateText(mark.entry)).joinToString(" · ").ifEmpty { null }
    LineMark.ManagementMandate -> stringResource(Res.string.elections_cmp_management_mention)
    is LineMark.Accusation -> stringResource(Res.string.elections_cmp_accusation_by, mark.accusation.accuser.withoutExample())
    is LineMark.PositionChange -> stringResource(Res.string.elections_cmp_change_dates, mark.pair.earlier.saidOn.toFrenchShort(), mark.pair.later.saidOn.toFrenchShort())
    // The figure as the institute published it: never rounded, never recomputed.
    is LineMark.Poll -> mark.score.score.share.toFrench()
}

/** « Depuis le … », « Du … au … », « Jusqu’au … »; null when no date is known. */
@Composable
internal fun datesText(from: CivilDate?, to: CivilDate?): String? = when {
    from != null && to != null -> stringResource(Res.string.elections_cmp_from_to, from.toFrenchShort(), to.toFrenchShort())
    from != null -> stringResource(Res.string.elections_cmp_since, from.toFrenchShort())
    to != null -> stringResource(Res.string.elections_cmp_until, to.toFrenchShort())
    else -> null
}

/**
 * The words of a line as the short value shows them: the election and its round, or the title of the content. A
 * figure never breaks at the end of a line (« 150 / 000 logements » would read 150): the cards, the table and the
 * detail all take these words from here.
 */
@Composable
internal fun lineText(line: CellLine): String? = rawLineText(line)?.let(ComparatorText::keepNumbersTogether)

@Composable
private fun rawLineText(line: CellLine): String? = when (val mark = line.mark) {
    is LineMark.Result -> stringResource(Res.string.elections_cmp_round, mark.result.electionLabel.withoutExample(), mark.result.round)
    is LineMark.Entry -> entryText(mark.entry)
    // The raw numbers always sit beside the rate.
    is LineMark.ParticipationRate -> stringResource(
        Res.string.elections_cmp_participation_short,
        FrenchNumbers.format(mark.participation.figures.voted.toDouble()),
        FrenchNumbers.format(mark.participation.figures.total.toDouble()),
    )
    is LineMark.Presence -> stringResource(
        Res.string.elections_cmp_presence_raw,
        mark.figures.expected.toString(),
        mark.figures.personal.toString(),
        mark.figures.delegated.toString(),
        mark.figures.notVoting.toString(),
        mark.figures.withoutVote.toString(),
    )
    // The mentions that travel with the figure wherever it is shown; the others are in the detail.
    is LineMark.Poll -> stringResource(
        Res.string.elections_cmp_poll_line,
        mark.score.poll.institute.withoutExample(),
        mark.score.poll.sponsor.withoutExample(),
        mark.score.poll.fieldworkFrom.toFrenchShort(),
        mark.score.poll.fieldworkTo.toFrenchShort(),
        FrenchNumbers.format(mark.score.poll.sampleSize.toDouble()),
    )
    // The cell of the party already names what it is about; the name of the party goes to the detail.
    is LineMark.Financing, is LineMark.PublicAid, is LineMark.Seats, is LineMark.Answer -> null
    else -> line.text?.withoutExample()
}

/** One line of a short value: what it carries (in words) and its words. */
internal data class ShortLine(val mark: String?, val text: String?)

/**
 * The short value of a cell: at most [SHORT_LINES] lines, never a total where totals are forbidden. [more] counts the
 * official ballots left out; [continues]: other lines (words, acts, procedures, never counted) are in the detail.
 */
internal class CellShort(val counts: String?, val lines: List<ShortLine>, val more: String?, val empty: String?, val continues: Boolean = false) {
    /** Everything in one sentence, for screen readers. */
    val spoken: String get() = empty ?: (listOfNotNull(counts) + lines.flatMap { listOfNotNull(it.mark, it.text) } + listOfNotNull(more)).joinToString(". ")
}

internal const val SHORT_LINES: Int = 2

@Composable
internal fun cellShort(cell: ComparisonCell): CellShort {
    if (cell.isEmpty) return CellShort(null, emptyList(), null, emptyText(cell))
    val votes = cell.counts?.let { countsText(it) }
    // Justice is counted the same way for everyone (section 10.6); its lines stay under the numbers.
    val counts = votes ?: cell.justice?.let { justiceCountText(cell, it) }
    // With the four numbers of the votes, the ballots themselves are one touch away.
    val shown = if (votes != null) emptyList() else cell.lines.take(SHORT_LINES)
    val lines = shown.map { ShortLine(markText(it.mark), lineText(it)) }
    val hidden = cell.lines.size - shown.size + cell.moreLines
    val left = hidden > 0 && votes == null
    // Official ballots may be counted; words, acts and procedures never are: the cell then says « Voir la suite ».
    val official = cell.criterion.family.officialFigures
    val more = if (left && official) pluralStringResource(Res.plurals.elections_cmp_more_ballots, hidden, hidden) else null
    return CellShort(counts, lines, more, null, continues = left && !official)
}
