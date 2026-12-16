package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.MembershipKind
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateRoundResult
import org.politisationpopulairefrancaise.core.elections.candidat.ConstitutionAnswer
import org.politisationpopulairefrancaise.core.elections.candidat.Lookback
import org.politisationpopulairefrancaise.core.elections.candidat.PartyMembership
import org.politisationpopulairefrancaise.core.elections.candidat.BodyKind
import org.politisationpopulairefrancaise.core.elections.candidat.ParliamentaryBody
import org.politisationpopulairefrancaise.core.elections.candidat.ProgrammeTheme
import org.politisationpopulairefrancaise.core.elections.candidat.PublicFunction
import org.politisationpopulairefrancaise.core.elections.candidat.ResultFormat
import org.politisationpopulairefrancaise.core.elections.candidat.Slot
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineAssembly
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineCategory
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEntry
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEvent
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineSelection
import org.politisationpopulairefrancaise.core.revendications.RevendicationThemes
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfToolbarButton
import org.politisationpopulairefrancaise.ui.components.ResultBar
import org.politisationpopulairefrancaise.ui.components.ResultBars
import org.politisationpopulairefrancaise.ui.components.TimelinePoint
import org.politisationpopulairefrancaise.ui.components.TimelineYearsState
import org.politisationpopulairefrancaise.ui.components.groupTimelineByYear
import org.politisationpopulairefrancaise.ui.components.timelineYears
import org.politisationpopulairefrancaise.ui.content.MarkdownText
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.themeLabel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.SourceLine

/*
 * The tabs « Programme » and « Historique » of the sheet of a candidate, as items of its lazy list, and the pieces
 * the other tabs share (the choices of a filter, the titles of the blocks). Each tab holds three blocks at most
 * and unfolds the detail and the sources under each element.
 */

// ---------------------------------------------------------------------------------------------
// « Programme »: « Transparence et engagements » (the answer to the Constitution Citoyenne et Démocratique and the
// declaration of interests, together), then the themes of the comparator, one card each

/** The themes shown before « Afficher les N autres thèmes »: the same number for everyone. */
private const val FIRST_THEMES = 3

private const val PROGRAMME_ALL = "programme-tous-les-themes"

internal fun LazyListScope.programmeTab(profile: CandidateProfile, state: CandidateSheetState) {
    // First, short (the measures stay folded): the place « Voir tout » of « Transparence et engagements » leads to.
    item(key = "programme-constitution") {
        InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.block("transparence"))) {
            BlockTitle(stringResource(Res.string.candidat_widget_transparency))
            Text(stringResource(Res.string.candidat_constitution), style = MaterialTheme.typography.labelLarge, color = PpfTheme.palette.inkMuted, modifier = Modifier.semantics { heading() })
            Text(constitutionLine(profile), style = MaterialTheme.typography.bodyMedium)
            profile.constitution.valueOrNull?.let { ConstitutionMeasures(it, state) }
            Spacer(Modifier.height(10.dp))
            InterestsLine(profile)
        }
    }
    item(key = "programme-head") {
        Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            val title = stringResource(Res.string.candidat_widget_programme)
            BlockTitle(title)
            // How the themes are read, one touch away: the cards come first.
            if (profile.programme is Slot.Filled) {
                ReadingNotes(
                    listOf(stringResource(Res.string.candidat_programme_intro)),
                    state,
                    key = "lecture-programme",
                    showLabel = stringResource(Res.string.candidat_reading_part_show),
                    description = stringResource(Res.string.candidat_reading_part_named, title),
                )
            }
        }
    }
    when (val programme = profile.programme) {
        is Slot.Empty -> item(key = "programme-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_programme_none)) } }
        is Slot.Filled -> {
            // One idea per card, in the order of the sheet; the first ones, then the others one touch away.
            val themes = programme.value.themes
            val all = state.isUnfolded(PROGRAMME_ALL)
            val shown = if (all) themes else themes.take(FIRST_THEMES)
            items(count = shown.size, key = { "programme-theme-${shown[it].theme}" }) { index ->
                InfoCard(Modifier.fillMaxWidth()) { ThemeRow(shown[index], profile, state) }
            }
            if (themes.size > FIRST_THEMES) {
                item(key = "programme-more") {
                    val hidden = themes.size - FIRST_THEMES
                    MoreToggle(all, pluralStringResource(Res.plurals.candidat_programme_more, hidden, hidden), onToggle = { state.toggle(PROGRAMME_ALL) }, modifier = Modifier.testTag(CandidateTags.more("programme")))
                }
            }
        }
    }
}

