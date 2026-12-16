package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.CellStatus
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateDetail
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateTab
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateWidget
import org.politisationpopulairefrancaise.core.elections.candidat.DatePrecision
import org.politisationpopulairefrancaise.core.elections.candidat.Lookback
import org.politisationpopulairefrancaise.core.elections.candidat.PartyMembership
import org.politisationpopulairefrancaise.core.elections.candidat.PublicFunction
import org.politisationpopulairefrancaise.core.elections.candidat.SpeechBlock
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineAssembly
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineCategory
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEntry
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEvent
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineSelection
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineSubtype
import org.politisationpopulairefrancaise.core.elections.candidat.VoteFilter
import org.politisationpopulairefrancaise.core.elections.candidat.precision
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.PromiseStatus
import org.politisationpopulairefrancaise.core.voir.VotePosition
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.voir.label

/** Test tags of the sheet of a candidate, stable for the interface tests and the screenshots. */
object CandidateTags {
    const val PAGE = "candidate-page"
    const val BACK = "candidate-back"
    const val MISSING = "candidate-missing"
    const val COMPARE = "candidate-compare"
    const val REPLY = "candidate-reply"
    const val REPORT = "candidate-report"
    const val RULE = "candidate-timeline-rule"
    const val LIST = "candidate-list"
    const val DETAIL_BACK = "candidate-detail-back"
    const val FILTERS = "candidate-filters"
    const val FILTERS_RESET = "candidate-filters-reset"
    const val VOTES_SEARCH = "candidate-votes-search"
    const val VOTES_SEARCH_CLEAR = "candidate-votes-search-clear"
    const val VOTES_OPEN_VOIR = "candidate-votes-open-voir"
    const val VOTES_MORE = "candidate-votes-more"
    const val VOTES_DOWNLOAD = "candidate-votes-download"
    const val PARTY_HISTORY = "candidate-party-history"
    const val PARTY_TODAY = "candidate-party-today"
    const val OWN_VOTES = "candidate-own-votes"
    fun tab(index: Int) = "candidate-tab-$index"
    fun widget(id: String) = "candidate-widget-$id"
    fun seeAll(id: String) = "candidate-see-all-$id"
    fun filter(id: String?) = "candidate-filter-${id ?: "tout"}"
    fun choice(group: String, id: String?) = "candidate-choice-$group-${id ?: "tous"}"
    /** The button of a filter offered as a menu (more values than chips can show); its values keep [choice]. */
    fun choiceMenu(group: String) = "candidate-choice-menu-$group"
    fun family(id: String) = "candidate-family-$id"
    fun year(year: Int) = "candidate-year-$year"
    fun entry(key: String) = "candidate-entry-$key"
    fun details(key: String) = "candidate-details-$key"
    fun votesView(id: String) = "candidate-votes-$id"
    fun partyLink(id: String) = "candidate-party-link-$id"
    fun detail(id: String) = "candidate-detail-$id"
    fun block(id: String) = "candidate-block-$id"
    fun section(id: String) = "candidate-section-$id"
    fun partyVotes(key: String) = "candidate-party-votes-$key"
    fun more(list: String) = "candidate-votes-more-$list"
}

/** The two lists of the tab « Votes publics ». */
internal enum class VotesView(val id: String) { OWN("elu"), PARTY("parti") }

/**
 * What the reader did on the sheet: the tab or the page of detail shown, the filters of the timeline and of the
 * votes, and what is unfolded. Kept while the sheet is open; nothing of it leaves the device.
 */
@Stable
internal class CandidateSheetState(initial: CandidateTab = CandidateTab.DASHBOARD) {
    var tab: CandidateTab by mutableStateOf(initial)
        private set

    /** The page of detail open above the dashboard, if any. */
    var detail: CandidateDetail? by mutableStateOf(null)
        private set

    var selection: TimelineSelection by mutableStateOf(TimelineSelection())
    var timelineFiltersOpen: Boolean by mutableStateOf(false)

    var votesView: VotesView by mutableStateOf(VotesView.OWN)
    var voteFilter: VoteFilter by mutableStateOf(VoteFilter())
        private set
    var voteFiltersOpen: Boolean by mutableStateOf(false)

