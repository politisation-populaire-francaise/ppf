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
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.trend_detail_close
import org.politisationpopulairefrancaise.ui.resources.trend_empty_period
import org.politisationpopulairefrancaise.ui.resources.trend_period_1y
import org.politisationpopulairefrancaise.ui.resources.trend_period_3m
import org.politisationpopulairefrancaise.ui.resources.trend_period_6m
import org.politisationpopulairefrancaise.ui.resources.trend_period_all
import org.politisationpopulairefrancaise.ui.resources.trend_point_line
import org.politisationpopulairefrancaise.ui.resources.trend_table_date
import org.politisationpopulairefrancaise.ui.resources.trend_table_hide
import org.politisationpopulairefrancaise.ui.resources.trend_table_last
import org.politisationpopulairefrancaise.ui.resources.trend_table_more
import org.politisationpopulairefrancaise.ui.resources.trend_table_series
import org.politisationpopulairefrancaise.ui.resources.trend_table_show
import org.politisationpopulairefrancaise.ui.resources.trend_table_title
import org.politisationpopulairefrancaise.ui.resources.trend_table_value
import org.politisationpopulairefrancaise.ui.resources.trend_too_many
import org.politisationpopulairefrancaise.ui.theme.PpfPalette
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * A curve in time (owner's request of 12 November 2026: « une courbe d'évolution de popularité »), drawn with the
 * tokens of the palette and nothing else. Several named series, each one told apart by its own colour and its own
 * shape of points, and named in a legend under the curve (and at the end of its line when there is room), never by
 * its colour alone (WCAG 1.4.1). The colours never cycle and never include red; a computed line (an average) is
 * always in the brand colour, the same for every candidate. Every point can be touched to open its detail; the
 * table of the values follows, right under the curve, ten rows at a time (WCAG 1.1.1). The vertical axis always
 * starts at zero, so that a small move never looks large. The component orders nothing by a value: the series keep
 * the order they are given in.
 */

/** The shape of the points of a series: the second way, after its name, to tell two series apart. */
enum class TrendMarker { CIRCLE, SQUARE, TRIANGLE, DIAMOND, TRIANGLE_DOWN, CROSS, STAR }

/**
 * One value at one day. [valueText] is the value as it must be read (« 24,5 % »), [detail] the lines shown when the
 * point is touched (the institute, the mentions of a poll…).
 */
data class TrendPoint(val date: CivilDate, val value: Double, val valueText: String, val detail: List<String> = emptyList())

/**
 * One series: its [name] (written in the legend, at the end of its line when there is room, and in the table), its
 * points in any order, drawn as a line ([line]), as dots ([dots]) or both, with the shape [marker] (another free
 * shape when an earlier series has it already). A [reference] series (a computed line, such as an average: by
 * default a line without dots) is drawn in the brand colour, the same on every chart.
 */
data class TrendSeries(
    val name: String,
    val points: List<TrendPoint>,
    val line: Boolean = true,
    val dots: Boolean = true,
    val marker: TrendMarker = TrendMarker.CIRCLE,
    val reference: Boolean = line && !dots,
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
    const val LEGEND = "trend-chart-legend"
    const val TABLE = "trend-chart-table"
    const val TABLE_MORE = "trend-chart-table-more"
    const val DETAIL = "trend-chart-detail"
    const val DETAIL_CLOSE = "trend-chart-detail-close"
    const val TABLE_TOGGLE = "trend-chart-table-toggle"
    fun period(id: String) = "trend-chart-period-$id"
}

/** How many rows of the table are shown at first, and added by each touch on « Afficher 10 lignes de plus ». */
internal const val TREND_TABLE_STEP: Int = 10

/**
 * How one series is drawn: its colour ([colorIndex] in [PpfPalette.chartSeries], or null for the brand colour of a
 * reference line) and the shape of its points.
 */
internal data class TrendStyle(val colorIndex: Int?, val marker: TrendMarker) {
    fun colorOf(palette: PpfPalette): Color = colorIndex?.let { palette.chartSeries[it] } ?: palette.brand
}

/**
 * The style of every series, in their order: the first reference series in the brand colour; every other series the
 * next colour of the list, never cycled; and a shape of points that no earlier series with points has. Null when
 * there are more series than [colours]: a curve with two series of one colour would no longer be readable, the table
 * alone then gives the values.
 */
