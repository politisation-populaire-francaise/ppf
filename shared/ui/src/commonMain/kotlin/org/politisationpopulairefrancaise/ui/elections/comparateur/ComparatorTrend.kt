package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.comparateur.CandidateTrend
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonCandidate
import org.politisationpopulairefrancaise.core.elections.comparateur.PollTrendSource
import org.politisationpopulairefrancaise.core.elections.comparateur.TrendPeriod
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_empty_masked
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_average_on
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_average_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_barometer_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_barometers
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_lists_differ
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_chart
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_1
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_3
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_6
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_poll_line
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_table
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_too_many
import org.politisationpopulairefrancaise.ui.resources.elections_polls_average_label
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/*
 * The curve of the voting intentions, above the cards of the polls (owner's words of 12 November 2026: « une courbe
 * d'évolution de popularité […] au dessus des card contenant les chiffres »; contract, section 10.6). PROVISIONAL:
 * the common chart of the rubric (`TrendChart`, candidate block) replaces [TrendChartSlot] once merged; the block
 * around it (period, legend, table of the values, masking) stays.
 */

/** Beyond this many lines a curve is not readable: the table alone then gives every value. */
private const val MAX_LINES_ON_CHART: Int = 7

internal val TrendPeriod.label
    get() = when (this) {
        TrendPeriod.THREE_MONTHS -> Res.string.elections_cmp_trend_period_3
        TrendPeriod.SIX_MONTHS -> Res.string.elections_cmp_trend_period_6
        TrendPeriod.ONE_YEAR -> Res.string.elections_cmp_trend_period_1
        TrendPeriod.ALL -> Res.string.elections_cmp_trend_period_all
    }

/**
 * The block of the curve: its period, the curve itself (a line per candidate, named at the end of the line, never by
 * the colour alone), the words of the average, and the table of the values right under it. Hidden the day before and
 * the day of a round, like the polls.
 */
