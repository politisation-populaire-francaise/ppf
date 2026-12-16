package org.politisationpopulairefrancaise.ui.agir.calls

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.calls.CallDue
import org.politisationpopulairefrancaise.core.agir.calls.CallQuery
import org.politisationpopulairefrancaise.core.agir.calls.CallSort
import org.politisationpopulairefrancaise.core.agir.calls.CallStatusFilter
import org.politisationpopulairefrancaise.core.agir.calls.CallType
import org.politisationpopulairefrancaise.ui.components.PpfCheckRow
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfQuietFilterLine
import org.politisationpopulairefrancaise.ui.components.PpfRadioRow
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.AdaptivePanel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * The wall of calls, decluttered (D-245): a short title and the « + » to launch a call, the views
 * as text tabs, one quiet line for the filters (« Près de Lyon · tous les types ») that opens a
 * sheet with every filter and the sort, then one card per call.
 */
@Composable
internal fun Wall(
    library: CallsLibrary,
    hasAccount: Boolean,
    compact: Boolean,
    onBack: (() -> Unit)?,
    onClearAnswers: () -> Unit,
    modifier: Modifier,
    isVerified: (pubkeyHex: String) -> Boolean = { false },
) {
    val palette = PpfTheme.palette
    val now = library.now()
    val tab = library.tab
    val query = library.query
    var filtersShown by remember { mutableStateOf(false) }
    LaunchedEffect(library) { library.loadTerritory() }
    val results: List<Call> = remember(library.calls, library.myCalls, library.responded, query, tab) {
        when (tab) {
            CallsTab.ALL -> query.apply(library.calls, now)
            CallsTab.MINE -> library.myCalls.map { it.call }
            CallsTab.ANSWERED -> (library.calls + library.myCalls.map { it.call })
                .distinctBy { it.address }
                .filter { it.address.toString() in library.responded }
                .let { CallQuery(status = CallStatusFilter.ALL).sorted(it, now) }
        }
    }
    val padding = if (compact) 16.dp else 24.dp

    Column(modifier.background(palette.surface0).testTag(CallTags.WALL)) {
        val launch: @Composable () -> Unit = {
            PpfIconButton(Lucide.Plus, stringResource(Res.string.appels_launch), { library.composer.open = true }, Modifier.testTag(CallTags.LAUNCH), tint = palette.ink)
        }
        // As the tab « Appels » of « Agir », the tab row of the shell names the page: no way back, no title repeated.
        if (onBack != null) {
            Row(Modifier.padding(start = 4.dp, end = 8.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.appels_back), onBack, Modifier.testTag(CallTags.BACK), tint = palette.ink)
                Spacer(Modifier.width(4.dp))
                Text(stringResource(Res.string.appels_title), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.weight(1f).semantics { heading() })
                launch()
            }
        }
        val tabs = CallsTab.entries
        Row(Modifier.padding(end = if (onBack == null) 8.dp else 0.dp, top = if (onBack == null) 4.dp else 0.dp), verticalAlignment = Alignment.CenterVertically) {
            PpfTabs(
                labels = tabs.map { stringResource(tabLabel(it)) },
                selected = tabs.indexOf(tab),
                onSelect = { library.tab = tabs[it] },
                // On a narrow phone the three tabs may be wider than the screen: they scroll.
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()).padding(horizontal = padding),
                tagFor = { CallTags.TAB + tabs[it].name.lowercase() },
            )
            // Without the title row, « Lancer un appel » sits at the end of the row of its tabs.
            if (onBack == null) launch()
        }
        HorizontalDivider(color = palette.border)
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = padding, vertical = 12.dp)) {
            Column(Modifier.readingWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                if (tab == CallsTab.ALL) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val (strong, quiet) = filterLine(library)
                        PpfQuietFilterLine(
                            strong = strong,
                            quiet = quiet,
                            onClick = { filtersShown = true },
                            modifier = Modifier.weight(1f).testTag(CallTags.FILTERS),
                            description = stringResource(Res.string.appels_line_description, "$strong, $quiet"),
                        )
                        if (query.constraintCount > 0) {
                            PpfTextButton(onClick = { library.query = query.cleared() }, text = stringResource(Res.string.appels_clear_all), modifier = Modifier.testTag(CallTags.CLEAR_ALL))
                        }
                    }
                }
                Text(
                    text = pluralStringResource(Res.plurals.appels_count, results.size, results.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                    modifier = Modifier.testTag(CallTags.COUNT),
                )
                if (tab == CallsTab.ANSWERED) {
                    Column {
                        Text(stringResource(Res.string.appels_answered_intro), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        if (library.responded.isNotEmpty()) {
                            PpfTextButton(onClearAnswers, stringResource(Res.string.appels_clear_answers), Modifier.testTag(CallTags.CLEAR_ANSWERS), color = palette.accentInk)
                        }
                    }
                }
                if (results.isEmpty()) EmptyState(library, tab, hasAccount)
                results.forEach { call ->
                    CallCard(
                        call = call,
                        now = now,
                        onOpen = { library.open(call) },
                        selected = library.selected?.address == call.address,
                        own = library.ownCall(call),
                        responded = library.isResponded(call),
                        verified = isVerified(call.author),
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
    if (filtersShown) FilterSheet(library, compact, results.size, onDismiss = { filtersShown = false })
}

private fun tabLabel(tab: CallsTab) = when (tab) {
    CallsTab.ALL -> Res.string.appels_tab_all_short
    CallsTab.MINE -> Res.string.appels_tab_mine
    CallsTab.ANSWERED -> Res.string.appels_tab_answered
}

private fun sortLabel(sort: CallSort) = when (sort) {
    CallSort.NEWEST -> Res.string.appels_sort_newest
    CallSort.DEADLINE -> Res.string.appels_sort_deadline
}

private fun statusLabel(status: CallStatusFilter) = when (status) {
    CallStatusFilter.OPEN -> Res.string.appels_status_filter_open
    CallStatusFilter.CLOSED -> Res.string.appels_status_filter_closed
    CallStatusFilter.ALL -> Res.string.appels_status_filter_all
}

private fun dueFilterLabel(due: CallDue) = when (due) {
    CallDue.ANY -> Res.string.appels_due_any
    CallDue.THIS_WEEK -> Res.string.appels_due_week
    CallDue.THIS_MONTH -> Res.string.appels_due_month
    CallDue.NONE -> Res.string.appels_due_none
}

/**
 * The quiet line in words: where (« Près de Lyon », the territories chosen, or « Partout »), then
 * the types (« tous les types », one type by its name, or how many) and how many other filters apply.
 */
@Composable
private fun filterLine(library: CallsLibrary): Pair<String, String> {
    val query = library.query
    val territory = library.territory
    val names = remember(library.calls) { CallQuery.territoriesOf(library.calls) }
    val strong = when {
        query.territories.isEmpty() -> stringResource(Res.string.appels_line_everywhere)
        territory != null && query.territories == territory.keys -> stringResource(Res.string.appels_line_near, territory.commune)
        else -> query.territories.map { names[it] ?: it }.sorted().joinToString(", ")
    }
    val types = when (query.types.size) {
        0 -> stringResource(Res.string.appels_line_all_types)
        1 -> stringResource(typeLabelResource(query.types.first())).replaceFirstChar { it.lowercase() }
        else -> pluralStringResource(Res.plurals.appels_line_types, query.types.size, query.types.size)
    }
    val others = listOf(query.due != CallDue.ANY, query.status != CallStatusFilter.OPEN, query.text.isNotBlank()).count { it }
    val quiet = if (others == 0) types else "$types · " + pluralStringResource(Res.plurals.appels_line_more, others, others)
    return strong to quiet
}

/**
 * Every filter and the sort of the wall, in a sheet from the bottom on phones and a dialog on wider
 * windows: near me, the sort, the status, the types, the deadline, the territories and the words.
 * Rows to tick, no chips; what is chosen applies at once, the button at the bottom closes the sheet.
 */
@Composable
private fun FilterSheet(library: CallsLibrary, compact: Boolean, count: Int, onDismiss: () -> Unit) {
    val palette = PpfTheme.palette
    val territories = remember(library.calls) { CallQuery.territoriesOf(library.calls) }
    AdaptivePanel(compact = compact, onDismiss = onDismiss, modifier = Modifier.testTag(CallTags.FILTER_PANEL)) { close ->
        val query = library.query
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(Res.string.appels_sheet_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp).semantics { heading() })
            // « Près de chez moi »: the commune of « Mes élus » and its department.
            library.territory?.let { territory ->
                val near = query.territories == territory.keys
                PpfCheckRow(
                    label = stringResource(Res.string.appels_line_near, territory.commune),
                    checked = near,
                    onToggle = { library.query = query.copy(territories = if (near) emptySet() else territory.keys) },
                    modifier = Modifier.testTag(CallTags.QUICK_NEAR),
                )
            }
            FilterHeading(stringResource(Res.string.appels_sheet_sort))
            Column(Modifier.selectableGroup()) {
                CallSort.entries.forEach { option ->
                    PpfRadioRow(stringResource(sortLabel(option)), option == query.sort, { library.query = query.copy(sort = option) }, Modifier.testTag(CallTags.SORT_OPTION + option.name.lowercase()))
                }
            }
            Text(stringResource(Res.string.appels_sort_no_popularity), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.padding(horizontal = 8.dp).testTag(CallTags.SORT_NOTE))

            FilterHeading(stringResource(Res.string.appels_filter_status))
            Column(Modifier.selectableGroup()) {
                CallStatusFilter.entries.forEach { status ->
                    PpfRadioRow(stringResource(statusLabel(status)), status == query.status, { library.query = query.copy(status = status) }, Modifier.testTag(CallTags.FILTER_STATUS + status.name.lowercase()))
                }
            }
            FilterHeading(stringResource(Res.string.appels_filter_types))
            CallType.entries.forEach { type ->
                PpfCheckRow(
                    label = stringResource(typeLabelResource(type)),
                    checked = type in query.types,
                    onToggle = { library.query = query.copy(types = if (type in query.types) query.types - type else query.types + type) },
                    modifier = Modifier.testTag(CallTags.FILTER_TYPE + type.tagValue),
                )
            }
            FilterHeading(stringResource(Res.string.appels_filter_due))
            Column(Modifier.selectableGroup()) {
                CallDue.entries.forEach { due ->
                    PpfRadioRow(stringResource(dueFilterLabel(due)), due == query.due, { library.query = query.copy(due = due) }, Modifier.testTag(CallTags.FILTER_DUE + due.name.lowercase()))
                }
            }
            if (territories.isNotEmpty()) {
                FilterHeading(stringResource(Res.string.appels_filter_territory))
                territories.forEach { (key, label) ->
                    PpfCheckRow(
                        label = label,
                        checked = key in query.territories,
                        onToggle = { library.query = query.copy(territories = if (key in query.territories) query.territories - key else query.territories + key) },
                        modifier = Modifier.testTag(CallTags.FILTER_TERRITORY + key),
                    )
                }
            }
            FilterHeading(stringResource(Res.string.appels_filter_words))
            PpfTextField(
                value = query.text,
                onValueChange = { library.query = library.query.copy(text = it) },
                placeholder = stringResource(Res.string.appels_filter_words_placeholder),
                modifier = Modifier.fillMaxWidth().testTag(CallTags.FILTER_WORDS),
                singleLine = true,
            )
            Spacer(Modifier.height(12.dp))
        }
        HorizontalDivider(color = palette.border)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            if (query.constraintCount > 0) {
                PpfTextButton({ library.query = query.cleared() }, stringResource(Res.string.appels_clear_all), Modifier.testTag(CallTags.FILTER_CLEAR))
            }
            Spacer(Modifier.weight(1f))
            PpfPrimaryButton(onClick = close, text = pluralStringResource(Res.plurals.appels_sheet_apply, count, count), modifier = Modifier.testTag(CallTags.FILTER_APPLY))
        }
    }
}

