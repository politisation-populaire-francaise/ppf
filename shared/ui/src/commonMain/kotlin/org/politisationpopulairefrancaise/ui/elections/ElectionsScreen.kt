package org.politisationpopulairefrancaise.ui.elections

import org.politisationpopulairefrancaise.ui.elections.actes.ActsCandidate
import org.politisationpopulairefrancaise.ui.elections.actes.ActsPage
import org.politisationpopulairefrancaise.ui.elections.actes.rememberActsCatalog
import org.politisationpopulairefrancaise.ui.elections.reel.RealDeciderState
import androidx.compose.runtime.LaunchedEffect
import org.politisationpopulairefrancaise.ui.elections.reel.RealDeciderScreen
import org.politisationpopulairefrancaise.ui.elections.reel.RealTags
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.reel_back_to_real
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import org.politisationpopulairefrancaise.ui.elections.reel.rememberRealDeciderSheets
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.CancellationException
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.elections.candidat.CandidatePage
import org.politisationpopulairefrancaise.ui.elections.comparateur.ElectionsComparatorPage
import org.politisationpopulairefrancaise.ui.elections.comparateur.rememberElectionsComparatorLoader
import org.politisationpopulairefrancaise.ui.elections.scrutin.ScrutinContentsLoader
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
 * The comparison (ticked candidates and criteria, step, « Reprendre ma comparaison ») lives in [state], which the
 * shell keeps for the whole run: coming back from a candidate's sheet, from a party opened in "Voir" or from the
 * messages finds it as it was. It stays in memory on the device and is never sent anywhere.
 */