@Composable
internal fun TrendBlock(candidates: List<ComparisonCandidate>, trend: PollTrendSource, state: ElectionsComparatorState, today: CivilDate) {
    val palette = PpfTheme.palette
    ComparatorCard(Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.TREND)) {
        Text(stringResource(Res.string.elections_cmp_trend_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        if (trend.masked) {
            Text(stringResource(Res.string.elections_cmp_empty_masked), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            return@ComparatorCard
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TrendPeriod.entries.forEach { period ->
                PpfSelectableChip(
                    label = stringResource(period.label),
                    selected = period == state.trendPeriod,
                    onClick = { state.trendPeriod = period },
                    modifier = Modifier.testTag(ElectionsComparatorTags.trendPeriod(period.id)),
                )
            }
        }
        val since = state.trendPeriod.since(today)
        val series = remember(candidates, trend, since) { candidates.mapNotNull { c -> trend.trendOf(c.address, since)?.let { c to it } } }
        if (series.isEmpty()) {
            Text(stringResource(Res.string.elections_cmp_trend_none), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            return@ComparatorCard
        }
        // Colours follow the candidates in their alphabetical order, never a party; red is left out: it never qualifies a candidate.
        val colours = palette.chart.take(MAX_LINES_ON_CHART)
        if (series.size <= colours.size) {
            Spacer(Modifier.height(8.dp))
            TrendChartSlot(series, colours)
            Spacer(Modifier.height(8.dp))
            // A legend always, beside the names at the end of the lines.
            series.forEachIndexed { index, (candidate, _) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(colours[index], CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(candidate.name.withoutExample(), style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            Text(stringResource(Res.string.elections_cmp_trend_too_many, MAX_LINES_ON_CHART), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        Text(stringResource(Res.string.elections_polls_average_label), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 8.dp))
        if (trend.candidateListsDiffer(since)) {
            Text(stringResource(Res.string.elections_cmp_trend_lists_differ), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        TrendTable(series)
    }
}

/** The table of the values, right under the curve: every poll of every candidate, with the average of that day. */
@Composable
private fun TrendTable(series: List<Pair<ComparisonCandidate, CandidateTrend>>) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 8.dp).testTag(ElectionsComparatorTags.TREND_TABLE)) {
        Text(stringResource(Res.string.elections_cmp_trend_table), style = MaterialTheme.typography.labelLarge, modifier = Modifier.semantics { heading() })
        series.forEach { (candidate, trend) ->
            Text(candidate.name.withoutExample(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            trend.polls.asReversed().forEach { point ->
                HorizontalDivider(color = palette.border)
                Text(
                    stringResource(Res.string.elections_cmp_trend_poll_line, point.date.toFrenchShort(), point.poll.institute.withoutExample(), point.share.toFrench()),
                    style = MaterialTheme.typography.bodySmall,
                )
                val average = trend.averageOn(point.date)
                Text(
                    average?.let { stringResource(Res.string.elections_cmp_trend_average_on, it.toFrench()) } ?: stringResource(Res.string.elections_cmp_trend_average_none),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }
            // The barometers: one series per institute and per question, never merged, never averaged.
            if (trend.barometers.isNotEmpty()) {
                Text(stringResource(Res.string.elections_cmp_trend_barometers), style = MaterialTheme.typography.labelMedium, color = palette.inkMuted, modifier = Modifier.padding(top = 8.dp))
                trend.barometers.forEach { barometer ->
                    Text(stringResource(Res.string.elections_cmp_trend_barometer_title, barometer.institute.withoutExample(), barometer.question.withoutExample()), style = MaterialTheme.typography.bodySmall)
                    barometer.points.asReversed().forEach { point ->
                        Text(stringResource(Res.string.elections_cmp_trend_poll_line, point.date.toFrenchShort(), point.poll.institute.withoutExample(), point.share.toFrench()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    }
                }
            }
        }
    }
}

/**
 * A line chart drawn with the tokens only: one axis, from 0 to the next ten above the highest value; recessive grid
 * lines; a 2 dp line per candidate through the daily average; the polls as 8 dp points ringed with the surface; the
 * name of the candidate at the end of its line. Screen readers are sent to the table under it.
 */
@Composable
private fun TrendChartSlot(series: List<Pair<ComparisonCandidate, CandidateTrend>>, colours: List<Color>) {
    val palette = PpfTheme.palette
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = palette.ink)
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = palette.inkMuted)
    val description = stringResource(Res.string.elections_cmp_trend_chart)
    // A bounded figure (« moins de 1 % ») is not a number: listed in the table, never drawn.
    val drawn = series.map { (c, t) -> c to t.copy(polls = t.polls.filter { it.share.isNumeric }, average = t.average.filter { it.share.isNumeric }) }
    val days = drawn.flatMap { (_, t) -> t.polls.map { it.date.toEpochDays() } + t.average.map { it.date.toEpochDays() } }
    val first = days.minOrNull() ?: return
    val last = days.maxOrNull() ?: return
    val highest = drawn.maxOf { (_, t) -> maxOf(t.polls.maxOfOrNull { it.share.tenths } ?: 0, t.average.maxOfOrNull { it.share.tenths } ?: 0) }
    val top = ((highest / 100) + 1) * 100
    Canvas(Modifier.fillMaxWidth().height(200.dp).semantics { contentDescription = description }) {
        val left = 36.dp.toPx()
        val right = size.width - 96.dp.toPx()
        val bottom = size.height - 8.dp.toPx()
        val topY = 8.dp.toPx()
        fun x(day: Long): Float = if (last == first) (left + right) / 2 else left + (right - left) * (day - first) / (last - first).toFloat()
        fun y(tenths: Int): Float = bottom - (bottom - topY) * tenths / top.toFloat()
        // Recessive grid, one line every 10 %, labelled on the left.
        for (tick in 0..top step 100) {
            drawLine(palette.border, Offset(left, y(tick)), Offset(right, y(tick)), strokeWidth = 1.dp.toPx())
            drawText(measurer, "${tick / 10} %", Offset(0f, y(tick) - 6.dp.toPx()), axisStyle)
        }
        val ends = mutableListOf<Pair<Float, String>>()
        drawn.forEachIndexed { index, (candidate, trend) ->
            val colour = colours[index]
            if (trend.average.size > 1) {
                val path = Path()
                trend.average.forEachIndexed { i, point ->
                    val px = x(point.date.toEpochDays())
                    val py = y(point.share.tenths)
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(path, colour, style = Stroke(width = 2.dp.toPx()))
            }
            trend.polls.forEach { point ->
                val centre = Offset(x(point.date.toEpochDays()), y(point.share.tenths))
                drawCircle(palette.surface2, radius = 6.dp.toPx(), center = centre)
                drawCircle(colour, radius = 4.dp.toPx(), center = centre)
            }
            val end = trend.average.lastOrNull()?.share?.tenths ?: trend.polls.lastOrNull()?.share?.tenths ?: return@forEachIndexed
            ends += y(end) to candidate.name.withoutExample()
        }
        // The names at the end of the lines, moved apart so that they never cover each other.
        val gap = 14.dp.toPx()
        var previous = Float.NEGATIVE_INFINITY
        ends.sortedBy { it.first }.forEach { (endY, name) ->
            val placed = maxOf(endY - gap / 2, previous + gap)
            drawText(measurer, name, Offset(right + 6.dp.toPx(), placed), labelStyle)
            previous = placed
        }
    }
}
