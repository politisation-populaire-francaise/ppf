package org.politisationpopulairefrancaise.ui.elections.actes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.core.elections.actes.MeasureVerdict
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * The result of the comparator measure by measure and the page of all the acts (D-246), on the bundled [EXEMPLE]
 * file: the verdict in words, the contradiction flagged on the act that contradicts another, the filters.
 */
@OptIn(ExperimentalTestApi::class)
class ActsViewsTest {
    private val catalog = assertNotNull(ActsCatalog.parse(File("src/jvmTest/resources/composeResources/org.politisationpopulairefrancaise.ui.resources/files/actes/actes.json").readText()))
    private val candidates = listOf(
        ActsCandidate("alex-modele", "Alex Modèle"),
        ActsCandidate("camille-exemple", "Camille Exemple"),
        ActsCandidate("dominique-fictif", "Dominique Fictif"),
        ActsCandidate("sacha-temoin", "Sacha Témoin"),
    )

    private fun has(text: String) = hasText(text, substring = true) or hasAnyDescendant(hasText(text, substring = true))

    private fun ComposeUiTest.result(measure: String) {
        setContent {
            Box(Modifier.requiredSize(420.dp, 760.dp)) {
                MeasuresResult(catalog, candidates, measure, onMeasure = {}, onOpenActs = { _, _ -> })
            }
        }
        waitForIdle()
    }

    /** The cards are items of a list: one below the window is composed once brought into view. */
    private fun ComposeUiTest.bring(candidate: String) {
        onNodeWithTag(ActsTags.RESULT).performScrollToNode(hasTestTag(ActsTags.card(candidate)))
        waitForIdle()
    }

    @Test
    fun theBundledFileHoldsTheComplexCases() {
        assertEquals(true, catalog.isExample)
        val verdicts = catalog.measures.flatMap { measure -> candidates.map { catalog.record(it.id, measure).verdict } }.toSet()
        assertEquals(MeasureVerdict.entries.toSet(), verdicts)
        candidates.forEach { assertEquals(true, catalog.programmes.getValue(it.id).size >= 10, "ten points at least for ${it.id}") }
    }

    @Test
    fun eachCandidateGetsAVerdictInWords() = runComposeUiTest {
        result("referendum-citoyen")
        onNodeWithTag(ActsTags.verdict("alex-modele")).assert(has("Pour"))
        onNodeWithTag(ActsTags.verdict("camille-exemple")).assert(has("S’est contredit"))
        bring("dominique-fictif")
        onNodeWithTag(ActsTags.verdict("dominique-fictif")).assert(has("Aucune position trouvée"))
        // No score, no ranking, and never the word.
        onAllNodes(hasText("mensonge", substring = true, ignoreCase = true)).assertCountEquals(0)
        onAllNodes(hasText("%", substring = true)).assertCountEquals(0)
    }

    @Test
    fun aCandidateAgainstIsSaidAgainst() = runComposeUiTest {
        val (measure, candidate) = catalog.measures.firstNotNullOf { measure ->
            candidates.firstOrNull { catalog.record(it.id, measure).verdict == MeasureVerdict.AGAINST }?.let { measure to it }
        }
        result(measure.id)
        bring(candidate.id)
        onNodeWithTag(ActsTags.verdict(candidate.id)).assert(has("Contre"))
    }

    @Test
    fun theContradictionIsFlaggedOnTheActThatContradictsAVote() = runComposeUiTest {
        result("referendum-citoyen")
        onNodeWithTag(ActsTags.contradiction("camille-exemple-referendum-citoyen-interview-2026-11-12"), useUnmergedTree = true).assert(has("Contredit son vote du 3 mars 2025"))
        onNodeWithTag(ActsTags.contradiction("alex-modele-referendum-citoyen-vote-2025-03-03")).assertDoesNotExist()
    }

    @Test
    fun thePageOfActsFiltersByKind() = runComposeUiTest {
        setContent {
            Box(Modifier.requiredSize(420.dp, 760.dp)) { ActsPage(catalog, candidates[1], "referendum-citoyen", onBack = {}) }
        }
        waitForIdle()
        val programme = ActsTags.act("camille-exemple-referendum-citoyen-programme-2022-04-10")
        val vote = ActsTags.act("camille-exemple-referendum-citoyen-vote-2025-03-03")
        val speech = ActsTags.act("camille-exemple-referendum-citoyen-discours-2025-01-14")
        onNodeWithTag(ActsTags.verdict("camille-exemple")).assert(has("S’est contredit"))
        listOf(programme, vote, speech).forEach { onNodeWithTag(it).assertExists() }

        onNodeWithTag(ActsTags.filter("votes")).performClick()
        waitForIdle()
        onNodeWithTag(vote).assertExists()
        onNodeWithTag(programme).assertDoesNotExist()
        onNodeWithTag(speech).assertDoesNotExist()

        onNodeWithTag(ActsTags.filter("programmes")).performClick()
        waitForIdle()
        onNodeWithTag(programme).assertExists()
        onNodeWithTag(vote).assertDoesNotExist()

        onNodeWithTag(ActsTags.filter("paroles")).performClick()
        waitForIdle()
        onNodeWithTag(speech).assertExists()
        onNodeWithTag(ActsTags.act("camille-exemple-referendum-citoyen-interview-2026-11-12")).assertExists()
        onNodeWithTag(vote).assertDoesNotExist()

        onNodeWithTag(ActsTags.filter("tout")).performClick()
        waitForIdle()
        listOf(programme, vote, speech).forEach { onNodeWithTag(it).assertExists() }
    }

    @Test
    fun aCandidateWithoutAnyActSaysSo() = runComposeUiTest {
        setContent {
            Box(Modifier.requiredSize(420.dp, 900.dp)) { ActsPage(catalog, candidates[2], "referendum-citoyen", onBack = {}) }
        }
        waitForIdle()
        onNodeWithTag(ActsTags.verdict("dominique-fictif")).assert(has("Aucune position trouvée"))
        onNodeWithTag(ActsTags.EMPTY).assertExists()
    }
}
