package org.politisationpopulairefrancaise.ui.components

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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.trend_empty_period
import org.politisationpopulairefrancaise.ui.resources.trend_period_1y
import org.politisationpopulairefrancaise.ui.resources.trend_period_3m
import org.politisationpopulairefrancaise.ui.resources.trend_period_6m
import org.politisationpopulairefrancaise.ui.resources.trend_period_all
import org.politisationpopulairefrancaise.ui.resources.trend_point_line
import org.politisationpopulairefrancaise.ui.resources.trend_table_date
import org.politisationpopulairefrancaise.ui.resources.trend_table_hide
import org.politisationpopulairefrancaise.ui.resources.trend_table_series
import org.politisationpopulairefrancaise.ui.resources.trend_table_show
import org.politisationpopulairefrancaise.ui.resources.trend_table_title
import org.politisationpopulairefrancaise.ui.resources.trend_table_value
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.math.abs
import kotlin.math.max

/*
 * A curve in time (owner's request of 12 November 2026: « une courbe d'évolution de popularité »), drawn with the
 * tokens of the palette and nothing else. Several named series, each one told apart by its name at the end of its
 * line and by the shape of its points, never by its colour alone (WCAG 1.4.1). Every point can be touched to open
 * its detail; the table of the values follows, right under the curve, for every reader (WCAG 1.1.1). The vertical
 * axis always starts at zero, so that a small move never looks large. The component orders nothing by a value: the
 * series keep the order they are given in.
 */

/** The shape of the points of a series: the second way, after its name, to tell two series apart. */
enum class TrendMarker { CIRCLE, SQUARE, TRIANGLE, DIAMOND }

/**
 * One value at one day. [valueText] is the value as it must be read (« 24,5 % »), [detail] the lines shown when the
 * point is touched (the institute, the mentions of a poll…).
 */
data class TrendPoint(val date: CivilDate, val value: Double, val valueText: String, val detail: List<String> = emptyList())

/**
 * One series: its [name] (written at the end of its line and in the table), its points in any order, drawn as a line
 * ([line]), as dots ([dots]) or both, with the shape [marker].
 */
data class TrendSeries(
    val name: String,
    val points: List<TrendPoint>,
    val line: Boolean = true,
    val dots: Boolean = true,
    val marker: TrendMarker = TrendMarker.CIRCLE,
)

/** The periods offered above every curve, the same everywhere. */
enum class TrendPeriod(val id: String, val days: Int?) {
    THREE_MONTHS("3-mois", 91),
    SIX_MONTHS("6-mois", 183),
    ONE_YEAR("1-an", 366),
    ALL("tout", null),
    ;

    fun covers(date: CivilDate, today: CivilDate): Boolean = days == null || today.toEpochDays() - date.toEpochDays() < days
}

object TrendChartTags {
    const val CHART = "trend-chart"
    const val TABLE = "trend-chart-table"
    const val DETAIL = "trend-chart-detail"
    const val TABLE_TOGGLE = "trend-chart-table-toggle"
    fun period(id: String) = "trend-chart-period-$id"
}

/**
 * The curve: the periods, the drawing, the detail of the touched point, then the table of the values.
 *
 * @param series the series, in the order they are given (never sorted by a value).
 * @param description what the curve shows, in one sentence, read by screen readers in the place of the drawing.
 * @param today the end of the periods.
 * @param axisLabel how a value of the vertical axis is written (« 25 % »).
 * @param onPointClick called when a point is touched, in the drawing or in the table, after its detail opens.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrendChart(
    series: List<TrendSeries>,
    description: String,
    today: CivilDate,
    modifier: Modifier = Modifier,
    axisLabel: (Double) -> String = { "${it.toInt()} %" },
    initialPeriod: TrendPeriod = TrendPeriod.ALL,
    /** False folds the table behind a button (a small card); the table stays one touch away, never removed. */
    tableInitiallyShown: Boolean = true,
    onPointClick: ((TrendSeries, TrendPoint) -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    var period by rememberSaveable { mutableStateOf(initialPeriod) }
    var selected by remember(series) { mutableStateOf<Pair<Int, TrendPoint>?>(null) }
    var table by rememberSaveable { mutableStateOf(tableInitiallyShown) }
    val shown = series.map { s -> s.copy(points = s.points.filter { period.covers(it.date, today) }.sortedBy { it.date }) }
    val select: (Int, TrendPoint) -> Unit = { index, point ->
        selected = index to point
        onPointClick?.invoke(series[index], point)
    }

    Column(modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            TrendPeriod.entries.forEach { choice ->
                PpfSelectableChip(
                    label = stringResource(choice.label),
                    selected = period == choice,
                    onClick = { period = choice },
                    modifier = Modifier.testTag(TrendChartTags.period(choice.id)),
                )
            }
        }
        if (shown.all { it.points.isEmpty() }) {
            Text(stringResource(Res.string.trend_empty_period), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.padding(vertical = 8.dp))
            return@Column
        }
        TrendCanvas(shown, axisLabel, onSelect = select, description = description)
        selected?.let { (index, point) -> SelectedPoint(series.getOrNull(index)?.name.orEmpty(), point) }
        if (!tableInitiallyShown) {
            PpfTextButton(onClick = { table = !table }, text = stringResource(if (table) Res.string.trend_table_hide else Res.string.trend_table_show), modifier = Modifier.testTag(TrendChartTags.TABLE_TOGGLE))
        }
        if (table) TrendTable(shown, onSelect = select)
    }
}

