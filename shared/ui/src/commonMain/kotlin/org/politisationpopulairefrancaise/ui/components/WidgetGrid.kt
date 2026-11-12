package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.math.ceil

/*
 * A dashboard made of widgets: a grid of cards of the same kind, one column on phones, two on tablets, three on
 * computers. Every widget is a tinted card ([InfoCard]) with a title, a few lines, and a way to see the whole; an empty widget
 * stays in its place and says why it is empty. The order is the caller's and never changes with the data.
 */

/** How many columns of widgets a window of this width class holds. */
fun widgetColumns(width: WindowWidthClass): Int = when (width) {
    WindowWidthClass.COMPACT -> 1
    WindowWidthClass.MEDIUM -> 2
    WindowWidthClass.EXPANDED -> 3
}

/** Collects the widgets of a [WidgetGrid], in their order. */
class WidgetGridScope internal constructor() {
    internal val items = mutableListOf<WidgetGridItem>()

    /**
     * Adds a widget. [span] is the number of columns it takes when the grid has room (never more than the grid
     * has); on one column every widget takes the whole width.
     */
    fun widget(span: Int = 1, content: @Composable (Modifier) -> Unit) {
        items += WidgetGridItem(span.coerceAtLeast(1), content)
    }
}

internal class WidgetGridItem(val span: Int, val content: @Composable (Modifier) -> Unit)

/**
 * Packs items into rows of [columns] cells, in their order: an item that does not fit in what is left of a row
 * starts the next one. A span larger than the grid is cut to the grid.
 */
internal fun <T> packWidgetRows(items: List<T>, columns: Int, spanOf: (T) -> Int): List<List<T>> {
    val width = columns.coerceAtLeast(1)
    val rows = mutableListOf<MutableList<T>>()
    var used = width
    items.forEach { item ->
        val span = spanOf(item).coerceIn(1, width)
        if (used + span > width) {
            rows += mutableListOf<T>()
            used = 0
        }
        rows.last() += item
        used += span
    }
    return rows
}

/**
 * The grid: [columns] columns of equal width ([widgetColumns]), the widgets of a row at the same height. It is
 * not lazy: a dashboard holds a handful of cards.
 */
@Composable
fun WidgetGrid(columns: Int, modifier: Modifier = Modifier, spacing: Dp = 12.dp, content: WidgetGridScope.() -> Unit) {
    val items = WidgetGridScope().apply(content).items
    if (columns <= 1) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(spacing)) {
            items.forEach { it.content(Modifier.fillMaxWidth()) }
        }
        return
    }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val cell = (maxWidth - spacing * (columns - 1)) / columns
        Column(verticalArrangement = Arrangement.spacedBy(spacing)) {
            packWidgetRows(items, columns) { it.span }.forEach { row ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(spacing)) {
                    row.forEach { item ->
                        val span = item.span.coerceIn(1, columns)
                        item.content(Modifier.width(cell * span + spacing * (span - 1)).fillMaxHeight())
                    }
                }
            }
        }
    }
}

/**
 * One widget: a title (a heading for screen readers), then its content, three lines at most by convention
 * ([WidgetLine]), then « Voir tout ». When [emptyReason] is given it replaces the content: the widget stays in
 * its place and says in words why it has nothing to show.
 */
@Composable
fun WidgetCard(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    emptyReason: String? = null,
    seeAll: String? = null,
    /** What screen readers say for « Voir tout » (« Voir tout : Programme »). */
    seeAllDescription: String? = null,
    onSeeAll: (() -> Unit)? = null,
    seeAllTag: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val palette = PpfTheme.palette
    InfoCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.inkMuted, modifier = Modifier.weight(1f).semantics { heading() })
        }
        Spacer(Modifier.height(10.dp))
        if (emptyReason != null) {
            Text(emptyReason, style = MaterialTheme.typography.bodyMedium, color = palette.inkSubtle)
        } else {
            content()
        }
        if (seeAll != null && onSeeAll != null) {
            // In a row of the grid every card takes the height of the highest: « Voir tout » then sits at the bottom of
            // each, at the same height from one card to the next (the space takes nothing when the card is free).
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier
                    .align(Alignment.End)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClick = onSeeAll)
                    .heightIn(min = PpfTheme.dimens.touchTarget)
                    .padding(start = 8.dp)
                    .then(if (seeAllTag != null) Modifier.testTag(seeAllTag) else Modifier)
                    .semantics { if (seeAllDescription != null) contentDescription = seeAllDescription },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(seeAll, style = MaterialTheme.typography.labelLarge, color = palette.brand)
                Spacer(Modifier.width(2.dp))
                Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/**
 * One line of a widget: an optional small [label] above, then the text, cut after [maxLines] lines (the whole is
 * one touch away, behind « Voir tout »; give `Int.MAX_VALUE` for a text that must never be cut, such as numbers
 * whose last one would vanish). With an enlarged text the lines grow in number with it ([widgetLineCount]), so that
 * an enlarged text never shows less than the normal one. [supporting] is a quieter second part (a status, a date).
 * Screen readers read the line as one: « label, text, supporting ».
 */
@Composable
fun WidgetLine(
    text: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    supporting: String? = null,
    maxLines: Int = 2,
) {
    val palette = PpfTheme.palette
    val fontScale = LocalDensity.current.fontScale
    Column(modifier.fillMaxWidth().padding(vertical = 3.dp).semantics(mergeDescendants = true) { }) {
        if (label != null) Text(label, style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.ink, maxLines = widgetLineCount(maxLines, fontScale), overflow = TextOverflow.Ellipsis)
        if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, maxLines = widgetLineCount(2, fontScale), overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The lines a text of a widget may take: [maxLines] at the normal size, as many more as the text is enlarged
 * (an enlarged text holds fewer words per line), never fewer. `Int.MAX_VALUE` stays without a limit.
 */
internal fun widgetLineCount(maxLines: Int, fontScale: Float): Int =
    if (maxLines == Int.MAX_VALUE) maxLines else ceil(maxLines * fontScale.coerceAtLeast(1f)).toInt().coerceAtLeast(maxLines)
