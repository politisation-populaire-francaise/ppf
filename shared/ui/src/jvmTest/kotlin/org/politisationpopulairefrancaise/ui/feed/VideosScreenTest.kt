package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/** « Vidéos » (D-247, D-280): without a published video, a finite series of [EXEMPLE] posters marked « Exemples ». */
@OptIn(ExperimentalTestApi::class)
class VideosScreenTest {

    @Test
    fun theViewSaysBientotAndWhereWeAreInTheFiniteSeries() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(360.dp, 760.dp)) { PpfTheme(darkTheme = false) { VideosScreen(WindowClass.of(360f, 760f)) } } }
        waitForIdle()
        onNodeWithTag(VideosTags.SOON).assert(hasText("Exemples", substring = true))
        onNodeWithTag(VideosTags.POSITION + 0).assert(hasText("Sous-titres activés · vidéo 1 sur 3"))
        // Nothing plays yet: no action is open.
        onAllNodesWithContentDescription("J’aime").onFirst().assertIsNotEnabled()
        onNodeWithTag(VideosTags.PAGER).performTouchInput { swipeUp() }
        waitForIdle()
        onNodeWithTag(VideosTags.POSITION + 1).assert(hasText("Sous-titres activés · vidéo 2 sur 3"))
        // On a phone the series is swiped: no arrows.
        assertEquals(0, onAllNodesWithTag(VideosTags.NEXT).fetchSemanticsNodes().size)
    }

    @Test
    fun onAComputerTwoArrowsGoThroughTheSeriesAndItEnds() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(1000.dp, 740.dp)) { PpfTheme(darkTheme = false) { VideosScreen(WindowClass.of(1000f, 740f)) } } }
        waitForIdle()
        repeat(2) {
            onNodeWithTag(VideosTags.NEXT).performClick()
            waitForIdle()
        }
        onNodeWithTag(VideosTags.POSITION + 2).assert(hasText("Sous-titres activés · vidéo 3 sur 3"))
    }
}
