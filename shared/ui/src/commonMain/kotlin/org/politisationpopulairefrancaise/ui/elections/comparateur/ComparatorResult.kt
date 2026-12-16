package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.comparateur.Attribution
import org.politisationpopulairefrancaise.core.elections.comparateur.CellLine
import org.politisationpopulairefrancaise.core.elections.comparateur.Comparison
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonCandidate
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonCell
import org.politisationpopulairefrancaise.core.elections.comparateur.CriterionFamily
import org.politisationpopulairefrancaise.core.elections.comparateur.CriterionKind
import org.politisationpopulairefrancaise.core.elections.comparateur.CriterionRow
import org.politisationpopulairefrancaise.core.elections.comparateur.EmptyReason
import org.politisationpopulairefrancaise.core.elections.comparateur.FamilyComparison
import org.politisationpopulairefrancaise.core.elections.comparateur.LineMark
import org.politisationpopulairefrancaise.core.elections.comparateur.MemberParticipation
import org.politisationpopulairefrancaise.core.elections.comparateur.PollAverage
import org.politisationpopulairefrancaise.core.elections.comparateur.PressMention
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusation
import org.politisationpopulairefrancaise.core.elections.paroles.PositionChangePair
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentCatalog
import org.politisationpopulairefrancaise.core.elections.comparateur.ProgrammeDomain
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.ButtonPair
import org.politisationpopulairefrancaise.ui.components.InfoBox
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_accusation_count
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_accusation_date
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_accusation_no_response
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_accusation_response_on
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_outcome_on
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_all_same
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_change_said_on
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_cause_mg
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_cause_pan
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_cause_pse
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_collapsed
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_columns_next
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_columns_previous
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_columns_shown
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_link
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_tab_justice
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_tab_words
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_empty_not_collected
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_empty_nothing_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_expanded
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_for_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_face_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_face_right
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_families_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_next_family
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_not_voting_defined
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_cause
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_delegated
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_mandate_since
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_not_voted
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_not_voting
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_total
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_voted
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_without_vote
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_party_votes_hide
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_party_votes_show
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_line
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_open
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_published_on
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_rubrics_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_see_more
import org.politisationpopulairefrancaise.ui.resources.elections_polls_average_bounded
import org.politisationpopulairefrancaise.ui.resources.elections_polls_average_label
import org.politisationpopulairefrancaise.ui.resources.elections_polls_average_method
import org.politisationpopulairefrancaise.ui.resources.elections_polls_average_not_enough
import org.politisationpopulairefrancaise.ui.resources.elections_polls_nonresponse
import org.politisationpopulairefrancaise.ui.resources.elections_polls_nonresponse_basis
import org.politisationpopulairefrancaise.ui.resources.elections_polls_notice_date
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_leading_method
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_definition
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_party_unknown
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_presence_definition
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_cell
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_close
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_reply
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_reply_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_sheet
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_source
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_face_left
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_face_to_face
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_frozen
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_frozen_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_more_ballots
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_note_activity
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_note_means
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_note_party_votes
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_only_differences
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_only_differences_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_party_of
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_party_sheet
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_margin
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_method
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_notice
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_fieldwork
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_hypothesis
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_institute
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_published
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_sample_described
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_sample
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_sponsor
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_quote
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_reading
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_sentence
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_sentence_served
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_table_criterion
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_votes_an
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_votes_pe
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_votes_senat
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_votes_noted
import org.politisationpopulairefrancaise.ui.resources.voir_presumption
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.ReplyCard
import org.politisationpopulairefrancaise.ui.voir.SourceLine
import org.politisationpopulairefrancaise.ui.voir.label
import org.politisationpopulairefrancaise.ui.voir.nonPenalNotice
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/**
 * « Résultat » : the families ticked as tabs, ONE family shown at a time (the rubrics of the programme as chips under
 * them), one card per criterion, one line per candidate with a short value; touching a line opens the detail, the
 * sources, the status and the right of reply. With two candidates the cards put them face to face, their names once
 * above the columns; beyond, « Face à face » is offered (swipe and buttons). On a computer ([table]), a table in a
 * card, whose header and first column stay in place.
 *
 * [compact]: a phone, where the tabs and the rubrics scroll sideways on one line (they wrap elsewhere).
 * [faceFits]: two columns side by side are readable in the width given (not in the pane of a small tablet).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ComparisonResult(
    comparison: Comparison,
    state: ElectionsComparatorState,
    actions: ResultActions,
    table: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    faceFits: Boolean = true,
    header: (@Composable () -> Unit)?,
) {
    val families = comparison.families
    val shown = families.firstOrNull { it.family == state.family } ?: families.first()
    // The programme has many themes: one rubric (a domain) at a time, as for the families.
    val rubrics = if (shown.family == CriterionFamily.PROGRAMME) shown.rows.mapNotNull { it.criterion.domain }.distinct() else emptyList()
    val rubric = rubrics.firstOrNull { it == state.domain } ?: rubrics.firstOrNull()
    val rows = shown.rows(state.onlyDifferences).filter { rubric == null || it.criterion.domain == rubric }
    val count = comparison.candidates.size
    val left = state.faceLeft.coerceIn(0, count - 1)
    val right = state.faceRight.coerceIn(0, count - 1).let { if (it == left) (left + 1) % count else it }
    val face = !table && faceFits && (count == 2 || state.faceToFace)
    val columns = if (face) listOf(comparison.candidates[left], comparison.candidates[right]) else comparison.candidates
    val popular = shown.family == CriterionFamily.POPULARITY
    var detail by remember { mutableStateOf<Pair<ComparisonCandidate, ComparisonCell>?>(null) }
    val open: (ComparisonCandidate, ComparisonCell) -> Unit = { candidate, cell -> detail = candidate to cell }

    /** The next candidate for the right column, skipping the one on the left. */
    fun turn(step: Int) {
        var next = right
        repeat(count) {
            next = (next + step + count) % count
            if (next != left) {
                state.faceRight = next
                return
            }
        }
    }

    // Kept above the list, which is drawn anew for each family: the lines of the tabs and of the rubrics do not jump
    // back to their start.
    val familyScroll = rememberScrollState()
    val rubricScroll = rememberScrollState()
    val controls: @Composable () -> Unit = {
        ResultControls(
            comparison, shown, state,
            offerFace = !table && faceFits && count > 2,
            wrap = !compact,
            familyScroll = familyScroll,
            rubricScroll = rubricScroll,
            rubrics = rubrics,
            rubric = rubric,
        )
    }
    val trend: @Composable () -> Unit = { TrendLead(comparison, actions, state) }
    if (table) {
        Column(modifier.padding(contentPadding)) {
            header?.invoke()
            controls()
            Spacer(Modifier.height(12.dp))
            // Everything under the commands scrolls, the curve of the popularity included: nothing is cut.
            if (rows.isEmpty()) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                    if (popular) trend()
                    AllTheSame()
                }
            } else {
                ComparisonTable(comparison.candidates, rows, actions, open, Modifier.weight(1f).fillMaxWidth(), lead = if (popular) trend else null)
            }
        }
    } else {
        // The swipe changes the candidate on the right; the buttons of the bar do the same.
        val swipe = if (face && count > 2) {
            Modifier.pointerInput(count, left, right) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = { if (total < -SWIPE.toPx()) turn(1) else if (total > SWIPE.toPx()) turn(-1) },
                ) { _, amount -> total += amount }
            }
        } else {
            Modifier
        }
        // Another family is read from its top, where its chips and its first card are.
        key(shown.family) {
            LazyColumn(modifier.then(swipe), contentPadding = contentPadding) {
                item("controls") {
                    header?.invoke()
                    controls()
                    Spacer(Modifier.height(12.dp))
                }
                // The curve above the cards of the polls (section 10.6).
                if (popular) {
                    item("trend") { trend() }
                }
                // Face to face, the two names once above the two columns, in sight while the cards scroll under them.
                if (face) {
                    stickyHeader(key = "face-names") {
                        FaceHeader(comparison.candidates, left, right, pick = count > 2, state = state)
                    }
                }
                items(rows, key = { it.criterion.id }) { row ->
                    CriterionCard(row, columns, face, actions, open)
                    Spacer(Modifier.height(12.dp))
                }
                if (rows.isEmpty()) item("same") { AllTheSame() }
                // The reading goes on: the next family of the selection, in the order of the tree (never a ranking).
                val next = families.getOrNull(families.indexOf(shown) + 1)
                if (next != null) {
                    item("next-family") {
                        PpfSecondaryButton(
                            onClick = { state.family = next.family },
                            text = stringResource(Res.string.elections_cmp_next_family, stringResource(next.family.label)),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag(ElectionsComparatorTags.NEXT_FAMILY),
                        )
                    }
                }
            }
        }
    }
    detail?.let { (candidate, cell) -> CellDetailDialog(candidate, cell, actions) { detail = null } }
}

