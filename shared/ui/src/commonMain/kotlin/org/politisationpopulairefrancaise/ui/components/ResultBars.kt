package org.politisationpopulairefrancaise.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * Electoral results as bars, always doubled by their table of figures (WCAG 1.1.1 and 1.4.1: a chart has its
 * data in text). Every bar has the same colour, the brand's: never a party's colour, never a colour that ranks.
 * The bars keep the order they are given in; the component sorts nothing.
 */

/** One bar: its [label], its share from 0 to 100, the same share in words ([value], « 27,85 % ») and an optional detail (the votes). */
data class ResultBar(val label: String, val percent: Double, val value: String, val detail: String? = null)

object ResultBarsTags {
    const val BARS = "result-bars"
    const val TABLE = "result-bars-table"
    const val TABLE_TOGGLE = "result-bars-table-toggle"
}

/**
 * The track of a share: a quiet line filled up to [percent], which grows once when it appears. On a card the empty
 * part takes the marked rule colour, so that the scale stays visible and a small share never looks like nothing.
 */
@Composable
private fun ShareTrack(percent: Double, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val fraction by animateFloatAsState(if (shown) (percent / 100.0).toFloat().coerceIn(0f, 1f) else 0f, tween(600))
    val track = if (LocalInsideInfoCard.current) palette.borderStrong else palette.border
    // Purely visual: the figure is in the text beside it.
    Box(modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(track).clearAndSetSemantics { }) {
        if (fraction > 0f) Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(palette.brand))
    }
}

/**
 * The bars, then the same figures as a table that a button shows and hides. [labelHeader], [valueHeader] and
 * [detailHeader] are the headers of the table's columns (the third only when a bar has a detail).
 */
@Composable
fun ResultBars(
    bars: List<ResultBar>,
    labelHeader: String,
    valueHeader: String,
    showTable: String,
    hideTable: String,
    modifier: Modifier = Modifier,
    caption: String? = null,
    detailHeader: String? = null,
    tableInitiallyShown: Boolean = false,
) {
    val palette = PpfTheme.palette
    var table by rememberSaveable { mutableStateOf(tableInitiallyShown) }
    Column(modifier.fillMaxWidth().testTag(ResultBarsTags.BARS)) {
        if (caption != null) {
            Text(caption, style = MaterialTheme.typography.labelLarge, color = palette.ink, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(6.dp))
        }
        bars.forEach { bar ->
            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp).semantics(mergeDescendants = true) { contentDescription = listOfNotNull(bar.label, bar.value, bar.detail).joinToString(", ") }) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(bar.label, style = MaterialTheme.typography.bodyMedium, color = palette.ink, modifier = Modifier.weight(1f))
                    Spacer(Modifier.width(12.dp))
                    Text(bar.value, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                }
                Spacer(Modifier.height(4.dp))
                ShareTrack(bar.percent)
                // The votes in words under the bar: nothing to open to see them.
                bar.detail?.let { detail ->
                    Spacer(Modifier.height(2.dp))
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                }
            }
        }
        PpfTextButton(onClick = { table = !table }, text = if (table) hideTable else showTable, modifier = Modifier.testTag(ResultBarsTags.TABLE_TOGGLE))
        AnimatedVisibility(table) {
            ResultTable(bars, labelHeader, valueHeader, detailHeader.takeIf { bars.any { it.detail != null } })
        }
    }
}

/** The table of the figures: one line per bar, the same order. */
@Composable
private fun ResultTable(bars: List<ResultBar>, labelHeader: String, valueHeader: String, detailHeader: String?) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().testTag(ResultBarsTags.TABLE)) {
        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Text(labelHeader, style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, modifier = Modifier.weight(1.4f))
            Text(valueHeader, style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            if (detailHeader != null) Text(detailHeader, style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
        }
        bars.forEach { bar ->
            HorizontalDivider(color = palette.border)
            // Read as one line: « 1er tour, 27,85 %, 9 783 058 voix ».
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).semantics(mergeDescendants = true) { }) {
                Text(bar.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
                Text(bar.value, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                if (detailHeader != null) Text(bar.detail ?: "", style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
            }
        }
    }
}

/**
 * A tile for one figure of a result (« 1er tour », « 27,85 % »): the label, the figure in large, its share as a
 * track, and a line of [detail]. Without a figure ([value] null) the tile keeps its place and [detail] says why.
 * The figure is never cut: in a narrow tile or with an enlarged text it goes on a second line.
 */
@Composable
fun ResultTile(label: String, value: String?, percent: Double?, modifier: Modifier = Modifier, detail: String? = null) {
    val palette = PpfTheme.palette
    Inset(modifier.semantics(mergeDescendants = true) { }) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
        if (value != null) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = palette.ink)
            if (percent != null) {
                Spacer(Modifier.height(6.dp))
                ShareTrack(percent)
            }
        }
        if (detail != null) {
            Spacer(Modifier.height(4.dp))
            Text(detail, style = if (value == null) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
    }
}
