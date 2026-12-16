package org.politisationpopulairefrancaise.ui.agir.map

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.agenda.Mobilization
import org.politisationpopulairefrancaise.core.agir.agenda.MobilizationType
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.agir.map.AgendaMapPoints
import org.politisationpopulairefrancaise.core.agir.map.MapArea
import org.politisationpopulairefrancaise.core.agir.map.MapPoint
import org.politisationpopulairefrancaise.core.agir.map.MapPointState
import org.politisationpopulairefrancaise.core.agir.map.MapStyle
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.agenda.dayHeader
import org.politisationpopulairefrancaise.ui.agir.agenda.typeLabel
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfLinkWord
import org.politisationpopulairefrancaise.ui.components.PpfQuietWord
import org.politisationpopulairefrancaise.ui.components.PpfStateMessage
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.DarkPalette
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of the map view, also useful for accessibility tooling. */
object AgendaMapTags {
    const val VIEW_CHOICE = "carte-view-choice"
    const val VIEW = "carte-view-" // followed by "list" or "map"
    const val PANE = "carte-pane"
    const val MAP = "carte-map"
    const val COUNT = "carte-count"
    const val WITHOUT_POSITION = "carte-without-position"
    const val SHOW_LIST = "carte-show-list"
    const val EMPTY = "carte-empty"
    const val ZOOM_IN = "carte-zoom-in"
    const val ZOOM_OUT = "carte-zoom-out"
    const val RECENTER = "carte-recenter"
    const val ATTRIBUTION = "carte-attribution"
    const val SOURCES = "carte-sources"
    const val SOURCES_DIALOG = "carte-sources-dialog"
    const val SELECTION = "carte-selection"
    const val SELECTION_CLOSE = "carte-selection-close"
    const val SELECTION_NEXT = "carte-selection-next"
    const val SEARCH_PLACE = "carte-search-place"
    const val PERIOD = "carte-period-" // followed by "today" or "week"
    const val SWITCH = "carte-switch"
    const val SELECTED = "carte-selected-" // followed by the identifier of the mobilization
    const val OPEN = "carte-open-" // followed by the identifier of the mobilization
    const val FILTERS = "carte-filters"
    const val UNAVAILABLE = "agenda-map-soon" // the tag of the former "coming soon" box, kept for the agenda tests
}

/**
 * The choice "Liste" / "Carte" of the agenda, shown only where a map can be drawn: a group of two
 * radio buttons (read as such by screen readers), written as two quiet words (D-245), the list
 * first since it stays the main path.
 */
@Composable
fun AgendaViewChoice(state: AgendaMapState, modifier: Modifier = Modifier) {
    if (LocalAgendaMapRenderer.current == null) return
    val label = stringResource(Res.string.carte_view_choice)
    Row(
        modifier = modifier.selectableGroup().semantics { contentDescription = label }.testTag(AgendaMapTags.VIEW_CHOICE),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for ((view, text) in listOf(
            AgendaView.LIST to stringResource(Res.string.carte_view_list),
            AgendaView.MAP to stringResource(Res.string.carte_view_map),
        )) {
            PpfQuietWord(
                text = text,
                selected = state.view == view,
                onClick = { state.view = view },
                role = Role.RadioButton,
                modifier = Modifier.testTag(AgendaMapTags.VIEW + view.name.lowercase()),
            )
        }
    }
}

/**
 * Where the platform cannot draw the map (the computer today, with Java 21; iOS until it is
 * compiled): an honest sentence above the list, which shows every mobilization.
 */
