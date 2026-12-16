package org.politisationpopulairefrancaise.ui.agir.map

import org.politisationpopulairefrancaise.ui.components.gridColumns
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.agir.agenda.Mobilization
import org.politisationpopulairefrancaise.core.agir.map.AgendaMapPoints
import org.politisationpopulairefrancaise.core.agir.poster.PosterContent
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.account.AccountUiState
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaFilterPanel
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaNames
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaTab
import org.politisationpopulairefrancaise.ui.agir.agenda.CalendarExporter
import org.politisationpopulairefrancaise.ui.agir.agenda.MobilizationDetail
import org.politisationpopulairefrancaise.ui.agir.agenda.ProposeMobilizationScreen
import org.politisationpopulairefrancaise.ui.agir.agenda.partyName
import org.politisationpopulairefrancaise.ui.agir.agenda.rememberAgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.agenda.rememberPlatformCalendarExporter
import org.politisationpopulairefrancaise.ui.agir.poster.PosterExporter
import org.politisationpopulairefrancaise.ui.agir.poster.PosterScanScreen
import org.politisationpopulairefrancaise.ui.agir.poster.PosterScreen
import org.politisationpopulairefrancaise.ui.agir.poster.rememberPlatformPosterExporter
import org.politisationpopulairefrancaise.ui.components.PpfLinkWord
import org.politisationpopulairefrancaise.ui.components.PpfStateMessage
import org.politisationpopulairefrancaise.ui.components.qr.canScanQr
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of the rubric « Carte ». */
object CarteTags {
    const val SCREEN = "carte-screen"
    const val LIST = "carte-list"
    const val LIST_EMPTY = "carte-list-empty"
    const val LIST_CLEAR = "carte-list-clear"
    const val PROPOSE = "carte-propose"
    const val SCAN = "carte-scan"
}

/**
 * The rubric « Carte » (D-242, D-245): the map of the mobilizations fills the screen under the top
 * bar, with one line of search and a few quiet words over it; touching a point lifts a sheet with
 * the mobilization and its one filled button. « Liste » shows the same mobilizations as the same
 * cards, and is the only view where the platform cannot draw a map (the computer today).
 *
 * It shows the agenda of « Agir » (the same library, the same filters) and opens its detail, its
 * poster, the scan of a poster and the proposal of an event: nothing of the agenda is lost here.
 * The parameters are those of the agenda screen, so that the shell can call one for the other.
 */
