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
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateTab
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateWidget
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineCategory
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEvent
import org.politisationpopulairefrancaise.core.elections.candidat.WordsFamily
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Mandate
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
    fun tab(index: Int) = "candidate-tab-$index"
    fun widget(id: String) = "candidate-widget-$id"
    fun seeAll(id: String) = "candidate-see-all-$id"
    fun filter(id: String?) = "candidate-filter-${id ?: "tout"}"
    fun family(id: String) = "candidate-family-$id"
    fun year(year: Int) = "candidate-year-$year"
    fun entry(key: String) = "candidate-entry-$key"
    fun details(key: String) = "candidate-details-$key"
}

/**
 * What the reader did on the sheet: the tab shown, the filter of the timeline, the family of « Votes et paroles »
 * and what is unfolded. Kept while the sheet is open; nothing of it leaves the device.
 */
@Stable
internal class CandidateSheetState {
    var tab: CandidateTab by mutableStateOf(CandidateTab.DASHBOARD)
    var filter: TimelineCategory? by mutableStateOf(null)
    var family: WordsFamily by mutableStateOf(WordsFamily.VOTES)
    private val unfolded = mutableStateMapOf<String, Boolean>()

    fun isUnfolded(key: String): Boolean = unfolded[key] == true

    fun toggle(key: String) {
        unfolded[key] = !isUnfolded(key)
    }

    /** « Voir tout » of a widget: its tab, already on the right family. */
    fun open(widget: CandidateWidget) {
        val target = widget.tab ?: return
        when (widget) {
            CandidateWidget.RESULTS -> filter = TimelineCategory.ELECTION
            CandidateWidget.JUSTICE -> filter = TimelineCategory.JUSTICE
            CandidateWidget.HISTORY -> filter = null
            else -> Unit
        }
        tab = target
    }
}

internal val CandidateTab.label: StringResource get() = when (this) {
    CandidateTab.DASHBOARD -> Res.string.candidat_tab_dashboard
    CandidateTab.PROGRAMME -> Res.string.candidat_tab_programme
    CandidateTab.VOTES_AND_WORDS -> Res.string.candidat_tab_votes
    CandidateTab.HISTORY -> Res.string.candidat_tab_history
}

internal val CandidateWidget.title: StringResource get() = when (this) {
    CandidateWidget.IDENTITY -> Res.string.candidat_widget_identity
    CandidateWidget.RESULTS -> Res.string.candidat_widget_results
    CandidateWidget.PARTY -> Res.string.candidat_widget_party
    CandidateWidget.POSITIONS -> Res.string.candidat_widget_positions
    CandidateWidget.HISTORY -> Res.string.candidat_widget_history
    CandidateWidget.PROGRAMME -> Res.string.candidat_widget_programme
    CandidateWidget.JUSTICE -> Res.string.candidat_widget_justice
    CandidateWidget.TRANSPARENCY -> Res.string.candidat_widget_transparency
}

/** The pictogram of each widget: one per kind of content, all in the brand colour (never a colour that judges). */
internal val CandidateWidget.icon: ImageVector get() = when (this) {
    CandidateWidget.IDENTITY -> Lucide.User
    CandidateWidget.RESULTS -> Lucide.Vote
    CandidateWidget.PARTY -> Lucide.UsersRound
    CandidateWidget.POSITIONS -> Lucide.MessageSquare
    CandidateWidget.HISTORY -> Lucide.Clock
    CandidateWidget.PROGRAMME -> Lucide.ListChecks
    CandidateWidget.JUSTICE -> Lucide.ScrollText
    CandidateWidget.TRANSPARENCY -> Lucide.Eye
}

internal val TimelineCategory.label: StringResource get() = when (this) {
    TimelineCategory.MANDATE -> Res.string.candidat_cat_mandate
    TimelineCategory.ELECTION -> Res.string.candidat_cat_election
    TimelineCategory.VOTE -> Res.string.candidat_cat_vote
    TimelineCategory.STATEMENT -> Res.string.candidat_cat_statement
    TimelineCategory.JUSTICE -> Res.string.candidat_cat_justice
    TimelineCategory.PARTY -> Res.string.candidat_cat_party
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
    TimelineCategory.OTHER -> Lucide.Flag
}

internal val WordsFamily.label: StringResource get() = when (this) {
    WordsFamily.VOTES -> Res.string.candidat_family_votes
    WordsFamily.PROMISES -> Res.string.candidat_family_promises
    WordsFamily.WORDS_AND_VOTES -> Res.string.candidat_family_words_votes
    WordsFamily.CONTRADICTED -> Res.string.candidat_family_contradicted
}

/** What the reader must know before reading a family: the same sentence for every candidate. */
internal val WordsFamily.note: StringResource get() = when (this) {
    WordsFamily.VOTES -> Res.string.candidat_votes_note
    WordsFamily.PROMISES -> Res.string.candidat_promises_note
    WordsFamily.WORDS_AND_VOTES -> Res.string.candidat_words_votes_note
    WordsFamily.CONTRADICTED -> Res.string.candidat_contradicted_note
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
    is TimelineEvent.AboutFact -> stringResource(event.fact.kind.label)
    is TimelineEvent.RoundResult -> stringResource(Res.string.candidat_kind_election)
}

/** « Sénateur, Département d'exemple », or the title alone. */
@Composable
internal fun mandateLine(mandate: Mandate): String =
    mandate.territory?.let { stringResource(Res.string.candidat_mandate_in, mandate.title, it) } ?: mandate.title

@Composable
internal fun nothingOn(today: CivilDate): String = stringResource(Res.string.candidat_nothing_on, today.toFrench())
