package org.politisationpopulairefrancaise.ui.elections.reel

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeCellState
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeComparator
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeComparison
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeMeasure
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeThemeBlock
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.components.PpfTextTab
import org.politisationpopulairefrancaise.ui.components.PpfTextTabs
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The comparator of the programmes: the candidates ticked (two or more), every measure of their programmes theme
 * by theme. On a computer or a tablet, one column per candidate, side by side (they scroll sideways together when
 * they do not fit); on a phone, one tab per candidate. A filter by theme, a search in the measures, « Non précisé
 * dans le programme » where a programme says nothing, the source of each measure. Candidates in the alphabetical
 * order of the data, themes in their fixed order: no score, no ranking.
 */

object ProgrammeTags {
    const val RESULT = "prog-result"
    const val LIST = "prog-list"
    const val GO = "prog-go"
    const val SEARCH = "prog-search"
    const val TO_POSITIONS = "prog-to-positions"
    const val TO_PROGRAMMES = "prog-to-programmes"
    const val NOTHING = "prog-nothing"
    const val ALL_THEMES = "prog-theme-all"

    fun theme(id: String) = "prog-theme-$id"
    fun block(id: String) = "prog-block-$id"
    fun candidate(index: Int) = "prog-candidate-$index"
    fun measure(id: String) = "prog-measure-$id"
    fun state(theme: String, slug: String) = "prog-state-$theme-$slug"
}

/** Narrower than this, one tab per candidate instead of columns. */
private val COLUMNS_FROM: Dp = 600.dp

/** The narrowest readable column; below it, the columns scroll sideways at [SCROLL_COLUMN]. */
private val MIN_COLUMN: Dp = 280.dp
private val SCROLL_COLUMN: Dp = 300.dp
private val GAP: Dp = 16.dp

