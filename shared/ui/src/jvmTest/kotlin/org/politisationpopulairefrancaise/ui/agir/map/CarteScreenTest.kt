package org.politisationpopulairefrancaise.ui.agir.map

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.agir.agenda.AgendaPeriod
import org.politisationpopulairefrancaise.core.agir.agenda.AgendaQuery
import org.politisationpopulairefrancaise.core.agir.agenda.MobilizationType
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaClock
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaTags
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** The rubric « Carte » alone, on the bundled examples of the agenda (Friday 13 November 2026, 10 h). */
@Composable
internal fun TestCarte(device: MapDevice, width: Int, height: Int, dark: Boolean = false, onReady: (AgendaLibrary) -> Unit = {}) {
    val scope = rememberCoroutineScope()
    val agenda = remember {
        AgendaLibrary(device.store, device.state, EditorialTrust.bundledExamples(), device.server, scope) { AgendaClock.NOW }.also { it.start() }
    }
    val session = remember { AccountSession(device.identityStore, scope).also { it.start() } }
    remember { onReady(agenda) }
    PpfTheme(darkTheme = dark) {
        Box(Modifier.requiredSize(width.dp, height.dp)) {
            CarteScreen(
                dependencies = device.dependencies,
                session = session,
                windowClass = WindowClass.of(widthDp = width.toFloat(), heightDp = height.toFloat()),
                agenda = agenda,
            )
        }
    }
}

/**
 * The rubric « Carte » (D-242, D-245): the map fills the screen under one line of search and a few
 * quiet words; a touched point lifts a sheet with one card and one filled button; « Liste » shows the
 * same cards; where no map can be drawn the list stands alone with an honest sentence.
 */
@OptIn(ExperimentalTestApi::class)
@org.junit.FixMethodOrder(org.junit.runners.MethodSorters.NAME_ASCENDING)
class CarteScreenTest {
    private val paris = "rassemblement-services-publics-paris-2026-11-14"
    private val strike = "greve-transports-2026-11-26"

    /** Runs first: the first composition of a run also loads Compose, Skiko and the resources. */
    @Test
    fun a0WarmUp() = runComposeUiTest {
        setContent { CompositionLocalProvider(LocalAgendaMapRenderer provides FakeMapRenderer()) { TestCarte(MapDevice(), 360, 740) } }
        runCatching { waitUntil(timeoutMillis = 50_000) { points() >= 7 } }
    }

    /** How many points the fake map shows (each is a button tagged "fake-point-…"). */
    private fun ComposeUiTest.points(): Int = onAllNodes(
        SemanticsMatcher("a fake point") { node -> node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("fake-point-") == true },
    ).fetchSemanticsNodes().size