    /** The accordions of « Votes du parti » the reader opened or folded; the others keep their default. */
    private val openParties = mutableStateMapOf<String, Boolean>()

    /** How many votes each list shows: twenty more at each « Afficher plus ». */
    private val shownVotes = mutableStateMapOf<String, Int>()

    private val unfolded = mutableStateMapOf<String, Boolean>()

    fun isPartyOpen(key: String, byDefault: Boolean): Boolean = openParties[key] ?: byDefault

    fun toggleParty(key: String, byDefault: Boolean) {
        openParties[key] = !isPartyOpen(key, byDefault)
    }

    fun votesShown(list: String): Int = shownVotes[list] ?: VOTES_PAGE

    fun showMoreVotes(list: String) {
        shownVotes[list] = votesShown(list) + VOTES_PAGE
    }

    fun isUnfolded(key: String): Boolean = unfolded[key] == true

    fun toggle(key: String) {
        unfolded[key] = !isUnfolded(key)
    }

    /**
     * The tab a « Voir tout » (or the line of the last vote) left, so that the way back returns to it instead of leaving the
     * sheet; null once the reader chooses a tab, and when the sheet was opened on a tab by a link (the way back then
     * returns to the page of origin).
     */
    var returnTab: CandidateTab? by mutableStateOf(null)
        private set

    /** True while the way back has something to close inside the sheet: a page of detail, or a tab opened by a widget. */
    val canGoBack: Boolean get() = detail != null || returnTab != null

    /** A tab chosen by the reader: any page of detail closes, and the way back no longer returns to a widget. */
    fun show(tab: CandidateTab) {
        detail = null
        returnTab = null
        this.tab = tab
    }

    fun closeDetail() {
        detail = null
    }

    /** « Voir tout » of a widget: its page of detail, or its tab already on the right family. */
    fun open(widget: CandidateWidget) {
        val page = widget.detail
        if (page != null) {
            tab = CandidateTab.DASHBOARD
            returnTab = null
            detail = page
            return
        }
        val target = widget.tab ?: return
        when (widget) {
            CandidateWidget.RESULTS -> selection = TimelineSelection(category = TimelineCategory.ELECTION)
            CandidateWidget.HISTORY -> selection = TimelineSelection()
            else -> Unit
        }
        moveTo(target)
    }

    /** The line of the last vote on the dashboard: the person's own votes, the way back returning to the widget. */
    fun openOwnVotes() {
        votesView = VotesView.OWN
        moveTo(CandidateTab.PUBLIC_VOTES)
    }

    /** A row of the summary opens its tab: the way back returns to the summary, as for a widget. */
    fun openFromSummary(target: CandidateTab) = moveTo(target)

    private fun moveTo(target: CandidateTab) {
        val from = tab
        detail = null
        tab = target
        returnTab = from.takeIf { it != target }
    }

    /**
     * The way back inside the sheet: it closes a page of detail, then returns to the tab a widget left. False when
     * nothing is left to close, and the page around the sheet then takes the way back.
     */
    fun back(): Boolean {
        if (detail != null) {
            detail = null
            return true
        }
        val previous = returnTab ?: return false
        returnTab = null
        tab = previous
        return true
    }

    /** A filter of the votes changed: every list starts again from its first page. */
    fun filterVotes(filter: VoteFilter) {
        voteFilter = filter
        shownVotes.clear()
    }

    companion object {
        const val VOTES_PAGE: Int = 20
    }
}

internal val CandidateTab.label: StringResource get() = when (this) {
    CandidateTab.DASHBOARD -> Res.string.candidat_tab_dashboard
    CandidateTab.PROGRAMME -> Res.string.candidat_tab_programme
    CandidateTab.PUBLIC_VOTES -> Res.string.candidat_tab_public_votes
    CandidateTab.SPEECH -> Res.string.candidat_tab_speech
    CandidateTab.JUSTICE -> Res.string.candidat_tab_justice
    CandidateTab.MONEY -> Res.string.candidat_tab_money
    CandidateTab.PARTY -> Res.string.candidat_tab_party
    CandidateTab.HISTORY -> Res.string.candidat_tab_history
}

