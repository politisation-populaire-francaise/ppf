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
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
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

    /** Ticks a candidate, after bringing its card on screen: a list only composes the cards it shows. */
    private fun ComposeUiTest.tick(candidate: String) {
        if (onAllNodesWithTag(ElectionsComparatorTags.STEP_WHO).fetchSemanticsNodes().isNotEmpty()) {
            onNodeWithTag(ElectionsComparatorTags.STEP_WHO).performScrollToNode(hasTestTag(ElectionsComparatorTags.candidate(candidate)))
        }
        onNodeWithTag(ElectionsComparatorTags.candidate(candidate)).performClick()
    }

    /**
     * The window of the test is the screen it stands for. The default window of `runComposeUiTest` is 1024 x 768: a
     * taller or wider box is centred in it and cut, so its bottom bar (phone) or its sides (computer) cannot be
     * clicked, whatever the screen does.
     */
    private fun onScreen(width: Int, height: Int, block: ComposeUiTest.() -> Unit) = runDesktopComposeUiTest(width = width, height = height) { block() }

    @Test
    fun twoCandidatesAFamilyAndAResultOnAPhone() = onScreen(411, 892) {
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
        // The programme unfolds in two steps: its domains first, then the themes of the one domain opened.
        onNodeWithTag(ElectionsComparatorTags.expand("programme")).performClick()
        onNodeWithTag(ElectionsComparatorTags.domain("social")).assertIsOn()
        onNodeWithTag(ElectionsComparatorTags.criterion(CriteriaTree.programmeId("sante"))).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.expandDomain("social")).performClick()
        onNodeWithTag(ElectionsComparatorTags.criterion(CriteriaTree.programmeId("sante"))).assertIsOn()
        save("elections-comparateur-2-quoi")
        onNodeWithTag(ElectionsComparatorTags.COMPARE).assertIsEnabled().performClick()

        // « Résultat » : the day of the information once, under the commands (a date that never breaks).
        val space = Char(0x00A0)
        onNodeWithTag(ElectionsComparatorTags.PUBLISHED_ON).assert(has("Informations publiées au 12${space}nov.${space}2026"))
        // Face to face, the two names once above the columns.
        onNodeWithTag(ElectionsComparatorTags.FACE_HEADER).assert(has("Alex Modèle")).assert(has("Camille Exemple"))
        // The programme shows one rubric at a time. A card where nobody has anything published says it once.
        onNodeWithTag(ElectionsComparatorTags.rubric("social")).assertIsSelected()
        val nothing = CriteriaTree.programmeId("pouvoir-d-achat")
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(nothing)))
        onNodeWithTag(ElectionsComparatorTags.sameForAll(nothing)).assert(has("Rien de publié pour ces candidats"))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", nothing)).assertDoesNotExist()
        // The short value, an empty cell said empty, and « candidat, critère, valeur » for screen readers.
        val alex = ElectionsComparatorTags.cell("alex-modele", CriteriaTree.programmeId("sante"))
        val camille = ElectionsComparatorTags.cell("camille-exemple", CriteriaTree.programmeId("sante"))
        // « Santé » is further down the social measures.
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.programmeId("sante"))))
        onNodeWithTag(alex).assert(has("urgences de nuit")).assert(has("Détail ›"))
        onNodeWithTag(alex).assert(hasContentDescription("Alex Modèle, Santé, ", substring = true))
        onNodeWithTag(camille).assert(has("Rien de publié"))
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
    fun theRulesOfTheFamiliesShowOnTheScreen() = onScreen(411, 892) {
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
        // Beyond two candidates, « Face à face » is offered, with a button above each column beside the swipe.
        onNodeWithTag(ElectionsComparatorTags.FACE_TO_FACE).performClick()
        onNodeWithTag(ElectionsComparatorTags.FACE_LEFT).assertExists()
        onNodeWithTag(ElectionsComparatorTags.FACE_RIGHT).assertExists()
        onNodeWithTag(ElectionsComparatorTags.cell("sacha-temoin", CriteriaTree.OWN_VOTES)).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.FACE_RIGHT).performClick()
        onNodeWithTag(ElectionsComparatorTags.faceChoice(ElectionsComparatorTags.SIDE_RIGHT, "sacha-temoin")).performClick()
        onNodeWithTag(ElectionsComparatorTags.cell("sacha-temoin", CriteriaTree.OWN_VOTES)).assertExists()
        // Justice: no switch of differences, the stage in words, an empty cell at the same place for everyone.
        onNodeWithTag(ElectionsComparatorTags.shown("justice")).performScrollTo().performClick()
        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.FACE_TO_FACE).performClick()
        // Violence first (section 10.6). The domains of the cases are published now (the fictional cases are both of
        // « Probité et argent public »): nobody has a case of violence, said once for all, not once per candidate.
        onNodeWithTag(ElectionsComparatorTags.sameForAll(CriteriaTree.VIOLENCE)).assert(has("Rien de publié pour ces candidats"))
        listOf("alex-modele", "dominique-fictif", "sacha-temoin").forEach {
            onNodeWithTag(ElectionsComparatorTags.cell(it, CriteriaTree.VIOLENCE)).assertDoesNotExist()
        }
        // The domain is read from the case: the case of Dominique sits under « Probité et argent public ».
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.PROBITY)))
        onNodeWithTag(ElectionsComparatorTags.cell("dominique-fictif", CriteriaTree.PROBITY)).assert(has("Enquête en cours"))
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.ONGOING_PROCEDURES)))
        onNodeWithTag(ElectionsComparatorTags.cell("dominique-fictif", CriteriaTree.ONGOING_PROCEDURES)).assert(has("Enquête en cours"))
        onNodeWithTag(ElectionsComparatorTags.cell("dominique-fictif", CriteriaTree.ONGOING_PROCEDURES)).assert(has("1 procédure en cours"))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", CriteriaTree.ONGOING_PROCEDURES)).assert(has("Rien de publié"))
        // Popularity: each published poll on its own line with its mentions, the most recent first; no switch of differences.
        // The chips of the families sit at the top of the result: back up there first, as a person does (performScrollTo
        // only moves the row of chips sideways, never the list that holds it).
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToIndex(0)
        onNodeWithTag(ElectionsComparatorTags.shown("popularite")).performScrollTo().performClick().assertIsSelected()
        onNodeWithTag(ElectionsComparatorTags.ONLY_DIFFERENCES).assertDoesNotExist()
        // The curve above the cards, with its table of values folded behind its button, one touch away.
        onNodeWithTag(ElectionsComparatorTags.TREND).assertExists()
        onNodeWithTag(ElectionsComparatorTags.TREND_TABLE).assertDoesNotExist()
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.TREND_TABLE_TOGGLE))
        onNodeWithTag(ElectionsComparatorTags.TREND_TABLE_TOGGLE).performClick()
        onNodeWithTag(ElectionsComparatorTags.TREND_TABLE).assert(has("Institut d’exemple A : 24,5"))
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.POLLS_FIRST_ROUND)))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", CriteriaTree.POLLS_FIRST_ROUND)).assert(has("Institut d’exemple B pour Radio d’exemple"))
        onNodeWithTag(ElectionsComparatorTags.STEP_RESULT).performScrollToNode(hasTestTag(ElectionsComparatorTags.card(CriteriaTree.POLLS_SECOND_ROUND)))
        onNodeWithTag(ElectionsComparatorTags.cell("alex-modele", CriteriaTree.POLLS_SECOND_ROUND)).assert(has("Aucun sondage publié ne le ou la mentionne"))
    }

    @Test
    fun onAComputerTheResultIsATableBesideTheChoice() = onScreen(1280, 800) {
        val state = ElectionsComparatorState()
        var party: ContentAddress? = null
        show(1280, 800, state, party = { party = it })
        onNodeWithTag(ElectionsComparatorTags.PANE_HINT).assertExists()
        // A touch on a card ticks it, in the narrow column of the computer as on a phone; it never opens the party.
        listOf("alex-modele", "camille-exemple", "dominique-fictif", "sacha-temoin").forEach {
            tick(it)
            onNodeWithTag(ElectionsComparatorTags.candidate(it)).assertIsOn()
        }
        assertEquals(null, party)
        // The criteria have their own tab on the left, beside the candidates.
        onNodeWithTag(ElectionsComparatorTags.paneTab(1)).performClick()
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

    @Test
    fun onATabletTheNamesAreNotBrokenInTheNarrowPane() = onScreen(800, 1180) {
        show(800, 1180, ElectionsComparatorState())
        // Two lines at most (24 px each): beside the [EXEMPLE] badge the name used to be cut letter by letter, on four.
        val name = onAllNodesWithText("Camille Exemple", useUnmergedTree = true).onFirst().fetchSemanticsNode()
        assertTrue(name.size.height <= 48, "name height: ${name.size.height}")
    }
}