@Composable
private fun ThemeRow(theme: ProgrammeTheme, profile: CandidateProfile, state: CandidateSheetState) {
    val key = "theme-${theme.theme}"
    val position = theme.position
    Column(Modifier.fillMaxWidth()) {
        Text(themeLabel(theme.theme), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        if (position == null) {
            Quiet(nothingOn(profile.today))
            return@Column
        }
        val unfolded = state.isUnfolded(key)
        // Three lines while folded; the whole summary, the words and the source unfold together.
        Text(position.summary, style = MaterialTheme.typography.bodyMedium, maxLines = if (unfolded) Int.MAX_VALUE else 3, overflow = TextOverflow.Ellipsis)
        UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
        AnimatedVisibility(unfolded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeutralQuote(stringResource(Res.string.candidat_quote_label), position.quote.text)
                if (position.article.body.isNotBlank()) MarkdownText(position.article.body, glossary = false)
                // The page the words come from: the candidate's own document, with its date.
                val given = position.quote.date?.toFrench() ?: position.quote.givenDate?.toFrench()
                val name = given?.let { stringResource(Res.string.candidat_quote_source, it) } ?: stringResource(Res.string.candidat_quote_source_undated)
                SourceLine(Source(SourceKind.STATEMENT, name, position.quote.url, position.quote.date))
            }
        }
    }
}

/** The answer measure by measure, folded by default: each measure with its status in the words of the public table. */
@Composable
private fun ConstitutionMeasures(answer: ConstitutionAnswer, state: CandidateSheetState) {
    val palette = PpfTheme.palette
    val key = "constitution"
    val unfolded = state.isUnfolded(key)
    UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
    AnimatedVisibility(unfolded) {
        Column(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.candidat_constitution_measures), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.semantics { heading() })
            answer.row.cells.forEach { cell ->
                HorizontalDivider(color = palette.borderStrong, modifier = Modifier.padding(vertical = 8.dp))
                // Read as one line: the measure, then the answer.
                Column(Modifier.fillMaxWidth().semantics(mergeDescendants = true) { }) {
                    Text(cell.measure.title, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(cell.status.label), style = MaterialTheme.typography.labelLarge, color = palette.ink)
                    cell.comment?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
                }
            }
            answer.row.engagement?.sources?.let { SourceLines(it, Modifier.padding(top = 8.dp)) }
        }
    }
}

@Composable
private fun InterestsLine(profile: CandidateProfile) {
    val palette = PpfTheme.palette
    Text(stringResource(Res.string.candidat_interests), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.semantics { heading() })
    val declaration = profile.interestsDeclaration
    if (declaration == null) Quiet(stringResource(Res.string.candidat_interests_none)) else SourceLine(declaration)
}

// ---------------------------------------------------------------------------------------------
// « Historique »: the whole vertical timeline, with its filters

internal fun LazyListScope.historyTab(profile: CandidateProfile, state: CandidateSheetState, years: TimelineYearsState, onOpenParty: (org.politisationpopulairefrancaise.core.signing.ContentAddress) -> Unit) {
    item(key = "history-filters") { TimelineFilterBar(state) }
    val entries = profile.timeline.filtered(state.selection, profile.today)
    if (entries.isEmpty()) {
        item(key = "history-empty") {
            InfoCard(Modifier.fillMaxWidth()) {
                Quiet(if (state.selection.isEmpty) nothingOn(profile.today) else stringResource(Res.string.candidat_selection_none, profile.today.toFrench()))
            }
        }
    }
    timelineYears(
        years = groupTimelineByYear(entries) { it.year },
        state = years,
        headerLabel = { year -> pluralStringResource(Res.plurals.candidat_year_facts, year.items.size, year.year.toString(), year.items.size) },
        openLabel = { stringResource(Res.string.candidat_year_open) },
        foldedLabel = { stringResource(Res.string.candidat_year_folded) },
        key = { "history-${it.key}" },
        headerTag = CandidateTags::year,
    ) { entry, last ->
        TimelinePoint(entry.category.icon, kindLabel(entry.event), entryDate(entry), Modifier.testTag(CandidateTags.entry(entry.key)), last = last) {
            InfoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                EntryContent(entry, profile, state, onOpenParty)
            }
        }
    }
    // A mandate without any date cannot be placed on the timeline: it is listed, never given a guessed year.
    val undated = profile.timeline.undated
    val category = state.selection.category
    if ((category == null || category == TimelineCategory.MANDATE) && state.selection.refinements == 0 && undated.isNotEmpty()) {
        item(key = "history-undated") { UndatedMandates(undated) }
    }
}

