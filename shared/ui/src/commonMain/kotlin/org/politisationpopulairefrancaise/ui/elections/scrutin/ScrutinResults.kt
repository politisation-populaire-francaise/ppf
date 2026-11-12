package org.politisationpopulairefrancaise.ui.elections.scrutin

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.RoundResults
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.ResultBar
import org.politisationpopulairefrancaise.ui.components.ResultBars
import org.politisationpopulairefrancaise.ui.content.MarkdownText
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/**
 * The official results of a ballot: the last ones while its candidates are not known, or those of the election on
 * screen once proclaimed ([title]). Only the rounds already closed at [nowSeconds] (never before the last polling
 * stations close, code électoral, article L. 52-2). Progressive disclosure: one line first (the election, its day,
 * the number of lists or candidates, the turnout), then, one touch away, one round at a time (tabs « 1er tour »,
 * « 2e tour ») drawn by the common [ResultBars] with their table of figures, then the counts of the round.
 * Everything stays there, only folded; the lines in alphabetical order. No rank, no winner mark, no estimate.
 */
@Composable
internal fun LastResults(
    results: ElectionResults,
    nowSeconds: Long,
    nameOf: (ContentAddress) -> String?,
    modifier: Modifier = Modifier,
    title: StringResource = Res.string.elections_scrutin_results,
) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    val rounds = results.visibleRounds(nowSeconds)
    if (rounds.isEmpty()) return
    var unfolded by rememberSaveable(results.election.id) { mutableStateOf(false) }
    var selected by rememberSaveable(results.election.id) { mutableStateOf(0) }
    Column(modifier.fillMaxWidth().testTag(ScrutinPageTags.RESULTS)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).semantics { heading() })
            if (results.isExample) ExampleBadge()
        }
        Spacer(Modifier.height(4.dp))
        Text(summaryOf(results, rounds.first()), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        if (results.isExample) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.elections_scrutin_results_example), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        FoldHeader(
            label = stringResource(Res.string.elections_scrutin_results_show),
            expanded = unfolded,
            onToggle = { unfolded = !unfolded },
            modifier = Modifier.testTag(ScrutinPageTags.RESULTS_TOGGLE),
        )
        AnimatedVisibility(unfolded) {
            Column(Modifier.fillMaxWidth()) {
                val index = selected.coerceIn(0, rounds.lastIndex)
                if (rounds.size > 1) {
                    PpfTabs(
                        labels = rounds.map { roundLabel(it.number) },
                        selected = index,
                        onSelect = { selected = it },
                        tagFor = { ScrutinPageTags.roundTab(rounds[it].number) },
                    )
                    Spacer(Modifier.height(8.dp))
                }
                RoundBlock(kind = results.kind, round = rounds[index], single = results.rounds.size == 1, nameOf = nameOf)
                Spacer(Modifier.height(8.dp))
                // Through the Markdown text, so that « suffrages exprimés » leads to its entry of the glossary.
                MarkdownText(stringResource(Res.string.elections_scrutin_results_order))
                results.sources.firstNotNullOfOrNull { it.url }?.let { url ->
                    PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.elections_scrutin_results_source))
                }
            }
        }
    }
}

/** « Élections européennes, 9 juin 2024 · 38 listes · participation 51,49 % »: the line shown before anything unfolds. */
@Composable
private fun summaryOf(results: ElectionResults, first: RoundResults): String {
    val count = first.scores.size
    val counted = when {
        results.kind == ElectionKind.REFERENDUMS -> null
        results.kind.isListBallot -> pluralStringResource(Res.plurals.elections_scrutin_results_lists, count, count)
        else -> pluralStringResource(Res.plurals.elections_scrutin_results_candidates, count, count)
    }
    val turnout = first.turnout?.let { stringResource(Res.string.elections_scrutin_results_turnout_short, it.toFrench()) }
    val head = stringResource(Res.string.elections_scrutin_results_summary, results.election.label.withoutExample(), first.day.toFrench())
    return listOfNotNull(head, counted, turnout).joinToString(" · ")
}

/** One round: its day, the common bars with their table (the votes as detail), then the counts of the round. */
@Composable
private fun RoundBlock(kind: ElectionKind, round: RoundResults, single: Boolean, nameOf: (ContentAddress) -> String?) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().testTag(ScrutinPageTags.round(round.number))) {
        Text(
            if (single) round.day.toFrench() else stringResource(Res.string.elections_scrutin_results_round, roundLabel(round.number), round.day.toFrench()),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        // In alphabetical order of the names, never in the order of the votes.
        val bars = round.scoresByName(nameOf).map { score ->
            val share = round.shareOf(score)
            ResultBar(
                label = score.displayName(nameOf).withoutExample(),
                percent = (share?.hundredths ?: 0) / 100.0,
                value = share?.toFrench().orEmpty(),
                detail = stringResource(Res.string.elections_scrutin_results_votes, number(score.votes)),
            )
        }
        ResultBars(
            bars = bars,
            labelHeader = stringResource(
                when {
                    kind == ElectionKind.REFERENDUMS -> Res.string.elections_scrutin_results_header_answer
                    kind.isListBallot -> Res.string.elections_scrutin_results_header_list
                    else -> Res.string.elections_scrutin_results_header_candidate
                },
            ),
            valueHeader = stringResource(Res.string.elections_scrutin_results_header_share),
            showTable = stringResource(Res.string.elections_scrutin_results_table_show),
            hideTable = stringResource(Res.string.elections_scrutin_results_table_hide),
            detailHeader = stringResource(Res.string.elections_scrutin_results_header_votes),
        )
        Spacer(Modifier.height(8.dp))
        // The counts of the round, in figures: what the shares are computed from.
        InfoCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
            round.registered?.let { CountLine(stringResource(Res.string.elections_scrutin_results_registered), number(it)) }
            round.voters?.let { CountLine(stringResource(Res.string.elections_scrutin_results_voters), number(it)) }
            round.turnout?.let { CountLine(stringResource(Res.string.elections_scrutin_results_turnout), it.toFrench()) }
            CountLine(stringResource(Res.string.elections_scrutin_results_expressed), number(round.expressed))
            Text(stringResource(Res.string.elections_scrutin_results_expressed_hint), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
    }
}

@Composable
private fun CountLine(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp).semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.bodySmall)
    }
}

/** « 142 500 »: grouped by three, as the official results write the counts. */
private fun number(value: Long): String = FrenchNumbers.format(value.toDouble())
