package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.SpeechBlock
import org.politisationpopulairefrancaise.core.elections.candidat.ThemeStatements
import org.politisationpopulairefrancaise.core.elections.paroles.PositionChangePair
import org.politisationpopulairefrancaise.core.elections.paroles.PublicStatement
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.themeLabel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.SourceLine
import org.politisationpopulairefrancaise.ui.voir.VoirTitle

/*
 * The tab « Discours » (owner's decision of 12 November 2026: « regroupe les engagements, promesses, les
 * contradictions doivent être mises en avant »). Three blocks, in this order for everyone:
 *  1. the contradictions, put first and shown with both elements side by side, each dated and sourced: statements
 *     contradicted by the facts, changes of position, words and a vote;
 *  2. the commitments and promises, with what became of them;
 *  3. the positions taken, theme by theme.
 * The vocabulary of the cahier fonctionnel (M17) is unchanged: never « mensonge », no verdict added, no count. Being
 * put first is a matter of place, not of colour: nothing here is red, nothing is a mark of alert.
 */
internal fun LazyListScope.speechTab(profile: CandidateProfile, state: CandidateSheetState, wide: Boolean) {
    val speech = profile.speech

    // 1. Contradictions
    item(key = "speech-contradictions") { BlockHead(SpeechBlock.CONTRADICTIONS, Lucide.ArrowUpDown, stringResource(Res.string.candidat_speech_contradictions_note)) }
    if (speech.hasNoContradiction) {
        item(key = "speech-contradictions-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_speech_contradictions_none, profile.today.toFrench())) } }
    }
    if (speech.contradicted.isNotEmpty()) {
        item(key = "speech-contradicted-head") { GroupTitle(stringResource(Res.string.candidat_family_contradicted)) }
        items(count = speech.contradicted.size, key = { "speech-contradicted-${speech.contradicted[it].address.identifier}" }) { index ->
            val fact = speech.contradicted[index]
            TwoSidedFact(fact, "contredite-${fact.address.identifier}", state) { ContradictedSides(fact, wide) }
        }
    }
    if (speech.changes.isNotEmpty()) {
        item(key = "speech-changes-head") { GroupTitle(stringResource(Res.string.candidat_family_changes)) }
        items(count = speech.changes.size, key = { "speech-change-$it" }) { index ->
            InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry("changement-$index"))) { ChangeContent(speech.changes[index], wide) }
        }
    }
    if (speech.wordsAndVotes.isNotEmpty()) {
        item(key = "speech-words-votes-head") { GroupTitle(stringResource(Res.string.candidat_family_words_votes)) }
        items(count = speech.wordsAndVotes.size, key = { "speech-words-votes-${speech.wordsAndVotes[it].address.identifier}" }) { index ->
            val fact = speech.wordsAndVotes[index]
            TwoSidedFact(fact, "paroles-et-votes-${fact.address.identifier}", state) { SaidAndVoted(fact, wide) }
        }
    }

    // 2. Commitments and promises
    item(key = "speech-commitments") { BlockHead(SpeechBlock.COMMITMENTS, Lucide.ListChecks, stringResource(Res.string.candidat_promises_note)) }
    item(key = "speech-constitution") {
        InfoCard(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.candidat_constitution), style = MaterialTheme.typography.labelLarge, color = PpfTheme.palette.inkMuted)
            Text(constitutionLine(profile), style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (speech.promises.isEmpty()) {
        item(key = "speech-promises-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_speech_promises_none, profile.today.toFrench())) } }
    }
    items(count = speech.promises.size, key = { "speech-promise-${speech.promises[it].address.identifier}" }) { index ->
        val fact = speech.promises[index]
        val key = "promesse-${fact.address.identifier}"
        InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key))) {
            DateLabel(fact.date.toFrench())
            FactRow(fact, key, state)
        }
    }

    // 3. Positions by theme
    item(key = "speech-positions") { BlockHead(SpeechBlock.POSITIONS, Lucide.MessageSquare, null) }
    if (speech.byTheme.isEmpty()) {
        item(key = "speech-positions-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_speech_positions_none, profile.today.toFrench())) } }
    }
    items(count = speech.byTheme.size, key = { "speech-theme-${speech.byTheme[it].theme ?: "sans-theme"}" }) { index -> ThemeCard(speech.byTheme[index]) }
}

