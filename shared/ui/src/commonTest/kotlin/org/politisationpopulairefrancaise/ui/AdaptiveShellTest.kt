package org.politisationpopulairefrancaise.ui

import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.ui.agir.calls.CallTags
import org.politisationpopulairefrancaise.ui.agir.manifestation.ManifestationTags
import org.politisationpopulairefrancaise.ui.components.WordmarkTags
import org.politisationpopulairefrancaise.ui.content.ComprendreTags
import org.politisationpopulairefrancaise.ui.decider.DeciderTags
import org.politisationpopulairefrancaise.ui.endirect.EnDirectTags
import org.politisationpopulairefrancaise.ui.shell.FullMenu
import org.politisationpopulairefrancaise.ui.shell.sideBarMoreTag
import org.politisationpopulairefrancaise.ui.shell.Rubric
import org.politisationpopulairefrancaise.ui.shell.ShellTags
import org.politisationpopulairefrancaise.ui.shell.openMenuLine
import org.politisationpopulairefrancaise.ui.shell.openRubric
import org.politisationpopulairefrancaise.ui.shell.openSpace
import org.politisationpopulairefrancaise.ui.shell.openView
import org.politisationpopulairefrancaise.ui.shell.rubricTag
import org.politisationpopulairefrancaise.ui.shell.toggleMenuRubric
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the layouts of the adaptive shell (D-242 to D-244): phone, phone in landscape, tablet and
 * desktop. The window is simulated by constraining the size of the app.
 */
@OptIn(ExperimentalTestApi::class)
class AdaptiveShellTest {

    private val words = listOf("S’informer", "Agir", "Carte", "Décider", "Ensemble")

    /** The five rubrics, in the owner's order and with the same words, from the start edge (or the top) on. */
    private fun ComposeUiTest.assertTheFiveRubricsInOrder(vertical: Boolean) {
        assertEquals(listOf(Rubric.INFORMER, Rubric.AGIR, Rubric.CARTE, Rubric.DECIDER, Rubric.ENSEMBLE), Rubric.entries.toList())
        val bounds = Rubric.entries.mapIndexed { index, rubric ->
            onNodeWithTag(ShellTags.rubric(rubric)).assertIsDisplayed().assert(hasText(words[index])).fetchSemanticsNode().boundsInRoot
        }
        bounds.zipWithNext().forEach { (a, b) -> assertTrue(if (vertical) a.bottom <= b.top + 0.5f else a.right <= b.left + 0.5f, "the rubrics follow each other") }
    }

