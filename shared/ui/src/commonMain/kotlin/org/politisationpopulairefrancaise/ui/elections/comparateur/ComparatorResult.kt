package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
import org.politisationpopulairefrancaise.ui.components.InfoBox
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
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
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_tab_justice
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_detail_tab_words
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_empty_not_collected
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_cause
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_delegated
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_mandate_since
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_not_voted
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_not_voting
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_total
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_voted
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_participation_without_vote
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_line
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_open
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_press_title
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
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_face_next
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_face_previous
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
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/**
 * « Résultat » : the families ticked as chips, ONE family shown at a time, one card per criterion, one line per
 * candidate with a short value; touching a line opens the detail, the sources, the status and the right of reply.
 * With two candidates the cards put them face to face; beyond, « Face à face » is offered (swipe and buttons).
 * On a computer ([table]), a table whose header and first column stay in place.
 */
@Composable
internal fun ComparisonResult(
    comparison: Comparison,
    state: ElectionsComparatorState,
    actions: ResultActions,
    table: Boolean,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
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
    val face = !table && (count == 2 || state.faceToFace)
    val columns = if (face) listOf(comparison.candidates[left], comparison.candidates[right]) else comparison.candidates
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

    val controls: @Composable () -> Unit = {
        ResultControls(comparison, shown, state, left, right, offerFace = !table && count > 2, rubrics = rubrics, rubric = rubric, onTurn = ::turn)
    }
    if (table) {
        Column(modifier.padding(contentPadding)) {
            header?.invoke()
            controls()
            Spacer(Modifier.height(12.dp))
            if (shown.family == CriterionFamily.POPULARITY) {
                TrendBlock(comparison.candidates, actions.sources.trend, state, comparison.today)
                Spacer(Modifier.height(12.dp))
            }
            if (rows.isEmpty()) AllTheSame() else ComparisonTable(comparison.candidates, rows, actions, open, Modifier.weight(1f).fillMaxWidth())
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
        LazyColumn(modifier.then(swipe), contentPadding = contentPadding) {
            item("controls") {
                header?.invoke()
                controls()
                Spacer(Modifier.height(12.dp))
            }
            // The curve above the cards of the polls (section 10.6).
            if (shown.family == CriterionFamily.POPULARITY) {
                item("trend") {
                    TrendBlock(comparison.candidates, actions.sources.trend, state, comparison.today)
                    Spacer(Modifier.height(12.dp))
                }
            }
            items(rows, key = { it.criterion.id }) { row ->
                CriterionCard(row, columns, face, actions, open)
                Spacer(Modifier.height(12.dp))
            }
            if (rows.isEmpty()) item("same") { AllTheSame() }
        }
    }
    detail?.let { (candidate, cell) -> CellDetailDialog(candidate, cell, actions) { detail = null } }
}

@Composable
private fun AllTheSame() {
    Text(stringResource(Res.string.elections_cmp_all_same), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
}

/** The chips of the families (one shown at a time), how to read the family, and the two switches when they apply. */
@Composable
private fun ResultControls(
    comparison: Comparison,
    shown: FamilyComparison,
    state: ElectionsComparatorState,
    left: Int,
    right: Int,
    offerFace: Boolean,
    rubrics: List<ProgrammeDomain>,
    rubric: ProgrammeDomain?,
    onTurn: (Int) -> Unit,
) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth()) {
        if (comparison.frozenRound != null) {
            Spacer(Modifier.height(12.dp))
            InfoBox(Lucide.Lock, Modifier.testTag(ElectionsComparatorTags.FROZEN)) {
                Text(stringResource(Res.string.elections_cmp_frozen_title), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(Res.string.elections_cmp_frozen), style = MaterialTheme.typography.bodyMedium)
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            comparison.families.forEach { family ->
                PpfSelectableChip(
                    label = stringResource(family.family.label),
                    selected = family.family == shown.family,
                    onClick = { state.family = family.family },
                    modifier = Modifier.testTag(ElectionsComparatorTags.shown(family.family.id)),
                )
            }
        }
        if (rubrics.size > 1) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rubrics.forEach { domain ->
                    PpfSelectableChip(
                        label = stringResource(domain.label),
                        selected = domain == rubric,
                        onClick = { state.domain = domain },
                        modifier = Modifier.testTag(ElectionsComparatorTags.rubric(domain.id)),
                    )
                }
            }
        }
        shown.family.note?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp)) }
        // Offered for the official figures only: elsewhere a « difference » would be a judgement.
        if (shown.family.officialFigures) {
            SwitchLine(
                label = stringResource(Res.string.elections_cmp_only_differences),
                hint = stringResource(Res.string.elections_cmp_only_differences_hint),
                checked = state.onlyDifferences,
                tag = ElectionsComparatorTags.ONLY_DIFFERENCES,
            ) { state.onlyDifferences = it }
        }
        if (offerFace) {
            SwitchLine(stringResource(Res.string.elections_cmp_face_to_face), null, state.faceToFace, ElectionsComparatorTags.FACE_TO_FACE) { state.faceToFace = it }
            if (state.faceToFace) {
                val count = comparison.candidates.size
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    PpfIconButton(
                        Lucide.Repeat2,
                        stringResource(Res.string.elections_cmp_face_left),
                        onClick = { state.faceLeft = generateSequence((left + 1) % count) { (it + 1) % count }.first { it != right } },
                        modifier = Modifier.testTag(ElectionsComparatorTags.FACE_LEFT),
                    )
                    Text(comparison.candidates[left].name.withoutExample(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.elections_cmp_face_previous), onClick = { onTurn(-1) }, modifier = Modifier.testTag(ElectionsComparatorTags.FACE_PREVIOUS))
                    Text(comparison.candidates[right].name.withoutExample(), style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                    PpfIconButton(Lucide.ChevronRight, stringResource(Res.string.elections_cmp_face_next), onClick = { onTurn(1) }, modifier = Modifier.testTag(ElectionsComparatorTags.FACE_NEXT))
                }
            }
        }
    }
}

