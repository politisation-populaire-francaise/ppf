package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TriStateCheckbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.elections.comparateur.CheckState
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonCandidate
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonPeriod
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonSources
import org.politisationpopulairefrancaise.core.elections.comparateur.Criterion
import org.politisationpopulairefrancaise.core.elections.comparateur.CriterionFamily
import org.politisationpopulairefrancaise.core.elections.comparateur.FamilyNode
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_candidates
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_collapse
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_criteria_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_criteria_search
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_criterion_in_family
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_expand
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_modify
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_modify_candidates
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_modify_criteria
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_no_match
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_period
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_period_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_resume
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_rule
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_scrutin
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_search
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_select_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_unselect_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_what_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_what_title
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.isExample
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/**
 * « Qui ? » : the ballot, then every candidate as the same card to tick, in alphabetical order, with a search by
 * name and « Tout sélectionner ». Nothing is ticked in advance and there is no ceiling.
 */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.whoItems(sources: ComparisonSources, sheets: List<ComparatorSheet>, state: ElectionsComparatorState, onOpenParty: (ContentAddress) -> Unit) {
    val candidates = sources.candidates
    val shown = candidates.filter { state.search.isBlank() || FrenchText.matchesAllWords(it.name.withoutExample(), state.search) }
    val all = candidates.map { it.address }
    item("who-scrutin") {
        val palette = PpfTheme.palette
        Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Text(stringResource(Res.string.elections_cmp_rule), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(Res.string.elections_cmp_scrutin), style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
            if (sheets.size > 1) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    sheets.forEach { sheet ->
                        PpfSelectableChip(
                            label = sheet.election.label.withoutExample(),
                            selected = sheet.address == sources.sheet.address,
                            onClick = { state.chooseScrutin(sheet.address) },
                            modifier = Modifier.testTag(ElectionsComparatorTags.scrutin(sheet.election.id)),
                        )
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(sources.sheet.election.label.withoutExample(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                    if (sources.sheet.election.label.isExample()) {
                        Spacer(Modifier.width(8.dp))
                        ExampleBadge()
                    }
                }
            }
            if (state.resumable != null && state.resumable != (state.scrutin to state.selection)) {
                PpfTextButton(onClick = { state.resume() }, text = stringResource(Res.string.elections_cmp_resume), modifier = Modifier.testTag(ElectionsComparatorTags.RESUME))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
    item("who-tools") {
        Column(Modifier.fillMaxWidth()) {
            PpfTextField(
                value = state.search,
                onValueChange = { state.search = it },
                placeholder = stringResource(Res.string.elections_cmp_search),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.SEARCH),
            )
            val everyone = state.selection.candidates.containsAll(all) && all.isNotEmpty()
            PpfTextButton(
                onClick = { state.update(state.selection.toggleAllCandidates(all)) },
                text = stringResource(if (everyone) Res.string.elections_cmp_unselect_all else Res.string.elections_cmp_select_all),
                modifier = Modifier.testTag(ElectionsComparatorTags.SELECT_ALL),
            )
        }
        Spacer(Modifier.height(12.dp))
    }
    items(shown, key = { "who-" + it.address }) { candidate ->
        CandidateCard(candidate, checked = candidate.address in state.selection.candidates, onOpenParty = onOpenParty) { state.update(state.selection.toggle(candidate.address)) }
        Spacer(Modifier.height(8.dp))
    }
    if (shown.isEmpty()) {
        item("who-none") { Text(stringResource(Res.string.elections_cmp_no_match), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted) }
    }
}

/**
 * The same card for every candidate: the place of the photo, name, function, a box to tick, and under them the
 * party, a link to its sheet. The whole card ticks; the link has its own line at the bottom, so that a touch in the
 * middle of the card always ticks it and never opens another page (the link sat there before, under the thumb).
 */
@Composable
private fun CandidateCard(candidate: ComparisonCandidate, checked: Boolean, onOpenParty: (ContentAddress) -> Unit, onToggle: () -> Unit) {
    val palette = PpfTheme.palette
    ComparatorCard(
        modifier = Modifier.fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .testTag(ElectionsComparatorTags.candidate(candidate.address.identifier)),
        selected = checked,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 12.dp, top = 12.dp, end = 12.dp, bottom = 4.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            CandidatePortraitSlot(candidate, size = PORTRAIT)
            Spacer(Modifier.width(PORTRAIT_GAP))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(candidate.name.withoutExample(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f, fill = false))
                    if (candidate.name.isExample()) {
                        Spacer(Modifier.width(8.dp))
                        ExampleBadge()
                    }
                }
                candidate.function?.let { Text(it.withoutExample(), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            }
            Spacer(Modifier.width(8.dp))
            Checkbox(checked = checked, onCheckedChange = null, colors = checkboxColors())
        }
        // Under the name, aligned with it.
        PartyLink(candidate.party, onOpenParty, modifier = Modifier.padding(start = PORTRAIT + PORTRAIT_GAP), tag = ElectionsComparatorTags.party(candidate.address.identifier))
    }
}

private val PORTRAIT: Dp = 44.dp
private val PORTRAIT_GAP: Dp = 12.dp

@Composable
private fun checkboxColors() = PpfTheme.palette.let { CheckboxDefaults.colors(checkedColor = it.brand, uncheckedColor = it.borderStrong, checkmarkColor = it.onBrand) }

/** The candidates chosen, in one line, with « Modifier » : the selection changes without starting again. */
@Composable
internal fun ChosenCandidates(sources: ComparisonSources, state: ElectionsComparatorState, onModify: () -> Unit, onModifyCriteria: (() -> Unit)? = null) {
    val palette = PpfTheme.palette
    val chosen = sources.candidates.filter { it.address in state.selection.candidates }
    ComparatorCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, top = 8.dp, end = 4.dp, bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(pluralStringResource(Res.plurals.elections_cmp_candidates, chosen.size, chosen.size), style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
                    if (chosen.any { it.name.isExample() }) {
                        Spacer(Modifier.width(8.dp))
                        ExampleBadge()
                    }
                }
                Text(chosen.joinToString(", ") { it.name.withoutExample() }, style = MaterialTheme.typography.bodyMedium)
            }
            PpfTextButton(
                onClick = onModify,
                text = stringResource(if (onModifyCriteria == null) Res.string.elections_cmp_modify else Res.string.elections_cmp_modify_candidates),
                modifier = Modifier.testTag(ElectionsComparatorTags.MODIFY),
            )
        }
        if (onModifyCriteria != null) {
            PpfTextButton(onClick = onModifyCriteria, text = stringResource(Res.string.elections_cmp_modify_criteria), modifier = Modifier.testTag(ElectionsComparatorTags.MODIFY_CRITERIA))
        }
    }
}

