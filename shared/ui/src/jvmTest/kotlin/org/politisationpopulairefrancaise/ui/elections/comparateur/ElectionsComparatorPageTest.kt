package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.elections.comparateur.CriteriaTree
import org.politisationpopulairefrancaise.core.elections.scrutins.ExampleElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.ExamplePolls
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The essential journey of the comparator of « Élections » on the fictional candidates bundled with the
 * application (all marked [EXEMPLE]): choose two candidates, tick a family, read a result. When the environment
 * variable PPF_SCREENSHOTS_DIR names a directory, the three steps (phone, light) and the table (computer) are also
 * written there as PNG files.
 */
@OptIn(ExperimentalTestApi::class)
class ElectionsComparatorPageTest {
    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File)
    private val now = ParisTime.toEpochSeconds(CivilDate(2026, 11, 12), 12, 0)

    private val contents: ComparatorContents by lazy {
        val trust = EditorialTrust.bundledExamples()
        fun read(path: String): List<Article> {
            val text = runBlocking { Res.readBytes(path) }.decodeToString()
            return Json.decodeFromString(ListSerializer(SignedEvent.serializer()), text).filter { it.verify() && trust.isTrusted(it.pubkey) }.mapNotNull(Article::from)
        }
        ComparatorContents(DeciderCatalog.from(read("files/contents/decider.json")), VoirCatalog.from(read("files/contents/voir.json")), results = ExampleElectionResults.catalog(), polls = ExamplePolls.catalog())
    }

    private fun has(text: String): SemanticsMatcher = hasText(text, substring = true) or hasAnyDescendant(hasText(text, substring = true))

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private fun ComposeUiTest.show(width: Int, height: Int, state: ElectionsComparatorState, party: (ContentAddress) -> Unit = {}, opened: (ContentAddress) -> Unit = {}) {
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = false) {
                    ElectionsComparatorContent(contents, state, preselected = emptyList(), onOpenCandidate = opened, onOpenParty = party, now = { now })
                }
            }
        }
    }

    private fun ComposeUiTest.tick(candidate: String) = onNodeWithTag(ElectionsComparatorTags.candidate(candidate)).performClick()

    @Test
    fun twoCandidatesAFamilyAndAResultOnAPhone() = runComposeUiTest {
        val state = ElectionsComparatorState()
        var opened: ContentAddress? = null
        var party: ContentAddress? = null
        show(411, 892, state, party = { party = it }) { opened = it }
        val slugs = listOf("alex-modele", "camille-exemple", "dominique-fictif", "sacha-temoin")
        // Nothing is ticked in advance; the candidates are identical cards in alphabetical order.
        slugs.forEach { onNodeWithTag(ElectionsComparatorTags.candidate(it)).assertIsOff() }
        val tops = slugs.map { onNodeWithTag(ElectionsComparatorTags.candidate(it)).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted(), tops)
        // The party of a candidate is a link to its sheet; following it ticks nothing.
        onNodeWithTag(ElectionsComparatorTags.party("alex-modele")).performClick()
        assertEquals("parti-exemple-c", party?.identifier)
        onNodeWithTag(ElectionsComparatorTags.candidate("alex-modele")).assertIsOff()
        onNodeWithTag(ElectionsComparatorTags.CONTINUE).assertIsNotEnabled().assert(has("Continuer (0)"))
        tick("alex-modele")
        onNodeWithTag(ElectionsComparatorTags.CONTINUE).assertIsNotEnabled()
        tick("camille-exemple")
        onNodeWithTag(ElectionsComparatorTags.CONTINUE).assertIsEnabled().assert(has("Continuer (2)"))
        save("elections-comparateur-1-qui")
        onNodeWithTag(ElectionsComparatorTags.CONTINUE).performClick()

        // « Quoi ? » : nothing ticked either; a family ticks all its criteria.
        onNodeWithTag(ElectionsComparatorTags.COMPARE).assertIsNotEnabled()
        onNodeWithTag(ElectionsComparatorTags.family("programme")).assertIsOff().performClick()
        onNodeWithTag(ElectionsComparatorTags.family("programme")).assertIsOn()
        assertTrue(CriteriaTree.programmeId("sante") in state.selection.criteria)
        onNodeWithTag(ElectionsComparatorTags.expand("programme")).performClick()
        onNodeWithTag(ElectionsComparatorTags.criterion(CriteriaTree.programmeId("sante"))).assertIsOn()
        save("elections-comparateur-2-quoi")
        onNodeWithTag(ElectionsComparatorTags.COMPARE).assertIsEnabled().performClick()

        // « Résultat » : the short value, an empty cell said empty, and « candidat, critère, valeur » for screen readers.
        val alex = ElectionsComparatorTags.cell("alex-modele", CriteriaTree.programmeId("sante"))
        val camille = ElectionsComparatorTags.cell("camille-exemple", CriteriaTree.programmeId("sante"))
        // The programme shows one rubric at a time; « Santé » is further down the social measures.
        onNodeWithTag(ElectionsComparatorTags.rubric("social")).assertExists()
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.programmeId("sante"))))
        onNodeWithTag(alex).assert(has("urgences de nuit"))
        onNodeWithTag(alex).assert(hasContentDescription("Alex Modèle, Santé, ", substring = true))
        onNodeWithTag(camille).assert(has("Rien de publié au 12 nov. 2026"))
        // With two candidates the card puts them face to face: the same line of the screen.
        assertEquals(onNodeWithTag(alex).fetchSemanticsNode().positionInRoot.y, onNodeWithTag(camille).fetchSemanticsNode().positionInRoot.y)
        // « Seulement les différences » does not exist outside the official figures.
        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertDoesNotExist()
        save("elections-comparateur-3-resultat")

        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertDoesNotExist()
        // The detail, its source and the way to the sheet of the candidate.
        onNodeWithTag(alex).performClick()
        onNodeWithTag(ElectionsComparatorTags.DETAIL).assert(has("example.org"))
        onNodeWithTag(ElectionsComparatorTags.DETAIL_SHEET).performClick()
        assertEquals("alex-modele", opened?.identifier)

        // « Modifier » goes back without losing what was ticked.
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.MODIFY))
        onNodeWithTag(ElectionsComparatorTags.MODIFY).performClick()
        onNodeWithTag(ElectionsComparatorTags.candidate("alex-modele")).assertIsOn()
        onNodeWithTag(ElectionsComparatorTags.candidate("dominique-fictif")).assertIsOff()
    }

    @Test
    fun theRulesOfTheFamiliesShowOnTheScreen() = runComposeUiTest {
        val state = ElectionsComparatorState()
        show(411, 892, state)
        listOf("alex-modele", "dominique-fictif", "sacha-temoin").forEach { tick(it) }
        onNodeWithTag(ElectionsComparatorTags.CONTINUE).performClick()
        onNodeWithTag(ElectionsComparatorTags.family("resultats")).performClick()
        onNodeWithTag(ElectionsComparatorTags.family("votes")).performClick()
        onNodeWithTag(ElectionsComparatorTags.family("justice")).performClick()
        onNodeWithTag(ElectionsComparatorTags.family("popularite")).performClick()
        onNodeWithTag(ElectionsComparatorTags.COMPARE).performClick()
        // One family at a time: the official results first, with the switch of the official figures.
        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertExists()
        onNodeWithTag(ElectionsComparatorTags.cell("dominique-fictif", CriteriaTree.RESULT_FIRST_ROUND)).assert(has("23,00 % des suffrages exprimés"))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", CriteriaTree.RESULT_SECOND_ROUND)).assert(has("N’était pas candidat ou candidate"))
        onNodeWithTag(ElectionsComparatorTags.card(CriteriaTree.OWN_VOTES)).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.shown("votes")).performScrollTo().performClick()
        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertExists()
        onNodeWithTag(ElectionsComparatorTags.cell("dominique-fictif", CriteriaTree.OWN_VOTES)).assert(has("Pas de mandat parlementaire en cours"))
        onNodeWithTag(ElectionsComparatorTags.card(CriteriaTree.ONGOING_PROCEDURES)).assertDoesNotExist()
        // Beyond two candidates, « Face à face » is offered, with buttons beside the swipe.
        onNodeWithTag(ElectionsComparatorTags.FACE_TO_FACE).performClick()
        onNodeWithTag(ElectionsComparatorTags.FACE_NEXT).assertExists()
        onNodeWithTag(ElectionsComparatorTags.cell("sacha-temoin", CriteriaTree.OWN_VOTES)).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.FACE_NEXT).performClick()
        onNodeWithTag(ElectionsComparatorTags.cell("sacha-temoin", CriteriaTree.OWN_VOTES)).assertExists()
        // Justice: no switch of differences, the stage in words, an empty cell at the same place for everyone.
        onNodeWithTag(ElectionsComparatorTags.shown("justice")).performScrollTo().performClick()
        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.FACE_TO_FACE).performClick()
        // Violence first: said once for everyone while the domains are not published.
        onNodeWithTag(ElectionsComparatorTags.card(CriteriaTree.VIOLENCE)).assert(has("PPF ne publie pas encore ce type d’information, pour personne"))
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.ONGOING_PROCEDURES)))
        onNodeWithTag(ElectionsComparatorTags.cell("dominique-fictif", CriteriaTree.ONGOING_PROCEDURES)).assert(has("Enquête en cours"))
        onNodeWithTag(ElectionsComparatorTags.cell("dominique-fictif", CriteriaTree.ONGOING_PROCEDURES)).assert(has("1 procédure en cours"))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", CriteriaTree.ONGOING_PROCEDURES)).assert(has("Rien de publié au 12 nov. 2026"))
        // Popularity: each published poll on its own line with its mentions, the most recent first; no switch of differences.
        onNodeWithTag(ElectionsComparatorTags.shown("popularite")).performScrollTo().performClick()
        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertDoesNotExist()
        // The curve above the cards, with its table of values.
        onNodeWithTag(ElectionsComparatorTags.TREND).assertExists()
        onNodeWithTag(ElectionsComparatorTags.TREND_TABLE).assert(has("Institut d’exemple A : 24,5"))
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.POLLS_FIRST_ROUND)))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", CriteriaTree.POLLS_FIRST_ROUND)).assert(has("Institut d’exemple B pour Radio d’exemple"))
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.POLLS_SECOND_ROUND)))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", CriteriaTree.POLLS_SECOND_ROUND)).assert(has("Aucun sondage publié ne le ou la mentionne au 12 nov. 2026"))
    }

    @Test
    fun onAComputerTheResultIsATableBesideTheChoice() = runComposeUiTest {
        val state = ElectionsComparatorState()
        show(1280, 800, state)
        onNodeWithTag(ElectionsComparatorTags.PANE_HINT).assertExists()
        listOf("alex-modele", "camille-exemple", "dominique-fictif", "sacha-temoin").forEach { tick(it) }
        onNodeWithTag(ElectionsComparatorTags.STEP_WHO).performScrollToNode(hasTestTag(ElectionsComparatorTags.family("programme")))
        onNodeWithTag(ElectionsComparatorTags.family("programme")).performClick()
        onNodeWithTag(ElectionsComparatorTags.PANE_HINT).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.TABLE).assertExists()
        // One line per criterion, every candidate on it.
        val cells = listOf("alex-modele", "camille-exemple", "dominique-fictif", "sacha-temoin").map { ElectionsComparatorTags.cell(it, CriteriaTree.programmeId("sante")) }
        cells.forEach { onNodeWithTag(it).assertExists() }
        assertEquals(1, cells.map { onNodeWithTag(it).fetchSemanticsNode().positionInRoot.y }.distinct().size)
        save("elections-comparateur-tableau-ordinateur")
    }
}
