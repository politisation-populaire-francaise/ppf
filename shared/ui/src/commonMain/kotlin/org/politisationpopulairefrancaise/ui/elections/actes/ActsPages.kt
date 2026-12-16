package org.politisationpopulairefrancaise.ui.elections.actes

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.actes.ActFilter
import org.politisationpopulairefrancaise.core.elections.actes.ActMeasure
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.core.elections.actes.MeasureVerdict
import org.politisationpopulairefrancaise.ui.components.PpfBackHeader
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.components.PpfTextTab
import org.politisationpopulairefrancaise.ui.components.PpfTextTabs
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** A candidate as these pages name them: the identifier of the sheet (the one of the file of the acts) and the name. */
data class ActsCandidate(val id: String, val name: String)

/**
 * The result of the comparator, one measure at a time (D-246, mock-up « Comparer3 »): the themes as text tabs, the
 * measure, one card per candidate in the order given (alphabetical, set by the comparator) with a verdict in words
 * and the acts, then the other measures of the theme as rows. No score, no ranking.
 *
 * @param measureId the measure on screen; null or unknown: the first one
 * @param header what the comparator writes above (its step, the candidates chosen)
 * @param onAllCriteria opens the detailed table of every criterion ticked (justice, money, polls…), kept as it was
 */
@Composable
fun MeasuresResult(
    catalog: ActsCatalog,
    candidates: List<ActsCandidate>,
    measureId: String?,
    onMeasure: (String) -> Unit,
    onOpenActs: (candidate: String, measure: String) -> Unit,
    modifier: Modifier = Modifier,
    onAllCriteria: (() -> Unit)? = null,
    header: (@Composable () -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    val margin = PpfTheme.spacing.pageMargin
    val side = Modifier.padding(horizontal = margin)
    val measure = catalog.measures.firstOrNull { it.id == measureId } ?: catalog.measures.firstOrNull()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val show: (ActMeasure) -> Unit = {
        onMeasure(it.id)
        scope.launch { listState.scrollToItem(0) }
    }
    LazyColumn(modifier.fillMaxSize().background(palette.surface0).testTag(ActsTags.RESULT), state = listState, contentPadding = PaddingValues(vertical = 16.dp)) {
        if (header != null) item("header") { Column(side) { header() } }
        if (measure == null) {
            item("none") {
                Text(stringResource(Res.string.acts_no_measure), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, modifier = side.padding(top = 16.dp).testTag(ActsTags.EMPTY))
            }
        } else {
            val themes = catalog.shownThemes
            item("themes") {
                Spacer(Modifier.height(4.dp))
                PpfTextTabs(
                    tabs = themes.map { PpfTextTab(it.title, ActsTags.theme(it.id)) },
                    selected = themes.indexOfFirst { it.id == measure.theme }.takeIf { it >= 0 },
                    onSelect = { index -> catalog.measuresOf(themes[index].id).firstOrNull()?.let(show) },
                )
                HorizontalDivider(color = palette.border)
            }
            item("measure") {
                Column(side.padding(top = 16.dp, bottom = 4.dp)) {
                    Text(
                        stringResource(Res.string.acts_measure_position, catalog.measures.indexOf(measure) + 1, catalog.measures.size, catalog.theme(measure.theme)?.title.orEmpty()),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(measure.title, style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() }.testTag(ActsTags.MEASURE_TITLE))
                }
            }
            items(candidates, key = { "card-" + it.id }) { candidate ->
                CandidateActsCard(
                    name = candidate.name,
                    record = catalog.record(candidate.id, measure),
                    onSeeAll = { onOpenActs(candidate.id, measure.id) },
                    modifier = side.padding(top = 12.dp),
                )
            }
            val others = catalog.measuresOf(measure.theme).filter { it.id != measure.id }
            if (others.isNotEmpty()) {
                item("others-title") { PpfSectionHeader(stringResource(Res.string.acts_other_measures), side.padding(top = 24.dp)) }
                itemsIndexed(others, key = { _, it -> "measure-" + it.id }) { index, other ->
                    val detail = candidates.map { candidate ->
                        stringResource(Res.string.acts_name_verdict, candidate.name, verdictLabel(catalog.record(candidate.id, other).verdict).lowercase())
                    }.joinToString(stringResource(Res.string.acts_separator))
                    PpfListRow(
                        title = other.title,
                        detail = detail,
                        onClick = { show(other) },
                        divider = index < others.lastIndex,
                        modifier = side.testTag(ActsTags.otherMeasure(other.id)),
                        trailing = { Icon(Lucide.ChevronDown, contentDescription = null, tint = palette.borderStrong) },
                    )
                }
            }
        }
        if (onAllCriteria != null) {
            item("all-criteria") {
                PpfTextLink(stringResource(Res.string.acts_all_criteria), onAllCriteria, side.padding(top = 12.dp).testTag(ActsTags.ALL_CRITERIA))
            }
        }
        item("note") { ActsFootnote(example = catalog.isExample, comparison = true, modifier = side.padding(top = 12.dp)) }
    }
}

/**
 * « Tous les actes » (mock-up « Actes »): every act of one candidate on one measure as a dated timeline, the most
 * recent first, with the text tabs Tout, Programmes, Votes, Paroles. Each act leads to its source.
 */
@Composable
fun ActsPage(
    catalog: ActsCatalog,
    candidate: ActsCandidate,
    measureId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    val margin = PpfTheme.spacing.pageMargin
    val side = Modifier.padding(horizontal = margin)
    var filterIndex by rememberSaveable { mutableStateOf(0) }
    val filter = ActFilter.entries[filterIndex]
    SystemBack(enabled = true, onBack = onBack)
    val measure = catalog.measure(measureId)
    Box(modifier.fillMaxSize().background(palette.surface0).testTag(ActsTags.PAGE), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.readingWidth().fillMaxSize()) {
            PpfBackHeader(candidate.name, stringResource(Res.string.acts_back), onBack, Modifier.padding(horizontal = margin - 12.dp).padding(top = 4.dp))
            if (measure == null) {
                Text(stringResource(Res.string.acts_no_measure), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, modifier = side.padding(top = 16.dp).testTag(ActsTags.EMPTY))
                return@Column
            }
            val record = catalog.record(candidate.id, measure)
            Column(side.padding(bottom = 6.dp)) {
                Text(measure.title, style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() }.testTag(ActsTags.MEASURE_TITLE))
                Spacer(Modifier.height(6.dp))
                VerdictWord(
                    record.verdict,
                    Modifier.testTag(ActsTags.verdict(candidate.id)),
                    detail = recordSummary(record).takeIf { record.verdict == MeasureVerdict.CONTRADICTED },
                )
            }
            val filters = ActFilter.entries
            PpfTextTabs(
                tabs = filters.map { PpfTextTab(filterLabel(it), ActsTags.filter(it.id)) },
                selected = filters.indexOf(filter),
                onSelect = { filterIndex = it },
            )
            HorizontalDivider(color = palette.border)
            val acts = record.filtered(filter)
            LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = margin, vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (acts.isEmpty()) {
                    item("empty") {
                        Text(
                            stringResource(if (record.acts.isEmpty()) Res.string.acts_none_detail else Res.string.acts_filter_empty),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkMuted,
                            modifier = Modifier.testTag(ActsTags.EMPTY),
                        )
                    }
                }
                itemsIndexed(acts, key = { _, it -> it.id }) { index, act -> ActTimelineItem(act, record, last = index == acts.lastIndex) }
                item("note") { ActsFootnote(example = catalog.isExample, comparison = false, modifier = Modifier.padding(top = 4.dp)) }
            }
        }
    }
}

@Composable
internal fun filterLabel(filter: ActFilter): String = stringResource(
    when (filter) {
        ActFilter.ALL -> Res.string.acts_filter_all
        ActFilter.PROGRAMMES -> Res.string.acts_filter_programmes
        ActFilter.VOTES -> Res.string.acts_filter_votes
        ActFilter.WORDS -> Res.string.acts_filter_words
    },
)