internal val CandidateWidget.title: StringResource get() = when (this) {
    CandidateWidget.IDENTITY -> Res.string.candidat_widget_identity
    CandidateWidget.RESULTS -> Res.string.candidat_widget_results
    CandidateWidget.POPULARITY -> Res.string.candidat_widget_popularity
    CandidateWidget.PARTY -> Res.string.candidat_widget_party
    CandidateWidget.POSITIONS -> Res.string.candidat_widget_positions
    CandidateWidget.HISTORY -> Res.string.candidat_widget_history
    CandidateWidget.PROGRAMME -> Res.string.candidat_widget_programme
    CandidateWidget.JUSTICE -> Res.string.candidat_widget_justice
    CandidateWidget.MONEY -> Res.string.candidat_widget_money
    CandidateWidget.TRANSPARENCY -> Res.string.candidat_widget_transparency
}

/** The pictogram of each widget: one per kind of content, all in the brand colour (never a colour that judges). */
internal val CandidateWidget.icon: ImageVector get() = when (this) {
    CandidateWidget.IDENTITY -> Lucide.User
    CandidateWidget.RESULTS -> Lucide.Vote
    CandidateWidget.POPULARITY -> Lucide.Users
    CandidateWidget.PARTY -> Lucide.Landmark
    CandidateWidget.POSITIONS -> Lucide.MessageSquare
    CandidateWidget.HISTORY -> Lucide.Clock
    CandidateWidget.PROGRAMME -> Lucide.ListChecks
    CandidateWidget.JUSTICE -> Lucide.ScrollText
    CandidateWidget.MONEY -> Lucide.Building2
    CandidateWidget.TRANSPARENCY -> Lucide.Eye
}

/** The title of a page of detail: the one of the widget that opens it. */
internal val CandidateDetail.title: StringResource get() = when (this) {
    CandidateDetail.POPULARITY -> Res.string.candidat_widget_popularity
}

/** The title of a block of « Discours ». */
internal val SpeechBlock.title: StringResource get() = when (this) {
    SpeechBlock.CONTRADICTIONS -> Res.string.candidat_speech_contradictions
    SpeechBlock.COMMITMENTS -> Res.string.candidat_speech_commitments
    SpeechBlock.POSITIONS -> Res.string.candidat_speech_positions
}

internal val TimelineCategory.label: StringResource get() = when (this) {
    TimelineCategory.MANDATE -> Res.string.candidat_cat_mandate
    TimelineCategory.ELECTION -> Res.string.candidat_cat_election
    TimelineCategory.VOTE -> Res.string.candidat_cat_vote
    TimelineCategory.STATEMENT -> Res.string.candidat_cat_statement
    TimelineCategory.JUSTICE -> Res.string.candidat_cat_justice
    TimelineCategory.PARTY -> Res.string.candidat_cat_party
    TimelineCategory.INTERESTS -> Res.string.candidat_cat_interests
    TimelineCategory.COMMITMENT -> Res.string.candidat_cat_commitment
    TimelineCategory.OTHER -> Res.string.candidat_cat_other
}

/** The pictogram of a family of the timeline, the same on its chip and on its points. */
internal val TimelineCategory.icon: ImageVector get() = when (this) {
    TimelineCategory.MANDATE -> Lucide.Landmark
    TimelineCategory.ELECTION -> Lucide.Vote
    TimelineCategory.VOTE -> Lucide.ListChecks
    TimelineCategory.STATEMENT -> Lucide.MessageSquare
    TimelineCategory.JUSTICE -> Lucide.ScrollText
    TimelineCategory.PARTY -> Lucide.UsersRound
    TimelineCategory.INTERESTS -> Lucide.Eye
    TimelineCategory.COMMITMENT -> Lucide.Pencil
    TimelineCategory.OTHER -> Lucide.Flag
}