/**
 * The filters of the timeline: the families as chips on one line (the same for every candidate), then « Filtres »,
 * which unfolds the kind of fact, the period, the assembly and the theme. The whole list is written in
 * `docs/integration/elections-frise-filtres.md`.
 */
@Composable
private fun TimelineFilterBar(state: CandidateSheetState) {
    val selection = state.selection
    Column(Modifier.fillMaxWidth()) {
        // One line that scrolls sideways: every chip is also reachable with the keyboard and the screen reader.
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpfSelectableChip(stringResource(Res.string.candidat_filter_all), selection.category == null, onClick = { state.selection = selection.with(null) }, modifier = Modifier.testTag(CandidateTags.filter(null)))
            TimelineCategory.filters.forEach { category ->
                val active = selection.category == category
                PpfSelectableChip(
                    label = stringResource(category.label),
                    selected = active,
                    onClick = { state.selection = selection.with(if (active) null else category) },
                    // The pictogram of the family, the same one as on its points; chosen, the chip shows the check mark
                    // in its place, so that the choice is never told by a tint alone (WCAG 1.4.1), as the shared
                    // filters of the timeline do.
                    leadingIcon = if (active) null else category.icon,
                    modifier = Modifier.testTag(CandidateTags.filter(category.id)),
                )
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            FiltersButton(selection.refinements, onClick = { state.timelineFiltersOpen = !state.timelineFiltersOpen })
            Spacer(Modifier.weight(1f))
            PpfTextButton(onClick = { state.toggle(RULE_KEY) }, text = stringResource(Res.string.candidat_rule_show), color = PpfTheme.palette.inkMuted, modifier = Modifier.testTag(CandidateTags.RULE))
        }
        AnimatedVisibility(state.isUnfolded(RULE_KEY)) { Quiet(stringResource(Res.string.candidat_rule_text), Modifier.padding(bottom = 8.dp)) }
        AnimatedVisibility(state.timelineFiltersOpen) {
            InfoCard(Modifier.fillMaxWidth()) {
                // The kind of fact refines a family: offered once a family is chosen above, nothing before.
                val category = selection.category
                if (category != null) {
                    ChoiceRow(stringResource(Res.string.candidat_filter_kind), "type", category.subtypes, selection.subtype, { subtypeLabel(it) }, { it.id }, onSelect = { state.selection = selection.copy(subtype = it) })
                }
                PeriodChoice(selection.period, onSelect = { state.selection = selection.copy(period = it) })
                // Many values: each is a menu of one line (« Assemblée : Toutes », « Thème : Tous »), never screens of chips.
                ChoiceRow(
                    stringResource(Res.string.candidat_filter_assembly), "assemblee", TimelineAssembly.entries, selection.assembly, { stringResource(it.label) }, { it.id },
                    onSelect = { state.selection = selection.copy(assembly = it) },
                    anyLabel = stringResource(Res.string.candidat_filter_any_feminine),
                )
                ChoiceRow(stringResource(Res.string.candidat_filter_theme), "theme", RevendicationThemes.ALL.map { it.id }, selection.theme, { themeLabel(it) }, { it }, onSelect = { state.selection = selection.copy(theme = it) })
                if (!selection.isEmpty) {
                    PpfTextButton(onClick = { state.selection = TimelineSelection() }, text = stringResource(Res.string.candidat_filters_reset), modifier = Modifier.testTag(CandidateTags.FILTERS_RESET))
                }
            }
        }
    }
}