/**
 * « Quoi ? » : one compact line to tick per family (ticking it ticks all its criteria), unfolded to be precise,
 * then the period of what is dated, the same for everyone.
 */
@OptIn(ExperimentalLayoutApi::class)
internal fun LazyListScope.whatItems(sources: ComparisonSources, state: ElectionsComparatorState) {
    item("what-title") {
        Text(stringResource(Res.string.elections_cmp_what_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(stringResource(Res.string.elections_cmp_what_hint), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
        Spacer(Modifier.height(8.dp))
        PpfTextField(
            value = state.criteriaSearch,
            onValueChange = { state.criteriaSearch = it },
            placeholder = stringResource(Res.string.elections_cmp_criteria_search),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.CRITERIA_SEARCH),
        )
        Spacer(Modifier.height(12.dp))
    }
    item("what-families") {
        ComparatorCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)) {
            if (state.criteriaSearch.isBlank()) {
                sources.tree.families.forEachIndexed { index, node ->
                    if (index > 0) HorizontalDivider(color = PpfTheme.palette.border)
                    FamilyLines(node, state)
                }
            } else {
                // Every line of the tree whose words match, whatever its level, with its family in front.
                val named = sources.tree.all.map { it to criterionLabel(it) }
                val found = named.filter { (_, label) -> FrenchText.matchesAllWords(label, state.criteriaSearch) }
                found.forEach { (criterion, label) ->
                    CriterionLine(criterion.id, stringResource(Res.string.elections_cmp_criterion_in_family, stringResource(criterion.family.label), label), 4.dp, state)
                }
                if (found.isEmpty()) {
                    Text(stringResource(Res.string.elections_cmp_criteria_none), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(12.dp))
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    item("what-period") {
        val palette = PpfTheme.palette
        ComparatorCard(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.elections_cmp_period), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ComparisonPeriod.entries.forEach { period ->
                    PpfSelectableChip(
                        label = stringResource(period.label),
                        selected = state.selection.period == period,
                        onClick = { state.update(state.selection.withPeriod(period)) },
                        modifier = Modifier.testTag(ElectionsComparatorTags.period(period.id)),
                    )
                }
            }
            Text(stringResource(Res.string.elections_cmp_period_hint), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
    }
}

/** One family: its line, and under it, once unfolded, its criteria (for the programme, by domain then by theme). */
@Composable
private fun FamilyLines(node: FamilyNode, state: ElectionsComparatorState) {
    val name = stringResource(node.family.label)
    val open = node.family in state.expanded
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CheckLine(
            label = name,
            check = state.selection.stateOf(node),
            indent = 4.dp,
            bold = true,
            modifier = Modifier.weight(1f).testTag(ElectionsComparatorTags.family(node.family.id)),
            onClick = { state.update(state.selection.toggleFamily(node)) },
        )
        PpfIconButton(
            icon = if (open) Lucide.ChevronUp else Lucide.ChevronDown,
            contentDescription = stringResource(if (open) Res.string.elections_cmp_collapse else Res.string.elections_cmp_expand, name),
            onClick = { state.expanded = if (open) state.expanded - node.family else state.expanded + node.family },
            modifier = Modifier.testTag(ElectionsComparatorTags.expand(node.family.id)),
        )
    }
    if (!open) return
    if (node.family == CriterionFamily.PROGRAMME) {
        node.domains.forEach { domain ->
            val themes = node.inDomain(domain)
            CheckLine(
                label = stringResource(domain.label),
                check = state.selection.stateOf(themes.map { it.id }),
                indent = 36.dp,
                modifier = Modifier.testTag(ElectionsComparatorTags.domain(domain.id)),
                onClick = { state.update(state.selection.toggleCriteria(themes.map { it.id })) },
            )
            themes.forEach { criterion -> CriterionWithPrecisions(node, criterion, 68.dp, state) }
        }
    } else {
        node.criteria.forEach { criterion -> CriterionWithPrecisions(node, criterion, 36.dp, state) }
    }
}

/** A criterion and, when it has some, its precisions: unfolded and ticked one by one, never ticked with the family. */
@Composable
private fun CriterionWithPrecisions(node: FamilyNode, criterion: Criterion, indent: Dp, state: ElectionsComparatorState) {
    val precisions = node.precisionsOf(criterion.id)
    val label = criterionLabel(criterion)
    if (precisions.isEmpty()) {
        CriterionLine(criterion.id, label, indent, state)
        return
    }
    val open = criterion.id in state.expandedCriteria
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        CriterionLine(criterion.id, label, indent, state, Modifier.weight(1f))
        PpfIconButton(
            icon = if (open) Lucide.ChevronUp else Lucide.ChevronDown,
            contentDescription = stringResource(if (open) Res.string.elections_cmp_collapse else Res.string.elections_cmp_expand, label),
            onClick = { state.expandedCriteria = if (open) state.expandedCriteria - criterion.id else state.expandedCriteria + criterion.id },
            modifier = Modifier.testTag(ElectionsComparatorTags.precisions(criterion.id)),
        )
    }
    if (open) precisions.forEach { CriterionLine(it.id, criterionLabel(it), indent + 32.dp, state) }
}

@Composable
private fun CriterionLine(id: String, label: String, indent: Dp, state: ElectionsComparatorState, modifier: Modifier = Modifier) {
    CheckLine(
        label = label,
        check = if (id in state.selection.criteria) CheckState.ALL else CheckState.NONE,
        indent = indent,
        modifier = modifier.testTag(ElectionsComparatorTags.criterion(id)),
        onClick = { state.update(state.selection.toggleCriterion(id)) },
    )
}

/** A line to tick, 48 dp high at least, announced as a checkbox with its state (partly ticked included). */
@Composable
private fun CheckLine(label: String, check: CheckState, indent: Dp, modifier: Modifier = Modifier, bold: Boolean = false, onClick: () -> Unit) {
    val toggle = when (check) {
        CheckState.ALL -> ToggleableState.On
        CheckState.SOME -> ToggleableState.Indeterminate
        CheckState.NONE -> ToggleableState.Off
    }
    Row(
        modifier.fillMaxWidth().heightIn(min = 48.dp)
            .triStateToggleable(state = toggle, role = Role.Checkbox, onClick = onClick)
            .padding(start = indent, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TriStateCheckbox(state = toggle, onClick = null, colors = checkboxColors())
        Spacer(Modifier.width(12.dp))
        Text(label, style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    }
}