/** A kind of fact of the timeline, in the words of the vocabulary of « Voir » wherever it has them. */
@Composable
internal fun subtypeLabel(subtype: TimelineSubtype): String = when (subtype) {
    TimelineSubtype.MANDATE_BEGAN -> stringResource(Res.string.candidat_kind_mandate_began)
    TimelineSubtype.MANDATE_ENDED -> stringResource(Res.string.candidat_kind_mandate_ended)
    TimelineSubtype.FUNCTION_BEGAN -> stringResource(Res.string.candidat_kind_function_began)
    TimelineSubtype.FUNCTION_ENDED -> stringResource(Res.string.candidat_kind_function_ended)
    TimelineSubtype.EXTRA_PARLIAMENTARY -> stringResource(Res.string.candidat_sub_extra_parliamentary)
    TimelineSubtype.FRIENDSHIP_GROUP -> stringResource(Res.string.candidat_sub_friendship)
    TimelineSubtype.DISCIPLINARY_SANCTION -> stringResource(Res.string.candidat_kind_sanction)
    TimelineSubtype.CANDIDACY -> stringResource(Res.string.candidat_kind_candidacy)
    TimelineSubtype.FIRST_ROUND -> stringResource(Res.string.candidat_sub_first_round)
    TimelineSubtype.SECOND_ROUND -> stringResource(Res.string.candidat_sub_second_round)
    TimelineSubtype.VOTE_FOR -> stringResource(Res.string.candidat_sub_vote, stringResource(VotePosition.FOR.label))
    TimelineSubtype.VOTE_AGAINST -> stringResource(Res.string.candidat_sub_vote, stringResource(VotePosition.AGAINST.label))
    TimelineSubtype.VOTE_ABSTENTION -> stringResource(Res.string.candidat_sub_vote, stringResource(VotePosition.ABSTENTION.label))
    TimelineSubtype.VOTE_NOT_VOTING -> stringResource(Res.string.candidat_sub_vote, stringResource(VotePosition.NOT_VOTING.label))
    TimelineSubtype.VOTE_ABSENT -> stringResource(Res.string.candidat_sub_vote, stringResource(VotePosition.ABSENT.label))
    TimelineSubtype.PROMISE_KEPT -> stringResource(Res.string.candidat_sub_promise, stringResource(PromiseStatus.KEPT.label))
    TimelineSubtype.PROMISE_IN_PROGRESS -> stringResource(Res.string.candidat_sub_promise, stringResource(PromiseStatus.IN_PROGRESS.label))
    TimelineSubtype.PROMISE_ABANDONED -> stringResource(Res.string.candidat_sub_promise, stringResource(PromiseStatus.ABANDONED.label))
    TimelineSubtype.PROMISE_CONTRARY -> stringResource(Res.string.candidat_sub_promise, stringResource(PromiseStatus.CONTRARY.label))
    TimelineSubtype.WORDS_AND_VOTE -> stringResource(FactKind.STATEMENT_VS_VOTE.label)
    TimelineSubtype.CONTRADICTED_STATEMENT -> stringResource(Res.string.candidat_family_contradicted)
    TimelineSubtype.OFFICIAL_STATEMENT -> stringResource(FactKind.OFFICIAL_STATEMENT.label)
    TimelineSubtype.POSITION_CHANGE -> stringResource(Res.string.candidat_sub_position_change)
    TimelineSubtype.INVESTIGATION -> stringResource(ProcedureStage.INVESTIGATION.label)
    TimelineSubtype.INDICTMENT -> stringResource(ProcedureStage.INDICTMENT.label)
    TimelineSubtype.TRIAL -> stringResource(ProcedureStage.TRIAL.label)
    TimelineSubtype.FIRST_INSTANCE_CONVICTION -> stringResource(ProcedureStage.FIRST_INSTANCE_CONVICTION.label)
    TimelineSubtype.APPEAL -> stringResource(ProcedureStage.APPEAL.label)
    TimelineSubtype.FINAL_CONVICTION -> stringResource(ProcedureStage.FINAL_CONVICTION.label)
    TimelineSubtype.ACQUITTAL -> stringResource(ProcedureStage.ACQUITTAL.label)
    TimelineSubtype.DISMISSAL -> stringResource(ProcedureStage.DISMISSAL.label)
    TimelineSubtype.NO_FURTHER_ACTION -> stringResource(ProcedureStage.NO_FURTHER_ACTION.label)
    TimelineSubtype.ELECTION_JUDGE_DECISION -> stringResource(ProcedureStage.ELECTION_JUDGE_DECISION.label)
    TimelineSubtype.PARTY_JOINED -> stringResource(Res.string.candidat_sub_party_joined)
    TimelineSubtype.PARTY_LEFT -> stringResource(Res.string.candidat_sub_party_left)
    TimelineSubtype.INTERESTS_DECLARED -> stringResource(FactKind.INTERESTS.label)
    TimelineSubtype.LOBBYING -> stringResource(FactKind.LOBBYING.label)
    TimelineSubtype.PUBLIC_MONEY -> stringResource(FactKind.PUBLIC_MONEY.label)
    TimelineSubtype.CONSTITUTION_ANSWER -> stringResource(Res.string.candidat_sub_constitution)
    TimelineSubtype.OFFICIAL_DECISION -> stringResource(FactKind.OFFICIAL_DECISION.label)
    TimelineSubtype.GOVERNMENT_RESPONSE -> stringResource(FactKind.GOVERNMENT_RESPONSE.label)
    TimelineSubtype.MOBILISATION -> stringResource(FactKind.MOBILISATION.label)
    TimelineSubtype.LIBERTY -> stringResource(FactKind.LIBERTY.label)
}