internal fun trendStyles(series: List<TrendSeries>, colours: Int): List<TrendStyle>? {
    val reference = series.indexOfFirst { it.reference }
    var next = 0
    val used = mutableSetOf<TrendMarker>()
    val styles = series.mapIndexed { index, s ->
        val colorIndex = if (index == reference) null else next++
        val marker = if (!s.dots) {
            s.marker
        } else {
            val chosen = if (s.marker !in used) s.marker else TrendMarker.entries.firstOrNull { it !in used } ?: s.marker
            used += chosen
            chosen
        }
        TrendStyle(colorIndex, marker)
    }
    return if (next > colours) null else styles
}

/**
 * The period a curve opens on: [preferred], or the next longer one that holds a value, so that a curve never opens
 * empty when it has values. The same rule for everyone.
 */
internal fun openingPeriod(series: List<TrendSeries>, today: CivilDate, preferred: TrendPeriod): TrendPeriod =
    TrendPeriod.entries.drop(preferred.ordinal)
        .firstOrNull { period -> series.any { s -> s.points.any { period.covers(it.date, today) } } }
        ?: preferred

/** The rows of the table: every point of every series, the latest first, then in the order of the series. */
internal fun trendRows(series: List<TrendSeries>): List<Pair<Int, TrendPoint>> =
    series.flatMapIndexed { index, s -> s.points.map { index to it } }
        .sortedWith(compareByDescending<Pair<Int, TrendPoint>> { it.second.date }.thenBy { it.first })

/** The touched point, and where it was touched: in the table its detail opens under its row, else under the curve. */
private data class TrendSelection(val series: Int, val point: TrendPoint, val fromTable: Boolean)

/**
 * The curve: the periods, the drawing and its legend, the detail of a point touched on the drawing, then the table
 * of the values (ten rows at a time, behind a button that shows and hides it).
 *
 * @param series the series, in the order they are given (never sorted by a value).
 * @param description what the curve shows, in one sentence, read by screen readers in the place of the drawing.
 * @param today the end of the periods.
 * @param axisLabel how a value of the vertical axis is written (« 25 % »).
 * @param initialPeriod the period the curve opens on, or the next longer one when it holds no value.
 * @param tableInitiallyShown false folds the table behind its button (a small card); the table stays one touch away,
 *   never removed, and the button shows on every curve.
 * @param onPointClick called when a point is touched, in the drawing or in the table, after its detail opens.
 * @param compact a lower drawing, for a widget of a dashboard: the periods, the legend and the table stay.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TrendChart(
    series: List<TrendSeries>,
    description: String,
    today: CivilDate,
    modifier: Modifier = Modifier,
    axisLabel: (Double) -> String = { "${it.toInt()} %" },
    initialPeriod: TrendPeriod = TrendPeriod.SIX_MONTHS,
    tableInitiallyShown: Boolean = true,
    onPointClick: ((TrendSeries, TrendPoint) -> Unit)? = null,
    compact: Boolean = false,
) {
    val palette = PpfTheme.palette
    val styles = remember(series, palette.chartSeries.size) { trendStyles(series, palette.chartSeries.size) }
    var period by rememberSaveable { mutableStateOf(openingPeriod(series, today, initialPeriod)) }
    var selected by remember(series) { mutableStateOf<TrendSelection?>(null) }
    var table by rememberSaveable { mutableStateOf(tableInitiallyShown || styles == null) }
    var rows by rememberSaveable { mutableStateOf(TREND_TABLE_STEP) }
    // The ring of a point takes the colour under it, so that two close points stay apart.
    val ring = if (LocalInsideInfoCard.current) palette.cardSurface else palette.surface1
    val shown = series.map { s -> s.copy(points = s.points.filter { period.covers(it.date, today) }.sortedBy { it.date }) }
    val select: (TrendSelection) -> Unit = { choice ->
        val same = selected == choice
        // Touched again, the open detail closes.
        selected = if (same) null else choice
        if (!same) onPointClick?.invoke(series[choice.series], choice.point)
    }

    Column(modifier.fillMaxWidth()) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
            TrendPeriod.entries.forEach { choice ->
                PpfSelectableChip(
                    label = stringResource(choice.label),
                    selected = period == choice,
                    onClick = {
                        period = choice
                        // The detail and the rows shown belong to the period left: a point may no longer be in it.
                        selected = null
                        rows = TREND_TABLE_STEP
                    },
                    modifier = Modifier.testTag(TrendChartTags.period(choice.id)),
                )
            }
        }
        if (shown.all { it.points.isEmpty() }) {
            Text(stringResource(Res.string.trend_empty_period), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.padding(vertical = 8.dp))
            return@Column
        }
        if (styles != null) {
            TrendCanvas(shown, styles, ring, axisLabel, compact, description) { index, point -> select(TrendSelection(index, point, fromTable = false)) }
            TrendLegend(shown, styles, ring)
        } else {
            Text(
                stringResource(Res.string.trend_too_many, palette.chartSeries.size),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
        selected?.takeIf { !it.fromTable }?.let { choice ->
            SelectedPoint(series.getOrNull(choice.series)?.name.orEmpty(), choice.point, onClose = { selected = null }, modifier = Modifier.padding(bottom = 8.dp))
        }
        PpfTextButton(
            onClick = { table = !table },
            text = stringResource(if (table) Res.string.trend_table_hide else Res.string.trend_table_show),
            modifier = Modifier.testTag(TrendChartTags.TABLE_TOGGLE),
        )
        if (table) {
            TrendTable(
                series = shown,
                limit = rows,
                selected = selected,
                onSelect = { index, point -> select(TrendSelection(index, point, fromTable = true)) },
                onClose = { selected = null },
                onMore = { rows += TREND_TABLE_STEP },
            )
        }
    }
}

private val TrendPeriod.label get() = when (this) {
    TrendPeriod.THREE_MONTHS -> Res.string.trend_period_3m
    TrendPeriod.SIX_MONTHS -> Res.string.trend_period_6m
    TrendPeriod.ONE_YEAR -> Res.string.trend_period_1y
    TrendPeriod.ALL -> Res.string.trend_period_all
}

/** The heights of the drawing at the normal size of text; they grow with an enlarged text, up to [MAX_HEIGHT_SCALE]. */
private val CHART_HEIGHT = 220.dp
private val COMPACT_HEIGHT = 160.dp
private const val MAX_HEIGHT_SCALE = 1.6f

