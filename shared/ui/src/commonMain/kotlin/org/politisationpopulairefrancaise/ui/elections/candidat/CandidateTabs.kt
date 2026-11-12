package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateRoundResult
import org.politisationpopulairefrancaise.core.elections.candidat.ConstitutionAnswer
import org.politisationpopulairefrancaise.core.elections.candidat.EmptyReason
import org.politisationpopulairefrancaise.core.elections.candidat.ProgrammeTheme
import org.politisationpopulairefrancaise.core.elections.candidat.ResultFormat
import org.politisationpopulairefrancaise.core.elections.candidat.Slot
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineCategory
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEntry
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEvent
import org.politisationpopulairefrancaise.core.elections.candidat.WordsFamily
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.SourceKind
import org.politisationpopulairefrancaise.ui.components.PpfCard
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.ResultBar
import org.politisationpopulairefrancaise.ui.components.ResultBars
import org.politisationpopulairefrancaise.ui.components.TimelineFilter
import org.politisationpopulairefrancaise.ui.components.TimelineFilters
import org.politisationpopulairefrancaise.ui.components.TimelinePoint
import org.politisationpopulairefrancaise.ui.components.TimelineYearsState
import org.politisationpopulairefrancaise.ui.components.groupTimelineByYear
import org.politisationpopulairefrancaise.ui.components.timelineYears
import org.politisationpopulairefrancaise.ui.content.MarkdownText
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.themeLabel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.SourceLine
import org.politisationpopulairefrancaise.ui.voir.label

/*
 * The three other tabs of the sheet of a candidate, as items of its lazy list. Each one holds three blocks at
 * most, shows one family at a time, and unfolds the detail and the sources under each element.
 */

// ---------------------------------------------------------------------------------------------
// « Programme »: the themes of the comparator, then the answer to the Constitution Citoyenne et Démocratique

