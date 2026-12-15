package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
 * The grid: [columns] columns of equal width ([widgetColumns]). Each widget takes the height of its content and the
 * widgets of a row are aligned at the top (owner's remark of 12 November 2026, « trop chargé »: a card stretched to
 * the height of its neighbour left a large empty frame). The place of each widget stays the same for everyone: its
 * row and its column follow from the order alone. It is not lazy: a dashboard holds a handful of cards.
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
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing), verticalAlignment = Alignment.Top) {
                    row.forEach { item ->
                        val span = item.span.coerceIn(1, columns)
                        item.content(Modifier.width(cell * span + spacing * (span - 1)))
                    }
                }
            }
        }
    }
}

/**
 * One widget: a title (a heading for screen readers) with « Voir tout › » as a short link at its right, then its
 * content, three lines at most by convention ([WidgetLine]). The link keeps a touch target of 48 dp and never gives
 * way to the title: a long title goes to a second line. When [emptyReason] is given it replaces the content: the
 * widget stays in its place and says in words why it has nothing to show.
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
    val cardPadding = PpfTheme.dimens.cardPadding
    val link = if (seeAll != null && onSeeAll != null) seeAll to onSeeAll else null
    // The link makes the title row 48 dp high (its touch target): the top margin of the card is halved, so that the
    // title stays at about the same distance from the edge as the text from the sides.
    val contentPadding = if (link != null) {
        PaddingValues(start = cardPadding, top = cardPadding / 2, end = cardPadding, bottom = cardPadding)
    } else {
        PaddingValues(cardPadding)
    }
    InfoCard(modifier, contentPadding = contentPadding) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.inkMuted,
                modifier = Modifier.weight(1f).padding(vertical = if (link != null) 4.dp else 0.dp).semantics { heading() },
            )
            if (link != null) {
                // Measured before the title (it has no weight): the title gives way and goes to a second line.
                Row(
                    Modifier
                        .padding(start = 8.dp)
                        .clip(MaterialTheme.shapes.small)
                        .clickable(role = Role.Button, onClick = link.second)
                        .heightIn(min = PpfTheme.dimens.touchTarget)
                        .padding(start = 6.dp)
                        .then(if (seeAllTag != null) Modifier.testTag(seeAllTag) else Modifier)
                        .semantics { if (seeAllDescription != null) contentDescription = seeAllDescription },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(link.first, style = MaterialTheme.typography.labelMedium, color = palette.brand)
                    Spacer(Modifier.width(2.dp))
                    Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.brand, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(if (link != null) 2.dp else 10.dp))
        if (emptyReason != null) {
            Text(emptyReason, style = MaterialTheme.typography.bodyMedium, color = palette.inkSubtle)
        } else {
            content()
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
