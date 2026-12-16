package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The common rules of the layout of a page on large windows (owner, 16 December 2026: on the
 * desktop « bcp de choses […] restent difficilement lisible, donc trop surchargé, pas assez bien
 * présenté »). A screen takes them from here rather than writing its own widths:
 *  - text and lists never run wider than [readingWidth][org.politisationpopulairefrancaise.ui.theme.PpfDimens.readingWidth],
 *    about 75 characters a line, in a column centred in the window;
 *  - where a list of cards would stretch across a wide window, [PpfCardGrid] puts them in two or
 *    three columns;
 *  - margins and gaps come from [PpfTheme.spacing].
 * On phones nothing changes: the column is narrower than the measure.
 */

/**
 * At most the reading measure, the whole of it when there is room, and centred in the room it is
 * given: a column of a page written `Column(Modifier.readingWidth())` sits in the middle of a wide
 * window instead of against its left edge, whatever its parent aligns.
 */
@Composable
fun Modifier.readingWidth(): Modifier = centredAtMost(PpfTheme.dimens.readingWidth)

/** At most the width of a page of cards, centred the same way. */
@Composable
fun Modifier.pageWidth(): Modifier = centredAtMost(PpfTheme.dimens.pageMaxWidth)

/**
 * A band across the page (the tabs of a rubric, a header) whose content lines up with the reading
 * columns below it: centred, at most the measure and its two page margins wide.
 */
@Composable
fun Modifier.readingFrame(): Modifier = centredAtMost(PpfTheme.dimens.readingWidth + PpfTheme.spacing.pageMargin * 2)

private fun Modifier.centredAtMost(max: Dp): Modifier =
    this.fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = max).fillMaxWidth()

/**
 * A column of text or of rows, at most the reading measure, centred in the room it is given: the
 * frame of every page that is read rather than scanned (a practical sheet, a list of rows, a form).
 */
@Composable
fun PpfReadingColumn(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.readingWidth(), verticalArrangement = verticalArrangement, content = content)
    }
}

/** How many columns of cards fit in [width]: one on phones, two or three on wider windows. */
fun gridColumns(width: Dp, minCell: Dp, gap: Dp, max: Int = 3): Int {
    var columns = 1
    while (columns < max && (minCell * (columns + 1) + gap * columns) <= width) columns++
    return columns
}

/**
 * Cards in a grid of one to [maxColumns] columns, as many as the width allows with cells of at
 * least [minCellWidth]; the cards of a row are aligned at their top. Not lazy: for the short lists of a
 * home or a section (a handful to a few dozen cards), inside a scrolling page.
 */
@Composable
fun <T> PpfCardGrid(
    items: List<T>,
    modifier: Modifier = Modifier,
    maxColumns: Int = 3,
    minCellWidth: Dp = PpfTheme.dimens.gridCellMinWidth,
    gap: Dp = PpfTheme.spacing.md,
    card: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = gridColumns(maxWidth, minCellWidth, gap, maxColumns)
        Column {
            items.chunked(columns).forEachIndexed { index, row ->
                if (index > 0) Spacer(Modifier.height(gap))
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    row.forEach { item -> card(item, Modifier.weight(1f)) }
                    // A short last row keeps the width of the others' cards.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}