@Composable
fun AgendaMapUnavailable(modifier: Modifier = Modifier) {
    if (LocalAgendaMapRenderer.current != null) return
    val palette = PpfTheme.palette
    Row(modifier.fillMaxWidth().testTag(AgendaMapTags.UNAVAILABLE), verticalAlignment = Alignment.Top) {
        Icon(Lucide.Map, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.padding(top = 2.dp).size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(Res.string.carte_unavailable_text), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
    }
}

/**
 * The map of the mobilizations (M1, AG-01), decluttered (D-245): the map fills the pane; over it,
 * one line says where and how many and opens the filters, a second one holds the quiet words of
 * the period (and « Liste » when the pane stands alone, [standalone]); touching a point lifts a
 * sheet from the bottom with the mobilization of that place and its one filled button, which opens
 * the detail of the agenda ([AgendaLibrary.open]). Buttons zoom and bring the map back to France
 * (no gesture is needed), the attribution of OpenStreetMap is always visible, and the list stays
 * one touch away: the map is never the only way to an information.
 *
 * The background is the one bundled with the application (no network needed), and later the
 * detailed one of our server: nothing is asked of any other server.
 */
@Composable
fun AgendaMapPane(
    agenda: AgendaLibrary,
    state: AgendaMapState,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
    /** The rubric « Carte »: the pane is the whole screen, so it carries the word « Liste » itself. */
    standalone: Boolean = false,
) {
    val renderer = LocalAgendaMapRenderer.current ?: return
    val palette = PpfTheme.palette
    val dark = palette == DarkPalette
    val now = agenda.now
    val shown = remember(agenda.mobilizations, agenda.query, now) { agenda.shown() }
    val selection = remember(shown, now) { AgendaMapPoints.of(shown, now) }
    val labels = pointLabels(selection.points, now)
    val selected = state.selected.filter { address -> selection.points.any { it.address == address } }
    val chosen = selected.mapNotNull { address -> selection.points.firstOrNull { it.address == address } }
    // Several mobilizations at one place: the sheet shows one at a time, « Suivante » turns to the next.
    var index by remember(selected) { mutableStateOf(0) }
    val current = chosen.getOrNull(index.coerceIn(0, (chosen.size - 1).coerceAtLeast(0)))
    val points = remember(selection, labels, current?.address) {
        AgendaMapPoints.geoJson(selection.points, current?.address) { labels[it.address].orEmpty() }
    }
    val colors = palette.mapColors(dark)
    val withServer = state.tilesUrl != null
    val style = remember(colors, withServer) { MapStyle.json(colors, withServer) }
    val serverAllowed = rememberServerTilesAllowed()
    val router = remember(state.tilesUrl) { BundledMap.router(state.tilesUrl, serverAllowed = serverAllowed) }
    var sources by rememberSaveable { mutableStateOf(false) }

    Box(modifier.testTag(AgendaMapTags.PANE)) {
        val description = pluralStringResource(Res.plurals.carte_description, selection.points.size, selection.points.size)
        renderer.MapView(
            request = MapViewRequest(
                style = style,
                points = points,
                pointCount = selection.points.size,
                colors = palette.pointColors(dark),
                minZoom = MapArea.MIN_ZOOM,
                maxZoom = if (withServer) MapArea.MAX_ZOOM_SERVER else MapArea.MAX_ZOOM_BUNDLED,
                camera = state.camera,
                commands = state.commands,
                router = router,
                description = description,
                onPoints = { addresses ->
                    val touched = selection.points.filter { it.address in addresses }
                    state.selected = touched.firstOrNull()?.let { first -> AgendaMapPoints.samePlace(selection.points, first).map { it.address } }.orEmpty()
                },
                onBackground = { state.selected = emptyList() },
                onCamera = { state.camera = it },
            ),
            modifier = Modifier.fillMaxSize().testTag(AgendaMapTags.MAP),
        )
        // The lines of the top, then the controls below them.
        Column(Modifier.align(Alignment.TopStart).fillMaxWidth().padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Over the map: where and how many (it opens the filters), then the quiet words.
            Column(
                Modifier.padding(start = 16.dp, end = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CarteSearchLine(agenda, selection.points.size, onOpenFilters, floating = true)
                CarteWords(agenda, floating = true, switchLabel = if (standalone) stringResource(Res.string.carte_view_list) else null, onSwitch = { state.view = AgendaView.LIST })
                if (selection.withoutPosition.isNotEmpty()) {
                    CartePill(floating = true) {
                        Text(
                            pluralStringResource(Res.plurals.carte_without_position, selection.withoutPosition.size, selection.withoutPosition.size),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkMuted,
                            modifier = Modifier.weight(1f, fill = false).padding(start = 8.dp).testTag(AgendaMapTags.WITHOUT_POSITION),
                        )
                        PpfLinkWord(stringResource(Res.string.carte_show_list), onClick = { state.view = AgendaView.LIST }, modifier = Modifier.testTag(AgendaMapTags.SHOW_LIST))
                    }
                }
            }
            // Controls: zoom and France, always reachable without any gesture on the map (WCAG 2.5.7).
            Surface(
                // Under the lines of the top, whatever their height, so that it never covers one of their words.
                modifier = Modifier.align(Alignment.End).padding(end = 12.dp),
                shape = RoundedCornerShape(24.dp),
                color = palette.surface0,
                shadowElevation = 3.dp,
            ) {
                Column {
                    PpfIconButton(Lucide.Plus, stringResource(Res.string.carte_zoom_in), state::zoomIn, Modifier.testTag(AgendaMapTags.ZOOM_IN), tint = palette.ink)
                    PpfIconButton(Lucide.Minus, stringResource(Res.string.carte_zoom_out), state::zoomOut, Modifier.testTag(AgendaMapTags.ZOOM_OUT), tint = palette.ink)
                    PpfIconButton(Lucide.LocateFixed, stringResource(Res.string.carte_recenter), state::recenter, Modifier.testTag(AgendaMapTags.RECENTER), tint = palette.ink)
                }
            }
        }
        if (selection.points.isEmpty()) {
            Surface(
                modifier = Modifier.align(Alignment.Center).padding(24.dp).widthIn(max = 420.dp).testTag(AgendaMapTags.EMPTY),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface0,
                shadowElevation = 3.dp,
            ) {
                PpfStateMessage(
                    icon = Lucide.MapPin,
                    sentence = stringResource(Res.string.carte_empty),
                    actionLabel = stringResource(Res.string.carte_show_list),
                    onAction = { state.view = AgendaView.LIST },
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }
        }
        // At the bottom: the attribution of OpenStreetMap (ODbL), always visible, riding on the sheet when one is open.
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(Res.string.carte_attribution),
                style = MaterialTheme.typography.labelSmall,
                color = palette.ink,
                modifier = Modifier.align(Alignment.Start).padding(6.dp)
                    .background(palette.surface0.copy(alpha = 0.92f), MaterialTheme.shapes.extraSmall)
                    .clickable(onClickLabel = stringResource(Res.string.carte_sources), role = Role.Button) { sources = true }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag(AgendaMapTags.ATTRIBUTION),
            )
            if (current != null) {
                MapEventSheet(
                    point = current,
                    position = chosen.indexOf(current),
                    total = chosen.size,
                    onNext = { index = (chosen.indexOf(current) + 1) % chosen.size },
                    onOpen = { agenda.open(current.mobilization) },
                    onClose = { state.selected = emptyList() },
                    modifier = Modifier.widthIn(max = 560.dp),
                )
            }
        }
    }
    if (sources) {
        AlertDialog(
            onDismissRequest = { sources = false },
            containerColor = palette.surface0,
            title = { Text(stringResource(Res.string.carte_sources)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(Res.string.carte_sources_text), style = MaterialTheme.typography.bodyMedium)
                    if (!withServer) Text(stringResource(Res.string.carte_sources_bundled_only), style = MaterialTheme.typography.bodyMedium)
                }
            },
            confirmButton = { PpfTextButton(onClick = { sources = false }, text = stringResource(Res.string.carte_close)) },
            modifier = Modifier.testTag(AgendaMapTags.SOURCES_DIALOG),
        )
    }
}