/** The column of the names at the end of the lines, and the narrowest drawing that still leaves room for it. */
private val NAME_COLUMN = 104.dp
private val MIN_PLOT_WITH_NAMES = 220.dp

/**
 * The drawing itself. Its semantics are the [description]: the values are read in the table that follows. The margin
 * on the left is the widest value of the axis, measured, so that an enlarged text never leaves the card; the names
 * are written at the end of the lines only when each holds on one line and the drawing keeps room for them (the
 * legend under the curve always says them in full).
 */
@Composable
private fun TrendCanvas(
    series: List<TrendSeries>,
    styles: List<TrendStyle>,
    ring: Color,
    axisLabel: (Double) -> String,
    compact: Boolean,
    description: String,
    onSelect: (Int, TrendPoint) -> Unit,
) {
    val palette = PpfTheme.palette
    val measurer = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelMedium
    val colors = styles.map { it.colorOf(palette) }
    val all = series.flatMap { it.points }
    val firstDay = all.minOf { it.date.toEpochDays() }
    val lastDay = all.maxOf { it.date.toEpochDays() }
    val span = max(1L, lastDay - firstDay)
    val top = niceTop(all.maxOf { it.value })
    val height = (if (compact) COMPACT_HEIGHT else CHART_HEIGHT) * LocalDensity.current.fontScale.coerceIn(1f, MAX_HEIGHT_SCALE)
    val currentOnSelect by rememberUpdatedState(onSelect)
    // Where each point lands, kept between drawings for the touches.
    val placed = remember(series) { mutableListOf<Triple<Int, TrendPoint, Offset>>() }

    Canvas(
        Modifier
            .fillMaxWidth()
            .height(height)
            .padding(vertical = 8.dp)
            .testTag(TrendChartTags.CHART)
            .semantics { contentDescription = description }
            .pointerInput(series) {
                detectTapGestures { tap ->
                    val near = placed.minByOrNull { (it.third - tap).getDistance() } ?: return@detectTapGestures
                    if ((near.third - tap).getDistance() <= 24.dp.toPx()) currentOnSelect(near.first, near.second)
                }
            },
    ) {
        val gap = 6.dp.toPx()
        // Measured first: the values of the three rules (zero, half, top), the first and the last day, the names.
        val rules = listOf(0.0, top / 2, top)
        val ruleTexts = rules.map { measurer.measure(axisLabel(it), small.copy(color = palette.inkSubtle)) }
        val dayTexts = listOf(firstDay, lastDay).distinct().map { day -> day to measurer.measure(CivilDate.fromEpochDays(day).toFrenchShort(), small.copy(color = palette.inkSubtle)) }
        val names = series.withIndex().filter { it.value.points.isNotEmpty() }.map { (index, s) -> index to measurer.measure(s.name, small.copy(color = palette.ink)) }
        val left = ruleTexts.maxOf { it.size.width } + gap
        val nameColumn = NAME_COLUMN.toPx()
        val namesShown = names.all { it.second.size.width <= nameColumn - gap } && size.width - left - nameColumn >= MIN_PLOT_WITH_NAMES.toPx()
        val right = if (namesShown) nameColumn else gap
        val bottomRoom = (dayTexts.maxOfOrNull { it.second.size.height } ?: 0) + 4.dp.toPx()
        val plot = Rect(left, 8.dp.toPx(), size.width - right, size.height - bottomRoom)
        fun x(day: Long) = plot.left + plot.width * (day - firstDay) / span
        fun y(value: Double) = plot.bottom - plot.height * (value / top).toFloat()

        rules.zip(ruleTexts).forEach { (value, text) ->
            val ry = y(value)
            drawLine(palette.border, Offset(plot.left, ry), Offset(plot.right, ry), strokeWidth = 1.dp.toPx())
            drawText(text, topLeft = Offset((plot.left - text.size.width - gap / 2).coerceAtLeast(0f), (ry - text.size.height / 2f).coerceAtLeast(0f)))
        }
        dayTexts.forEach { (day, text) ->
            val tx = (x(day) - text.size.width / 2f).coerceAtMost(size.width - text.size.width).coerceAtLeast(0f)
            drawText(text, topLeft = Offset(tx, plot.bottom + 4.dp.toPx()))
        }

        placed.clear()
        val ends = mutableListOf<Pair<Float, TextLayoutResult>>()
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
            if (s.dots) offsets.forEach { drawMarker(styles[index].marker, it, color, ring, 5.dp.toPx()) }
            s.points.zip(offsets).forEach { (point, at) -> placed += Triple(index, point, at) }
            names.firstOrNull { it.first == index }?.let { ends += offsets.last().y to it.second }
        }
        // The names at the end of the lines, each moved down by the height of the one above it when they would meet.
        if (namesShown) {
            var previousBottom = Float.NEGATIVE_INFINITY
            ends.sortedBy { it.first }.forEach { (endY, layout) ->
                val nameTop = max(endY - layout.size.height / 2f, previousBottom + 4.dp.toPx())
                    .coerceAtMost(size.height - layout.size.height)
                    .coerceAtLeast(0f)
                drawText(layout, topLeft = Offset(plot.right + gap, nameTop))
                previousBottom = nameTop + layout.size.height
            }
        }
    }
}