internal fun LazyListScope.programmeTab(profile: CandidateProfile, state: CandidateSheetState) {
    item(key = "programme-themes") {
        PpfCard(Modifier.fillMaxWidth()) {
            BlockTitle(stringResource(Res.string.candidat_widget_programme))
            when (val programme = profile.programme) {
                is Slot.Empty -> Quiet(stringResource(Res.string.candidat_programme_none))
                is Slot.Filled -> {
                    Quiet(stringResource(Res.string.candidat_programme_intro))
                    programme.value.themes.forEachIndexed { index, theme ->
                        if (index > 0) HorizontalDivider(color = PpfTheme.palette.border, modifier = Modifier.padding(vertical = 8.dp)) else Spacer(Modifier.height(8.dp))
                        ThemeRow(theme, profile, state)
                    }
                }
            }
        }
    }
    item(key = "programme-constitution") {
        PpfCard(Modifier.fillMaxWidth()) {
            BlockTitle(stringResource(Res.string.candidat_constitution))
            Text(constitutionLine(profile), style = MaterialTheme.typography.bodyMedium)
            profile.constitution.valueOrNull?.let { ConstitutionMeasures(it, state) }
            Spacer(Modifier.height(10.dp))
            InterestsLine(profile)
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
            Quiet(stringResource(Res.string.candidat_theme_none, profile.today.toFrench()))
            return@Column
        }
        Text(position.summary, style = MaterialTheme.typography.bodyMedium)
        val unfolded = state.isUnfolded(key)
        UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
        AnimatedVisibility(unfolded) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NeutralQuote(stringResource(Res.string.candidat_quote_label), position.quote.text)
                if (position.article.body.isNotBlank()) MarkdownText(position.article.body, glossary = false)
                // The page the words come from: the candidate's own document, with its date.
                SourceLine(Source(SourceKind.STATEMENT, stringResource(Res.string.candidat_quote_source, position.quote.date.toFrench()), position.quote.url, position.quote.date))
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
                HorizontalDivider(color = palette.border, modifier = Modifier.padding(vertical = 8.dp))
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
// « Votes et paroles »: one family at a time

internal fun LazyListScope.wordsTab(profile: CandidateProfile, state: CandidateSheetState, wide: Boolean) {
    item(key = "words-families") {
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            WordsFamily.entries.forEach { family ->
                PpfSelectableChip(
                    stringResource(family.label),
                    selected = state.family == family,
                    onClick = { state.family = family },
                    modifier = Modifier.testTag(CandidateTags.family(family.id)),
                )
            }
        }
    }
    val family = state.family
    val facts = profile.factsOf(family)
    item(key = "words-note-${family.id}") { Quiet(stringResource(family.note)) }
    if (facts.isEmpty()) {
        item(key = "words-empty-${family.id}") {
            PpfCard(Modifier.fillMaxWidth()) {
                Quiet(if (profile.emptyReason(family) == EmptyReason.NO_PARLIAMENTARY_MANDATE) stringResource(Res.string.candidat_no_parliament) else nothingOn(profile.today))
            }
        }
    }
    items(count = facts.size, key = { "words-${family.id}-${facts[it].address.identifier}" }) { index ->
        val fact = facts[index]
        val key = "${family.id}-${fact.address.identifier}"
        PpfCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key))) {
            Text(fact.date.toFrench(), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkSubtle)
            Spacer(Modifier.height(2.dp))
            if (family == WordsFamily.WORDS_AND_VOTES) {
                // Side by side, in sight at once: the comparison is the reader's.
                org.politisationpopulairefrancaise.ui.voir.VoirTitle(fact.title)
                Spacer(Modifier.height(8.dp))
                SaidAndVoted(fact, wide)
                val unfolded = state.isUnfolded(key)
                UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
                AnimatedVisibility(unfolded) { FactDetails(fact, showQuote = false) }
            } else {
                FactRow(fact, key, state)
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// « Historique »: the whole vertical timeline

internal fun LazyListScope.historyTab(profile: CandidateProfile, state: CandidateSheetState, years: TimelineYearsState) {
    item(key = "history-filters") {
        Column(Modifier.fillMaxWidth()) {
            TimelineFilters(
                filters = TimelineCategory.filters.map { TimelineFilter(it, stringResource(it.label), it.icon) },
                selected = state.filter,
                allLabel = stringResource(Res.string.candidat_filter_all),
                onSelect = { state.filter = it },
                tagFor = { CandidateTags.filter(it?.id) },
            )
            TimelineRule(state)
        }
    }
    val entries = profile.timeline.filtered(state.filter)
    if (entries.isEmpty()) {
        item(key = "history-empty") {
            PpfCard(Modifier.fillMaxWidth()) {
                Quiet(if (state.filter == null) nothingOn(profile.today) else stringResource(Res.string.candidat_filter_none, profile.today.toFrench()))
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
        TimelinePoint(entry.category.icon, kindLabel(entry.event), entry.date.toFrench(), Modifier.testTag(CandidateTags.entry(entry.key)), last = last) {
            PpfCard(Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)) {
                EntryContent(entry, profile, state)
            }
        }
    }
    // A mandate without any date cannot be placed on the timeline: it is listed, never given a guessed year.
    val undated = profile.timeline.undated
    if (state.filter.let { it == null || it == TimelineCategory.MANDATE } && undated.isNotEmpty()) {
        item(key = "history-undated") { UndatedMandates(undated) }
    }
}

/** The published rule of entry of the timeline, one touch away, the same for every candidate. */
@Composable
private fun TimelineRule(state: CandidateSheetState) {
    val key = "timeline-rule"
    val unfolded = state.isUnfolded(key)
    PpfTextButton(onClick = { state.toggle(key) }, text = stringResource(Res.string.candidat_rule_show), color = PpfTheme.palette.inkMuted, modifier = Modifier.testTag(CandidateTags.RULE))
    AnimatedVisibility(unfolded) { Quiet(stringResource(Res.string.candidat_rule_text)) }
}

@Composable
private fun EntryContent(entry: TimelineEntry, profile: CandidateProfile, state: CandidateSheetState) {
    when (val event = entry.event) {
        is TimelineEvent.MandateBegan -> MandateText(event.mandate)
        is TimelineEvent.MandateEnded -> MandateText(event.mandate)
        is TimelineEvent.AboutFact -> FactRow(event.fact, entry.key, state)
        is TimelineEvent.RoundResult -> RoundResultContent(entry.key, event.result, profile, state)
    }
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
    PpfCard(Modifier.fillMaxWidth()) {
        BlockTitle(stringResource(Res.string.candidat_undated))
        mandates.forEach { Text(mandateLine(it), style = MaterialTheme.typography.bodyMedium) }
    }
}

// ---------------------------------------------------------------------------------------------

/** The title of a block inside a card: a heading for screen readers. */
@Composable
internal fun BlockTitle(text: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
    }
}

/** A quiet sentence: a reason, a note, a rule. */
@Composable
internal fun Quiet(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted, modifier = modifier)
}