internal val TimelineAssembly.label: StringResource get() = when (this) {
    TimelineAssembly.NATIONAL_ASSEMBLY -> Res.string.candidat_assembly_an
    TimelineAssembly.SENATE -> Res.string.candidat_assembly_senate
    TimelineAssembly.EUROPEAN_PARLIAMENT -> Res.string.candidat_assembly_ep
    TimelineAssembly.GOVERNMENT -> Res.string.candidat_assembly_government
    TimelineAssembly.PRESIDENCY -> Res.string.candidat_assembly_presidency
    TimelineAssembly.REGION -> Res.string.candidat_assembly_region
    TimelineAssembly.DEPARTMENT -> Res.string.candidat_assembly_department
    TimelineAssembly.INTERCOMMUNALITY -> Res.string.candidat_assembly_intercommunality
    TimelineAssembly.COMMUNE -> Res.string.candidat_assembly_commune
}

internal val Lookback.label: StringResource get() = when (this) {
    Lookback.ONE_YEAR -> Res.string.candidat_period_1
    Lookback.FIVE_YEARS -> Res.string.candidat_period_5
    Lookback.TEN_YEARS -> Res.string.candidat_period_10
    Lookback.ALL -> Res.string.candidat_period_all
}

/** The answer to one measure of the Constitution Citoyenne et Démocratique, in the words of its public table. */
internal val CellStatus.label: StringResource get() = when (this) {
    CellStatus.SIGNED -> Res.string.decider_cell_signed
    CellStatus.REFUSED -> Res.string.decider_cell_refused
    CellStatus.AWAITING -> Res.string.decider_cell_awaiting
    CellStatus.NO_ANSWER -> Res.string.decider_cell_no_answer
}

/** The kind of a point of the timeline, in a word. */
@Composable
internal fun kindLabel(event: TimelineEvent): String = when (event) {
    is TimelineEvent.MandateBegan -> stringResource(Res.string.candidat_kind_mandate_began)
    is TimelineEvent.MandateEnded -> stringResource(Res.string.candidat_kind_mandate_ended)
    is TimelineEvent.FunctionBegan -> stringResource(Res.string.candidat_kind_function_began)
    is TimelineEvent.FunctionEnded -> stringResource(Res.string.candidat_kind_function_ended)
    is TimelineEvent.BodyJoined -> stringResource(Res.string.candidat_kind_body_joined)
    is TimelineEvent.BodyLeft -> stringResource(Res.string.candidat_kind_body_left)
    is TimelineEvent.SanctionPronounced -> stringResource(Res.string.candidat_kind_sanction)
    is TimelineEvent.AboutFact -> stringResource(event.fact.kind.label)
    is TimelineEvent.RoundResult -> stringResource(Res.string.candidat_kind_election)
    is TimelineEvent.CandidacyDeclared -> stringResource(Res.string.candidat_kind_candidacy)
    is TimelineEvent.PartyJoined -> stringResource(Res.string.candidat_kind_party_joined)
    is TimelineEvent.PartyLeft -> stringResource(Res.string.candidat_kind_party_left)
    is TimelineEvent.ConstitutionAnswered -> stringResource(Res.string.candidat_kind_commitment)
    is TimelineEvent.PositionChanged -> stringResource(Res.string.candidat_sub_position_change)
}