    private fun ComposeUiTest.show(renderer: AgendaMapRenderer?, width: Int = 360, height: Int = 740, onReady: (AgendaLibrary) -> Unit = {}) {
        setContent { CompositionLocalProvider(LocalAgendaMapRenderer provides renderer) { TestCarte(MapDevice(), width, height, onReady = onReady) } }
        if (renderer != null) {
            waitUntil(timeoutMillis = 50_000) { points() >= 7 }
        } else {
            waitUntil(timeoutMillis = 50_000) { onAllNodesWithTag(AgendaMapTags.SELECTED + paris).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    @Test
    fun theMapFillsTheScreenUnderOneLineOfSearchAndAFewQuietWords() = runComposeUiTest {
        val renderer = FakeMapRenderer()
        show(renderer)
        // The map itself, without the header, the tabs nor the choice of the agenda.
        onNodeWithTag(AgendaMapTags.PANE).assertIsDisplayed()
        onNodeWithTag(AgendaTags.TITLE).assertDoesNotExist()
        onNodeWithTag(AgendaMapTags.VIEW_CHOICE).assertDoesNotExist()
        // The line of search: the place, how many, and the way to the filters.
        onNodeWithTag(AgendaMapTags.SEARCH_PLACE, useUnmergedTree = true).assertTextContains("Toute la France")
        onNodeWithTag(AgendaMapTags.COUNT).assertTextContains("7 mobilisations sur la carte")
        onNodeWithTag(AgendaMapTags.FILTERS).assert(hasContentDescription("Lieu et filtres : Toute la France"))
        // The quiet words: nothing chosen at first, « Liste » one touch away.
        onNodeWithTag(AgendaMapTags.PERIOD + "today").assertIsNotSelected()
        onNodeWithTag(AgendaMapTags.PERIOD + "week").assertIsNotSelected()
        onNodeWithTag(AgendaMapTags.SWITCH).assert(hasText("Liste"))
        // No sheet before a point is touched; the attribution stays visible.
        onNodeWithTag(AgendaMapTags.SELECTION).assertDoesNotExist()
        onNodeWithTag(AgendaMapTags.ATTRIBUTION).assertIsDisplayed()
        assertEquals(7, assertNotNull(renderer.last).pointCount)
    }

    @Test
    fun aTouchedPointLiftsASheetWithOneCardAndOneFilledButton() = runComposeUiTest {
        val renderer = FakeMapRenderer()
        show(renderer)
        onNodeWithTag("fake-point-$paris").performClick()
        waitForIdle()
        onNodeWithTag(AgendaMapTags.SELECTION).assertIsDisplayed()
        // One card: the label of its meaning (the type, in words), its title, its date, its place.
        onNodeWithTag(AgendaMapTags.SELECTED + paris).assertIsDisplayed()
        assertTrue(onAllNodes(hasText("Paris", substring = true)).fetchSemanticsNodes().isNotEmpty())
        // One filled button, and the attribution rides on the sheet.
        onNodeWithTag(AgendaMapTags.OPEN + paris).assert(hasText("Voir le détail")).assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        assertEquals(1, onAllNodes(hasText("Voir le détail")).fetchSemanticsNodes().size)
        onNodeWithTag(AgendaMapTags.ATTRIBUTION).assertIsDisplayed()
        assertTrue(assertNotNull(renderer.last).points.contains("\"selected\":true"))
        // The button opens the detail of the agenda; back, the map and its sheet are as they were.
        onNodeWithTag(AgendaMapTags.OPEN + paris).performClick()
        waitForIdle()
        onNodeWithTag(AgendaTags.DETAIL).assertExists()
        onNodeWithTag(AgendaTags.BACK).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(AgendaMapTags.PANE).assertExists()
        onNodeWithTag(AgendaMapTags.SELECTION).assertExists()
        // The cross closes the sheet.
        onNodeWithTag(AgendaMapTags.SELECTION_CLOSE).performClick()
        waitForIdle()
        onNodeWithTag(AgendaMapTags.SELECTION).assertDoesNotExist()
    }

    @Test
    fun theListShowsTheSameCardsAndGivesTheMapBack() = runComposeUiTest {
        show(FakeMapRenderer())
        onNodeWithTag(AgendaMapTags.SWITCH).performClick()
        waitForIdle()
        onNodeWithTag(AgendaMapTags.PANE).assertDoesNotExist()
        onNodeWithTag(CarteTags.LIST).assertIsDisplayed()
        // The same line of search and the same card as in the sheet of the map.
        onNodeWithTag(AgendaMapTags.COUNT).assertTextContains("7 mobilisations sur la carte")
        onNodeWithTag(AgendaMapTags.SELECTED + paris).assertIsDisplayed()
        onNodeWithTag(CarteTags.LIST).performScrollToNode(hasTestTag(AgendaMapTags.SELECTED + strike))
        onNodeWithTag(AgendaMapTags.SELECTED + strike).assertIsDisplayed()
        // Proposing an event stays reachable from here.
        onNodeWithTag(CarteTags.LIST).performScrollToNode(hasTestTag(CarteTags.PROPOSE))
        onNodeWithTag(CarteTags.PROPOSE).assertIsDisplayed()
        // A card opens the detail.
        onNodeWithTag(CarteTags.LIST).performScrollToNode(hasTestTag(AgendaMapTags.SELECTED + paris))
        onNodeWithTag(AgendaMapTags.SELECTED + paris).performClick()
        waitForIdle()
        onNodeWithTag(AgendaTags.DETAIL).assertExists()
        onNodeWithTag(AgendaTags.BACK).performScrollTo().performClick()
        waitForIdle()
        // « Carte » gives the map back.
        onNodeWithTag(AgendaMapTags.SWITCH).assert(hasText("Carte")).performClick()
        waitForIdle()
        onNodeWithTag(AgendaMapTags.PANE).assertExists()
    }

    @Test
    fun aQuietWordFiltersThePeriodAndASecondTouchLiftsIt() = runComposeUiTest {
        var library: AgendaLibrary? = null
        show(FakeMapRenderer()) { library = it }
        onNodeWithTag(AgendaMapTags.PERIOD + "week").performClick()
        waitForIdle()
        assertEquals(AgendaPeriod.ThisWeek, assertNotNull(library).filters.period)
        onNodeWithTag(AgendaMapTags.PERIOD + "week").assertIsSelected()
        onNodeWithTag(AgendaMapTags.FILTERS).assert(hasContentDescription("1 filtre actif", substring = true))
        onNodeWithTag(AgendaMapTags.PERIOD + "week").performClick()
        waitForIdle()
        assertEquals(AgendaPeriod.Anytime, library!!.filters.period)
        // A filter without result: one icon, one sentence, one action.
        library!!.filters = AgendaQuery(types = setOf(MobilizationType.GREVE), text = "introuvable")
        waitForIdle()
        onNodeWithTag(AgendaMapTags.EMPTY).assertExists()
        onNodeWithTag(AgendaMapTags.SEARCH_PLACE, useUnmergedTree = true).assertTextContains("introuvable")
    }

    @Test
    fun aWideWindowKeepsTheMapAndOpensTheDetailNextToIt() = runComposeUiTest {
        show(FakeMapRenderer(), width = 1200, height = 800)
        onNodeWithTag("fake-point-$strike").performClick()
        waitForIdle()
        onNodeWithTag(AgendaMapTags.OPEN + strike).performClick()
        waitForIdle()
        onNodeWithTag(AgendaTags.DETAIL).assertExists()
        onNodeWithTag(AgendaMapTags.PANE).assertExists()
    }

    @Test
    fun withoutRendererTheListStandsAloneWithAnHonestSentence() = runComposeUiTest {
        show(renderer = null, width = 1000)
        onNodeWithTag(AgendaMapTags.PANE).assertDoesNotExist()
        onNodeWithTag(CarteTags.LIST).assertIsDisplayed()
        onNodeWithTag(AgendaMapTags.SWITCH).assertDoesNotExist()
        onNodeWithTag(AgendaMapTags.UNAVAILABLE).assertExists()
        onNodeWithText("Sur cet appareil, la carte n’est pas encore disponible", substring = true).assertExists()
    }
}
