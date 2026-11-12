package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * A vertical timeline, the latest first: points on a rail, grouped by year under a header that opens and closes
 * (« 2019 : 4 faits »), the latest years open and the others folded, with filter chips above. The kind of each
 * point is given by a pictogram and a word, never by a colour alone (WCAG 1.4.1): every node has the same colour.
 */

/** The points of one year, in the order they were given. */
data class TimelineYear<T>(val year: Int, val items: List<T>, val openByDefault: Boolean)

/**
 * Groups [items] by year, the latest year first; inside a year the order of [items] is kept (give them the
 * latest first). The [openYears] latest years that have points start open, the others folded.
 */
fun <T> groupTimelineByYear(items: List<T>, openYears: Int = 2, yearOf: (T) -> Int): List<TimelineYear<T>> =
    items.groupBy(yearOf).entries.sortedByDescending { it.key }
        .mapIndexed { index, (year, list) -> TimelineYear(year, list, openByDefault = index < openYears) }

/** Which years the reader opened or folded; the others keep their default. */
@Stable
class TimelineYearsState {
    private val chosen = mutableStateMapOf<Int, Boolean>()

    fun isOpen(year: TimelineYear<*>): Boolean = chosen[year.year] ?: year.openByDefault

    fun toggle(year: TimelineYear<*>) {
        chosen[year.year] = !isOpen(year)
    }
}

@Composable
fun rememberTimelineYearsState(vararg keys: Any?): TimelineYearsState = remember(*keys) { TimelineYearsState() }

/** One filter of a timeline: its key, its word and its pictogram (the same one as on the points). */
data class TimelineFilter<K>(val key: K, val label: String, val icon: ImageVector)

/** The filter chips: « Tout », then one chip per family; choosing the chosen one goes back to « Tout ». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <K> TimelineFilters(
    filters: List<TimelineFilter<K>>,
    selected: K?,
    allLabel: String,
    onSelect: (K?) -> Unit,
    modifier: Modifier = Modifier,
    tagFor: ((K?) -> String)? = null,
) {
    FlowRow(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        PpfSelectableChip(allLabel, selected == null, onClick = { onSelect(null) }, modifier = if (tagFor != null) Modifier.testTag(tagFor(null)) else Modifier)
        filters.forEach { filter ->
            val active = selected == filter.key
            PpfSelectableChip(
                label = filter.label,
                selected = active,
                onClick = { onSelect(if (active) null else filter.key) },
                // Chosen, the chip shows the check mark in the place of its pictogram: the choice is never told by a
                // tint alone (WCAG 1.4.1), and the word of the family stays.
                leadingIcon = if (active) null else filter.icon,
                modifier = if (tagFor != null) Modifier.testTag(tagFor(filter.key)) else Modifier,
            )
        }
    }
}

/**
 * The header of a year: its [label] (« 2019 : 4 faits »), a heading for screen readers and a button that opens
 * or folds the year. [stateLabel] says « ouvert » or « replié ».
 */
@Composable
fun TimelineYearHeader(label: String, open: Boolean, stateLabel: String, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Row(
        modifier
            .fillMaxWidth()
            .background(palette.surface1)
            .clickable(role = Role.Button, onClick = onToggle)
            .heightIn(min = PpfTheme.dimens.touchTarget)
            .padding(vertical = 4.dp)
            .semantics {
                heading()
                stateDescription = stateLabel
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleSmall, color = palette.brand, modifier = Modifier.weight(1f))
        Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp))
    }
}

/**
 * One point of the timeline: its pictogram in a node on the rail, then its [kind] in a word and its [date], then
 * the content. [last] ends the rail under the node (the last point of a list).
 */
@Composable
fun TimelinePoint(
    icon: ImageVector,
    kind: String,
    date: String,
    modifier: Modifier = Modifier,
    last: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = PpfTheme.palette
    // On a card (the small timeline of a widget) the page colour of the rule would vanish: the marked rule then.
    val rail = if (LocalInsideInfoCard.current) palette.borderStrong else palette.border
    // The rail is drawn behind the row, from under the node to the bottom: no intrinsic measurement is asked of
    // the content, which may then hold anything (a text in Markdown, a table).
    Row(
        modifier.fillMaxWidth().drawBehind {
            if (!last) {
                val x = NODE.toPx() / 2
                drawLine(rail, Offset(x, NODE.toPx()), Offset(x, size.height), strokeWidth = 2.dp.toPx())
            }
        },
    ) {
        Box(
            Modifier.size(NODE).background(palette.surface2, CircleShape).border(1.dp, palette.borderStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = palette.brand, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f).padding(top = 5.dp, bottom = if (last) 4.dp else 16.dp)) {
            Text("$kind · $date", style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
            Spacer(Modifier.height(2.dp))
            content()
        }
    }
}

private val NODE = 30.dp

/**
 * The years of a timeline in a lazy list: each year under its sticky header, its points shown while it is open.
 * [headerLabel] gives « 2019 : 4 faits »; [point] draws one point (with [TimelinePoint]) and is told whether it
 * is the last of its year.
 */
@OptIn(ExperimentalFoundationApi::class)
fun <T> LazyListScope.timelineYears(
    years: List<TimelineYear<T>>,
    state: TimelineYearsState,
    headerLabel: @Composable (TimelineYear<T>) -> String,
    openLabel: @Composable () -> String,
    foldedLabel: @Composable () -> String,
    key: (T) -> Any,
    headerTag: ((Int) -> String)? = null,
    point: @Composable (item: T, last: Boolean) -> Unit,
) {
    years.forEach { year ->
        stickyHeader(key = "timeline-year-${year.year}", contentType = "timeline-year") {
            val open = state.isOpen(year)
            TimelineYearHeader(
                label = headerLabel(year),
                open = open,
                stateLabel = if (open) openLabel() else foldedLabel(),
                onToggle = { state.toggle(year) },
                modifier = if (headerTag != null) Modifier.testTag(headerTag(year.year)) else Modifier,
            )
        }
        if (state.isOpen(year)) {
            items(count = year.items.size, key = { index -> key(year.items[index]) }, contentType = { "timeline-point" }) { index ->
                point(year.items[index], index == year.items.lastIndex)
            }
        }
    }
}
