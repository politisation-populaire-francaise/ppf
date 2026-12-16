package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.content.MarkdownText
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.CorrectionsSection
import org.politisationpopulairefrancaise.ui.voir.SourceLine
import org.politisationpopulairefrancaise.ui.voir.VoirTitle
import org.politisationpopulairefrancaise.ui.voir.label
import org.politisationpopulairefrancaise.ui.voir.nonPenalNotice

/*
 * How the sheet of a candidate shows a sourced fact of « Voir »: a title, its status in plain words, then
 * « Détail et sources » unfolds the rest under it. Everything is said in words and in the ink colours: no badge
 * colour tells whether a fact is good or bad for the person (contract, section 1; the red never qualifies a
 * candidate), and the stage of a procedure is written in full, acquittals included.
 */

/** Words of the person, set apart by a rule in the brand colour; [maxLines] cuts them while their element is folded. */
@Composable
internal fun NeutralQuote(label: String, quote: String, modifier: Modifier = Modifier, maxLines: Int = Int.MAX_VALUE) {
    val palette = PpfTheme.palette
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(palette.brand, RoundedCornerShape(2.dp)))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
            Text("« $quote »", style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * The status of a fact and what is proper to its kind, each on its line, in words. A procedure still under way
 * carries the presumption of innocence on the element itself, always in sight (contract, sections 1 and 10.6): on the
 * cards of the judicial cases and on the points of the timeline alike. [showVote] is false where the vote is already
 * shown beside the words (« Ce qui a été voté »).
 */
@Composable
internal fun FactStatusWords(fact: Fact, modifier: Modifier = Modifier, showVote: Boolean = true) {
    val palette = PpfTheme.palette
    val lines = buildList {
        add(stringResource(Res.string.candidat_fact_status, stringResource(fact.status.label)))
        fact.procedure?.let { add(stringResource(Res.string.candidat_procedure_stage, stringResource(it.label))) }
        if (fact.kind == FactKind.CASE && fact.procedure?.presumedInnocent == true) add(stringResource(Res.string.candidat_presumption_short))
        if (fact.kind == FactKind.CASE) fact.procedure?.nonPenalNotice?.let { add(stringResource(it)) }
        fact.promise?.let { add(stringResource(Res.string.candidat_promise_status, stringResource(it.label))) }
        if (showVote && (fact.kind == FactKind.VOTE || fact.kind == FactKind.STATEMENT_VS_VOTE)) {
            fact.vote?.let { add(stringResource(Res.string.voir_vote_position, stringResource(it.label))) }
        }
    }
    Column(modifier) {
        lines.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
}

/**
 * The line that unfolds what is under an element: a button that says whether it is open. [foldedLabel] replaces
 * « Détail et sources » when what unfolds holds no source.
 */
@Composable
internal fun UnfoldToggle(unfolded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, foldedLabel: String? = null) {
    val palette = PpfTheme.palette
    val state = stringResource(if (unfolded) Res.string.candidat_year_open else Res.string.candidat_year_folded)
    Row(
        modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onToggle)
            .heightIn(min = PpfTheme.dimens.touchTarget)
            .semantics { stateDescription = state },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (unfolded) stringResource(Res.string.candidat_details_hide) else foldedLabel ?: stringResource(Res.string.candidat_details_show),
            style = MaterialTheme.typography.labelLarge,
            color = palette.brand,
        )
        Spacer(Modifier.width(4.dp))
        Icon(if (unfolded) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
    }
}

/** The sources of an element, one line each, under a small heading. */
@Composable
internal fun SourceLines(sources: List<Source>, modifier: Modifier = Modifier) {
    if (sources.isEmpty()) return
    val palette = PpfTheme.palette
    Column(modifier.fillMaxWidth()) {
        Text(stringResource(Res.string.voir_sources), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.semantics { heading() })
        sources.forEachIndexed { index, source ->
            if (index > 0) HorizontalDivider(color = palette.border)
            SourceLine(source)
        }
    }
}

/**
 * What unfolds under a fact: the words quoted, the summary, the sentence, the text, the sources. The presumption of
 * innocence is not here: it stays in sight with the status ([FactStatusWords]).
 */
@Composable
internal fun FactDetails(fact: Fact, modifier: Modifier = Modifier, showQuote: Boolean = true, showSentence: Boolean = true) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (showQuote) fact.quote?.let { NeutralQuote(stringResource(Res.string.candidat_said), it) }
        fact.article.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (showSentence && (fact.sentence != null || fact.sentenceServed != null)) {
            Column {
                fact.sentence?.let { Text(stringResource(Res.string.voir_sentence, it), style = MaterialTheme.typography.bodyMedium) }
                fact.sentenceServed?.let { Text(stringResource(Res.string.voir_sentence_served, it), style = MaterialTheme.typography.bodyMedium) }
            }
        }
        if (fact.article.body.isNotBlank()) MarkdownText(fact.article.body, glossary = false)
        SourceLines(fact.sources)
        CorrectionsSection(fact.corrections)
    }
}

/**
 * A fact in a list of the sheet: its title, its status in words, what must stay in sight with it ([inSight], the
 * sentences of a case), and « Détail et sources » under it. [key] is what the sheet remembers as unfolded.
 */
@Composable
internal fun FactRow(
    fact: Fact,
    key: String,
    state: CandidateSheetState,
    modifier: Modifier = Modifier,
    showSentence: Boolean = true,
    inSight: @Composable ColumnScope.() -> Unit = {},
) {
    val unfolded = state.isUnfolded(key)
    Column(modifier.fillMaxWidth()) {
        VoirTitle(fact.title, maxLines = if (unfolded) Int.MAX_VALUE else 3)
        Spacer(Modifier.height(4.dp))
        FactStatusWords(fact)
        inSight()
        UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
        AnimatedVisibility(unfolded) { FactDetails(fact, showSentence = showSentence) }
    }
}

/**
 * Words and a vote of the same person, side by side and without any verdict (cahier fonctionnel, VO-39): what
 * was said, then what was voted, each with its date in the sources below. [wide] puts them in two columns.
 */
@Composable
internal fun SaidAndVoted(fact: Fact, wide: Boolean, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val said: @Composable (Modifier) -> Unit = { m ->
        Inset(m) {
            Text(stringResource(Res.string.candidat_said), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
            Text(fact.quote?.let { "« $it »" } ?: "", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
        }
    }
    val voted: @Composable (Modifier) -> Unit = { m ->
        Inset(m) {
            Text(stringResource(Res.string.candidat_voted), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
            Text(fact.vote?.let { stringResource(it.label) } ?: "", style = MaterialTheme.typography.titleSmall)
        }
    }
    SideBySide(wide, said, voted, modifier)
}

/**
 * Two elements of the same weight, in two columns when [wide], one under the other on a phone: what was said and
 * what was voted, a statement and what the sources establish, a position and the later one. Neither side is
 * marked as the right one.
 */
@Composable
internal fun SideBySide(wide: Boolean, first: @Composable (Modifier) -> Unit, second: @Composable (Modifier) -> Unit, modifier: Modifier = Modifier) {
    if (wide) {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            first(Modifier.weight(1f))
            second(Modifier.weight(1f))
        }
    } else {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            first(Modifier.fillMaxWidth())
            second(Modifier.fillMaxWidth())
        }
    }
}
