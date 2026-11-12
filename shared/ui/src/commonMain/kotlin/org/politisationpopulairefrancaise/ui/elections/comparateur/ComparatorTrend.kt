package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.comparateur.CandidateTrend
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonCandidate
import org.politisationpopulairefrancaise.core.elections.comparateur.PollTrendSource
import org.politisationpopulairefrancaise.core.elections.comparateur.TrendPeriod
import org.politisationpopulairefrancaise.core.elections.comparateur.TrendPoll
import org.politisationpopulairefrancaise.core.elections.scrutins.PublishedPoll
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.TrendMarker
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_empty_masked
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_fieldwork
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_institute
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_margin
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_method
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_notice
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_published
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_sample
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_sample_described
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_poll_sponsor
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_average_on
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_average_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_axis
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_barometer_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_barometers
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_lists_differ
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_chart
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_1
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_3
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_6
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_period_all
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_point_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_poll_line
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_selected
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_table
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_table_hide
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_table_show
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_trend_too_many
import org.politisationpopulairefrancaise.ui.resources.elections_polls_average_label
import org.politisationpopulairefrancaise.ui.resources.elections_polls_notice_date
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The curve of the voting intentions, above the cards of the polls (owner's words of 12 November 2026: « une courbe
 * d'évolution de popularité […] au dessus des card contenant les chiffres »; contract, section 10.6). PROVISIONAL:
 * the common chart of the rubric (`TrendChart`) replaces [TrendChartSlot] once it can draw, for one series, the
 * polls as points and the daily average as a line, and take its period from the comparator; the block around it
 * (period, legend, table of the values, masking) stays.
 */

/** Beyond this many lines a curve is not readable: the table alone then gives every value. */
private const val MAX_LINES_ON_CHART: Int = 7

/** The height of the drawing at the default size of the text; it grows with a larger text. */
private val CHART_HEIGHT: Dp = 200.dp

/** The room for the names at the end of the lines (two lines at most each). */
private val NAME_WIDTH: Dp = 96.dp

/** How close a touch must land to a point to open its mentions. */
private val TOUCH_RADIUS: Dp = 24.dp

internal val TrendPeriod.label
    get() = when (this) {
        TrendPeriod.THREE_MONTHS -> Res.string.elections_cmp_trend_period_3
        TrendPeriod.SIX_MONTHS -> Res.string.elections_cmp_trend_period_6
        TrendPeriod.ONE_YEAR -> Res.string.elections_cmp_trend_period_1
        TrendPeriod.ALL -> Res.string.elections_cmp_trend_period_all
    }

/** How the line of one candidate looks: its colour and the shape of its points (never the colour alone). */
private data class SeriesLook(val colour: Color, val marker: TrendMarker)

/**
 * The block of the curve: its period, the curve itself (a line per candidate, named at the end of the line and told
 * apart by the shape of its points, never by the colour alone), the mentions of the poll touched, the words of the
 * average, and the table of the values right under it, folded behind its button. Hidden the day before and the day
 * of a round, like the polls.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrendBlock(candidates: List<ComparisonCandidate>, trend: PollTrendSource, state: ElectionsComparatorState, today: CivilDate) {
    val palette = PpfTheme.palette
    var tableShown by remember { mutableStateOf(false) }
    var selected by remember(candidates) { mutableStateOf<Pair<ComparisonCandidate, TrendPoll>?>(null) }
    InfoCard(Modifier.fillMaxWidth().testTag(ElectionsComparatorTags.TREND)) {
        Text(stringResource(Res.string.elections_cmp_trend_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        if (trend.masked) {
            Text(stringResource(Res.string.elections_cmp_empty_masked), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            return@InfoCard
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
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
            return@InfoCard
        }
        // Colour and shape follow the place of the candidate in the alphabetical list of the comparison: they do not
        // change with the period. Never a party colour; the colours of the series of a curve have no red, which never
        // qualifies anyone, and keep their contrast on the card.
        val colours = palette.chartSeries
        val looks = series.map { (candidate, _) ->
            val index = candidates.indexOf(candidate).coerceAtLeast(0)
            SeriesLook(colours[index % colours.size], TrendMarker.entries[index % TrendMarker.entries.size])
        }
        val chart = candidates.size <= MAX_LINES_ON_CHART
        if (chart) {
            Spacer(Modifier.height(8.dp))
            TrendChartSlot(series, looks) { candidate, poll -> selected = candidate to poll }
            Spacer(Modifier.height(8.dp))
            // A legend always, beside the names at the end of the lines: the same shape and colour as on the curve.
            series.forEachIndexed { index, (candidate, _) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MarkerIcon(looks[index])
                    Spacer(Modifier.width(8.dp))
                    Text(candidate.name.withoutExample(), style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            Text(stringResource(Res.string.elections_cmp_trend_too_many, MAX_LINES_ON_CHART), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        selected?.let { (candidate, poll) -> PollPointDetail(candidate, poll) }
        Text(stringResource(Res.string.elections_polls_average_label), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 8.dp))
        if (trend.candidateListsDiffer(since)) {
            Text(stringResource(Res.string.elections_cmp_trend_lists_differ), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        // Folded behind its button under the curve, never removed; without a curve, the table is all there is.
        if (chart) {
            PpfTextButton(
                onClick = { tableShown = !tableShown },
                text = stringResource(if (tableShown) Res.string.elections_cmp_trend_table_hide else Res.string.elections_cmp_trend_table_show),
                modifier = Modifier.testTag(ElectionsComparatorTags.TREND_TABLE_TOGGLE),
            )
        }
        if (tableShown || !chart) TrendTable(series) { candidate, poll -> selected = candidate to poll }
    }
}

/** The mentions of the poll touched on the curve or in the table, with the link to its notice. */
@Composable
private fun PollPointDetail(candidate: ComparisonCandidate, point: TrendPoll) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    Inset(Modifier.fillMaxWidth().padding(top = 8.dp).testTag(ElectionsComparatorTags.TREND_DETAIL)) {
        Text(
            stringResource(Res.string.elections_cmp_trend_selected, candidate.name.withoutExample(), point.date.toFrenchShort(), point.share.toFrench()),
            style = MaterialTheme.typography.titleSmall,
        )
        pollMentions(point.poll).forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
        PpfTextButton(onClick = { open(point.poll.noticeUrl) }, text = stringResource(Res.string.elections_cmp_poll_notice))
    }
}