@Composable
fun CarteScreen(
    dependencies: AppDependencies,
    session: AccountSession,
    windowClass: WindowClass,
    modifier: Modifier = Modifier,
    onNavigate: (Space) -> Unit = {},
    agenda: AgendaLibrary = rememberAgendaLibrary(dependencies),
    organisationName: (String) -> String? = { null },
    exporter: CalendarExporter = rememberPlatformCalendarExporter(),
    onOpenLink: ((String) -> Unit)? = null,
    isVerifiedOrganisation: (String) -> Boolean = { organisationName(it) != null },
    posterExporter: PosterExporter = rememberPlatformPosterExporter(),
    onOpenCall: ((String) -> Unit)? = null,
    /** « Scanner une affiche » asked from outside (the full menu, D-244): the scan opens once, then [onScanRequestHandled]. */
    requestScan: Boolean = false,
    onScanRequestHandled: () -> Unit = {},
) {
    val palette = PpfTheme.palette
    val accountKey = (session.state as? AccountUiState.Ready)?.publicKey?.hex
    LaunchedEffect(agenda) { agenda.start() }
    LaunchedEffect(agenda, accountKey) { agenda.setAccount(accountKey) }
    // The map shows what is coming; « Passées » and « Mes propositions » stay in the agenda of « Agir ».
    LaunchedEffect(agenda) { if (agenda.tab != AgendaTab.UPCOMING) agenda.tab = AgendaTab.UPCOMING }
    val names = remember(agenda, organisationName, isVerifiedOrganisation) { AgendaNames(organisationName, { agenda.isEditorial(it) }, isVerifiedOrganisation) }
    val compact = windowClass.width == WindowWidthClass.COMPACT
    val map = rememberAgendaMapState(initialView = AgendaView.MAP)
    var posterOf by remember { mutableStateOf<Mobilization?>(null) }
    var scanning by remember { mutableStateOf(false) }
    var panel by remember { mutableStateOf(false) }
    LaunchedEffect(requestScan) {
        if (requestScan) {
            // Reading a code needs a camera: where there is none, the map itself is shown.
            scanning = canScanQr
            onScanRequestHandled()
        }
    }

    // The caller's modifier may carry its own test tag (the first one wins): the screen's goes on an inner box.
    Box(modifier.fillMaxSize().background(palette.surface0)) {
        Box(Modifier.fillMaxSize().testTag(CarteTags.SCREEN)) {
            if (agenda.composer.open) {
                ProposeMobilizationScreen(agenda, session.signer, windowClass, names, onCreateAccount = { onNavigate(Space.MON_ESPACE) }, modifier = Modifier.fillMaxSize())
                return@Box
            }
            val poster = posterOf
            if (poster != null) {
                val hosting = agenda.participations.hosting(poster, names::counts)
                val hosts = (listOf(poster.author) + hosting.confirmed).distinct()
                val hostNames = hosts.map { partyName(names, it) }
                val content = remember(poster.event.id, hosts) { PosterContent.of(poster, hosts) }
                PosterScreen(content, hostNames, compact, posterExporter, onBack = { posterOf = null }, modifier = Modifier.fillMaxSize())
                return@Box
            }
            if (scanning) {
                PosterScanScreen(
                    agenda = agenda,
                    names = names,
                    compact = compact,
                    onBack = { scanning = false },
                    onOpened = { scanning = false },
                    modifier = Modifier.fillMaxSize(),
                    onOpenCall = onOpenCall?.let { open ->
                        { address: String ->
                            scanning = false
                            open(address)
                        }
                    },
                )
                return@Box
            }
            val canDraw = LocalAgendaMapRenderer.current != null
            val main: @Composable (Modifier) -> Unit = { mainModifier ->
                if (canDraw && map.view == AgendaView.MAP) {
                    AgendaMapPane(agenda, map, onOpenFilters = { panel = true }, modifier = mainModifier, standalone = true)
                } else {
                    CarteList(
                        agenda = agenda,
                        compact = compact,
                        onOpenFilters = { panel = true },
                        onShowMap = if (canDraw) ({ map.view = AgendaView.MAP }) else null,
                        onPropose = { agenda.composer.open = true },
                        onScan = if (canScanQr) ({ scanning = true }) else null,
                        modifier = mainModifier,
                    )
                }
            }
            val selected = agenda.selected
            val detail: @Composable (Mobilization, Modifier) -> Unit = { mobilization, detailModifier ->
                MobilizationDetail(
                    mobilization = mobilization,
                    agenda = agenda,
                    names = names,
                    compact = compact,
                    exporter = exporter,
                    onOpenLink = onOpenLink,
                    onBack = agenda::close,
                    modifier = detailModifier,
                    signer = session.signer,
                    onMakePoster = { posterOf = it },
                )
            }
            when {
                // A wide window keeps the map and opens the detail next to it.
                windowClass.width == WindowWidthClass.EXPANDED -> Row(Modifier.fillMaxSize()) {
                    main(Modifier.weight(1f).fillMaxHeight())
                    if (selected != null) {
                        VerticalDivider(color = palette.border)
                        detail(selected, Modifier.width(460.dp).fillMaxHeight())
                    }
                }
                selected != null -> detail(selected, Modifier.fillMaxSize())
                else -> main(Modifier.fillMaxSize())
            }
            if (panel) {
                AgendaFilterPanel(
                    agenda = agenda,
                    names = names,
                    compact = compact,
                    onDismiss = { panel = false },
                    onApply = {
                        agenda.filters = it
                        panel = false
                    },
                )
            }
        }
    }
}