@Composable
private fun SwitchLine(label: String, hint: String?, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    val palette = PpfTheme.palette
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).toggleable(value = checked, role = Role.Switch, onValueChange = onChange).testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(vertical = 4.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium)
            if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onBrand,
                checkedTrackColor = palette.brand,
                uncheckedThumbColor = palette.borderStrong,
                uncheckedTrackColor = palette.surface1,
                uncheckedBorderColor = palette.borderStrong,
            ),
        )
    }
}

/** One criterion: every candidate under it in the same order, or two of them face to face. */
@Composable
private fun CriterionCard(row: CriterionRow, columns: List<ComparisonCandidate>, face: Boolean, actions: ResultActions, onOpen: (ComparisonCandidate, ComparisonCell) -> Unit) {
    val palette = PpfTheme.palette
    ComparatorCard(Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.card(row.criterion.id))) {
        Text(criterionLabel(row.criterion), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        cardNote(row.criterion.kind)?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        Spacer(Modifier.height(4.dp))
        // Nothing of this kind is published for anyone: said once, not once per candidate.
        if (row.cells.isNotEmpty() && row.cells.all { it.empty == EmptyReason.NOT_COLLECTED_YET }) {
            Text(emptyText(row.cells.first()), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            return@ComparatorCard
        }
        if (face) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                columns.forEach { candidate ->
                    row.cell(candidate.address)?.let { CellView(candidate, it, actions, onOpen, Modifier.weight(1f)) }
                }
            }
        } else {
            columns.forEachIndexed { index, candidate ->
                if (index > 0) HorizontalDivider(color = palette.border)
                row.cell(candidate.address)?.let { CellView(candidate, it, actions, onOpen, Modifier.fillMaxWidth()) }
            }
        }
    }
}

/**
 * One cell: the name of the candidate, then the short value. Screen readers hear « candidat, critère, valeur ».
 * A filled cell opens its detail; an empty one says why and opens nothing.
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
    ) {
        if (showName) Text(name, style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
        emptyWords?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted) }
        short.counts?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        short.lines.forEach { line ->
            line.mark?.let { Text(it, style = MaterialTheme.typography.labelLarge) }
            line.text?.let { Text(it, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis) }
        }
        short.more?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.brand) }
        // Apart, under the polls, with its exact words: never called a poll.
        computed?.let { average ->
            HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 4.dp))
            Text(averageText(average), style = MaterialTheme.typography.labelLarge)
            Text(stringResource(Res.string.elections_polls_average_label), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
    }
}

/**
 * The table of the computer: the names stay at the top, the criteria on the left; beyond five candidates the
 * columns scroll sideways together. No fixed height anywhere: a line is as tall as its tallest cell, at any text size.
 */
@Composable
private fun ComparisonTable(
    candidates: List<ComparisonCandidate>,
    rows: List<CriterionRow>,
    actions: ResultActions,
    onOpen: (ComparisonCandidate, ComparisonCell) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    val sideways = rememberScrollState()
    BoxWithConstraints(modifier.testTag(ElectionsComparatorTags.TABLE)) {
        val column: Dp = ((maxWidth - CRITERION_WIDTH) / minOf(candidates.size, MAX_COLUMNS)).coerceAtLeast(MIN_COLUMN_WIDTH)
        Column {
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
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.card(row.criterion.id))) {
                        Column(Modifier.width(CRITERION_WIDTH).padding(8.dp)) {
                            Text(criterionLabel(row.criterion), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                            cardNote(row.criterion.kind)?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
                        }
                        Row(Modifier.weight(1f).horizontalScroll(sideways)) {
                            candidates.forEach { candidate ->
                                Box(Modifier.width(column).padding(horizontal = 8.dp)) {
                                    row.cell(candidate.address)?.let { CellView(candidate, it, actions, onOpen, Modifier.fillMaxWidth(), showName = false) }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border)
                }
            }
        }
    }
}

/** The detail of a cell: every line with its status, its date, its sources, the replies published, and the way to the sheet. */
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
                                Row(
                                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                                        .clickable(role = Role.Button) { openParties = if (shownOpen) openParties - party else openParties + party },
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        party?.withoutExample() ?: stringResource(Res.string.elections_cmp_party_unknown),
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.weight(1f).semantics { heading() },
                                    )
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
                    item {
                        Column(Modifier.padding(top = 12.dp)) {
                            Text(stringResource(Res.string.elections_cmp_detail_reply_title), style = MaterialTheme.typography.titleSmall)
                            Text(stringResource(Res.string.elections_cmp_detail_reply), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                            PpfTextButton(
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
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PpfTextButton(onClick = onDismiss, text = stringResource(Res.string.elections_cmp_detail_close), modifier = Modifier.testTag(ElectionsComparatorTags.DETAIL_CLOSE))
                }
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
private val CRITERION_WIDTH = 200.dp
private val MIN_COLUMN_WIDTH = 200.dp
private const val MAX_COLUMNS = 5