    @Test
    fun phoneOpensOnTheLiveHomeWithTheFiveRubricsInTheBottomBar() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(360.dp, 700.dp)) { PpfApp() } }
        onNodeWithTag(ShellTags.SHELL_COMPACT).assertExists()
        onNodeWithTag(ShellTags.BOTTOM_BAR).assertIsDisplayed()
        assertTheFiveRubricsInOrder(vertical = false)
        // D-242: the application arrives on « S'informer », « En direct ».
        onNodeWithTag(ShellTags.rubric(Rubric.INFORMER)).assertIsSelected()
        onNodeWithTag(ShellTags.navItem(Space.EN_DIRECT)).assertIsSelected()
        onNodeWithTag(EnDirectTags.SCREEN).assertExists()

        // D-244: the full menu, the notifications, the red AIDE button and the avatar; the messages left the top bar.
        onNodeWithTag(ShellTags.MENU_BUTTON).assertIsDisplayed()
        onNodeWithTag(ShellTags.NOTIFICATIONS).assertIsDisplayed()
        onNodeWithTag(ManifestationTags.HELP_BUTTON).assertIsDisplayed()
        onNodeWithTag(ShellTags.navItem(Space.MON_ESPACE)).assertIsDisplayed()
        onNodeWithTag(ShellTags.navItem(Space.MESSAGES)).assertDoesNotExist()

        // The full menu, with the disclaimer: nothing already built is removed (D-210).
        onNodeWithTag(ShellTags.MENU_BUTTON).performClick()
        waitForIdle()
        for (group in FullMenu.groups) onNodeWithTag(rubricTag(group.rubric)).assertExists()
        onNodeWithTag(ShellTags.subItem("elections-une")).assertIsDisplayed()
        onNodeWithText("Plateforme citoyenne indépendante, sans lien avec l’État ni le gouvernement.").assertExists()
    }

    @Test
    fun theTabsOfEachRubricSwitchItsViews() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(360.dp, 700.dp)) { PpfApp() } }
        for (rubric in Rubric.entries) for (view in rubric.views.filterNot { it.isSoon }) {
            openView(rubric, view.id)
            val case = "${rubric.id}, ${view.id}"
            onNodeWithTag(ShellTags.rubric(rubric)).assertIsSelected()
            val tab = onNodeWithTag(ShellTags.view(rubric, view)).assertIsSelected()
            // A row of tabs wider than a phone scrolls: the tab is measured once on screen, not clipped by the edge.
            tab.performScrollTo()
            assertTrue(tab.fetchSemanticsNode().touchBoundsInRoot.height >= 48 * density.density - 0.5f, "$case: a 48 dp tab")
            // One tab only is marked.
            val selected = rubric.views.count { other ->
                onAllNodesWithTag(ShellTags.view(rubric, other)).fetchSemanticsNodes().any { it.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Selected) == true }
            }
            assertEquals(1, selected, "$case: one tab marked")
        }
        // The map has one screen: no tab under the top bar.
        openRubric(Rubric.CARTE)
        onNodeWithTag(ShellTags.rubric(Rubric.CARTE)).assertIsSelected()
        onNodeWithTag(ShellTags.VIEW_TABS).assertDoesNotExist()
    }

    @Test
    fun theTabsOpenTheirScreens() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(360.dp, 700.dp)) { PpfApp() } }
        openView(Rubric.INFORMER, "comprendre")
        onNodeWithTag(ComprendreTags.HOME).assertExists()
        openView(Rubric.AGIR, "appels")
        onNodeWithTag(CallTags.SCREEN).assertExists()
        // On its own, the wall has no way back to the home of Agir.
        onNodeWithTag(CallTags.BACK).assertDoesNotExist()
        openView(Rubric.DECIDER, "a-la-une")
        onNodeWithTag(DeciderTags.SCREEN).assertExists()
        openView(Rubric.DECIDER, "revendications")
        onNodeWithText("Aucune revendication pour l’instant.").assertExists() // no local database in this test
        openView(Rubric.ENSEMBLE, "fil")
        onNodeWithText("Créer mon compte").assertExists() // no account: the composer is replaced by an invitation
        openView(Rubric.ENSEMBLE, "messages")
        onNodeWithText("Conversations privées et de groupe").assertExists()
    }

    @Test
    fun theVideosOpenTheirScreenWhichSaysSoonItself() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(360.dp, 700.dp)) { PpfApp() } }
        openView(Rubric.ENSEMBLE, "videos")
        onNodeWithTag(ShellTags.view(Rubric.ENSEMBLE, Rubric.ENSEMBLE.view("videos"))).assertIsSelected()
        onNodeWithTag(ShellTags.view(Rubric.ENSEMBLE, Rubric.ENSEMBLE.view("fil"))).assertIsNotSelected()
        onNodeWithTag("videos-pager").assertExists()
        // Back to the feed by its tab.
        openView(Rubric.ENSEMBLE, "fil")
        onNodeWithTag("videos-pager").assertDoesNotExist()
    }

    @Test
    fun theCurrentRubricTouchedAgainComesBackToItsFirstView() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(360.dp, 700.dp)) { PpfApp() } }
        openView(Rubric.INFORMER, "comprendre")
        // Another rubric, then back: the rubric is where it was left.
        openRubric(Rubric.DECIDER)
        openRubric(Rubric.INFORMER)
        onNodeWithTag(ShellTags.navItem(Space.COMPRENDRE)).assertIsSelected()
        // Touched again: its first view, « En direct ».
        openRubric(Rubric.INFORMER)
        onNodeWithTag(ShellTags.navItem(Space.EN_DIRECT)).assertIsSelected()
        onNodeWithTag(EnDirectTags.SCREEN).assertExists()
    }

    @Test
    fun theNameIsShortOnASmallPhoneAndWholeOnLargerWindows() {
        runComposeUiTest {
            setContent { Box(Modifier.requiredSize(360.dp, 700.dp)) { PpfApp() } }
            waitForIdle()
            onNodeWithTag(WordmarkTags.WORDMARK).assertIsDisplayed().assertTextEquals("PPF")
        }
        for ((width, height) in listOf(800 to 740, 1000 to 740)) runComposeUiTest {
            setContent { Box(Modifier.requiredSize(width.dp, height.dp)) { PpfApp() } }
            waitForIdle()
            val shown = onNodeWithTag(WordmarkTags.WORDMARK).assertIsDisplayed().fetchSemanticsNode()
                .config[androidx.compose.ui.semantics.SemanticsProperties.Text].joinToString("") { it.text }
            assertEquals("PolitisationPopulaireFrançaise", shown.replace("\n", "").replace(" ", ""), "$width dp: the whole name")
        }
    }

    @Test
    fun phoneInLandscapeUsesAShortRailAndTheMenu() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(780.dp, 360.dp)) { PpfApp() } }
        onNodeWithTag(ShellTags.SHELL_MEDIUM).assertExists()
        onNodeWithTag(ShellTags.NAV_RAIL).assertExists()
        onNodeWithTag(ShellTags.BOTTOM_BAR).assertDoesNotExist()
        // The five rubrics are all visible without scrolling, the rest is in the tabs and in the menu.
        assertTheFiveRubricsInOrder(vertical = true)
        onNodeWithTag(ManifestationTags.HELP_BUTTON).assertIsDisplayed()
        onNodeWithTag(ShellTags.MENU_BUTTON).assertIsDisplayed()
        openSpace(Space.DECIDER)
        onNodeWithTag(DeciderTags.SCREEN).assertExists()
    }

    @Test
    fun aWidePhoneInLandscapeDoesNotGetTheDesktopLayout() = runComposeUiTest {
        // A 412 dp phone turned in landscape is wider than 840 dp.
        setContent { Box(Modifier.requiredSize(915.dp, 412.dp)) { PpfApp() } }
        onNodeWithTag(ShellTags.SHELL_EXPANDED).assertDoesNotExist()
        onNodeWithTag(ShellTags.SHELL_MEDIUM).assertExists()
        assertTheFiveRubricsInOrder(vertical = true)
    }

    @Test
    fun tabletLayoutHasTheRailTheSameTopBarAndTheFullMenu() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(800.dp, 740.dp)) { PpfApp() } }
        onNodeWithTag(ShellTags.SHELL_MEDIUM).assertExists()
        assertTheFiveRubricsInOrder(vertical = true)
        for (tag in listOf(ShellTags.MENU_BUTTON, ShellTags.NOTIFICATIONS, ManifestationTags.HELP_BUTTON, ShellTags.navItem(Space.MON_ESPACE))) onNodeWithTag(tag).assertIsDisplayed()
        openRubric(Rubric.DECIDER)
        onNodeWithTag(DeciderTags.SCREEN).assertExists()
        // D-244: the full menu is reachable on tablets too, with every line.
        onNodeWithTag(ShellTags.MENU_BUTTON).performClick()
        waitForIdle()
        onNodeWithTag(rubricTag(Rubric.DECIDER)).assertIsDisplayed()
        onNodeWithTag(ShellTags.subItem("constitution")).assertExists()
    }

    @Test
    fun desktopLayoutHasASideBarWithTheRubricsAndTheFullMenu() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(1000.dp, 740.dp)) { PpfApp() } }
        onNodeWithTag(ShellTags.SHELL_EXPANDED).assertExists()
        onNodeWithTag(ShellTags.NAV_DRAWER).assertExists()
        assertTheFiveRubricsInOrder(vertical = true)
        // The full menu is in the side bar: no menu button.
        onNodeWithTag(ShellTags.MENU_BUTTON).assertDoesNotExist()
        for (group in FullMenu.groups) onNodeWithTag(rubricTag(group.rubric)).assertExists()
        for (tag in listOf(ShellTags.NOTIFICATIONS, ManifestationTags.HELP_BUTTON, ShellTags.navItem(Space.MON_ESPACE))) onNodeWithTag(tag).assertIsDisplayed()
        openSpace(Space.DECIDER)
        onNodeWithTag(DeciderTags.SCREEN).assertExists()
    }

    @Test
    fun aRubricOfTheMenuUnfoldsItsLinesThenFoldsThem() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(1000.dp, 740.dp)) { PpfApp() } }
        // The rubric of the current screen is unfolded, the others stay folded until they are touched.
        onNodeWithTag(ShellTags.subItem("en-direct")).assertExists()
        onNodeWithTag(ShellTags.subItem("constitution")).assertDoesNotExist()
        // A long rubric of the side bar shows its first lines, then « N de plus » for the others.
        onNodeWithTag(ShellTags.subItem("cap")).assertDoesNotExist()
        onNodeWithTag(sideBarMoreTag(Rubric.INFORMER)).performClick()
        waitForIdle()
        onNodeWithTag(ShellTags.subItem("cap")).assertExists()
        toggleMenuRubric(Rubric.DECIDER)
        onNodeWithTag(ShellTags.subItem("constitution")).assertExists()
        onNodeWithTag(ShellTags.subItem("en-direct")).assertDoesNotExist()
        toggleMenuRubric(Rubric.DECIDER)
        onNodeWithTag(ShellTags.subItem("constitution")).assertDoesNotExist()
        // A line opens its page, and its rubric is then the current one.
        openMenuLine("cap")
        onNodeWithTag(ComprendreTags.HOME).assertExists()
        onNodeWithTag(ShellTags.navItem(Space.COMPRENDRE)).assertIsSelected()
    }
}
