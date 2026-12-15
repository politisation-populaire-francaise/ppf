package org.politisationpopulairefrancaise.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.ui.PpfApp
import org.politisationpopulairefrancaise.ui.agir.AgirFixtures
import org.politisationpopulairefrancaise.ui.agir.camera.ProtectedCameraTags
import org.politisationpopulairefrancaise.ui.agir.kits.KitsTags
import org.politisationpopulairefrancaise.ui.agir.map.AgendaMapTags
import org.politisationpopulairefrancaise.ui.agir.map.FakeMapRenderer
import org.politisationpopulairefrancaise.ui.agir.map.LocalAgendaMapRenderer
import org.politisationpopulairefrancaise.ui.agir.solidarity.SolidarityTags
import org.politisationpopulairefrancaise.ui.agir.timer.TimerTags
import org.politisationpopulairefrancaise.ui.endirect.EnDirectTags
import org.politisationpopulairefrancaise.ui.messages.MessagesTags
import org.politisationpopulairefrancaise.ui.messages.MessagesView
import org.politisationpopulairefrancaise.ui.voir.parlement.ParliamentTags
import org.politisationpopulairefrancaise.ui.voir.parlement.WeekTags
import kotlin.test.Test

/**
 * The ways into the real pages (D-242, D-244): the map opens on its map, the lines of the full menu
 * open their own page, and the system's back leads to « S'informer », « En direct ».
 */
@OptIn(ExperimentalTestApi::class)
class ShellDeepLinkTest {

    private fun ComposeUiTest.await(tag: String) {
        waitUntil(timeoutMillis = 15_000) { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    private fun ComposeUiTest.show(width: Int = 360, input: DirectNavigationEventInput? = null) {
        val dependencies = AgirFixtures.dependencies()
        setContent {
            if (input != null) {
                val owner = LocalNavigationEventDispatcherOwner.current
                DisposableEffect(owner) {
                    owner?.navigationEventDispatcher?.addInput(input)
                    onDispose { owner?.navigationEventDispatcher?.removeInput(input) }
                }
            }
            CompositionLocalProvider(LocalAgendaMapRenderer provides FakeMapRenderer()) {
                Box(Modifier.requiredSize(width.dp, 740.dp)) { PpfApp(dependencies) }
            }
        }
        waitForIdle()
    }

    @Test
    fun theMapRubricOpensOnTheMap() = runComposeUiTest {
        show()
        openRubric(Rubric.CARTE)
        await(AgendaMapTags.VIEW_CHOICE)
        onNodeWithTag(AgendaMapTags.VIEW + "map").assertIsSelected()
        await(AgendaMapTags.MAP)
        // The agenda of « Agir » is the same screen, on its list.
        openView(Rubric.AGIR, "agenda")
        await(AgendaMapTags.VIEW_CHOICE)
        onNodeWithTag(AgendaMapTags.VIEW + "list").assertIsSelected()
    }

    @Test
    fun theLinesOfTheMenuOpenTheirOwnPage() = runComposeUiTest {
        show(width = 1000)
        val pages = listOf(
            "camera" to ProtectedCameraTags.SCREEN,
            "minuteur" to TimerTags.SCREEN,
            "entraide" to SolidarityTags.SCREEN,
            "kits" to KitsTags.SCREEN,
            "parlement" to ParliamentTags.SCREEN,
            "parlement-semaine" to WeekTags.PAGE,
            "flux" to MessagesTags.TAB + MessagesView.FLOWS.id,
        )
        for ((line, tag) in pages) {
            openMenuLine(line)
            await(tag)
        }
        onNodeWithTag(MessagesTags.TAB + MessagesView.FLOWS.id).assertIsSelected()
        onNodeWithTag(ShellTags.navItem(Space.MESSAGES)).assertIsSelected()
    }

    @Test
    fun theSystemBackLeadsToTheLiveHome() = runComposeUiTest {
        val input = DirectNavigationEventInput()
        show(input = input)
        openView(Rubric.DECIDER, "a-la-une")
        runOnIdle { input.backCompleted() }
        waitForIdle()
        onNodeWithTag(ShellTags.rubric(Rubric.INFORMER)).assertIsSelected()
        onNodeWithTag(ShellTags.navItem(Space.EN_DIRECT)).assertIsSelected()
        onNodeWithTag(EnDirectTags.SCREEN).assertExists()
    }
}