@Composable
private fun FilterHeading(text: String) {
    Spacer(Modifier.height(12.dp))
    Text(text, style = MaterialTheme.typography.titleSmall, color = PpfTheme.palette.ink, modifier = Modifier.padding(bottom = 2.dp).semantics { heading() })
}

@Composable
private fun EmptyState(library: CallsLibrary, tab: CallsTab, hasAccount: Boolean) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().testTag(CallTags.EMPTY), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        when (tab) {
            CallsTab.ALL -> when {
                library.calls.isEmpty() -> if (library.status != LibraryStatus.Loading) {
                    Text(stringResource(Res.string.appels_none), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                }
                else -> {
                    Text(stringResource(Res.string.appels_empty_filters), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    if (library.query.constraintCount > 0) {
                        PpfTextButton({ library.query = library.query.cleared() }, stringResource(Res.string.appels_clear_filters), Modifier.testTag(CallTags.EMPTY_CLEAR))
                    }
                }
            }
            CallsTab.MINE -> Text(
                stringResource(if (hasAccount) Res.string.appels_empty_mine else Res.string.appels_empty_mine_no_account),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
            CallsTab.ANSWERED -> Text(stringResource(Res.string.appels_empty_answered), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        }
    }
}

/** One choice among several of the form to launch a call, announced as a radio button. */
@Composable
internal fun ChoiceChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val shape = MaterialTheme.shapes.extraSmall
    Row(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .background(if (selected) palette.brandTint else palette.surface2, shape)
            .border(1.dp, if (selected) palette.brand else palette.borderStrong, shape)
            .heightIn(min = 36.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(14.dp).border(2.dp, if (selected) palette.brand else palette.borderStrong, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(6.dp).background(if (selected) palette.brand else Color.Transparent, CircleShape))
        }
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = if (selected) palette.brand else palette.ink, maxLines = 1)
    }
}

/** The type of a call, with its icon (the summary of the form to launch a call). */
@Composable
internal fun TypeBadge(type: CallType, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Surface(modifier = modifier, shape = MaterialTheme.shapes.extraSmall, color = palette.brandTint, contentColor = palette.brand) {
        Row(Modifier.padding(horizontal = 8.dp, vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(typeIcon(type), contentDescription = null, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(stringResource(typeLabelResource(type)), style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