/** The head of a block: its pictogram, its title (a heading), and what the reader must know before reading it. */
@Composable
private fun BlockHead(block: SpeechBlock, icon: ImageVector, note: String?) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).testTag(CandidateTags.block(block.id))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(block.title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
        if (note != null) Quiet(note, Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun GroupTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleSmall, color = PpfTheme.palette.inkMuted, modifier = Modifier.semantics { heading() })
}

@Composable
private fun DateLabel(text: String) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkSubtle)
    Spacer(Modifier.height(2.dp))
}

/** A sourced fact made of two elements: its date, its title, the two sides in sight at once, then the detail and the sources. */
@Composable
private fun TwoSidedFact(fact: Fact, key: String, state: CandidateSheetState, sides: @Composable () -> Unit) {
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key))) {
        DateLabel(fact.date.toFrench())
        VoirTitle(fact.title)
        Spacer(Modifier.height(8.dp))
        sides()
        Spacer(Modifier.height(4.dp))
        FactStatusWords(fact)
        val unfolded = state.isUnfolded(key)
        UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
        AnimatedVisibility(unfolded) { FactDetails(fact, showQuote = false) }
    }
}

/** A statement and what the sources establish, side by side: « déclaration contredite par les faits », never another word. */
@Composable
private fun ContradictedSides(fact: Fact, wide: Boolean) {
    val palette = PpfTheme.palette
    SideBySide(
        wide,
        first = { m ->
            Inset(m) {
                Text(stringResource(Res.string.candidat_said), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
                Text(fact.quote?.let { "« $it »" } ?: "", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
            }
        },
        second = { m ->
            Inset(m) {
                Text(stringResource(Res.string.candidat_established), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
                Text(fact.article.summary ?: "", style = MaterialTheme.typography.bodyMedium)
            }
        },
    )
}

/** A change of position: the subject, then the two statements side by side, each with its day and its sources. No verdict. */
@Composable
internal fun ChangeContent(change: PositionChangePair, wide: Boolean) {
    Text(change.subject, style = MaterialTheme.typography.titleSmall)
    Spacer(Modifier.height(8.dp))
    SideBySide(wide, first = { m -> StatementInset(change.earlier, m) }, second = { m -> StatementInset(change.later, m) })
}

@Composable
private fun StatementInset(statement: PublicStatement, modifier: Modifier) {
    val palette = PpfTheme.palette
    Inset(modifier) {
        Text(stringResource(Res.string.candidat_position_on, statement.saidOn.toFrench()), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
        Text("« ${statement.quote} »", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
        statement.context?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        statement.sources.forEach { SourceLine(it) }
    }
}

/** The positions taken on one theme, the latest first, each with its date, its words and its source. */
@Composable
private fun ThemeCard(group: ThemeStatements) {
    val palette = PpfTheme.palette
    val theme = group.theme
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.section("theme-${theme ?: "sans-theme"}"))) {
        Text(
            if (theme != null) themeLabel(theme) else stringResource(Res.string.candidat_speech_no_theme),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        group.statements.forEachIndexed { index, statement ->
            if (index > 0) HorizontalDivider(color = palette.borderStrong, modifier = Modifier.padding(vertical = 8.dp)) else Spacer(Modifier.height(6.dp))
            DateLabel(statement.date.toFrench())
            NeutralQuote(stringResource(Res.string.candidat_said), statement.text)
            statement.context?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            statement.sources.forEach { SourceLine(it) }
        }
    }
}