/**
 * The legend under the curve: for each series drawn, its shape and its colour, then its name in full, never cut.
 * Screen readers skip it: the table that follows names every value with its series.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TrendLegend(series: List<TrendSeries>, styles: List<TrendStyle>, ring: Color) {
    val palette = PpfTheme.palette
    FlowRow(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).testTag(TrendChartTags.LEGEND).clearAndSetSemantics { },
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        series.forEachIndexed { index, s ->
            if (s.points.isNotEmpty()) {
                val color = styles[index].colorOf(palette)
                val marker = styles[index].marker
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.width(22.dp).height(14.dp)) {
                        val centre = Offset(size.width / 2, size.height / 2)
                        if (s.line) drawLine(color, Offset(0f, centre.y), Offset(size.width, centre.y), strokeWidth = 2.5.dp.toPx())
                        if (s.dots) drawMarker(marker, centre, color, ring, 5.dp.toPx())
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(s.name, style = MaterialTheme.typography.bodySmall, color = palette.ink)
                }
            }
        }
    }
}

/** The shape of a point, filled with its colour, ringed with the colour under it so that close points stay apart. */
private fun DrawScope.drawMarker(marker: TrendMarker, at: Offset, color: Color, ring: Color, radius: Float) {
    val outline = radius + 1.5f
    when (marker) {
        TrendMarker.CIRCLE -> {
            drawCircle(ring, outline, at)
            drawCircle(color, radius, at)
        }
        TrendMarker.SQUARE -> {
            drawRect(ring, Offset(at.x - outline, at.y - outline), Size(2 * outline, 2 * outline))
            drawRect(color, Offset(at.x - radius, at.y - radius), Size(2 * radius, 2 * radius))
        }
        else -> {
            val corners = cornersOf(marker)
            drawPath(polygon(at, outline, corners), ring)
            drawPath(polygon(at, radius, corners), color)
        }
    }
}