/** The legal mentions of a published poll, each time it is shown (loi n° 77-808, article 2). */
@Composable
private fun pollMentions(poll: PublishedPoll): List<String> {
    val sample = FrenchNumbers.format(poll.sampleSize.toDouble())
    // The day of the notice when the first publication is not known: said as such.
    val day = if (poll.publishedOnIsNoticeDate) stringResource(Res.string.elections_polls_notice_date, poll.publishedOn.toFrenchShort()) else poll.publishedOn.toFrenchShort()
    return listOf(
        stringResource(Res.string.elections_cmp_poll_institute, poll.institute.withoutExample()),
        stringResource(Res.string.elections_cmp_poll_sponsor, poll.sponsor.withoutExample()),
        stringResource(Res.string.elections_cmp_poll_fieldwork, poll.fieldworkFrom.toFrenchShort(), poll.fieldworkTo.toFrenchShort()),
        poll.sampleDescription?.let { stringResource(Res.string.elections_cmp_poll_sample_described, sample, it.withoutExample()) }
            ?: stringResource(Res.string.elections_cmp_poll_sample, sample),
        stringResource(Res.string.elections_cmp_poll_method, poll.method.withoutExample()),
        stringResource(Res.string.elections_cmp_poll_margin, poll.marginsMention.withoutExample()),
        poll.publishedBy?.let { stringResource(Res.string.elections_cmp_poll_published, day, it.withoutExample()) } ?: day,
    )
}