/** The curve of the voting intentions, above the cards of the polls. */
@Composable
private fun TrendLead(comparison: Comparison, actions: ResultActions, state: ElectionsComparatorState) {
    TrendBlock(comparison.candidates, actions.sources.trend, state, comparison.today)
    Spacer(Modifier.height(12.dp))
}

@Composable
private fun AllTheSame() {
    Text(stringResource(Res.string.elections_cmp_all_same), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
}

/**
 * The commands of the result, in this order: the freeze when it applies, the families as tabs (one shown at a time;
 * a single family is only named) and the rubrics of the programme as chips, a level below, how to read the family
 * (always visible: the presumption of innocence of « Justice et probité » is one of these notes), the two options as
 * chips with their explanations, then the day of the information, said once for every empty cell.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ResultControls(
    comparison: Comparison,
    shown: FamilyComparison,
    state: ElectionsComparatorState,
    offerFace: Boolean,
    wrap: Boolean,
    familyScroll: ScrollState,
    rubricScroll: ScrollState,
    rubrics: List<ProgrammeDomain>,
    rubric: ProgrammeDomain?,
) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth()) {
        if (comparison.frozenRound != null) {
            Spacer(Modifier.height(8.dp))
            InfoBox(Lucide.Lock, Modifier.testTag(ElectionsComparatorTags.FROZEN)) {
                Text(stringResource(Res.string.elections_cmp_frozen_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(Res.string.elections_cmp_frozen), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(8.dp))
        val families = comparison.families.map { it.family }
        if (families.size > 1) {
            ChoiceLine(
                choices = families,
                labels = families.map { stringResource(it.label) },
                chosen = shown.family,
                look = ChoiceLook.TABS,
                wrap = wrap,
                scroll = familyScroll,
                tagOf = { ElectionsComparatorTags.shown(it.id) },
                menuDescription = stringResource(Res.string.elections_cmp_families_all),
                menuTag = ElectionsComparatorTags.FAMILIES_MENU,
                menuChoiceTag = { ElectionsComparatorTags.familyChoice(it.id) },
                onChoose = { state.family = it },
            )
            HorizontalDivider(color = palette.border)
        } else {
            // One family ticked: nothing to choose, its name as a small title.
            Text(stringResource(shown.family.label), style = MaterialTheme.typography.titleSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
        }
        if (rubrics.size > 1) {
            Spacer(Modifier.height(8.dp))
            ChoiceLine(
                choices = rubrics,
                labels = rubrics.map { stringResource(it.label) },
                chosen = rubric ?: rubrics.first(),
                look = ChoiceLook.CHIPS,
                wrap = wrap,
                scroll = rubricScroll,
                tagOf = { ElectionsComparatorTags.rubric(it.id) },
                menuDescription = stringResource(Res.string.elections_cmp_rubrics_all),
                menuTag = ElectionsComparatorTags.RUBRICS_MENU,
                menuChoiceTag = { ElectionsComparatorTags.rubricChoice(it.id) },
                onChoose = { state.domain = it },
            )
        }
        shown.family.note?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp)) }
        // Offered for the official figures only: elsewhere a « difference » would be a judgement.
        val differences = shown.family.officialFigures
        if (differences || offerFace) {
            FlowRow(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
                if (differences) {
                    PpfSelectableChip(
                        label = stringResource(Res.string.elections_cmp_only_differences),
                        selected = state.onlyDifferences,
                        onClick = { state.onlyDifferences = !state.onlyDifferences },
                        modifier = Modifier.testTag(ElectionsComparatorTags.ONLY_DIFFERENCES),
                    )
                }
                if (offerFace) {
                    PpfSelectableChip(
                        label = stringResource(Res.string.elections_cmp_face_to_face),
                        selected = state.faceToFace,
                        onClick = { state.faceToFace = !state.faceToFace },
                        modifier = Modifier.testTag(ElectionsComparatorTags.FACE_TO_FACE),
                    )
                }
            }
            if (differences) Text(stringResource(Res.string.elections_cmp_only_differences_hint), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        if (offerFace && state.faceToFace) {
            // The names of the two columns, with a button each, sit above the cards (FaceHeader).
            Text(stringResource(Res.string.elections_cmp_face_hint), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        // The day of « rien de publié » and « aucun sondage », once (a space that cannot break inside the date).
        Text(
            stringResource(Res.string.elections_cmp_published_on, comparison.today.toFrenchShort().replace(' ', NO_BREAK)),
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
            modifier = Modifier.padding(top = 8.dp).testTag(ElectionsComparatorTags.PUBLISHED_ON),
        )
    }
}

/** How a line of choices looks: underlined tabs (the families), or chips a level below (the rubrics of the programme). */
private enum class ChoiceLook { TABS, CHIPS }

/**
 * One choice among several, exactly one shown at a time: never a box to tick. On a tablet and a computer ([wrap]),
 * the line goes to the line. On a phone, one line that scrolls sideways; the chosen one is brought into view, and when
 * the line is longer than the screen a button lists every choice (nothing else would say that the line goes on, and
 * a mouse cannot drag it).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChoiceLine(
    choices: List<T>,
    labels: List<String>,
    chosen: T,
    look: ChoiceLook,
    wrap: Boolean,
    scroll: ScrollState,
    tagOf: (T) -> String,
    menuDescription: String,
    menuTag: String,
    menuChoiceTag: (T) -> String,
    onChoose: (T) -> Unit,
) {
    val palette = PpfTheme.palette
    val gap = if (look == ChoiceLook.TABS) TAB_GAP else CHIP_GAP
    // The chips are radio buttons of one group; the tabs say « onglet » themselves.
    val group = if (look == ChoiceLook.CHIPS) Modifier.selectableGroup() else Modifier
    if (wrap) {
        FlowRow(group, horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            choices.forEachIndexed { index, choice ->
                Choice(labels[index], choice == chosen, look, tagOf(choice), onClick = { onChoose(choice) })
            }
        }
        return
    }
    // Where each choice starts on the line, known once it is placed; the chosen one is then brought into view (also
    // after « Famille suivante », which shows the list again from its top).
    val starts = remember(choices) { mutableStateMapOf<T, Int>() }
    // The choice before the chosen one stays partly in sight: the line visibly goes on to the left.
    val margin = with(LocalDensity.current) { 32.dp.roundToPx() }
    val target = starts[chosen]
    LaunchedEffect(chosen, target) { if (target != null) scroll.animateScrollTo((target - margin).coerceAtLeast(0)) }
    var menu by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(Modifier.weight(1f).horizontalScroll(scroll).then(group), horizontalArrangement = Arrangement.spacedBy(gap)) {
            choices.forEachIndexed { index, choice ->
                Choice(
                    labels[index],
                    choice == chosen,
                    look,
                    tagOf(choice),
                    onClick = { onChoose(choice) },
                    modifier = Modifier.onPlaced {
                        val start = it.positionInParent().x.toInt()
                        if (starts[choice] != start) starts[choice] = start
                    },
                )
            }
        }
        if (scroll.maxValue > 0) {
            Box {
                PpfIconButton(
                    icon = Lucide.ChevronDown,
                    contentDescription = menuDescription,
                    onClick = { menu = true },
                    modifier = Modifier.testTag(menuTag),
                )
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = palette.surface2) {
                    choices.forEachIndexed { index, choice ->
                        DropdownMenuItem(
                            text = { Text(labels[index], color = if (choice == chosen) palette.brand else palette.ink) },
                            onClick = {
                                menu = false
                                onChoose(choice)
                            },
                            modifier = Modifier.testTag(menuChoiceTag(choice)),
                        )
                    }
                }
            }
        }
    }
}

/**
 * One choice of a [ChoiceLine]: a tab of the common component, or a chip chosen alone, a radio button without a check
 * mark (which would say that several can be ticked). Chosen, the chip takes the brand tint and a thicker brand rule:
 * never the colour alone. 48 dp of touch, 36 dp drawn, as the chips of the application.
 */
@Composable
private fun Choice(label: String, selected: Boolean, look: ChoiceLook, tag: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    if (look == ChoiceLook.TABS) {
        PpfTabs(labels = listOf(label), selected = if (selected) 0 else -1, onSelect = { onClick() }, modifier = modifier, tagFor = { tag })
        return
    }
    val palette = PpfTheme.palette
    val shape = MaterialTheme.shapes.extraSmall
    Row(
        modifier = modifier
            .testTag(tag)
            .minimumInteractiveComponentSize()
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .background(if (selected) palette.brandTint else palette.surface2, shape)
            .border(if (selected) 2.dp else 1.dp, if (selected) palette.brand else palette.borderStrong, shape)
            .heightIn(min = 36.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) palette.brand else palette.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * Face to face: the two names once, above the two columns of the cards and aligned with them, so that the cards no
 * longer repeat them. Beyond two candidates ([pick]) each name is a button that changes its column (the swipe changes
 * the right one too). Drawn on the page colour, so that the cards scroll under it.
 */
@Composable
private fun FaceHeader(candidates: List<ComparisonCandidate>, left: Int, right: Int, pick: Boolean, state: ElectionsComparatorState) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().background(palette.surface1).testTag(ElectionsComparatorTags.FACE_HEADER)) {
        Row(
            // The inner columns of the cards: the same margin and the same gap.
            Modifier.fillMaxWidth().padding(horizontal = PpfTheme.dimens.cardPadding, vertical = if (pick) 0.dp else 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (pick) {
                FacePicker(
                    candidates = candidates,
                    current = left,
                    other = right,
                    description = stringResource(Res.string.elections_cmp_face_left, candidates[left].name.withoutExample()),
                    tag = ElectionsComparatorTags.FACE_LEFT,
                    side = ElectionsComparatorTags.SIDE_LEFT,
                    onChoose = { state.faceLeft = it },
                    modifier = Modifier.weight(1f),
                )
                FacePicker(
                    candidates = candidates,
                    current = right,
                    other = left,
                    description = stringResource(Res.string.elections_cmp_face_right, candidates[right].name.withoutExample()),
                    tag = ElectionsComparatorTags.FACE_RIGHT,
                    side = ElectionsComparatorTags.SIDE_RIGHT,
                    onChoose = { state.faceRight = it },
                    modifier = Modifier.weight(1f),
                )
            } else {
                listOf(left, right).forEach { index ->
                    Text(
                        candidates[index].name.withoutExample(),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.ink,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
        HorizontalDivider(color = palette.borderStrong)
        Spacer(Modifier.height(8.dp))
    }
}

/**
 * The candidate of one column face to face: the name and a chevron, a button of 48 dp that lists the others in
 * alphabetical order (the one of the other column left out). Screen readers hear which column and who is in it.
 */
@Composable
private fun FacePicker(
    candidates: List<ComparisonCandidate>,
    current: Int,
    other: Int,
    description: String,
    tag: String,
    side: String,
    onChoose: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = PpfTheme.dimens.touchTarget)
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button) { open = true }
                .semantics { contentDescription = description }
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                candidates[current].name.withoutExample(),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).clearAndSetSemantics { },
            )
            Spacer(Modifier.width(4.dp))
            Icon(Lucide.ChevronDown, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = palette.surface2) {
            candidates.forEachIndexed { index, candidate ->
                if (index != current && index != other) {
                    DropdownMenuItem(
                        text = { Text(candidate.name.withoutExample()) },
                        onClick = {
                            open = false
                            onChoose(index)
                        },
                        modifier = Modifier.testTag(ElectionsComparatorTags.faceChoice(side, candidate.address.identifier)),
                    )
                }
            }
        }
    }
}

/**
 * One criterion: every candidate under it in the same order, or two of them face to face (their names are then once
 * above the columns). When every cell shown would say the same empty words, the card says them once.
 */
@Composable
private fun CriterionCard(row: CriterionRow, columns: List<ComparisonCandidate>, face: Boolean, actions: ResultActions, onOpen: (ComparisonCandidate, ComparisonCell) -> Unit) {
    val palette = PpfTheme.palette
    InfoCard(Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.card(row.criterion.id))) {
        Text(criterionLabel(row.criterion), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        cardNote(row.criterion.kind)?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        Spacer(Modifier.height(4.dp))
        val same = sharedEmptyText(columns.mapNotNull { row.cell(it.address) }, actions)
        if (same != null) {
            Text(same, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.testTag(ElectionsComparatorTags.sameForAll(row.criterion.id)))
            return@InfoCard
        }
        if (face) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                columns.forEach { candidate ->
                    row.cell(candidate.address)?.let { CellView(candidate, it, actions, onOpen, Modifier.weight(1f), showName = false) }
                }
            }
        } else {
            columns.forEachIndexed { index, candidate ->
                // The marked rule: the light one vanishes on the surface of the card.
                if (index > 0) HorizontalDivider(color = palette.borderStrong)
                row.cell(candidate.address)?.let { CellView(candidate, it, actions, onOpen, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/**
 * The one sentence written instead of the cells when each of them would say the same empty words (those of
 * [CellView], « lecture en cours » included): « Rien de publié pour ces candidats », « Pour tous : » and the reason,
 * or the words of a kind of information PPF publishes for nobody yet. Null when one cell differs, or holds a value.
 */
@Composable
private fun sharedEmptyText(cells: List<ComparisonCell>, actions: ResultActions): String? {
    if (cells.isEmpty() || cells.any { !it.isEmpty }) return null
    val reading = stringResource(Res.string.elections_cmp_reading)
    val words = cells.map { if (it.empty == EmptyReason.HISTORY_NOT_ON_DEVICE && actions.readingHistory) reading else emptyText(it) }
    val first = words.first()
    if (words.any { it != first }) return null
    return when {
        // A state of the device, not a reason about the candidates.
        first == reading -> reading
        // Already says « pour personne ».
        cells.first().empty == EmptyReason.NOT_COLLECTED_YET -> first
        cells.first().empty == EmptyReason.NOTHING_PUBLISHED -> stringResource(Res.string.elections_cmp_empty_nothing_all)
        else -> stringResource(Res.string.elections_cmp_for_all, first.lowerFirst())
    }
}

/** « Pas de mandat » becomes « pas de mandat » after « Pour tous : »; an acronym (« PPF », « HATVP ») keeps its capitals. */
private fun String.lowerFirst(): String =
    if (length > 1 && this[0].isUpperCase() && !this[1].isUpperCase()) this[0].lowercaseChar().toString() + substring(1) else this

/**
 * One cell: the name of the candidate (unless the columns already say it), then the short value. Screen readers hear
 * « candidat, critère, valeur ». A filled cell ends with « Détail › » in the brand colour (the label of the touch says
 * it too); an empty one says why, opens nothing and has no such line, which is enough to tell them apart.
 */
@Composable
private fun CellView(
    candidate: ComparisonCandidate,
    cell: ComparisonCell,
    actions: ResultActions,
    onOpen: (ComparisonCandidate, ComparisonCell) -> Unit,
    modifier: Modifier = Modifier,
    showName: Boolean = true,
) {
    val palette = PpfTheme.palette
    val short = cellShort(cell)
    val reading = cell.empty == EmptyReason.HISTORY_NOT_ON_DEVICE && actions.readingHistory
    val emptyWords = if (reading) stringResource(Res.string.elections_cmp_reading) else short.empty
    val name = candidate.name.withoutExample()
    val computed = cell.average as? PollAverage.Computed
    val averageWords = computed?.let { averageText(it) + ". " + stringResource(Res.string.elections_polls_average_label) }
    val spoken = stringResource(Res.string.elections_cmp_cell, name, criterionLabel(cell.criterion), emptyWords ?: listOfNotNull(short.spoken, averageWords).joinToString(". "))
    val hint = stringResource(Res.string.elections_cmp_detail_hint)
    val touch = if (cell.isEmpty) Modifier else Modifier.clip(MaterialTheme.shapes.small).clickable(role = Role.Button, onClickLabel = hint) { onOpen(candidate, cell) }
    Column(
        modifier.heightIn(min = 48.dp).then(touch)
            .semantics(mergeDescendants = true) { contentDescription = spoken }
            .padding(vertical = 8.dp)
            .testTag(ElectionsComparatorTags.cell(candidate.address.identifier, cell.criterion.id)),
        verticalArrangement = Arrangement.Center,
    ) {
        // Who first, then what: the name is as visible as the value it introduces.
        if (showName) Text(name, style = MaterialTheme.typography.labelLarge, color = palette.ink)
        emptyWords?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted) }
        short.counts?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        short.lines.forEach { line ->
            line.mark?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
            line.text?.let { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis) }
        }
        short.more?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        // Apart, under the polls, with its exact words: never called a poll.
        computed?.let { average ->
            HorizontalDivider(color = palette.borderStrong, modifier = Modifier.padding(vertical = 4.dp))
            Text(averageText(average), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(Res.string.elections_polls_average_label), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        // At the start of the cell, under its value: no arrow that could be read as pointing to the other column.
        if (!cell.isEmpty) {
            Text(
                stringResource(if (short.continues) Res.string.elections_cmp_see_more else Res.string.elections_cmp_detail_link),
                style = MaterialTheme.typography.bodySmall,
                color = palette.brand,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

/**
 * The table of the computer, in a card of the rubric (never « blanc sur blanc »): the names at the top, the criteria
 * on the left; beyond what the width holds the columns scroll sideways together, by buttons too (a mouse cannot drag
 * them, and no candidate may stay out of sight unnoticed). No fixed height anywhere: a line is as tall as its tallest
 * cell, at any text size. The names stay in place while the lines scroll; with a [lead] (the curve of the popularity,
 * a card of its own, never put inside this one) the curve and the card scroll together.
 */
@Composable
private fun ComparisonTable(
    candidates: List<ComparisonCandidate>,
    rows: List<CriterionRow>,
    actions: ResultActions,
    onOpen: (ComparisonCandidate, ComparisonCell) -> Unit,
    modifier: Modifier = Modifier,
    lead: (@Composable () -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    val sideways = rememberScrollState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.testTag(ElectionsComparatorTags.TABLE)) {
        val total = candidates.size.coerceAtLeast(1)
        val column: Dp = ((maxWidth - CRITERION_WIDTH) / minOf(total, MAX_COLUMNS)).coerceAtLeast(MIN_COLUMN_WIDTH)
        // How many whole columns the width holds (a hair above, so that a rounding never loses one).
        val visible = ((maxWidth - CRITERION_WIDTH) / column + 0.01f).toInt().coerceIn(1, total)
        val step = with(density) { column.roundToPx() }
        Column {
            if (candidates.size > visible) {
                val first = if (step > 0) ((sideways.value + step / 2) / step).coerceIn(0, candidates.size - visible) else 0
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.elections_cmp_columns_shown, first + 1, first + visible, candidates.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.inkMuted,
                        modifier = Modifier.weight(1f).testTag(ElectionsComparatorTags.COLUMNS),
                    )
                    PpfTextButton(
                        onClick = { scope.launch { sideways.animateScrollTo((sideways.value - step).coerceAtLeast(0)) } },
                        text = stringResource(Res.string.elections_cmp_columns_previous),
                        enabled = sideways.value > 0,
                        modifier = Modifier.testTag(ElectionsComparatorTags.COLUMNS_PREVIOUS),
                    )
                    PpfTextButton(
                        onClick = { scope.launch { sideways.animateScrollTo((sideways.value + step).coerceAtMost(sideways.maxValue)) } },
                        text = stringResource(Res.string.elections_cmp_columns_next),
                        enabled = sideways.value < sideways.maxValue,
                        modifier = Modifier.testTag(ElectionsComparatorTags.COLUMNS_NEXT),
                    )
                }
            }
            val names: @Composable () -> Unit = {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(stringResource(Res.string.elections_cmp_table_criterion), style = MaterialTheme.typography.labelMedium, color = palette.inkMuted, modifier = Modifier.width(CRITERION_WIDTH).padding(8.dp))
                    Row(Modifier.weight(1f).horizontalScroll(sideways)) {
                        candidates.forEach { candidate ->
                            Column(Modifier.width(column).padding(8.dp)) {
                                Text(candidate.name.withoutExample(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                                PartyLink(candidate.party, actions.onOpenParty)
                            }
                        }
                    }
                }
                HorizontalDivider(color = palette.borderStrong)
            }
            val lines: @Composable () -> Unit = {
                rows.forEachIndexed { index, row ->
                    // The marked rule between two lines: the light one vanishes on the surface of the card.
                    if (index > 0) HorizontalDivider(color = palette.borderStrong)
                    TableLine(row, candidates, column, sideways, actions, onOpen)
                }
            }
            if (lead != null) {
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                    lead()
                    InfoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(0.dp)) {
                        names()
                        lines()
                    }
                }
            } else {
                // As tall as its lines, up to the height left; beyond, the lines scroll under the names.
                InfoCard(Modifier.fillMaxWidth().weight(1f, fill = false), contentPadding = PaddingValues(0.dp)) {
                    names()
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        lines()
                    }
                }
            }
        }
    }
}

/**
 * One line of the table: the criterion on the left, then a cell per candidate, scrolled sideways with the names.
 * When every cell would say the same empty words, one sentence across all the columns, outside what scrolls: it
 * stays in sight whatever the columns shown.
 */
@Composable
private fun TableLine(
    row: CriterionRow,
    candidates: List<ComparisonCandidate>,
    column: Dp,
    sideways: ScrollState,
    actions: ResultActions,
    onOpen: (ComparisonCandidate, ComparisonCell) -> Unit,
) {
    val palette = PpfTheme.palette
    val same = sharedEmptyText(candidates.mapNotNull { row.cell(it.address) }, actions)
    Row(Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.card(row.criterion.id))) {
        Column(Modifier.width(CRITERION_WIDTH).padding(8.dp)) {
            Text(criterionLabel(row.criterion), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            cardNote(row.criterion.kind)?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        }
        if (same != null) {
            Text(
                same,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                modifier = Modifier.weight(1f).padding(8.dp).testTag(ElectionsComparatorTags.sameForAll(row.criterion.id)),
            )
        } else {
            Row(Modifier.weight(1f).horizontalScroll(sideways)) {
                candidates.forEach { candidate ->
                    Box(Modifier.width(column).padding(horizontal = 8.dp)) {
                        row.cell(candidate.address)?.let { CellView(candidate, it, actions, onOpen, Modifier.fillMaxWidth(), showName = false) }
                    }
                }
            }
        }
    }
}

/**
 * The detail of a cell: every line with its status, its date, its sources, the replies published; at the bottom,
 * always in place, the way to the sheet and « Fermer ».
 */
@Composable
private fun CellDetailDialog(candidate: ComparisonCandidate, cell: ComparisonCell, actions: ResultActions, onDismiss: () -> Unit) {
    val palette = PpfTheme.palette
    val name = candidate.name.withoutExample()
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.surface2,
            contentColor = palette.ink,
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().testTag(ElectionsComparatorTags.DETAIL),
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(name, style = MaterialTheme.typography.labelLarge, color = palette.inkMuted)
                Text(criterionLabel(cell.criterion), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
                if (cell.criterion.kind == CriterionKind.PARTY_VOTES && cell.attribution == Attribution.PARTY) {
                    Text(stringResource(Res.string.elections_cmp_note_party_votes), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                }
                cell.counts?.let { Text(countsText(it), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 8.dp)) }
                // The four numbers are read once with what « non-votant » means: not an absence.
                if (cell.counts != null || cell.criterion.kind == CriterionKind.PARTY_VOTES) {
                    Text(stringResource(Res.string.elections_cmp_not_voting_defined), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                }
                val noted = cell.counts == null && cell.criterion.kind in setOf(CriterionKind.OWN_VOTES, CriterionKind.OWN_VOTES_AGAINST)
                if (noted) Text(stringResource(Res.string.elections_cmp_votes_noted), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                Spacer(Modifier.height(8.dp))
                // The votes of the parties: one accordion per party, the current one open first, then the former ones, most recent first.
                val byParty = remember(cell) {
                    if (cell.criterion.kind == CriterionKind.PARTY_VOTES) cell.lines.groupBy { (it.mark as? LineMark.PartyBallot)?.party } else emptyMap()
                }
                var openParties by remember(cell) { mutableStateOf(setOf(byParty.keys.firstOrNull())) }
                val open = rememberOpenUrl()
                LazyColumn(Modifier.weight(1f, fill = false)) {
                    if (cell.criterion.kind == CriterionKind.PARTY_VOTES) {
                        item { Text(stringResource(Res.string.elections_cmp_leading_method), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(bottom = 8.dp)) }
                    }
                    if (byParty.size > 1) {
                        byParty.forEach { (party, lines) ->
                            val shownOpen = party in openParties
                            item {
                                val partyName = party?.withoutExample() ?: stringResource(Res.string.elections_cmp_party_unknown)
                                // Screen readers hear what the touch does and whether the votes are shown.
                                val toggleWords = stringResource(if (shownOpen) Res.string.elections_cmp_party_votes_hide else Res.string.elections_cmp_party_votes_show, partyName)
                                val stateWords = stringResource(if (shownOpen) Res.string.elections_cmp_expanded else Res.string.elections_cmp_collapsed)
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        .clickable(role = Role.Button, onClickLabel = toggleWords) { openParties = if (shownOpen) openParties - party else openParties + party }
                                        .semantics { stateDescription = stateWords },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(partyName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).semantics { heading() })
                                    Icon(if (shownOpen) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.inkMuted)
                                }
                                HorizontalDivider(color = palette.border)
                            }
                            if (shownOpen) {
                                items(lines) { line ->
                                    DetailLine(line, actions)
                                    HorizontalDivider(color = palette.border)
                                }
                            }
                        }
                    } else {
                        items(cell.lines) { line ->
                            DetailLine(line, actions)
                            HorizontalDivider(color = palette.border)
                        }
                    }
                    when (val average = cell.average) {
                        null -> Unit
                        is PollAverage.NotEnough -> item {
                            Text(stringResource(Res.string.elections_polls_average_not_enough, average.required), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(vertical = 8.dp))
                        }
                        is PollAverage.Computed -> item {
                            // Apart, under the polls: its exact words, then its method. Never called a poll.
                            Column(Modifier.padding(vertical = 8.dp)) {
                                Text(averageText(average), style = MaterialTheme.typography.titleSmall)
                                Text(stringResource(Res.string.elections_polls_average_label), style = MaterialTheme.typography.bodySmall)
                                Text(
                                    pluralStringResource(
                                        Res.plurals.elections_polls_average_method,
                                        average.average.instituteCount,
                                        average.average.instituteCount,
                                        average.average.periodFrom.toFrenchShort(),
                                        average.average.periodTo.toFrenchShort(),
                                        average.average.computedOn.toFrenchShort(),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.inkMuted,
                                )
                            }
                        }
                    }
                    if (cell.criterion.kind == CriterionKind.PARTICIPATION && !cell.isEmpty) {
                        item { PressBlock(actions.sources.press.mentionsOf(candidate.address, cell.criterion.id), cell, open) }
                    }
                    if (cell.moreLines > 0) {
                        item { Text(pluralStringResource(Res.plurals.elections_cmp_more_ballots, cell.moreLines, cell.moreLines), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(vertical = 8.dp)) }
                    }
                    // The right of reply in words only: the button under it opens another page, not a reply.
                    item {
                        Column(Modifier.padding(top = 12.dp)) {
                            Text(stringResource(Res.string.elections_cmp_detail_reply_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(Res.string.elections_cmp_detail_reply), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        }
                    }
                }
                // Side by side when both labels fit, one above the other otherwise: never a label cut.
                ButtonPair(
                    first = {
                        PpfSecondaryButton(
                            onClick = {
                                onDismiss()
                                when (cell.criterion.family) {
                                    CriterionFamily.WORDS_AND_ACTS -> actions.onOpenCandidateTab(candidate.address, CandidateTabs.SPEECHES)
                                    CriterionFamily.JUSTICE -> actions.onOpenCandidateTab(candidate.address, CandidateTabs.JUDICIAL_CASES)
                                    else -> actions.onOpenCandidate(candidate.address)
                                }
                            },
                            text = when (cell.criterion.family) {
                                CriterionFamily.WORDS_AND_ACTS -> stringResource(Res.string.elections_cmp_detail_tab_words)
                                CriterionFamily.JUSTICE -> stringResource(Res.string.elections_cmp_detail_tab_justice)
                                else -> stringResource(Res.string.elections_cmp_detail_sheet, name)
                            },
                            modifier = Modifier.testTag(ElectionsComparatorTags.DETAIL_SHEET),
                        )
                    },
                    second = {
                        PpfTextButton(onClick = onDismiss, text = stringResource(Res.string.elections_cmp_detail_close), modifier = Modifier.testTag(ElectionsComparatorTags.DETAIL_CLOSE))
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun DetailLine(line: CellLine, actions: ResultActions) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        line.date?.let { Text(it.toFrenchShort(), style = MaterialTheme.typography.labelMedium, color = palette.inkMuted) }
        (lineText(line) ?: line.text?.withoutExample())?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
        markText(line.mark)?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
        // The status in words, the same neutral label for everyone: a colour would be a verdict.
        line.status?.let { PpfBadge(stringResource(it.label), BadgeStyle.NEUTRAL, Modifier.padding(top = 4.dp)) }
        when (val mark = line.mark) {
            is LineMark.Procedure -> {
                mark.sentence?.let { Text(stringResource(Res.string.elections_cmp_sentence, it), style = MaterialTheme.typography.bodyMedium) }
                mark.sentenceServed?.let { Text(stringResource(Res.string.elections_cmp_sentence_served, it), style = MaterialTheme.typography.bodyMedium) }
                if (line.presumedInnocent) Text(stringResource(Res.string.voir_presumption), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                mark.stage.nonPenalNotice?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            }
            is LineMark.PartyBallot -> mark.party?.let { Text(stringResource(Res.string.elections_cmp_party_of, it.withoutExample()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            is LineMark.ParticipationRate -> ParticipationDetail(mark.participation)
            is LineMark.Accusation -> AccusationDetail(mark.accusation)
            is LineMark.Entry -> EntryDetailView(mark.entry)
            is LineMark.PositionChange -> ChangeDetail(mark.pair)
            is LineMark.Presence -> Text(stringResource(Res.string.elections_cmp_presence_definition), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            // The legal mentions of the poll, each time it is shown.
            is LineMark.Poll -> {
                val poll = mark.score.poll
                val sample = FrenchNumbers.format(poll.sampleSize.toDouble())
                val mentions = listOf(
                    stringResource(Res.string.elections_cmp_poll_hypothesis, mark.score.hypothesis.label.withoutExample()),
                    stringResource(Res.string.elections_cmp_poll_institute, poll.institute.withoutExample()),
                    stringResource(Res.string.elections_cmp_poll_sponsor, poll.sponsor.withoutExample()),
                    stringResource(Res.string.elections_cmp_poll_fieldwork, poll.fieldworkFrom.toFrenchShort(), poll.fieldworkTo.toFrenchShort()),
                    poll.sampleDescription?.let { stringResource(Res.string.elections_cmp_poll_sample_described, sample, it.withoutExample()) }
                        ?: stringResource(Res.string.elections_cmp_poll_sample, sample),
                    stringResource(Res.string.elections_cmp_poll_method, poll.method.withoutExample()),
                    stringResource(Res.string.elections_cmp_poll_margin, poll.marginsMention.withoutExample()),
                    run {
                        // The day of the notice when the first publication is not known: said as such.
                        val day = if (poll.publishedOnIsNoticeDate) stringResource(Res.string.elections_polls_notice_date, poll.publishedOn.toFrenchShort()) else poll.publishedOn.toFrenchShort()
                        poll.publishedBy?.let { stringResource(Res.string.elections_cmp_poll_published, day, it.withoutExample()) } ?: day
                    },
                )
                mentions.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
                // The non-responses, apart from the scores, with their basis: never added to them, never averaged.
                poll.nonResponses.filter { it.hypothesis == null || it.hypothesis == mark.score.hypothesis.id }.forEach { line ->
                    Text(
                        line.basis?.let { stringResource(Res.string.elections_polls_nonresponse_basis, line.label.withoutExample(), line.value.toFrench(), it.withoutExample()) }
                            ?: stringResource(Res.string.elections_polls_nonresponse, line.label.withoutExample(), line.value.toFrench()),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                }
            }
            // The party named is a link to its sheet.
            is LineMark.Financing, is LineMark.PublicAid, is LineMark.Seats, is LineMark.PartyIdentity, is LineMark.PartyLeader,
            is LineMark.EuropeanParty, is LineMark.EuropeanGroup, is LineMark.Membership,
            -> line.content?.let { party ->
                PpfTextButton(onClick = { actions.onOpenParty(party) }, text = stringResource(Res.string.elections_cmp_party_sheet), modifier = Modifier.testTag(ElectionsComparatorTags.DETAIL_PARTY))
            }
            else -> Unit
        }
        line.quote?.let { Text(stringResource(Res.string.elections_cmp_quote, it.withoutExample()), style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, modifier = Modifier.padding(top = 4.dp)) }
        line.detail?.takeIf { line.mark !is LineMark.Poll }?.let { Text(it.withoutExample(), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp)) }
        line.sources.forEach { SourceLine(it) }
        if (line.sources.none { it.url == line.url }) {
            line.url?.let { url ->
                val words = if (line.mark is LineMark.Poll) Res.string.elections_cmp_poll_notice else Res.string.elections_cmp_detail_source
                PpfTextButton(onClick = { open(url) }, text = stringResource(words))
            }
        }
        // A right of reply is always shown where it was published, freeze or not.
        line.content?.let { address -> actions.sources.voir.repliesTo(address).forEach { ReplyCard(it, Modifier.padding(top = 8.dp)) } }
    }
}

/**
 * The participation in full (contract, section 10.5): the assembly and the mandate, the total of the public ballots,
 * those where the person voted and those where the person did not, with what the source records of them, then the
 * definition. Facts and their method, the same for everyone; nothing is ranked.
 */
@Composable
private fun ParticipationDetail(participation: MemberParticipation) {
    val palette = PpfTheme.palette
    val figures = participation.figures
    fun n(value: Int): String = FrenchNumbers.format(value.toDouble())
    val assembly = stringResource(
        when (ParliamentCatalog.sourceId(participation.chamber)) {
            "an" -> Res.string.elections_cmp_votes_an
            "senat" -> Res.string.elections_cmp_votes_senat
            else -> Res.string.elections_cmp_votes_pe
        },
    )
    val since = participation.since?.let { CivilDate.parseIso(it) }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(since?.let { stringResource(Res.string.elections_cmp_participation_mandate_since, assembly, it.toFrenchShort()) } ?: assembly, style = MaterialTheme.typography.labelLarge)
        Text(
            stringResource(Res.string.elections_cmp_participation_total, n(figures.total), figures.from?.toFrenchShort().orEmpty(), figures.to?.toFrenchShort().orEmpty()),
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(stringResource(Res.string.elections_cmp_participation_voted, n(figures.voted), figures.percent), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(Res.string.elections_cmp_participation_delegated, n(participation.delegated)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        Text(stringResource(Res.string.elections_cmp_participation_not_voted, n(participation.notVoted), participation.notVotedPercent), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(Res.string.elections_cmp_participation_not_voting, n(participation.notVoting)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        participation.causes.forEach { (code, count) ->
            val reason = when (code) {
                "PAN" -> stringResource(Res.string.elections_cmp_cause_pan)
                "PSE" -> stringResource(Res.string.elections_cmp_cause_pse)
                "MG" -> stringResource(Res.string.elections_cmp_cause_mg)
                else -> code
            }
            Text(stringResource(Res.string.elections_cmp_participation_cause, reason, n(count)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        Text(stringResource(Res.string.elections_cmp_participation_without_vote, n(participation.withoutVote)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        Text(stringResource(Res.string.elections_cmp_participation_definition), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp))
    }
}

/**
 * « Dans la presse » : the identified mentions, each with its medium, its date, a short and exact quotation and its
 * address. No adjective, no label of PPF; the same block for everyone, an empty block said empty.
 */
@Composable
private fun PressBlock(mentions: List<PressMention>?, cell: ComparisonCell, open: (String) -> Unit) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).testTag(ElectionsComparatorTags.PRESS)) {
        Text(stringResource(Res.string.elections_cmp_press_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        when {
            mentions == null -> Text(stringResource(Res.string.elections_cmp_empty_not_collected), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            mentions.isEmpty() -> Text(stringResource(Res.string.elections_cmp_press_none, cell.lines.firstOrNull()?.date?.toFrenchShort().orEmpty()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            else -> mentions.forEach { mention ->
                // The medium and the date on screen; the exact title stays in the data.
                Text(stringResource(Res.string.elections_cmp_press_line, mention.medium.withoutExample(), mention.date.toFrenchShort()), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
                Text(stringResource(Res.string.elections_cmp_quote, mention.quote.withoutExample()), style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                PpfTextButton(onClick = { open(mention.url) }, text = stringResource(Res.string.elections_cmp_press_open))
            }
        }
    }
}

/**
 * A public accusation: who makes it (« selon … »), how many accuse as the source says, the public answer of the
 * person concerned, what became of it; the status « allégué » and the presumption of innocence are shown by the line.
 * No adjective, the same words for everyone.
 */
@Composable
private fun AccusationDetail(accusation: PublicAccusation) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(stringResource(accusation.nature.words), style = MaterialTheme.typography.labelLarge)
        Text(stringResource(Res.string.elections_cmp_accusation_date, accusation.date.toFrench()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        accusation.accuserCount?.let { Text(stringResource(Res.string.elections_cmp_accusation_count, it), style = MaterialTheme.typography.bodyMedium) }
        Text(
            accusation.response?.let { stringResource(Res.string.elections_cmp_accusation_response_on, it.day.toFrenchShort(), it.quote.withoutExample()) }
                ?: stringResource(Res.string.elections_cmp_accusation_no_response),
            style = MaterialTheme.typography.bodyMedium,
        )
        val outcome = stringResource(accusation.followUp.outcome.words)
        Text(
            accusation.followUp.day?.let { stringResource(Res.string.elections_cmp_outcome_on, outcome, it.toFrenchShort()) } ?: outcome,
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
        )
    }
}

/** A change of position: the two statements side by side, each with its date, without any comment. */
@Composable
private fun ChangeDetail(pair: PositionChangePair) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        listOf(pair.earlier, pair.later).forEach { statement ->
            Column(Modifier.weight(1f)) {
                Text(stringResource(Res.string.elections_cmp_change_said_on, statement.saidOn.toFrenchShort()), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkMuted)
                Text(stringResource(Res.string.elections_cmp_quote, statement.quote.withoutExample()), style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
            }
        }
    }
}

/**
 * The average of a candidate: « 24,8 % », or, when every figure of the person was a bound (« <1 »), « moins de 1 % dans
 * 3 sondages » (the ballots block never turns a bound into a number).
 */
@Composable
private fun averageText(average: PollAverage.Computed): String {
    val line = average.line
    return if (line.mean.below) pluralStringResource(Res.plurals.elections_polls_average_bounded, line.values.size, line.mean.toFrench(), line.values.size) else line.mean.toFrench()
}

/** The one line under the title of a card that says what it measures; null when it needs none. */
private fun cardNote(kind: CriterionKind) = when (kind) {
    CriterionKind.PARTY_VOTES -> Res.string.elections_cmp_note_party_votes
    CriterionKind.MANDATE_MEANS -> Res.string.elections_cmp_note_means
    CriterionKind.PARLIAMENT_ACTIVITY -> Res.string.elections_cmp_note_activity
    else -> null
}

private val SWIPE = 56.dp

/** Between two tabs, as in the row of the common tabs; between two chips. */
private val TAB_GAP = 20.dp
private val CHIP_GAP = 8.dp

/** A space that never breaks, U+00A0 (inside a date said in a sentence). */
private val NO_BREAK: Char = Char(0x00A0)
private val CRITERION_WIDTH = 180.dp
private val MIN_COLUMN_WIDTH = 160.dp
private const val MAX_COLUMNS = 5
