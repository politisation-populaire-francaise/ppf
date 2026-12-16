package org.politisationpopulairefrancaise.ui.content

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo

/**
 * Opens a rubric of the home of « Comprendre » (D-245: the home shows rows, each rubric lists its
 * contents on its own page) once its row is there, and waits for its page.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openComprendreRubric(section: ComprendreSection, timeoutMillis: Long = 60_000) {
    val row = ComprendreTags.RUBRIC + section.name.lowercase()
    waitUntil(timeoutMillis = timeoutMillis) { onAllNodesWithTag(row).fetchSemanticsNodes().isNotEmpty() }
    onNodeWithTag(row).performScrollTo().performClick()
    waitUntil(timeoutMillis = timeoutMillis) { onAllNodesWithTag(ComprendreTags.RUBRIC_BACK).fetchSemanticsNodes().isNotEmpty() }
}

/** Back from a rubric to the home of « Comprendre »; nothing when the home is already shown. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.closeComprendreRubric() {
    if (onAllNodesWithTag(ComprendreTags.RUBRIC_BACK).fetchSemanticsNodes().isEmpty()) return
    onNodeWithTag(ComprendreTags.RUBRIC_BACK).performScrollTo().performClick()
    waitForIdle()
}

/**
 * Finds the node tagged [tag] in « Comprendre »: on the page shown, else in each rubric in turn
 * (the bundled contents are imported in the background, so the search is repeated until [timeoutMillis]).
 * The rubric that holds it stays open.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.findInComprendre(tag: String, timeoutMillis: Long = 60_000) {
    fun there() = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()
    val rubrics = ComprendreSection.entries.map { it.name.lowercase() } + "dossiers"
    waitUntil(timeoutMillis = timeoutMillis) {
        if (there()) return@waitUntil true
        closeComprendreRubric()
        for (rubric in rubrics) {
            val row = ComprendreTags.RUBRIC + rubric
            if (onAllNodesWithTag(row).fetchSemanticsNodes().isEmpty()) continue
            onNodeWithTag(row).performScrollTo().performClick()
            waitForIdle()
            if (there()) return@waitUntil true
            closeComprendreRubric()
        }
        false
    }
}