private val TrendPeriod.label get() = when (this) {
    TrendPeriod.THREE_MONTHS -> Res.string.trend_period_3m
    TrendPeriod.SIX_MONTHS -> Res.string.trend_period_6m
    TrendPeriod.ONE_YEAR -> Res.string.trend_period_1y
    TrendPeriod.ALL -> Res.string.trend_period_all
}

/** The drawing itself. Its semantics are the [description]: the values are read in the table that follows. */
@Composable
private fun TrendCanvas(series: List<TrendSeries>, axisLabel: (Double) -> String, onSelect: (Int, TrendPoint) -> Unit, description: String) {
    val palette = PpfTheme.palette
    val measurer = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelMedium
    val colors = series.indices.map { palette.chart[it % palette.chart.size] }
    val all = series.flatMap { it.points }
    val firstDay = all.minOf { it.date.toEpochDays() }
    val lastDay = all.maxOf { it.date.toEpochDays() }
    val span = max(1L, lastDay - firstDay)
    val top = niceTop(all.maxOf { it.value })
    // Where each point lands, kept between drawings for the touches.
    val placed = remember(series) { mutableListOf<Triple<Int, TrendPoint, Offset>>() }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(220.dp)
            .padding(vertical = 8.dp)
            .testTag(TrendChartTags.CHART)
            .semantics { contentDescription = description }
            .pointerInput(series) {
                detectTapGestures { tap ->
                    val near = placed.minByOrNull { (it.third - tap).getDistance() } ?: return@detectTapGestures
                    if ((near.third - tap).getDistance() <= 24.dp.toPx()) onSelect(near.first, near.second)
                }
            },
    ) {
        val left = 40.dp.toPx()
        val right = 104.dp.toPx()
        val plot = Rect(left, 8.dp.toPx(), size.width - right, size.height - 20.dp.toPx())
        fun x(day: Long) = plot.left + plot.width * (day - firstDay) / span
        fun y(value: Double) = plot.bottom - plot.height * (value / top).toFloat()

        // Three rules and their values: zero, half, top.
        listOf(0.0, top / 2, top).forEach { value ->
            val ry = y(value)
            drawLine(palette.border, Offset(plot.left, ry), Offset(plot.right, ry), strokeWidth = 1.dp.toPx())
            val text = measurer.measure(axisLabel(value), small.copy(color = palette.inkSubtle))
            drawText(text, topLeft = Offset(plot.left - text.size.width - 6.dp.toPx(), ry - text.size.height / 2))
        }
        // The first and the last day under the axis.
        listOf(firstDay, lastDay).distinct().forEach { day ->
            val text = measurer.measure(CivilDate.fromEpochDays(day).toFrenchShort(), small.copy(color = palette.inkSubtle))
            val tx = (x(day) - text.size.width / 2).coerceIn(0f, size.width - text.size.width)
            drawText(text, topLeft = Offset(tx, plot.bottom + 4.dp.toPx()))
        }

        placed.clear()
        val ends = mutableListOf<Float>()
        series.forEachIndexed { index, s ->
            if (s.points.isEmpty()) return@forEachIndexed
            val color = colors[index]
            val offsets = s.points.map { Offset(x(it.date.toEpochDays()), y(it.value)) }
            if (s.line && offsets.size > 1) {
                val path = Path().apply {
                    moveTo(offsets.first().x, offsets.first().y)
                    offsets.drop(1).forEach { lineTo(it.x, it.y) }
                }
                drawPath(path, color, style = Stroke(width = 2.5.dp.toPx()))
            }
            if (s.dots) offsets.forEach { drawMarker(s.marker, it, color, palette.surface2, 5.dp.toPx()) }
            s.points.zip(offsets).forEach { (point, at) -> placed += Triple(index, point, at) }
            // The name at the end of the line, moved down when it would cover the name of another series.
            val last = offsets.last()
            var ny = last.y
            while (ends.any { abs(it - ny) < 16.dp.toPx() }) ny += 16.dp.toPx()
            ends += ny
            val name = measurer.measure(
                s.name,
                small.copy(color = palette.ink),
                constraints = Constraints(maxWidth = (right - 8.dp.toPx()).toInt()),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            drawText(name, topLeft = Offset(plot.right + 8.dp.toPx(), (ny - name.size.height / 2).coerceIn(0f, size.height - name.size.height)))
        }
    }
}