/** The type, and the status when the event is cancelled or postponed (in words, never the colour alone). */
@Composable
internal fun stateText(mobilization: Mobilization, state: MapPointState): String {
    val type = typeLabel(mobilization.type)
    return when (state) {
        MapPointState.CANCELLED -> stringResource(Res.string.carte_label_cancelled, type)
        MapPointState.POSTPONED -> stringResource(Res.string.carte_label_postponed, type)
        MapPointState.ONGOING -> stringResource(Res.string.carte_state_ongoing, type)
        else -> type
    }
}

/**
 * The label of each point, by address: its type and its day ("Rassemblement" / "Demain"), with
 * "Annulé" or "Reporté" when it applies, and "En cours" for an event under way.
 */
@Composable
private fun pointLabels(points: List<MapPoint>, now: Long): Map<String, String> {
    val labels = LinkedHashMap<String, String>()
    for (p in points) {
        val type = stringResource(typeResource(p.mobilization.type))
        val first = when (p.state) {
            MapPointState.CANCELLED -> stringResource(Res.string.carte_label_cancelled, type)
            MapPointState.POSTPONED -> stringResource(Res.string.carte_label_postponed, type)
            else -> type
        }
        val day = if (p.state == MapPointState.ONGOING) stringResource(Res.string.agenda_ongoing) else dayHeader(ParisTime.epochDay(p.mobilization.start), now)
        labels[p.address] = stringResource(Res.string.carte_label, first, day)
    }
    return labels
}

private fun typeResource(type: MobilizationType) = when (type) {
    MobilizationType.MANIFESTATION -> Res.string.agenda_type_manifestation
    MobilizationType.BLOCAGE -> Res.string.agenda_type_blocage
    MobilizationType.RASSEMBLEMENT -> Res.string.agenda_type_rassemblement
    MobilizationType.GREVE -> Res.string.agenda_type_greve
    MobilizationType.ASSEMBLEE_GENERALE -> Res.string.agenda_type_assemblee_generale
    MobilizationType.REUNION -> Res.string.agenda_type_reunion
    MobilizationType.AUTRE -> Res.string.agenda_type_autre
}

/**
 * Whether the detailed tiles of our server may be asked now: a network is there and the data
 * saving mode of the system is off. Read at each request; the bundled background needs neither.
 */
@Composable
internal expect fun rememberServerTilesAllowed(): () -> Boolean