/**
 * The table of the values, right under the curve: every poll of every candidate, with the average of that day.
 * Each poll is a line of 48 dp that opens its mentions, as a point of the curve does.
 */
@Composable
private fun TrendTable(series: List<Pair<ComparisonCandidate, CandidateTrend>>, onSelect: (ComparisonCandidate, TrendPoll) -> Unit) {
    val palette = PpfTheme.palette
    val hint = stringResource(Res.string.elections_cmp_trend_point_hint)
    val line = Modifier.fillMaxWidth().heightIn(min = PpfTheme.dimens.touchTarget)
    Column(Modifier.fillMaxWidth().padding(top = 4.dp).testTag(ElectionsComparatorTags.TREND_TABLE)) {
        Text(stringResource(Res.string.elections_cmp_trend_table), style = MaterialTheme.typography.labelLarge, modifier = Modifier.semantics { heading() })
        series.forEach { (candidate, trend) ->
            Text(candidate.name.withoutExample(), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
            trend.polls.asReversed().forEach { point ->
                HorizontalDivider(color = palette.border)
                Column(line.clickable(role = Role.Button, onClickLabel = hint) { onSelect(candidate, point) }.padding(vertical = 4.dp), verticalArrangement = Arrangement.Center) {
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
            }
            // The barometers: one series per institute and per question, never merged, never averaged.
            if (trend.barometers.isNotEmpty()) {
                Text(stringResource(Res.string.elections_cmp_trend_barometers), style = MaterialTheme.typography.labelMedium, color = palette.inkMuted, modifier = Modifier.padding(top = 8.dp))
                trend.barometers.forEach { barometer ->
                    Text(stringResource(Res.string.elections_cmp_trend_barometer_title, barometer.institute.withoutExample(), barometer.question.withoutExample()), style = MaterialTheme.typography.bodySmall)
                    barometer.points.asReversed().forEach { point ->
                        Column(line.clickable(role = Role.Button, onClickLabel = hint) { onSelect(candidate, point) }, verticalArrangement = Arrangement.Center) {
                            Text(
                                stringResource(Res.string.elections_cmp_trend_poll_line, point.date.toFrenchShort(), point.poll.institute.withoutExample(), point.share.toFrench()),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.inkMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** The shape of a line in the legend, in its colour. */
@Composable
private fun MarkerIcon(look: SeriesLook) {
    Canvas(Modifier.size(12.dp)) {
        drawMarker(look.marker, Offset(size.width / 2f, size.height / 2f), look.colour, ring = null, radius = size.width / 2.8f, ringWidth = 0f)
    }
}

/**
 * A line chart drawn with the tokens only: one axis, from 0 to the next ten above the highest value, its values
 * written on the left (the room measured on the longest); the first and the last day under it; recessive grid lines;
 * a 2 dp line per candidate through the daily average; the polls as points of the shape of the candidate, ringed with
 * the colour of the card; the name of the candidate at the end of its line, joined to it by a short stroke of its
 * colour. A touch near a point opens the mentions of its poll ([onSelect]). Screen readers are sent to the table.
 */
@Composable
private fun TrendChartSlot(series: List<Pair<ComparisonCandidate, CandidateTrend>>, looks: List<SeriesLook>, onSelect: (ComparisonCandidate, TrendPoll) -> Unit) {
    val palette = PpfTheme.palette
    val measurer = rememberTextMeasurer()
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = palette.ink)
    val axisStyle = MaterialTheme.typography.labelSmall.copy(color = palette.inkMuted)
    val description = stringResource(Res.string.elections_cmp_trend_chart)
    val fontScale = LocalDensity.current.fontScale
    // A bounded figure (« moins de 1 % ») is not a number: listed in the table, never drawn.
    val drawn = series.map { (c, t) -> c to t.copy(polls = t.polls.filter { it.share.isNumeric }, average = t.average.filter { it.share.isNumeric }) }
    val days = drawn.flatMap { (_, t) -> t.polls.map { it.date.toEpochDays() } + t.average.map { it.date.toEpochDays() } }
    val first = days.minOrNull() ?: return
    val last = days.maxOrNull() ?: return
    val highest = drawn.maxOf { (_, t) -> maxOf(t.polls.maxOfOrNull { it.share.tenths } ?: 0, t.average.maxOfOrNull { it.share.tenths } ?: 0) }
    val top = ((highest / 100) + 1) * 100
    val ticks = (0..top step 100).toList()
    val tickWords = ticks.map { stringResource(Res.string.elections_cmp_trend_axis, it / 10) }
    // Where each point lands, kept between drawings for the touches.
    val placed = remember { mutableListOf<Triple<ComparisonCandidate, TrendPoll, Offset>>() }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT * fontScale.coerceAtLeast(1f))
            .semantics { contentDescription = description }
            .pointerInput(drawn) {
                detectTapGestures { tap ->
                    val near = placed.minByOrNull { (it.third - tap).getDistance() } ?: return@detectTapGestures
                    if ((near.third - tap).getDistance() <= TOUCH_RADIUS.toPx()) onSelect(near.first, near.second)
                }
            },
    ) {
        val axis = tickWords.map { measurer.measure(it, axisStyle) }
        val left = (axis.maxOfOrNull { it.size.width } ?: 0) + 6.dp.toPx()
        val nameWidth = NAME_WIDTH.toPx()
        val right = size.width - nameWidth - 12.dp.toPx()
        val dates = listOf(first, last).distinct().map { day -> day to measurer.measure(CivilDate.fromEpochDays(day).toFrenchShort(), axisStyle) }
        val dateHeight = dates.maxOf { it.second.size.height }
        val bottom = size.height - dateHeight - 6.dp.toPx()
        val topY = 8.dp.toPx()
        fun x(day: Long): Float = if (last == first) (left + right) / 2 else left + (right - left) * (day - first) / (last - first).toFloat()
        fun y(tenths: Int): Float = bottom - (bottom - topY) * tenths / top.toFloat()
        // Recessive grid, one line every 10 %, its value on the left.
        ticks.forEachIndexed { index, tick ->
            drawLine(palette.border, Offset(left, y(tick)), Offset(right, y(tick)), strokeWidth = 1.dp.toPx())
            val text = axis[index]
            drawText(text, topLeft = Offset(0f, (y(tick) - text.size.height / 2f).coerceIn(0f, (size.height - text.size.height).coerceAtLeast(0f))))
        }
        // The first and the last day of the period shown, under the axis.
        dates.forEach { (day, text) ->
            val tx = (x(day) - text.size.width / 2f).coerceIn(0f, (size.width - text.size.width).coerceAtLeast(0f))
            drawText(text, topLeft = Offset(tx, bottom + 4.dp.toPx()))
        }
        placed.clear()
        val ends = mutableListOf<Pair<Offset, Int>>()
        drawn.forEachIndexed { index, (candidate, trend) ->
            val look = looks[index]
            if (trend.average.size > 1) {
                val path = Path()
                trend.average.forEachIndexed { i, point ->
                    val px = x(point.date.toEpochDays())
                    val py = y(point.share.tenths)
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(path, look.colour, style = Stroke(width = 2.dp.toPx()))
            }
            trend.polls.forEach { point ->
                val centre = Offset(x(point.date.toEpochDays()), y(point.share.tenths))
                drawMarker(look.marker, centre, look.colour, ring = palette.cardSurface, radius = 4.dp.toPx(), ringWidth = 1.5.dp.toPx())
                placed += Triple(candidate, point, centre)
            }
            val end = trend.average.lastOrNull()?.let { Offset(x(it.date.toEpochDays()), y(it.share.tenths)) }
                ?: trend.polls.lastOrNull()?.let { Offset(x(it.date.toEpochDays()), y(it.share.tenths)) }
                ?: return@forEachIndexed
            ends += end to index
        }
        // The names at the end of the lines, moved apart so that they never cover each other, kept inside the drawing.
        val nameX = right + 12.dp.toPx()
        var below = 0f
        ends.sortedBy { it.first.y }.forEach { (end, index) ->
            val name = measurer.measure(
                drawn[index].first.name.withoutExample(),
                labelStyle,
                constraints = Constraints(maxWidth = nameWidth.toInt().coerceAtLeast(1)),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val height = name.size.height.toFloat()
            val nameTop = maxOf(end.y - height / 2f, below).coerceIn(0f, (size.height - height).coerceAtLeast(0f))
            // A short stroke of the colour of the line, from its end to its name.
            drawLine(looks[index].colour, end, Offset(nameX - 3.dp.toPx(), nameTop + height / 2f), strokeWidth = 1.dp.toPx())
            drawText(name, topLeft = Offset(nameX, nameTop))
            below = nameTop + height + 2.dp.toPx()
        }
    }
}

/** The shape of a point, filled with its colour; [ring] (the colour of the card) keeps close points apart. */
private fun DrawScope.drawMarker(marker: TrendMarker, at: Offset, colour: Color, ring: Color?, radius: Float, ringWidth: Float) {
    val outer = radius + ringWidth
    when (marker) {
        TrendMarker.CIRCLE -> {
            if (ring != null) drawCircle(ring, outer, at)
            drawCircle(colour, radius, at)
        }
        TrendMarker.SQUARE -> {
            if (ring != null) drawRect(ring, Offset(at.x - outer, at.y - outer), Size(2 * outer, 2 * outer))
            drawRect(colour, Offset(at.x - radius, at.y - radius), Size(2 * radius, 2 * radius))
        }
        else -> {
            val corners = cornersOf(marker)
            if (ring != null) drawPath(polygon(at, outer, corners), ring)
            drawPath(polygon(at, radius, corners), colour)
        }
    }
}

/** The corners of a shape drawn as a polygon, for a radius of one: the same shapes as the common curve. */
private fun cornersOf(marker: TrendMarker): List<Pair<Float, Float>> = when (marker) {
    TrendMarker.TRIANGLE -> listOf(0f to -1.2f, 1.1f to 0.9f, -1.1f to 0.9f)
    TrendMarker.TRIANGLE_DOWN -> listOf(0f to 1.2f, 1.1f to -0.9f, -1.1f to -0.9f)
    TrendMarker.DIAMOND -> listOf(0f to -1.3f, 1.3f to 0f, 0f to 1.3f, -1.3f to 0f)
    TrendMarker.CROSS -> listOf(
        -0.4f to -1.2f, 0.4f to -1.2f, 0.4f to -0.4f, 1.2f to -0.4f, 1.2f to 0.4f, 0.4f to 0.4f,
        0.4f to 1.2f, -0.4f to 1.2f, -0.4f to 0.4f, -1.2f to 0.4f, -1.2f to -0.4f, -0.4f to -0.4f,
    )
    TrendMarker.STAR -> STAR_CORNERS
    TrendMarker.CIRCLE, TrendMarker.SQUARE -> emptyList()
}

/** Five points, the first one up. */
private val STAR_CORNERS: List<Pair<Float, Float>> = (0 until 10).map { i ->
    val angle = -PI / 2 + i * PI / 5
    val reach = if (i % 2 == 0) 1.35 else 0.6
    (reach * cos(angle)).toFloat() to (reach * sin(angle)).toFloat()
}

private fun polygon(at: Offset, radius: Float, corners: List<Pair<Float, Float>>): Path = Path().apply {
    corners.forEachIndexed { index, (cx, cy) ->
        val px = at.x + cx * radius
        val py = at.y + cy * radius
        if (index == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}