/** The shape of a point, filled with its colour, ringed with the colour of the card so that close points stay apart. */
private fun DrawScope.drawMarker(marker: TrendMarker, at: Offset, color: Color, ring: Color, radius: Float) {
    when (marker) {
        TrendMarker.CIRCLE -> {
            drawCircle(ring, radius + 1.5f, at)
            drawCircle(color, radius, at)
        }
        TrendMarker.SQUARE -> {
            drawRect(ring, Offset(at.x - radius - 1.5f, at.y - radius - 1.5f), Size(2 * radius + 3f, 2 * radius + 3f))
            drawRect(color, Offset(at.x - radius, at.y - radius), Size(2 * radius, 2 * radius))
        }
        TrendMarker.TRIANGLE -> drawPath(polygon(at, radius + 1.5f, listOf(0f to -1.2f, 1.1f to 0.9f, -1.1f to 0.9f)), ring).also {
            drawPath(polygon(at, radius, listOf(0f to -1.2f, 1.1f to 0.9f, -1.1f to 0.9f)), color)
        }
        TrendMarker.DIAMOND -> drawPath(polygon(at, radius + 1.5f, listOf(0f to -1.3f, 1.3f to 0f, 0f to 1.3f, -1.3f to 0f)), ring).also {
            drawPath(polygon(at, radius, listOf(0f to -1.3f, 1.3f to 0f, 0f to 1.3f, -1.3f to 0f)), color)
        }
    }
}

private fun polygon(at: Offset, radius: Float, corners: List<Pair<Float, Float>>): Path = Path().apply {
    corners.forEachIndexed { index, (cx, cy) ->
        val px = at.x + cx * radius
        val py = at.y + cy * radius
        if (index == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

/** A rounded top for the vertical axis: 10, 20, 25, 50, 100… above the highest value, never below 10. */
internal fun niceTop(highest: Double): Double {
    val steps = listOf(10.0, 20.0, 25.0, 30.0, 40.0, 50.0, 60.0, 75.0, 100.0)
    return steps.firstOrNull { it >= highest } ?: (kotlin.math.ceil(highest / 10.0) * 10.0)
}

/** The detail of the touched point: its series, its day, its value, then its own lines. */
@Composable
private fun SelectedPoint(series: String, point: TrendPoint) {
    val palette = PpfTheme.palette
    Inset(Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag(TrendChartTags.DETAIL)) {
        Text(stringResource(Res.string.trend_point_line, series, point.date.toFrench(), point.valueText), style = MaterialTheme.typography.titleSmall)
        point.detail.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
}

/** The table of the values, right under the curve: every point of the period, the latest first, each one touchable. */
@Composable
private fun TrendTable(series: List<TrendSeries>, onSelect: (Int, TrendPoint) -> Unit) {
    val palette = PpfTheme.palette
    val rows = series.flatMapIndexed { index, s -> s.points.map { index to it } }
        .sortedWith(compareByDescending<Pair<Int, TrendPoint>> { it.second.date }.thenBy { it.first })
    Column(Modifier.fillMaxWidth().testTag(TrendChartTags.TABLE)) {
        Text(stringResource(Res.string.trend_table_title), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted)
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(stringResource(Res.string.trend_table_date), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.trend_table_series), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.weight(1.6f))
            Text(stringResource(Res.string.trend_table_value), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
        }
        rows.forEach { (index, point) ->
            HorizontalDivider(color = palette.border)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onSelect(index, point) }
                    .heightIn(min = PpfTheme.dimens.touchTarget)
                    .padding(vertical = 6.dp)
                    .semantics(mergeDescendants = true) { },
            ) {
                Text(point.date.toFrenchShort(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text(series[index].name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.6f))
                Text(point.valueText, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}
