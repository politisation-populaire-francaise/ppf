package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Column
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
import org.politisationpopulairefrancaise.core.elections.candidat.PollsAverage
import org.politisationpopulairefrancaise.core.elections.candidat.PopularitySummary
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The page of detail opened from the « Popularité » widget: a list under the tabs, with a way back to the
 * dashboard. (The words and justice, first opened this way, are now the tabs « Discours » and « Affaires
 * judiciaires ».)
 */
internal fun LazyListScope.detailPage(detail: CandidateDetail, profile: CandidateProfile, state: CandidateSheetState) {
    item(key = "detail-head") {
        Column(Modifier.fillMaxWidth().testTag(CandidateTags.detail(detail.id))) {
            PpfTextButton(onClick = { state.closeDetail() }, text = stringResource(Res.string.candidat_detail_back), modifier = Modifier.testTag(CandidateTags.DETAIL_BACK))
            Text(stringResource(detail.title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
    }
    when (detail) {
        CandidateDetail.POPULARITY -> popularityDetail(profile)
    }
}

/**
 * « Popularité »: every published poll where the candidate was tested, each one apart with all its mentions, the
 * most recently published first. Then, apart and under the list, the average computed by PPF when there is one,
 * under its exact label, never called a poll. Nothing at all on the eve and the day of a ballot.
 */
private fun LazyListScope.popularityDetail(profile: CandidateProfile) {
    when (val popularity = profile.popularity) {
        PopularitySummary.Frozen -> item(key = "polls-frozen") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_polls_frozen)) } }
        PopularitySummary.NotPublished -> item(key = "polls-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_polls_none)) } }
        is PopularitySummary.Polls -> {
            item(key = "polls-note") { Quiet(stringResource(Res.string.candidat_polls_note)) }
            items(count = popularity.all.size, key = { "poll-$it" }) { index -> PollCard(popularity.all[index]) }
            popularity.average?.let { average -> item(key = "polls-average") { AverageCard(average) } }
        }
    }
}

/**
 * One score of one published poll: the figure as published, then every mention the law asks for at each reuse (loi
 * n° 77-808, article 2): the institute, who ordered it, the days and the number of persons questioned, the method,
 * the mention about the margins of error, its notice at the Commission des sondages, where and when it was published.
 */
@Composable
private fun PollCard(line: PollCandidateScore) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    val poll = line.poll
    InfoCard(Modifier.fillMaxWidth()) {
        Text(pollValue(line), style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(4.dp))
        val size = FrenchNumbers.format(poll.sampleSize.toDouble())
        val description = poll.sampleDescription
        val mentions = listOf(
            stringResource(Res.string.candidat_poll_institute, poll.institute),
            stringResource(Res.string.candidat_poll_sponsor, poll.sponsor),
            stringResource(Res.string.candidat_poll_dates, poll.fieldworkFrom.toFrench(), poll.fieldworkTo.toFrench()),
            if (description != null) stringResource(Res.string.candidat_poll_sample_described, size, description) else stringResource(Res.string.candidat_poll_sample, size),
            stringResource(Res.string.candidat_poll_method, poll.method),
            // The mention about the margins of error, word for word as published.
            poll.marginsMention,
            stringResource(Res.string.candidat_poll_published, poll.publishedOn.toFrench(), poll.publishedBy),
        )
        mentions.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        PpfTextButton(onClick = { open(poll.noticeUrl) }, text = stringResource(Res.string.candidat_poll_notice))
        poll.publicationUrl?.let { url -> PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_poll_publication)) }
    }
}

/**
 * The average of the published polls, apart from them: its exact label first (it is neither a poll nor a forecast),
 * then the figure, the raw number of polls it comes from and the day it was computed, and its published method.
 */
@Composable
private fun AverageCard(average: PollsAverage) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    Inset(Modifier.fillMaxWidth().testTag(CandidateTags.block("moyenne"))) {
        Text(stringResource(Res.string.candidat_average_label), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(Res.string.candidat_poll_value, average.measure, average.value), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(Res.string.candidat_average_detail, average.computedOn.toFrench(), average.polls), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        average.methodUrl?.let { url -> PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_average_method)) }
    }
}
