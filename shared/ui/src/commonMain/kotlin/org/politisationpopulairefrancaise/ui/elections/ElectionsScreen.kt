package org.politisationpopulairefrancaise.ui.elections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfCard
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_slot_back
import org.politisationpopulairefrancaise.ui.resources.elections_slot_candidate_text
import org.politisationpopulairefrancaise.ui.resources.elections_slot_candidate_title
import org.politisationpopulairefrancaise.ui.resources.elections_slot_comparator_text
import org.politisationpopulairefrancaise.ui.resources.elections_slot_scrutin_text
import org.politisationpopulairefrancaise.ui.resources.elections_slot_scrutin_title
import org.politisationpopulairefrancaise.ui.resources.elections_slot_soon
import org.politisationpopulairefrancaise.ui.resources.menu_elections_comparateur
import org.politisationpopulairefrancaise.ui.shell.MenuRubric
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of the host of « Élections ». */
object ElectionsTags {
    const val SCREEN = "elections-screen"

    /** The placeholder of a page not plugged in yet; followed by `comparateur`, `scrutin-<id>` or `candidat`. */
    const val SLOT = "elections-slot-"
}

/**
 * The space « Élections » (owner's request of 12 November 2026): the comparator of candidates as its
 * home, the page of each ballot, the sheet of a candidate. This host only decides which page is on
 * screen ([ElectionsState]) and wires the pages together; each page comes from its own lot and is
 * plugged into its slot below. The back button (or the system's) closes the open page.
 */
@Composable
fun ElectionsScreen(
    dependencies: AppDependencies,
    state: ElectionsState,
    windowClass: WindowClass,
    modifier: Modifier = Modifier,
    /** Opens the sheet of a party in "Voir", where each party has one: every party named on a page is a link to it. */
    onOpenParty: (ContentAddress) -> Unit = {},
) {
    SystemBack(enabled = state.stack.isNotEmpty()) { state.back() }
    val compact = windowClass.width == WindowWidthClass.COMPACT
    Box(modifier.fillMaxSize().background(PpfTheme.palette.surface1).testTag(ElectionsTags.SCREEN)) {
        val page = Modifier.fillMaxSize()
        when (val destination = state.current) {
            ElectionsDestination.Comparator -> ComparatorSlot(dependencies, state, onOpenParty, compact, page)
            is ElectionsDestination.Scrutin -> key(destination) { ScrutinSlot(destination.id, dependencies, state, onOpenParty, compact, page) }
            // Keyed by the tab too: a link to another tab of the sheet on screen opens it on that tab.
            is ElectionsDestination.Candidate -> key(destination) { CandidateSlot(destination.address, destination.tab, dependencies, state, onOpenParty, compact, page) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// The three slots. Each is replaced at assembly by the single call written in its comment
// (signatures of `docs/integration/elections.md`, section 7, with `onOpenParty` on the three pages since the
// owner's decisions of section 10.2, and the tabs of the candidate sheet of section 10.5); `compact` then goes
// away with the card.

/**
 * Lot 3, the comparator:
 * `ElectionsComparatorPage(dependencies, preselected = state.preselected, onOpenCandidate = { state.openCandidate(it) }, onOpenCandidateTab = { candidate, tab -> state.openCandidate(candidate, tab) }, onOpenParty = onOpenParty, modifier = modifier)`
 */
@Composable
private fun ComparatorSlot(dependencies: AppDependencies, state: ElectionsState, onOpenParty: (ContentAddress) -> Unit, compact: Boolean, modifier: Modifier) {
    SoonPage(
        title = stringResource(Res.string.menu_elections_comparateur),
        text = stringResource(Res.string.elections_slot_comparator_text),
        compact = compact,
        modifier = modifier.testTag(ElectionsTags.SLOT + ElectionsScrutins.COMPARATOR),
    )
}

/**
 * Lot 2, the page of a ballot ([id] is the `id` of its `ElectionKind`):
 * `ScrutinPage(kind, dependencies, onOpenCandidate = { state.openCandidate(it) }, onOpenCandidateTab = { candidate, tab -> state.openCandidate(candidate, tab) }, onCompare = { state.home() }, onOpenParty = onOpenParty, modifier = modifier)`
 */
@Composable
private fun ScrutinSlot(id: String, dependencies: AppDependencies, state: ElectionsState, onOpenParty: (ContentAddress) -> Unit, compact: Boolean, modifier: Modifier) {
    // The label of the line of the menu, until the page brings its own title.
    val label = MenuRubric.ELECTIONS.entries.firstOrNull { it.id == id }?.label
    SoonPage(
        title = stringResource(label ?: Res.string.elections_slot_scrutin_title),
        text = stringResource(Res.string.elections_slot_scrutin_text),
        compact = compact,
        modifier = modifier.testTag(ElectionsTags.SLOT + "scrutin-" + id),
    )
}

/**
 * Lot 4, the sheet of a candidate, opened on [initialTab] when a link names one of its seven tabs:
 * `CandidatePage(candidate, dependencies, onCompareWith = state::compareWith, onOpenParty = onOpenParty, onBack = { state.back() }, initialTab = initialTab, modifier = modifier)`
 */
@Composable
private fun CandidateSlot(
    candidate: ContentAddress,
    initialTab: String?,
    dependencies: AppDependencies,
    state: ElectionsState,
    onOpenParty: (ContentAddress) -> Unit,
    compact: Boolean,
    modifier: Modifier,
) {
    SoonPage(
        title = stringResource(Res.string.elections_slot_candidate_title),
        text = stringResource(Res.string.elections_slot_candidate_text),
        compact = compact,
        modifier = modifier.testTag(ElectionsTags.SLOT + "candidat"),
        onBack = { state.back() },
    )
}

/** A page to come: its title, then one white card that says what will be there. */
@Composable
private fun SoonPage(title: String, text: String, compact: Boolean, modifier: Modifier, onBack: (() -> Unit)? = null) {
    val palette = PpfTheme.palette
    Column(modifier.verticalScroll(rememberScrollState()).padding(if (compact) 16.dp else 24.dp)) {
        if (onBack != null) PpfTextButton(onBack, stringResource(Res.string.elections_slot_back))
        PageHeader(title)
        Spacer(Modifier.height(16.dp))
        PpfCard(Modifier.fillMaxWidth().widthIn(max = 760.dp)) {
            PpfBadge(stringResource(Res.string.elections_slot_soon), BadgeStyle.NEUTRAL)
            Spacer(Modifier.height(8.dp))
            Text(text, style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
        }
    }
}