private const val RULE_KEY = "timeline-rule"

@Composable
private fun EntryContent(entry: TimelineEntry, profile: CandidateProfile, state: CandidateSheetState, onOpenParty: (org.politisationpopulairefrancaise.core.signing.ContentAddress) -> Unit) {
    when (val event = entry.event) {
        is TimelineEvent.MandateBegan -> MandateText(event.mandate)
        is TimelineEvent.MandateEnded -> MandateText(event.mandate)
        is TimelineEvent.FunctionBegan -> FunctionText(event.function)
        is TimelineEvent.FunctionEnded -> FunctionText(event.function)
        is TimelineEvent.BodyJoined -> BodyText(event.body)
        is TimelineEvent.BodyLeft -> BodyText(event.body)
        is TimelineEvent.SanctionPronounced -> {
            Text(event.sanction.sanction, style = MaterialTheme.typography.titleSmall)
            Text(event.sanction.chamber, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
            event.sanction.ground?.let { Text(stringResource(Res.string.candidat_sanction_ground, it), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted) }
            event.sanction.source?.let { SourceLine(it) }
        }
        is TimelineEvent.AboutFact -> FactRow(event.fact, entry.key, state)
        is TimelineEvent.RoundResult -> RoundResultContent(entry.key, event.result, profile, state)
        is TimelineEvent.CandidacyDeclared -> {
            Text(event.candidacy.election.label, style = MaterialTheme.typography.titleSmall)
            Quiet(candidacyLine(event.candidacy))
        }
        is TimelineEvent.PartyJoined -> MembershipContent(event.membership, onOpenParty)
        is TimelineEvent.PartyLeft -> MembershipContent(event.membership, onOpenParty)
        is TimelineEvent.ConstitutionAnswered -> {
            Text(stringResource(Res.string.candidat_constitution), style = MaterialTheme.typography.titleSmall)
            Text(constitutionLine(profile), style = MaterialTheme.typography.bodyMedium)
        }
        is TimelineEvent.PositionChanged -> ChangeContent(event.change, wide = false)
    }
}

/** A party joined or left: its name as a link to its sheet, the period, the source. */
@Composable
private fun MembershipContent(membership: PartyMembership, onOpenParty: (org.politisationpopulairefrancaise.core.signing.ContentAddress) -> Unit) {
    PartyLink(membership.name, membership.party, onOpenParty, supporting = membershipPeriod(membership), movement = membership.kind == MembershipKind.MOVEMENT)
    membership.source?.let { SourceLine(it) }
}

/** A body besides the assembly or a group: its kind and name, the role held there, its source. */
@Composable
private fun BodyText(body: ParliamentaryBody) {
    val palette = PpfTheme.palette
    Text(
        stringResource(
            when (body.kind) {
                BodyKind.EXTRA_PARLIAMENTARY -> Res.string.candidat_body_extra
                BodyKind.FRIENDSHIP_GROUP -> Res.string.candidat_body_friendship
                BodyKind.STUDY_GROUP -> Res.string.candidat_body_study
            },
        ),
        style = MaterialTheme.typography.labelMedium,
        color = palette.inkSubtle,
    )
    Text(body.name, style = MaterialTheme.typography.titleSmall)
    body.role?.let { Text(stringResource(Res.string.candidat_body_role, it), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted) }
    body.source?.let { SourceLine(it) }
}

/** A function that is not an elective mandate: its title, its organisation, its source. */
@Composable
private fun FunctionText(function: PublicFunction) {
    Text(function.title, style = MaterialTheme.typography.titleSmall)
    function.organisation?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted) }
    function.source?.let { SourceLine(it) }
}

@Composable
private fun MandateText(mandate: Mandate) {
    Text(mandate.title, style = MaterialTheme.typography.titleSmall)
    mandate.territory?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted) }
}

