package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateAverage
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateDetail
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.PopularitySummary
import org.politisationpopulairefrancaise.core.elections.candidat.PopularityTrend
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsMethod
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollPoint
import org.politisationpopulairefrancaise.core.elections.scrutins.PublishedPoll
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.TrendChart
import org.politisationpopulairefrancaise.ui.components.TrendMarker
import org.politisationpopulairefrancaise.ui.components.TrendPoint
import org.politisationpopulairefrancaise.ui.components.TrendSeries
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The page of detail opened from the « Popularité » widget: a list under the tabs, with a way back to the dashboard.
 * First the curve (owner's words: « au dessus des card contenant les chiffres »), then every published poll where the
 * candidate was tested, each one apart with all its mentions, then, apart and under the list, the average computed
 * by the method of the ballots lot, under its exact label, never called a poll. Nothing at all on the eve and the
 * day of a ballot.
 */
internal fun LazyListScope.detailPage(detail: CandidateDetail, profile: CandidateProfile, state: CandidateSheetState) {
    item(key = "detail-head") {
        Column(Modifier.fillMaxWidth().testTag(CandidateTags.detail(detail.id))) {
            PpfTextButton(onClick = { state.closeDetail() }, text = stringResource(Res.string.candidat_detail_back), modifier = Modifier.testTag(CandidateTags.DETAIL_BACK))
            Text(stringResource(detail.title), style = MaterialTheme.typography.titleLarge, color = PpfTheme.palette.ink, modifier = Modifier.semantics { heading() })
        }
    }
    when (detail) {
        CandidateDetail.POPULARITY -> popularityDetail(profile)
    }
}

private fun LazyListScope.popularityDetail(profile: CandidateProfile) {
    when (val popularity = profile.popularity) {
        PopularitySummary.Frozen -> item(key = "polls-frozen") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_polls_frozen)) } }
        PopularitySummary.NotPublished -> item(key = "polls-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_polls_none)) } }
        is PopularitySummary.Polls -> {
            // The curve and its table in a card of their own, like every block of information of the sheet.
            if (!popularity.trend.isEmpty) {
                item(key = "polls-trend") { InfoCard(Modifier.fillMaxWidth()) { PopularityCharts(popularity.trend, profile.today, tableShown = true) } }
            }
            item(key = "polls-note") { Quiet(stringResource(Res.string.candidat_polls_note)) }
            items(count = popularity.all.size, key = { "poll-$it" }) { index -> PollCard(popularity.all[index]) }
            item(key = "polls-average") { AverageBlock(popularity) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The curves

/** The four shapes the series of points take in turn: with their names, what tells them apart beside the colour. */
private val MARKERS = listOf(TrendMarker.CIRCLE, TrendMarker.SQUARE, TrendMarker.TRIANGLE, TrendMarker.DIAMOND)

/**
 * The curves of a candidate: first the first-round voting intentions (each institute a series of points, the average
 * of PPF a line, under its label), then the barometers (one series per institute and per question). Two different
 * kinds of question are never drawn on one curve. [inWidget] is the small form of the dashboard: the same curves,
 * periods, table and barometers, without the notes under the curve (they stay on the page of detail) and without the
 * label of the average, which the widget gives on its own line just below.
 */
@Composable
internal fun PopularityCharts(trend: PopularityTrend, today: CivilDate, tableShown: Boolean, inWidget: Boolean = false) {
    if (trend.isEmpty) return
    Column(Modifier.fillMaxWidth().testTag(CandidateTags.block("courbe"))) {
        if (trend.points.isNotEmpty() || trend.average.isNotEmpty()) {
            Text(stringResource(Res.string.candidat_trend_intentions), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            // A bounded « <1 » is not a value: it is never placed on the curve, and the number left out is said.
            val bounded = trend.points.count { !it.share.isNumeric }
            val byInstitute = trend.points.filter { it.share.isNumeric }.groupBy { it.institute }
            val series = byInstitute.entries.mapIndexed { index, (institute, scores) ->
                TrendSeries(
                    name = institute,
                    points = scores.map { pollPoint(it) },
                    line = false,
                    dots = true,
                    marker = MARKERS[index % MARKERS.size],
                )
            } + listOfNotNull(
                trend.average.takeIf { it.isNotEmpty() }?.let { line ->
                    TrendSeries(
                        name = stringResource(Res.string.candidat_trend_average_series),
                        points = line.map {
                            TrendPoint(it.day, it.mean.tenths / 10.0, it.mean.toFrench(), listOf(stringResource(Res.string.elections_polls_average_label), stringResource(Res.string.candidat_trend_institutes, it.instituteCount)))
                        },
                        line = true,
                        dots = false,
                    )
                },
            )
            TrendChart(
                series = series,
                description = stringResource(Res.string.candidat_trend_description, trend.points.map { it.poll }.distinct().size),
                today = today,
                tableInitiallyShown = tableShown,
                // A lower drawing in the widget; the periods, the legend and the table stay.
                compact = inWidget,
            )
            if (!inWidget) {
                if (trend.average.isNotEmpty()) Text(stringResource(Res.string.elections_polls_average_label), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
                if (bounded > 0) Text(stringResource(Res.string.candidat_trend_bounded, bounded), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
                if (trend.candidateListsDiffer) Text(stringResource(Res.string.candidat_trend_lists_differ), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
            }
        }
        if (trend.barometers.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Text(stringResource(Res.string.candidat_trend_barometers), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
            TrendChart(
                series = trend.barometers.mapIndexed { index, barometer ->
                    TrendSeries(
                        name = stringResource(Res.string.candidat_trend_barometer_series, barometer.institute, barometer.question),
                        points = barometer.points.filter { it.share.isNumeric }.map { pollPoint(it) },
                        marker = MARKERS[index % MARKERS.size],
                    )
                },
                description = stringResource(Res.string.candidat_trend_barometer_description),
                today = today,
                tableInitiallyShown = tableShown,
                compact = inWidget,
            )
        }
    }
}

/** One published figure as a point of the curve: at the last day of its fieldwork; touched, it opens its mentions. */
@Composable
private fun pollPoint(line: PollPoint): TrendPoint {
    val poll = line.poll
    return TrendPoint(
        date = line.day,
        value = line.share.tenths / 10.0,
        valueText = line.share.toFrench(),
        detail = listOf(
            line.hypothesis.label,
            stringResource(Res.string.candidat_poll_institute, poll.institute),
            stringResource(Res.string.candidat_poll_sponsor, poll.sponsor),
            stringResource(Res.string.candidat_poll_dates, poll.fieldworkFrom.toFrench(), poll.fieldworkTo.toFrench()),
            stringResource(Res.string.candidat_poll_sample, FrenchNumbers.format(poll.sampleSize.toDouble())),
            poll.marginsMention,
            publishedLine(poll),
        ),
    )
}

/** « Publié le 5 novembre 2026 par … », or with « (date de la notice) » when the day is the one of the notice. */
@Composable
internal fun publishedLine(poll: PublishedPoll): String {
    val day = poll.publishedOn.toFrench().let { if (poll.publishedOnIsNoticeDate) stringResource(Res.string.elections_polls_notice_date, it) else it }
    val by = poll.publishedBy
    return if (by != null) stringResource(Res.string.candidat_poll_published, day, by) else stringResource(Res.string.candidat_poll_published_on, day)
}

// ---------------------------------------------------------------------------------------------
// The polls, one by one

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
            publishedLine(poll),
        )
        mentions.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        // The non-responses as published, apart from the scores: never added to them nor averaged.
        val nonResponses = poll.nonResponses.filter { it.hypothesis == null || it.hypothesis == line.hypothesis.id }
        if (nonResponses.isNotEmpty()) {
            Text(stringResource(Res.string.candidat_poll_nonresponses), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.padding(top = 4.dp))
            nonResponses.forEach { nr ->
                val basis = nr.basis
                Text(
                    if (basis != null) stringResource(Res.string.elections_polls_nonresponse_basis, nr.label, nr.value.toFrench(), basis) else stringResource(Res.string.elections_polls_nonresponse, nr.label, nr.value.toFrench()),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }
        }
        // Short words on screen; screen readers hear which poll each link belongs to.
        val which = stringResource(Res.string.candidat_poll_line, poll.institute, poll.publishedOn.toFrench())
        val notice = stringResource(Res.string.candidat_poll_notice_named, which)
        PpfTextButton(onClick = { open(poll.noticeUrl) }, text = stringResource(Res.string.candidat_poll_notice), modifier = Modifier.semantics { contentDescription = notice })
        poll.publicationUrl?.let { url ->
            val publication = stringResource(Res.string.candidat_poll_publication_named, which)
            PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_poll_publication), modifier = Modifier.semantics { contentDescription = publication })
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The average, apart

/**
 * The average of the published polls, apart from them and under them: its exact label first (it is neither a poll nor
 * a forecast), then, for each question that offered the candidate, the figure, the published figures it comes from
 * and its method (polls kept, period, day of the calculation). When too few polls asked the same question, it says so.
 */
@Composable
private fun AverageBlock(popularity: PopularitySummary.Polls) {
    val palette = PpfTheme.palette
    // Apart from the polls: a wider space, its own heading, and its legal label opening the card, so that it is never
    // read as one more poll (its card has no figure in head, unlike theirs).
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        BlockTitle(stringResource(Res.string.candidat_trend_average_series))
        InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.block("moyenne"))) {
            Text(stringResource(Res.string.elections_polls_average_label), style = MaterialTheme.typography.bodyMedium, color = palette.ink)
            val notEnough = popularity.notEnough
            if (popularity.averages.isEmpty()) {
                Text(stringResource(Res.string.elections_polls_average_not_enough, notEnough?.required ?: AverageOfPollsMethod.MIN_POLLS), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
                return@InfoCard
            }
            popularity.averages.forEach { AverageLineView(it) }
            Text(stringResource(Res.string.candidat_trend_lists_differ), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
    }
}

/** The mean, or « moins de 1 % dans N sondages » when every figure kept for the person is a bound (never a made-up figure). */
@Composable
internal fun averageValue(mine: CandidateAverage): String =
    if (mine.line.boundedOnly) pluralStringResource(Res.plurals.elections_polls_average_bounded, mine.line.instituteCount, mine.line.mean.toFrench(), mine.line.instituteCount)
    else mine.line.mean.toFrench()

@Composable
private fun AverageLineView(mine: CandidateAverage) {
    val palette = PpfTheme.palette
    val average = mine.average
    Spacer(Modifier.height(6.dp))
    Text(averageValue(mine), style = MaterialTheme.typography.titleMedium)
    Text(stringResource(Res.string.candidat_average_values, mine.line.values.joinToString(" ; ") { it.toFrench() }), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
    Text(
        pluralStringResource(
            Res.plurals.elections_polls_average_method,
            average.polls.size,
            average.polls.size,
            average.periodFrom.toFrench(),
            average.periodTo.toFrench(),
            average.computedOn.toFrench(),
        ),
        style = MaterialTheme.typography.bodySmall,
        color = palette.inkMuted,
    )
}