/** The corners of a shape drawn as a polygon, for a radius of one. */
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

/**
 * A rounded top for the vertical axis: 10, 20, 30, 40, 50, 60, 80, 100 above the highest value, never below 10.
 * Its half, the middle rule, is always a whole number (never 12,5 written « 12 % »).
 */
internal fun niceTop(highest: Double): Double {
    val steps = listOf(10.0, 20.0, 30.0, 40.0, 50.0, 60.0, 80.0, 100.0)
    return steps.firstOrNull { it >= highest } ?: (kotlin.math.ceil(highest / 10.0) * 10.0)
}

/**
 * The detail of the touched point: its series, its day, its value, then its own lines, with a button that closes it.
 * Screen readers hear it when it opens or changes (a polite live region).
 */
@Composable
private fun SelectedPoint(series: String, point: TrendPoint, onClose: () -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Inset(modifier.fillMaxWidth().testTag(TrendChartTags.DETAIL).semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.trend_point_line, series, point.date.toFrench(), point.valueText),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            PpfIconButton(
                icon = Lucide.X,
                contentDescription = stringResource(Res.string.trend_detail_close),
                onClick = onClose,
                modifier = Modifier.testTag(TrendChartTags.DETAIL_CLOSE),
            )
        }
        point.detail.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
}

/**
 * The table of the values, right under the curve: the points of the period, the latest first, [limit] rows shown
 * and a button for ten more. Each row can be touched: its detail opens right under it.
 */
@Composable
private fun TrendTable(
    series: List<TrendSeries>,
    limit: Int,
    selected: TrendSelection?,
    onSelect: (Int, TrendPoint) -> Unit,
    onClose: () -> Unit,
    onMore: () -> Unit,
) {
    val palette = PpfTheme.palette
    val rows = trendRows(series)
    Column(Modifier.fillMaxWidth().testTag(TrendChartTags.TABLE)) {
        Text(stringResource(Res.string.trend_table_title), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.semantics { heading() })
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(stringResource(Res.string.trend_table_date), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.trend_table_series), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.weight(1.6f))
            Text(stringResource(Res.string.trend_table_value), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
        }
        rows.take(limit).forEach { (index, point) ->
            HorizontalDivider(color = palette.border)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onSelect(index, point) }
                    .heightIn(min = PpfTheme.dimens.touchTarget)
                    .padding(vertical = 6.dp)
                    .semantics(mergeDescendants = true) { },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(point.date.toFrenchShort(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Text(series[index].name, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.6f))
                Text(point.valueText, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(0.8f))
            }
            if (selected != null && selected.fromTable && selected.series == index && selected.point == point) {
                SelectedPoint(series[index].name, point, onClose = onClose, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
        val left = rows.size - limit
        if (left > 0) {
            val more = min(TREND_TABLE_STEP, left)
            PpfTextButton(
                onClick = onMore,
                text = if (more == 1) stringResource(Res.string.trend_table_last) else stringResource(Res.string.trend_table_more, more),
                modifier = Modifier.testTag(TrendChartTags.TABLE_MORE),
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}
