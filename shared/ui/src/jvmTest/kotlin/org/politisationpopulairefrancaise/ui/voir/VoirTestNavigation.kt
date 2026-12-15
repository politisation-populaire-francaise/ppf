package org.politisationpopulairefrancaise.ui.voir

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.politisationpopulairefrancaise.ui.shell.Rubric
import org.politisationpopulairefrancaise.ui.shell.openView

/** Opens a pillar of « Voir » through the text tabs of the rubric « S'informer » (D-245: no second row of tabs). */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openPillar(view: String) {
    openView(Rubric.INFORMER, view)
    waitForIdle()
}

/**
 * Makes the node tagged [tag] reachable from the home of « Le pouvoir »: when it is not on the page
 * shown, looks for it in each list of « Explorer » (public persons, parties, texts) and stays there.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.findInPower(tag: String) {
    fun there() = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    if (there()) return
    // From a list or a sheet opened earlier: back to the home of the pillar first.
    repeat(4) {
        if (onAllNodesWithTag(VoirTags.seeAll("people")).fetchSemanticsNodes().isEmpty() && onAllNodesWithTag(VoirTags.BACK).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(VoirTags.BACK).performClick()
            waitForIdle()
        }
    }
    for (list in listOf("people", "parties", "bills")) {
        if (onAllNodesWithTag(VoirTags.seeAll(list)).fetchSemanticsNodes().isEmpty()) continue
        onNodeWithTag(VoirTags.seeAll(list)).performScrollTo().performClick()
        waitForIdle()
        if (there()) return
        onNodeWithTag(VoirTags.BACK).performClick()
        waitForIdle()
    }
}