@Composable
internal fun ProgrammesResult(data: DeciderData, state: RealDeciderState, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val margin = PpfTheme.spacing.pageMargin
    val persons = data.selection(state.chosen)
    val comparison = remember(data, persons, state.programmeTheme, state.programmeQuery) {
        ProgrammeComparator.compare(data, persons, state.programmeTheme, state.programmeQuery)
    }
    val open = rememberOpenUrl()
    BoxWithConstraints(modifier.fillMaxSize().background(palette.surface0).testTag(ProgrammeTags.RESULT)) {
        val compact = maxWidth < COLUMNS_FROM
        val inner = maxWidth - margin * 2
        val n = persons.size.coerceAtLeast(1)
        val fits = inner >= MIN_COLUMN * n + GAP * (n - 1)
        val column = if (fits) (inner - GAP * (n - 1)) / n else SCROLL_COLUMN
        val sideways = rememberScrollState()
        val tab = state.programmeCandidate.coerceIn(0, (persons.size - 1).coerceAtLeast(0))
        val side = Modifier.padding(horizontal = margin)
        LazyColumn(Modifier.fillMaxSize().testTag(ProgrammeTags.LIST), state = rememberLazyListState()) {
            item("head") { Head(state, comparison, side) }
            if (compact && persons.isNotEmpty()) {
                item("candidates") {
                    Text(stringResource(Res.string.prog_candidate_tabs), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = side.padding(top = 8.dp))
                    PpfTextTabs(
                        tabs = persons.mapIndexed { index, p -> PpfTextTab(p.name, ProgrammeTags.candidate(index)) },
                        selected = tab,
                        onSelect = { state.programmeCandidate = it },
                    )
                    HorizontalDivider(color = palette.border)
                }
            }
            when {
                comparison.nothingIntegrated -> item("nothing") { Muted(stringResource(Res.string.prog_nothing_integrated), side.padding(top = 16.dp).testTag(ProgrammeTags.NOTHING)) }
                comparison.blocks.isEmpty() && comparison.query.isNotEmpty() ->
                    item("nothing") { Muted(stringResource(Res.string.prog_nothing_found, comparison.query), side.padding(top = 16.dp).testTag(ProgrammeTags.NOTHING)) }
                else -> comparison.blocks.forEach { block ->
                    if (compact) phoneBlock(block, comparison, tab, side, open) else wideBlock(block, comparison, column, if (fits) null else sideways, side, open)
                }
            }
            item("foot") { Spacer(Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun Head(state: RealDeciderState, comparison: ProgrammeComparison, side: Modifier) {
    val palette = PpfTheme.palette
    Column(side.padding(top = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            PpfTextLink(stringResource(Res.string.reel_compare_change), { state.comparing = false }, Modifier.testTag(RealTags.COMPARE_CHANGE))
            PpfTextLink(stringResource(Res.string.prog_positions), { state.measure = null; state.programmes = false }, Modifier.testTag(ProgrammeTags.TO_POSITIONS))
        }
        Text(stringResource(Res.string.prog_title), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.padding(top = 4.dp).semantics { heading() })
        Muted(stringResource(Res.string.prog_mention), Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(12.dp))
        PpfTextField(
            value = state.programmeQuery,
            onValueChange = { state.programmeQuery = it },
            placeholder = stringResource(Res.string.prog_search),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            modifier = Modifier.fillMaxWidth().testTag(ProgrammeTags.SEARCH),
        )
        if (state.programmeQuery.isNotBlank()) {
            Row {
                Muted(stringResource(Res.string.prog_shown, comparison.shownCount), Modifier.padding(top = 14.dp, end = 12.dp))
                PpfTextLink(stringResource(Res.string.prog_search_clear), { state.programmeQuery = "" })
            }
        }
    }
    val themes = comparison.themes
    PpfTextTabs(
        tabs = listOf(PpfTextTab(stringResource(Res.string.prog_all_themes), ProgrammeTags.ALL_THEMES)) + themes.map { PpfTextTab(it.title, ProgrammeTags.theme(it.id)) },
        selected = state.programmeTheme?.let { id -> themes.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.plus(1) } ?: 0,
        onSelect = { index -> state.programmeTheme = if (index == 0) null else themes[index - 1].id },
        modifier = Modifier.padding(top = 8.dp),
    )
    HorizontalDivider(color = PpfTheme.palette.border)
}

@Composable
private fun Muted(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, modifier = modifier)
}

@Composable
private fun countLabel(count: Int): String = if (count == 1) stringResource(Res.string.prog_one_measure) else stringResource(Res.string.prog_measures, count)

@Composable
private fun stateLabel(state: ProgrammeCellState, count: Int): String = when (state) {
    ProgrammeCellState.MEASURES -> countLabel(count)
    ProgrammeCellState.UNSPECIFIED -> stringResource(Res.string.prog_unspecified)
    ProgrammeCellState.NO_MATCH -> stringResource(Res.string.prog_no_match)
    ProgrammeCellState.NOT_INTEGRATED -> stringResource(Res.string.prog_not_integrated)
}

@Composable
private fun ThemeTitle(block: ProgrammeThemeBlock, side: Modifier) {
    Text(
        block.theme.title,
        style = MaterialTheme.typography.titleLarge,
        color = PpfTheme.palette.ink,
        modifier = side.padding(top = 24.dp, bottom = 4.dp).semantics { heading() }.testTag(ProgrammeTags.block(block.theme.id)),
    )
}

@Composable
private fun SubthemeTitle(title: String, side: Modifier) {
    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = PpfTheme.palette.inkMuted, modifier = side.padding(top = 12.dp, bottom = 2.dp).semantics { heading() })
}

/** A phone: the theme, then the measures of the candidate of the tab, sub-theme by sub-theme. */
private fun LazyListScope.phoneBlock(block: ProgrammeThemeBlock, comparison: ProgrammeComparison, index: Int, side: Modifier, open: (String) -> Unit) {
    val id = block.theme.id
    val person = comparison.persons.getOrNull(index) ?: return
    item("t-$id") {
        ThemeTitle(block, side)
        Muted(stateLabel(block.states[index], block.measuresOf(index).size), side.testTag(ProgrammeTags.state(id, person.slug)))
    }
    block.rows.forEach { row ->
        val measures = row.cells[index]
        if (measures.isEmpty()) return@forEach
        item("s-$id-${row.subtheme.id}") { SubthemeTitle(row.subtheme.title, side) }
        items(measures, key = { "m-$id-" + it.id }) { MeasureItem(it, open, side) }
    }
    item("d-$id") { HorizontalDivider(color = PpfTheme.palette.border, modifier = side.padding(top = 12.dp)) }
}

/**
 * A computer or a tablet: the theme, the names of the candidates over their columns with what each says on the
 * theme, then each sub-theme as one row of columns. [sideways] is shared by every row so that the columns stay
 * aligned when they scroll; null when they fit.
 */
private fun LazyListScope.wideBlock(block: ProgrammeThemeBlock, comparison: ProgrammeComparison, column: Dp, sideways: ScrollState?, side: Modifier, open: (String) -> Unit) {
    val id = block.theme.id
    item("t-$id") {
        ThemeTitle(block, side)
        if (sideways != null) Muted(stringResource(Res.string.prog_scroll_hint), side)
        Columns(column, sideways, side.padding(top = 8.dp)) {
            comparison.persons.forEachIndexed { i, person ->
                Column(Modifier.width(column)) {
                    Text(person.name, style = MaterialTheme.typography.titleMedium, color = PpfTheme.palette.ink)
                    Muted(stateLabel(block.states[i], block.measuresOf(i).size), Modifier.testTag(ProgrammeTags.state(id, person.slug)))
                }
            }
        }
        HorizontalDivider(color = PpfTheme.palette.border, modifier = side.padding(top = 8.dp))
    }
    block.rows.forEach { row ->
        item("s-$id-${row.subtheme.id}") {
            SubthemeTitle(row.subtheme.title, side)
            Columns(column, sideways, side) {
                row.cells.forEach { measures ->
                    Column(Modifier.width(column)) { measures.forEach { MeasureItem(it, open, Modifier) } }
                }
            }
        }
    }
    item("d-$id") { HorizontalDivider(color = PpfTheme.palette.border, modifier = side.padding(top = 12.dp)) }
}

@Composable
private fun Columns(column: Dp, sideways: ScrollState?, modifier: Modifier, content: @Composable () -> Unit) {
    Row(
        modifier.fillMaxWidth().then(if (sideways != null) Modifier.horizontalScroll(sideways) else Modifier),
        horizontalArrangement = Arrangement.spacedBy(GAP),
    ) { content() }
}

@Composable
private fun MeasureItem(measure: ProgrammeMeasure, open: (String) -> Unit, modifier: Modifier) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxWidth().padding(top = 8.dp).testTag(ProgrammeTags.measure(measure.id))) {
        Text(measure.text, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
        measure.quote?.let { Text("« $it »", style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 2.dp)) }
        measure.costing?.let { c ->
            Text(
                stringResource(Res.string.prog_costing, listOfNotNull(c.amount, c.detail).joinToString(", ")),
                style = MaterialTheme.typography.bodySmall,
                color = palette.ink,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        val source = measure.source
        val name = source.publisher?.takeIf { it != source.title }?.let { "$it, ${source.title}" } ?: source.title
        PpfTextLink(
            text = source.page?.let { stringResource(Res.string.prog_source_page, name, it) } ?: stringResource(Res.string.prog_source, name),
            onClick = { open(source.url) },
            describe = stringResource(Res.string.prog_source_describe, name),
        )
    }
}
