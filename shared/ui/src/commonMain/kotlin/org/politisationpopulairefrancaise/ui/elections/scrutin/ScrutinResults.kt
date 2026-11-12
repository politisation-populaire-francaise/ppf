package org.politisationpopulairefrancaise.ui.elections.scrutin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.RoundResults
import org.politisationpopulairefrancaise.core.elections.scrutins.VoteShare
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/**
 * The last official results of a ballot, shown while its candidates are not known: for each round already closed at
 * [nowSeconds] (never before the last polling stations close, code électoral, article L. 52-2), one line per
 * candidate or list in alphabetical order, with a plain bar of one same colour, the share of the valid votes and the
 * votes in figures, then the table of the counts of the round. No rank, no winner mark, no estimate.
 */
@Composable
internal fun LastResults(results: ElectionResults, nowSeconds: Long, nameOf: (ContentAddress) -> String?, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    val rounds = results.visibleRounds(nowSeconds)
    if (rounds.isEmpty()) return
    Column(modifier.fillMaxWidth().testTag(ScrutinPageTags.RESULTS)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.elections_scrutin_results), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).semantics { heading() })
            if (results.isExample) ExampleBadge()
        }
        Text(results.election.label.withoutExample(), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        if (results.isExample) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.elections_scrutin_results_example), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        rounds.forEach { round ->
            Spacer(Modifier.height(12.dp))
            RoundBlock(round, single = results.rounds.size == 1, nameOf)
        }
        Spacer(Modifier.height(8.dp))
        Text(stringResource(Res.string.elections_scrutin_results_order), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        results.sources.firstNotNullOfOrNull { it.url }?.let { url ->
            PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.elections_scrutin_results_source))
        }
    }
}

@Composable
private fun RoundBlock(round: RoundResults, single: Boolean, nameOf: (ContentAddress) -> String?) {
    Column(Modifier.fillMaxWidth().testTag(ScrutinPageTags.round(round.number))) {
        Text(
            if (single) round.day.toFrench() else stringResource(Res.string.elections_scrutin_results_round, roundLabel(round.number), round.day.toFrench()),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        round.scoresByName(nameOf).forEach { score -> ScoreLine(score, round.shareOf(score), nameOf) }
        Spacer(Modifier.height(8.dp))
        // The table of the counts, in figures: what the bars are drawn from.
        Inset(Modifier.fillMaxWidth()) {
            round.registered?.let { CountLine(stringResource(Res.string.elections_scrutin_results_registered), number(it)) }
            round.voters?.let { CountLine(stringResource(Res.string.elections_scrutin_results_voters), number(it)) }
            round.turnout?.let { CountLine(stringResource(Res.string.elections_scrutin_results_turnout), it.toFrench()) }
            CountLine(stringResource(Res.string.elections_scrutin_results_expressed), number(round.expressed))
        }
    }
}

/** One candidate or list: the name, the share and the votes in figures, and the same plain bar for everyone. */
@Composable
private fun ScoreLine(score: CandidateScore, share: VoteShare?, nameOf: (ContentAddress) -> String?) {
    val palette = PpfTheme.palette
    val name = score.displayName(nameOf).withoutExample()
    val shareText = share?.toFrench().orEmpty()
    val votes = number(score.votes)
    val description = stringResource(Res.string.elections_scrutin_results_line, name, shareText, votes)
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).clearAndSetSemantics { contentDescription = description }) {
        Row(verticalAlignment = Alignment.Top) {
            Text(name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Spacer(Modifier.width(8.dp))
            Text(shareText, style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).background(palette.surface1, MaterialTheme.shapes.extraSmall)) {
            Box(Modifier.fillMaxWidth(share?.fraction ?: 0f).fillMaxHeight().background(palette.brand, MaterialTheme.shapes.extraSmall))
        }
        Spacer(Modifier.height(2.dp))
        Text(stringResource(Res.string.elections_scrutin_results_votes, votes), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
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