@Composable
fun ElectionsScreen(
    dependencies: AppDependencies,
    state: ElectionsState,
    @Suppress("UNUSED_PARAMETER") windowClass: WindowClass,
    modifier: Modifier = Modifier,
    /** Opens the sheet of a party in "Voir", where each party has one: every party named on a page is a link to it. */
    onOpenParty: (ContentAddress) -> Unit = {},
    /** Opens another space of the application (the sheet's « Ouvrir Voir » to download the votes of the assemblies). */
    onNavigate: ((Space) -> Unit)? = null,
) {
    SystemBack(enabled = state.stack.isNotEmpty()) { state.back() }
    // The caller's modifier may carry its own test tag (the shell's, and the first one wins): the screen's goes on an inner box.
    Box(modifier.fillMaxSize().background(PpfTheme.palette.surface1)) { Box(Modifier.fillMaxSize().testTag(ElectionsTags.SCREEN)) {
        val page = Modifier.fillMaxSize()
        // The real sheets of the server (D-277), when the device holds them: the home of the space. Without them, the
        // comparator says the sheets come from the server (no fictional candidate is bundled with the application).
        val real = rememberRealDeciderSheets(dependencies)
        if (real != null && state.current == ElectionsDestination.Comparator && !state.real.showExamples) {
            // The application bundles no fictional candidate: the demonstration is offered only where examples are read.
            val examples = rememberElectionsComparatorLoader(dependencies).contents?.decider?.comparators?.isNotEmpty() == true
            RealDeciderScreen(real, state.real, onOpenExamples = if (examples) ({ state.real.showExamples = true }) else null, modifier = page)
            return@Box
        }
        // « Comparer les candidats » of the page of a ballot: the comparison of the real sheets when the device holds them.
        val compareFrom = state.current as? ElectionsDestination.CompareFrom
        if (real != null && compareFrom != null) {
            LaunchedEffect(compareFrom) { state.real.tab = RealDeciderState.COMPARE_TAB }
            RealDeciderScreen(real, state.real, onOpenExamples = null, modifier = page)
            return@Box
        }
        // The demonstration opened from the real sheets: one link, and the back button, lead back to them.
        val backToReal = real != null && state.real.showExamples && state.current == ElectionsDestination.Comparator
        SystemBack(enabled = backToReal) { state.real.showExamples = false }
        if (backToReal) {
            Column(page) {
                PpfTextLink(
                    stringResource(Res.string.reel_back_to_real),
                    { state.real.showExamples = false },
                    Modifier.padding(horizontal = PpfTheme.spacing.pageMargin).testTag(RealTags.BACK_TO_REAL),
                )
                ElectionsComparatorPage(
                    dependencies = dependencies,
                    onOpenCandidate = { state.openCandidate(it) },
                    onOpenParty = onOpenParty,
                    onOpenCandidateTab = { candidate, tab -> state.openCandidate(candidate, tab) },
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    state = state.comparator,
                    onOpenActs = { candidate, name, measure -> state.open(ElectionsDestination.Acts(candidate, name, measure)) },
                )
            }
            return@Box
        }
        when (val destination = state.current) {
            // The home and the comparator opened above a page: the same page, the same comparison.
            ElectionsDestination.Comparator, is ElectionsDestination.CompareFrom -> ElectionsComparatorPage(
                dependencies = dependencies,
                onOpenCandidate = { state.openCandidate(it) },
                onOpenParty = onOpenParty,
                onOpenCandidateTab = { candidate, tab -> state.openCandidate(candidate, tab) },
                modifier = page,
                state = state.comparator,
                onOpenActs = { candidate, name, measure -> state.open(ElectionsDestination.Acts(candidate, name, measure)) },
            )
            is ElectionsDestination.Acts -> {
                // Read from the device only: which candidate and which measure are looked at never leaves it.
                val acts = rememberActsCatalog()
                if (acts != null) {
                    ActsPage(acts, ActsCandidate(destination.candidate.identifier, destination.name), destination.measure, onBack = { state.back() }, modifier = page)
                }
            }
            is ElectionsDestination.Scrutin -> key(destination) {
                val kind = ElectionKind.fromId(destination.id) ?: ElectionKind.PRESIDENTIELLE
                ScrutinPage(
                    kind = kind,
                    dependencies = dependencies,
                    onOpenCandidate = { state.openCandidate(it) },
                    onOpenParty = onOpenParty,
                    // The comparator of the candidates shown, above this page: the back button comes back here.
                    onCompare = { electionId -> state.open(ElectionsDestination.CompareFrom(electionId)) },
                    modifier = page,
                )
            }
            // Keyed by the candidate only: choosing a tab keeps the sheet as it is (its filters, what is unfolded).
            is ElectionsDestination.Candidate -> key(destination.address) {
                val tabs = remember { OpenedTab() }
                CandidatePage(
                    candidate = destination.address,
                    dependencies = dependencies,
                    onCompareWith = state::compareWith,
                    onOpenParty = onOpenParty,
                    onBack = { state.back() },
                    modifier = page,
                    initialTab = tabs.asked(destination.tab),
                    onNavigate = onNavigate,
                    // The tab chosen is written in the stack, so that coming back to the sheet (from "Voir", from the
                    // menu of another space) opens it on that tab again.
                    onTabChange = { tab ->
                        tabs.chosen = tab
                        state.openCandidate(destination.address, tab)
                    },
                )
            }
        }
    } }
}

/**
 * The ballot of « Élections » whose dates are those of the election [electionId] of the electoral calendar (a
 * reminder set on its page), read from the device; null when none is (a by-election, a past election) or when the
 * contents cannot be read. Nothing is asked to the server.
 */
internal suspend fun ballotOfElection(dependencies: AppDependencies, electionId: String): ElectionKind? {
    val contents = try {
        ScrutinContentsLoader.load(dependencies.contentStore, dependencies.editorialTrust)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        return null
    }
    return contents.scrutins.all.firstOrNull { it.calendarElection == electionId }?.kind
}

/**
 * Tells a tab asked by a link (the sheet moves to it) from the tab the person chose on the sheet itself (already on
 * screen: giving it back to the sheet could move it back to an older choice when two tabs are touched in a row).
 */
private class OpenedTab {
    private var shown: String? = null

    /** The tab the person chose last on the sheet, as written in the stack; forgotten when a link asks for another. */
    var chosen: String? = null

    /** The tab to open the sheet on, for the tab written in the stack. */
    fun asked(tab: String?): String? {
        if (tab != chosen) {
            shown = tab
            chosen = null
        }
        return shown
    }
}