/** A round of an election: the official share in words, then the two rounds as bars with their table and the source. */
@Composable
private fun RoundResultContent(key: String, result: CandidateRoundResult, profile: CandidateProfile, state: CandidateSheetState) {
    val palette = PpfTheme.palette
    Text(result.election.label, style = MaterialTheme.typography.titleSmall)
    Text(
        stringResource(if (result.round == 2) Res.string.candidat_round_result_second else Res.string.candidat_round_result_first, stringResource(Res.string.candidat_share_of_cast, ResultFormat.percent(result.percentOfCast))),
        style = MaterialTheme.typography.bodyMedium,
    )
    votesText(result)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    val unfolded = state.isUnfolded(key)
    UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
    AnimatedVisibility(unfolded) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val rounds = profile.elections.firstOrNull { it.election.id == result.election.id }
            val bars = listOfNotNull(
                rounds?.first?.let { ResultBar(stringResource(Res.string.candidat_round_first), it.percentOfCast, ResultFormat.percent(it.percentOfCast), votesText(it)) },
                rounds?.second?.let { ResultBar(stringResource(Res.string.candidat_round_second), it.percentOfCast, ResultFormat.percent(it.percentOfCast), votesText(it)) },
            )
            if (bars.isNotEmpty()) {
                ResultBars(
                    bars = bars,
                    labelHeader = stringResource(Res.string.candidat_results_round),
                    valueHeader = stringResource(Res.string.candidat_results_share),
                    detailHeader = stringResource(Res.string.candidat_results_votes),
                    showTable = stringResource(Res.string.candidat_results_table_show),
                    hideTable = stringResource(Res.string.candidat_results_table_hide),
                )
            }
            result.source?.let { SourceLines(listOf(it)) }
        }
    }
}

@Composable
private fun UndatedMandates(mandates: List<Mandate>) {
    InfoCard(Modifier.fillMaxWidth()) {
        BlockTitle(stringResource(Res.string.candidat_undated))
        mandates.forEach { Text(mandateLine(it), style = MaterialTheme.typography.bodyMedium) }
    }
}

// ---------------------------------------------------------------------------------------------
// Pieces shared by the tabs

/** « Filtres », with the number of filters set; screen readers hear the number in words. */
@Composable
internal fun FiltersButton(count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    PpfToolbarButton(
        icon = Lucide.SlidersHorizontal,
        text = stringResource(Res.string.candidat_filters),
        onClick = onClick,
        modifier = modifier.testTag(CandidateTags.FILTERS),
        count = count,
        contentDescription = stringResource(Res.string.candidat_filters_active, count).takeIf { count > 0 },
    )
}

@Composable
internal fun FilterTitle(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(top = 4.dp).semantics { heading() })
}

/** Up to this many values a filter shows its chips; beyond, it is a menu of one line. */
private const val CHIPS_MAX = 5

/**
 * One filter: its [title], « Tous », then one chip per value; choosing the chosen one goes back to « Tous ». Beyond
 * [CHIPS_MAX] values the filter is a menu of one line instead (« Assemblée : Toutes »), whose button says the value
 * chosen. The values are the same for every candidate. [group] and [idOf] name the chips, or the values of the menu,
 * for the tests.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun <T> ChoiceRow(
    title: String,
    group: String,
    values: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    idOf: (T) -> String,
    onSelect: (T?) -> Unit,
    anyLabel: String = stringResource(Res.string.candidat_filter_any),
) {
    if (values.size > CHIPS_MAX) {
        ChoiceMenu(title, group, values, selected, label, idOf, onSelect, anyLabel)
        return
    }
    FilterTitle(title)
    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        PpfSelectableChip(anyLabel, selected == null, onClick = { onSelect(null) }, modifier = Modifier.testTag(CandidateTags.choice(group, null)))
        values.forEach { value ->
            val active = selected == value
            PpfSelectableChip(label(value), active, onClick = { onSelect(if (active) null else value) }, modifier = Modifier.testTag(CandidateTags.choice(group, idOf(value))))
        }
    }
}

/**
 * A filter of many values as a menu: one button of 48 dp (« Thème : Tous », a chevron), read with the value chosen,
 * then the list of « Tous » and the values. The chosen one carries a check mark and is said chosen to screen
 * readers, never told by a tint alone (WCAG 1.4.1). The keyboard opens it and moves in it as in every menu.
 */