/** « Sénateur, Département d'exemple », or the title alone. */
@Composable
internal fun mandateLine(mandate: Mandate): String =
    mandate.territory?.let { stringResource(Res.string.candidat_mandate_in, mandate.title, it) } ?: mandate.title

/** « Présidente du groupe, Groupe d'exemple », or the title alone. */
@Composable
internal fun functionLine(function: PublicFunction): String =
    function.organisation?.let { stringResource(Res.string.candidat_mandate_in, function.title, it) } ?: function.title

/**
 * The period of a membership in words; « dates non renseignées » when the sheet does not give them. The preposition
 * follows the precision of the source (a year alone stays a year): « depuis le 3 juin 2017 », « depuis juin 2017 »,
 * « depuis 2017 », « de 2012 à 2017 », « du 3 juin 2012 au 5 mai 2017 ».
 */
@Composable
internal fun membershipPeriod(membership: PartyMembership): String {
    val from = membership.from
    val to = membership.to
    return when {
        from != null && to != null -> stringResource(Res.string.candidat_date_period, fromWords(from), toWords(to))
        from != null -> sinceWords(from)
        to != null -> untilWords(to)
        else -> stringResource(Res.string.candidat_membership_undated)
    }
}

/** « depuis le 3 juin 2017 », « depuis juin 2017 », « depuis 2017 ». */
@Composable
internal fun sinceWords(date: PartialDate): String =
    if (date.precision == DatePrecision.DAY) stringResource(Res.string.candidat_date_since_day, date.toFrench())
    else stringResource(Res.string.candidat_date_since, date.toFrench())

/** « jusqu’au 3 juin 2017 », « jusqu’en juin 2017 », « jusqu’en 2017 ». */
@Composable
internal fun untilWords(date: PartialDate): String =
    if (date.precision == DatePrecision.DAY) stringResource(Res.string.candidat_date_until_day, date.toFrench())
    else stringResource(Res.string.candidat_date_until, date.toFrench())

/** The start of a period: « du 3 juin 2012 », « de juin 2012 », « d’avril 2012 », « de 2012 ». */
@Composable
private fun fromWords(date: PartialDate): String {
    val month = date.month
    return when {
        date.precision == DatePrecision.DAY -> stringResource(Res.string.candidat_date_from_day, date.toFrench())
        // « avril », « août » and « octobre » start with a vowel: « d’avril 2012 », never « de avril 2012 ».
        month != null && month in VOWEL_MONTHS -> stringResource(Res.string.candidat_date_from_vowel, date.toFrench())
        else -> stringResource(Res.string.candidat_date_from, date.toFrench())
    }
}

/** The end of a period: « au 5 mai 2017 », « à mai 2017 », « à 2017 ». */
@Composable
private fun toWords(date: PartialDate): String =
    if (date.precision == DatePrecision.DAY) stringResource(Res.string.candidat_date_to_day, date.toFrench())
    else stringResource(Res.string.candidat_date_to, date.toFrench())

/** The months whose French name starts with a vowel: avril, août, octobre. */
private val VOWEL_MONTHS = setOf(4, 8, 10)

/**
 * The date of a point of the timeline, as precisely as its source gives it: a year alone stays a year, a month a
 * month (nothing is completed).
 */
internal fun entryDate(entry: TimelineEntry, short: Boolean = false): String = when (entry.precision) {
    DatePrecision.YEAR -> entry.date.year.toString()
    DatePrecision.MONTH -> entry.date.monthYearFrench()
    DatePrecision.DAY -> if (short) entry.date.toFrenchShort() else entry.date.toFrench()
}

/** The tab a link asks for, by its stable identifier (`votes-publics`, `discours`…); the dashboard for anything else. */
internal fun tabOf(id: String?): CandidateTab = CandidateTab.entries.firstOrNull { it.id == id } ?: CandidateTab.DASHBOARD

/**
 * « Rien de publié au 12 nov. 2026 »: the one short sentence of an empty part, on one line, the same everywhere on the
 * sheet. The day is the day of the reading, as the rule says.
 */
@Composable
internal fun nothingOn(today: CivilDate): String = stringResource(Res.string.candidat_nothing_on, today.toFrenchShort())
