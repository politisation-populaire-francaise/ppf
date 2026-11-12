package org.politisationpopulairefrancaise.ui.elections

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.elections.candidat.CandidatePage
import org.politisationpopulairefrancaise.ui.elections.comparateur.ElectionsComparatorPage
import org.politisationpopulairefrancaise.ui.elections.comparateur.rememberElectionsComparatorState
import org.politisationpopulairefrancaise.ui.elections.scrutin.ScrutinPage
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of the host of « Élections ». */
object ElectionsTags {
    const val SCREEN = "elections-screen"
}

/**
 * The space « Élections » (owner's request of 12 November 2026): the comparator of candidates as its
 * home, the page of each ballot, the sheet of a candidate. This host only decides which page is on
 * screen ([ElectionsState]) and wires the pages together. The back button (or the system's) closes the
 * open page.
 *
 * The state of the comparator (ticked candidates and criteria) lives here, above the pages, so that
 * coming back from a candidate's sheet resumes the comparison (« Reprendre ma comparaison »); it stays
 * in memory on the device and is never sent anywhere.
 */
@Composable
fun ElectionsScreen(
    dependencies: AppDependencies,
    state: ElectionsState,
    @Suppress("UNUSED_PARAMETER") windowClass: WindowClass,
    modifier: Modifier = Modifier,
    /** Opens the sheet of a party in "Voir", where each party has one: every party named on a page is a link to it. */
    onOpenParty: (ContentAddress) -> Unit = {},
) {
    SystemBack(enabled = state.stack.isNotEmpty()) { state.back() }
    val comparator = rememberElectionsComparatorState()
    // The caller's modifier may carry its own test tag (the shell's, and the first one wins): the screen's goes on an inner box.
    Box(modifier.fillMaxSize().background(PpfTheme.palette.surface1)) { Box(Modifier.fillMaxSize().testTag(ElectionsTags.SCREEN)) {
        val page = Modifier.fillMaxSize()
        when (val destination = state.current) {
            ElectionsDestination.Comparator -> ElectionsComparatorPage(
                dependencies = dependencies,
                preselected = state.preselected,
                onOpenCandidate = { state.openCandidate(it) },
                onOpenParty = onOpenParty,
                onOpenCandidateTab = { candidate, tab -> state.openCandidate(candidate, tab) },
                modifier = page,
                state = comparator,
            )
            is ElectionsDestination.Scrutin -> key(destination) {
                val kind = ElectionKind.fromId(destination.id) ?: ElectionKind.PRESIDENTIELLE
                ScrutinPage(
                    kind = kind,
                    dependencies = dependencies,
                    onOpenCandidate = { state.openCandidate(it) },
                    onOpenParty = onOpenParty,
                    onCompare = { state.home() },
                    modifier = page,
                )
            }
            // Keyed by the tab too: a link to another tab of the sheet on screen opens it on that tab.
            is ElectionsDestination.Candidate -> key(destination) {
                CandidatePage(
                    candidate = destination.address,
                    dependencies = dependencies,
                    onCompareWith = state::compareWith,
                    onOpenParty = onOpenParty,
                    onBack = { state.back() },
                    modifier = page,
                    initialTab = destination.tab,
                )
            }
        }
    } }
}