@Composable
private fun <T> ChoiceMenu(
    title: String,
    group: String,
    values: List<T>,
    selected: T?,
    label: @Composable (T) -> String,
    idOf: (T) -> String,
    onSelect: (T?) -> Unit,
    anyLabel: String,
) {
    val palette = PpfTheme.palette
    var open by remember(group) { mutableStateOf(false) }
    val current = if (selected == null) anyLabel else label(selected)
    Box(Modifier.padding(top = 4.dp)) {
        Row(
            Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button) { open = true }
                .heightIn(min = PpfTheme.dimens.touchTarget)
                .testTag(CandidateTags.choiceMenu(group))
                .padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(Res.string.candidat_filter_value, title, current),
                style = MaterialTheme.typography.labelLarge,
                color = palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(4.dp))
            Icon(Lucide.ChevronDown, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp))
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = palette.surface2) {
            ChoiceMenuItem(anyLabel, chosen = selected == null, tag = CandidateTags.choice(group, null)) {
                open = false
                onSelect(null)
            }
            values.forEach { value ->
                ChoiceMenuItem(label(value), chosen = selected == value, tag = CandidateTags.choice(group, idOf(value))) {
                    open = false
                    onSelect(value)
                }
            }
        }
    }
}

@Composable
private fun ChoiceMenuItem(text: String, chosen: Boolean, tag: String, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    DropdownMenuItem(
        text = { Text(text, color = palette.ink) },
        onClick = onClick,
        // The same room for the mark on every line, so that the words stay aligned.
        leadingIcon = {
            if (chosen) Icon(Lucide.Check, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp)) else Spacer(Modifier.size(20.dp))
        },
        modifier = Modifier.testTag(tag).semantics { this.selected = chosen },
    )
}

/**
 * The notes for reading a part, behind one line « Comment lire … » that unfolds them, aligned with the text and
 * saying whether it is open. [showLabel] names what it explains; [description], when given, is what screen readers
 * hear instead (« Comment lire la partie Contradictions »), so that several of them on a page stay apart.
 */
@Composable
internal fun ColumnScope.ReadingNotes(
    notes: List<String>,
    state: CandidateSheetState,
    key: String,
    showLabel: String = stringResource(Res.string.candidat_reading_show),
    description: String? = null,
) {
    val open = state.isUnfolded(key)
    val named = if (description != null) Modifier.semantics { contentDescription = description } else Modifier
    UnfoldToggle(open, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)).then(named), foldedLabel = showLabel)
    AnimatedVisibility(open) {
        Column(Modifier.fillMaxWidth().padding(bottom = 4.dp)) {
            notes.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted) }
        }
    }
}

/** The period: « Tout », then 1 an, 5 ans, 10 ans. The same choices on the votes and on the timeline. */
@Composable
internal fun PeriodChoice(period: Lookback, onSelect: (Lookback) -> Unit) {
    ChoiceRow(
        title = stringResource(Res.string.candidat_filter_period),
        group = "periode",
        values = listOf(Lookback.ONE_YEAR, Lookback.FIVE_YEARS, Lookback.TEN_YEARS),
        selected = period.takeIf { it != Lookback.ALL },
        label = { stringResource(it.label) },
        idOf = { it.id },
        onSelect = { onSelect(it ?: Lookback.ALL) },
        anyLabel = stringResource(Res.string.candidat_period_all),
    )
}

/** The title of a block inside a card: a heading for screen readers. */
@Composable
internal fun BlockTitle(text: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = PpfTheme.palette.ink, modifier = Modifier.weight(1f).semantics { heading() })
    }
}

/**
 * « Afficher les N autres … » under the first elements of a list, then « Afficher moins »: the same threshold for
 * every candidate, chosen by each list. [moreText] names what is hidden.
 */
@Composable
internal fun MoreToggle(expanded: Boolean, moreText: String, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    PpfTextButton(onClick = onToggle, text = if (expanded) stringResource(Res.string.candidat_show_less) else moreText, modifier = modifier)
}

/** A quiet sentence: a reason, a note, a rule. */
@Composable
internal fun Quiet(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted, modifier = modifier)
}
