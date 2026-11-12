package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateDetail
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.PopularitySummary
import org.politisationpopulairefrancaise.core.elections.candidat.PublishedPoll
import org.politisationpopulairefrancaise.core.elections.candidat.WordsFamily
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.VoirTitle
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The pages of detail opened from a widget of the dashboard (owner's decision of 12 November 2026): the words and
 * the promises, justice, popularity. Each one is a list under the tabs, with a way back to the dashboard; what the
 * first two show is also in the timeline, behind its filters.
 */
internal fun LazyListScope.detailPage(detail: CandidateDetail, profile: CandidateProfile, state: CandidateSheetState, wide: Boolean) {
    item(key = "detail-head") {
        Column(Modifier.fillMaxWidth().testTag(CandidateTags.detail(detail.id))) {
            PpfTextButton(onClick = { state.closeDetail() }, text = stringResource(Res.string.candidat_detail_back), modifier = Modifier.testTag(CandidateTags.DETAIL_BACK))
            Text(stringResource(detail.title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
    }
    when (detail) {
        CandidateDetail.WORDS -> wordsDetail(profile, state, wide)
        CandidateDetail.JUSTICE -> justiceDetail(profile, state)
        CandidateDetail.POPULARITY -> popularityDetail(profile)
    }
}

// ---------------------------------------------------------------------------------------------
// « Prises de position »: one family at a time

private fun LazyListScope.wordsDetail(profile: CandidateProfile, state: CandidateSheetState, wide: Boolean) {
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
        item(key = "words-empty-${family.id}") { InfoCard(Modifier.fillMaxWidth()) { Quiet(nothingOn(profile.today)) } }
    }
    items(count = facts.size, key = { "words-${family.id}-${facts[it].address.identifier}" }) { index ->
        val fact = facts[index]
        val key = "${family.id}-${fact.address.identifier}"
        InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key))) {
            Text(fact.date.toFrench(), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkSubtle)
            Spacer(Modifier.height(2.dp))
            if (family == WordsFamily.WORDS_AND_VOTES) {
                // Side by side, in sight at once: the comparison is the reader's.
                VoirTitle(fact.title)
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
// « Justice et probité »: every procedure with its exact stage, acquittals included; no count, no alert colour

private fun LazyListScope.justiceDetail(profile: CandidateProfile, state: CandidateSheetState) {
    item(key = "justice-intro") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Quiet(stringResource(Res.string.candidat_justice_intro))
            Inset(Modifier.fillMaxWidth()) { Text(stringResource(Res.string.voir_presumption), style = MaterialTheme.typography.bodySmall) }
        }
    }
    val cases = profile.cases
    if (cases.isEmpty()) {
        item(key = "justice-empty") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_justice_none, profile.today.toFrench())) } }
    }
    items(count = cases.size, key = { "justice-${cases[it].address.identifier}" }) { index ->
        val case = cases[index]
        val key = "justice-${case.address.identifier}"
        InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key))) {
            Text(case.date.toFrench(), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkSubtle)
            Spacer(Modifier.height(2.dp))
            FactRow(case, key, state)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// « Popularité »: the published polls, one by one, with their legal mentions

private fun LazyListScope.popularityDetail(profile: CandidateProfile) {
    item(key = "polls-note") { Quiet(stringResource(Res.string.candidat_polls_note)) }
    when (val popularity = profile.popularity) {
        PopularitySummary.Frozen -> item(key = "polls-frozen") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_polls_frozen)) } }
        PopularitySummary.NotPublished -> item(key = "polls-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_polls_none)) } }
        is PopularitySummary.Polls -> items(count = popularity.all.size, key = { "poll-$it" }) { index -> PollCard(popularity.all[index]) }
    }
}

/** One published poll: its figure, then every mention the law asks for (loi n° 77-808, article 2), and its notice. */
@Composable
private fun PollCard(poll: PublishedPoll) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    InfoCard(Modifier.fillMaxWidth()) {
        Text(pollValue(poll), style = MaterialTheme.typography.titleSmall)
        val mentions = buildList {
            add(stringResource(Res.string.candidat_poll_institute, poll.institute))
            poll.sponsor?.let { add(stringResource(Res.string.candidat_poll_sponsor, it)) }
            add(stringResource(Res.string.candidat_poll_dates, poll.fieldworkFrom.toFrench(), poll.fieldworkTo.toFrench()))
            poll.sampleSize?.let { add(stringResource(Res.string.candidat_poll_sample, FrenchNumbers.format(it.toDouble()))) }
            poll.marginOfError?.let { add(stringResource(Res.string.candidat_poll_margin, FrenchNumbers.format(it))) }
        }
        mentions.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        poll.noticeUrl?.let { url -> PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_poll_notice)) }
        poll.publicationUrl?.let { url -> PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_poll_publication)) }
    }
}