/**
 * The list of the rubric « Carte »: the same line of search and the same quiet words as over the
 * map, then one card per mobilization, the same as in the sheet of the map. Proposing an event and
 * scanning a poster are two text links at the end.
 */
@Composable
private fun CarteList(
    agenda: AgendaLibrary,
    compact: Boolean,
    onOpenFilters: () -> Unit,
    onShowMap: (() -> Unit)?,
    onPropose: () -> Unit,
    onScan: (() -> Unit)?,
    modifier: Modifier,
) {
    val now = agenda.now
    val shown = remember(agenda.mobilizations, agenda.query, now) { agenda.shown() }
    val side = if (compact) 16.dp else 24.dp
    val gap = 12.dp
    // A computer has room for two or three cards a row (owner, 16 December 2026: one card across the whole
    // window was « pas assez bien présenté »); a phone keeps one column.
    val listWidth = if (compact) 640.dp else PpfTheme.dimens.pageMaxWidth
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        val columns = if (compact) 1 else gridColumns(minOf(maxWidth, listWidth) - side * 2, PpfTheme.dimens.gridCellMinWidth, gap)
        LazyColumn(
            modifier = Modifier.fillMaxHeight().widthIn(max = listWidth).fillMaxWidth().padding(horizontal = side).testTag(CarteTags.LIST),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 12.dp, bottom = 24.dp),
        ) {
            item(key = "search") {
                Column(Modifier.widthIn(max = 640.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CarteSearchLine(agenda, shown.size, onOpenFilters, floating = false)
                    CarteWords(agenda, floating = false, switchLabel = onShowMap?.let { stringResource(Res.string.carte_view_map) }, onSwitch = { onShowMap?.invoke() })
                    // Where no map can be drawn, an honest sentence; the list holds every mobilization.
                    AgendaMapUnavailable()
                }
            }
            when {
                shown.isNotEmpty() && columns == 1 -> items(shown, key = { it.address.toString() }) { m ->
                    MapEventCard(m, AgendaMapPoints.stateOf(m, now), onOpen = { agenda.open(m) })
                }
                shown.isNotEmpty() -> items(shown.chunked(columns), key = { it.first().address.toString() }) { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        row.forEach { m -> MapEventCard(m, AgendaMapPoints.stateOf(m, now), onOpen = { agenda.open(m) }, modifier = Modifier.weight(1f)) }
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                agenda.status == LibraryStatus.Loading && agenda.mobilizations.isEmpty() -> item(key = "loading") {
                    PpfStateMessage(sentence = stringResource(Res.string.carte_list_loading), loading = true, modifier = Modifier.testTag(CarteTags.LIST_EMPTY))
                }
                agenda.filters.constraintCount > 0 -> item(key = "empty") {
                    PpfStateMessage(
                        icon = Lucide.Search,
                        sentence = stringResource(Res.string.carte_list_empty_filters),
                        actionLabel = stringResource(Res.string.carte_list_clear),
                        onAction = { agenda.filters = agenda.filters.cleared() },
                        modifier = Modifier.testTag(CarteTags.LIST_EMPTY),
                        actionModifier = Modifier.testTag(CarteTags.LIST_CLEAR),
                    )
                }
                else -> item(key = "empty") {
                    PpfStateMessage(
                        icon = Lucide.Calendar,
                        sentence = stringResource(Res.string.carte_list_empty),
                        actionLabel = stringResource(Res.string.agenda_propose),
                        onAction = onPropose,
                        modifier = Modifier.testTag(CarteTags.LIST_EMPTY),
                    )
                }
            }
            item(key = "links") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PpfLinkWord(stringResource(Res.string.agenda_propose), onClick = onPropose, modifier = Modifier.testTag(CarteTags.PROPOSE))
                    if (onScan != null) PpfLinkWord(stringResource(Res.string.affiche_scan), onClick = onScan, modifier = Modifier.testTag(CarteTags.SCAN))
                }
            }
        }
    }
}
