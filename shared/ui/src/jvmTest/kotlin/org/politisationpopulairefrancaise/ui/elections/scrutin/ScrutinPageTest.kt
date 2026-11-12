package org.politisationpopulairefrancaise.ui.elections.scrutin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinCandidates
import org.politisationpopulairefrancaise.core.elections.scrutins.VoteStatus
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The page of a ballot, on the contents bundled with the application: the eight real pages (`elections.json`), the
 * electoral calendar of « Décider » and the fictional [EXEMPLE] candidates and results. With PPF_SCREENSHOTS_DIR set,
 * it also writes the captures of the demonstration (phone, light).
 */
@OptIn(ExperimentalTestApi::class)
class ScrutinPageTest {
    private val now = ParisTime.toEpochSeconds(CivilDate(2026, 11, 12), 12, 0)
    private val contents: ScrutinContents by lazy { runBlocking { ScrutinContentsLoader.load(store = null, trust = EditorialTrust.bundledExamples()) } }
    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

    private fun has(text: String) = hasText(text, substring = true) or hasAnyDescendant(hasText(text, substring = true))

    private fun ComposeUiTest.show(
        kind: ElectionKind,
        width: Int = 412,
        height: Int = 892,
        onOpen: (ContentAddress) -> Unit = {},
        onParty: (ContentAddress) -> Unit = {},
        onCompare: (String?) -> Unit = {},
        darkTheme: Boolean = false,
        fontScale: Float = 1f,
    ) {
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, fontScale)) {
                    PpfTheme(darkTheme = darkTheme) {
                        // A screen gives its texts the ink of the theme, as the shell's surfaces do.
                        CompositionLocalProvider(LocalContentColor provides PpfTheme.palette.ink) {
                            ScrutinPageContent(kind, contents, reminders = null, nowSeconds = now, onOpenCandidate = onOpen, onOpenParty = onParty, onCompare = onCompare)
                        }
                    }
                }
            }
        }
        waitForIdle()
    }

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    @Test
    fun theEightBallotsHaveTheirRealPageInTheOrderOfTheMenuEachWithItsDatedSources() {
        assertEquals(ElectionKind.menuOrder, contents.scrutins.all.map { it.kind })
        contents.scrutins.all.forEach { scrutin ->
            assertTrue(scrutin.sources.isNotEmpty() && scrutin.sources.all { it.url != null && it.date != null }, "sources of ${scrutin.kind.id}")
            assertTrue(scrutin.warnings().isEmpty(), "warnings of ${scrutin.kind.id}: ${scrutin.warnings()}")
        }
        // The presidential page reuses the electoral calendar of « Décider » instead of copying its dates.
        val presidential = assertNotNull(contents.scrutins.of(ElectionKind.PRESIDENTIELLE))
        assertEquals(VoteStatus.ANNOUNCED, presidential.status)
        val calendar = assertNotNull(contents.decider.elections.firstOrNull { it.election.id == presidential.calendarElection })
        assertEquals(presidential.nextVote?.firstDay, calendar.firstDay)
        // The fictional results of the four candidates of the example comparator are read from the signed content.
        val results = assertNotNull(contents.results.ofElection("election-exemple-precedente"))
        assertTrue(results.isExample)
        assertEquals(4, results.sheets.size)
        assertTrue(results.sheets.all { contents.voir.person(it) != null })
        // The four fictional candidacies of the demonstration, each with the day and the source of its declaration.
        val candidacies = contents.candidacies.listed("election-exemple", CivilDate(2026, 11, 12))
        assertEquals(4, candidacies.size)
        assertTrue(candidacies.all { it.isExample && it.declared.url.startsWith("https://example.org/") })
        // No fictional poll is bundled with the application: polls only come from real, signed contents.
        assertEquals(0, contents.polls.size)
    }

    @Test
    fun thePresidentialPageListsEveryCandidateSearchesThemAndOffersToCompare() = runDesktopComposeUiTest(width = 412, height = 892) {
        val opened = mutableListOf<ContentAddress>()
        val parties = mutableListOf<ContentAddress>()
        val compared = mutableListOf<String?>()
        show(ElectionKind.PRESIDENTIELLE, onOpen = { opened += it }, onParty = { parties += it }, onCompare = { compared += it })
        onNodeWithTag(ScrutinPageTags.ESSENTIAL).assert(has("Le Président de la République"))
        onNodeWithTag(ScrutinPageTags.STATUS, useUnmergedTree = true).assert(has("Date prévue"))
        onNodeWithTag(ScrutinPageTags.DATES).assert(has("18 avril 2027")).assert(has("12 mars 2027")).assert(has("26 mars 2027"))
        // The two deadlines of registration, on the same day, said on one line.
        onNodeWithTag(ScrutinPageTags.DATES).assert(has("12 mars 2027, en ligne ou en mairie"))
        assertTrue(onAllNodes(has("S’inscrire sur les listes électorales en ligne")).fetchSemanticsNodes().isEmpty())
        // Every date is still to come on 12 November 2026: the nearest is the next step, nothing is folded as past.
        onNodeWithTag(ScrutinPageTags.NEXT_STEP, useUnmergedTree = true).assert(has("Prochaine étape"))
        assertTrue(onAllNodesWithTag(ScrutinPageTags.PAST_DATES).fetchSemanticsNodes().isEmpty())
        // The four fictional candidates, each with the same card; no result is shown while the candidates are listed.
        val slugs = listOf("alex-modele", "camille-exemple", "dominique-fictif", "sacha-temoin")
        slugs.forEach { onNodeWithTag(ScrutinPageTags.candidate(it)).assertExists() }
        assertTrue(onAllNodesWithTag(ScrutinPageTags.RESULTS).fetchSemanticsNodes().isEmpty())
        assertTrue(onAllNodesWithTag(ScrutinPageTags.UNKNOWN).fetchSemanticsNodes().isEmpty())
        // Each card says when the candidacy was declared; the party is a link to its own sheet, apart from the card.
        onNodeWithTag(ScrutinPageTags.candidate("sacha-temoin")).assert(has("Candidature du 20 octobre 2026"))
        // The whole card opens the sheet (its own action, apart from the link of the party inside it).
        onNodeWithTag(ScrutinPageTags.candidate("camille-exemple")).performScrollTo().performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("camille-exemple"), opened.map { it.identifier })
        onNodeWithTag(ScrutinPageTags.party("camille-exemple")).performScrollTo().performClick()
        assertEquals(listOf("parti-exemple-a"), parties.map { it.identifier })
        assertEquals(listOf("camille-exemple"), opened.map { it.identifier })
        // The source of each declaration is one touch away.
        assertTrue(onAllNodesWithTag(ScrutinPageTags.DECLARATIONS).fetchSemanticsNodes().isEmpty())
        onNodeWithTag(ScrutinPageTags.DECLARATIONS_TOGGLE).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ScrutinPageTags.DECLARATIONS).assert(has("Alex Mod")).assert(has("Candidature du 1er octobre 2026, source :"))
        // The one main action comes before the grid and opens the comparator on the election of the candidates shown.
        val electionId = assertNotNull(
            ScrutinCandidates.of(ElectionKind.PRESIDENTIELLE, contents.scrutins.of(ElectionKind.PRESIDENTIELLE), contents.candidacies, contents.decider, contents.voir, CivilDate(2026, 11, 12)),
        ).electionId
        onNodeWithTag(ScrutinPageTags.COMPARE).performScrollTo().performClick()
        assertEquals(listOf<String?>(electionId), compared)
        // A search narrows the grid, says how many are left, and never leaves the page.
        onNodeWithTag(ScrutinPageTags.SEARCH).performScrollTo().performTextInput("sacha")
        waitForIdle()
        onNodeWithTag(ScrutinPageTags.candidate("sacha-temoin")).assertExists()
        assertTrue(onAllNodesWithTag(ScrutinPageTags.candidate("alex-modele")).fetchSemanticsNodes().isEmpty())
        onNodeWithTag(ScrutinPageTags.SEARCH_COUNT).assert(has("1 candidat sur 4"))
        onNodeWithTag(ScrutinPageTags.SEARCH_CLEAR, useUnmergedTree = true).performClick()
        waitForIdle()
        onNodeWithTag(ScrutinPageTags.candidate("alex-modele")).assertExists()
        // The details, then the sources, each one touch away.
        assertTrue(onAllNodesWithTag(ScrutinPageTags.DETAIL).fetchSemanticsNodes().isEmpty())
        onNodeWithTag(ScrutinPageTags.MORE).performScrollTo().performClick()
        waitForIdle()
        // The last vote opens the detail instead of lengthening « L'essentiel ».
        onNodeWithTag(ScrutinPageTags.DETAIL).assert(has("Conseil constitutionnel")).assert(has("10 et 24 avril 2022"))
        onNodeWithTag(ScrutinPageTags.SOURCES_TOGGLE).assertExists()
    }

    @Test
    fun withAMuchLargerTextTheCandidatesTakeOneColumn() = runDesktopComposeUiTest(width = 412, height = 892) {
        show(ElectionKind.PRESIDENTIELLE, fontScale = 2f)
        val lefts = listOf("alex-modele", "camille-exemple").map { onNodeWithTag(ScrutinPageTags.candidate(it)).fetchSemanticsNode().boundsInRoot.left }
        assertEquals(lefts[0], lefts[1], "one column at 200 %")
    }

    @Test
    fun aReferendumHasNoCandidatesAndSaysWhatIsVotedOn() = runDesktopComposeUiTest(width = 412, height = 892) {
        show(ElectionKind.REFERENDUMS)
        onNodeWithTag(ScrutinPageTags.CANDIDATES).assert(has("Ce qu’on vote"))
        onNodeWithTag(ScrutinPageTags.UNKNOWN).assert(has("on approuve ou on rejette un texte"))
        assertTrue(onAllNodes(has("Les candidats ne sont pas encore connus")).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun aFailureToReadIsSaidAndCanBeTriedAgain() = runComposeUiTest {
        var retried = 0
        setContent { PpfTheme { ScrutinPageContent(ElectionKind.PRESIDENTIELLE, ScrutinContents.FAILED, null, now, {}, {}, {}, onRetry = { retried += 1 }) } }
        onNodeWithTag(ScrutinPageTags.FAILED).assertExists()
        assertTrue(onAllNodesWithTag(ScrutinPageTags.UNAVAILABLE).fetchSemanticsNodes().isEmpty())
        onNodeWithTag(ScrutinPageTags.RETRY).performClick()
        assertEquals(1, retried)
    }

    @Test
    fun aBallotWithoutKnownCandidatesSaysSoAndShowsTheLastResultsByName() = runDesktopComposeUiTest(width = 412, height = 892) {
        show(ElectionKind.EUROPEENNES)
        // A list ballot: « Listes et candidats », said for lists; no line for an official list whose date is not known yet.
        onNodeWithTag(ScrutinPageTags.CANDIDATES).assert(has("Listes et candidats"))
        onNodeWithTag(ScrutinPageTags.UNKNOWN).assert(has("ne sont pas encore connus")).assert(has("Toutes les listes déclarées publiquement"))
        assertTrue(onAllNodes(has("Liste officielle des candidats")).fetchSemanticsNodes().isEmpty())
        // No « Dates clés » card that would only say that no date is set: the badge of « L'essentiel » says it.
        assertTrue(onAllNodesWithTag(ScrutinPageTags.DATES).fetchSemanticsNodes().isEmpty())
        assertTrue(onAllNodesWithTag(ScrutinPageTags.COMPARE).fetchSemanticsNodes().isEmpty())
        assertTrue(onAllNodesWithTag(ScrutinPageTags.SEARCH).fetchSemanticsNodes().isEmpty())
        onNodeWithTag(ScrutinPageTags.STATUS, useUnmergedTree = true).assert(has("Date non fixée"))
        // The fictional results, marked as such, folded behind one line; the share computed from the votes: 142 500 of 500 000.
        onNodeWithTag(ScrutinPageTags.RESULTS).assert(has("Résultats fictifs"))
        assertTrue(onAllNodesWithTag(ScrutinPageTags.round(1)).fetchSemanticsNodes().isEmpty())
        onNodeWithTag(ScrutinPageTags.RESULTS_TOGGLE).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ScrutinPageTags.round(1)).assert(has("28,50 %")).assert(has("Suffrages exprimés"))
        val first = contents.results.latest(ElectionKind.EUROPEENNES, now)?.round(1)
        assertEquals(
            listOf("A", "B", "C", "D", "E", "F"),
            first?.scoresByName { null }?.map { it.name.orEmpty().takeLast(1) },
        )
        // No result of an election that is not over: nothing for the presidential ballot of 2027.
        assertNull(contents.results.of(ElectionKind.PRESIDENTIELLE).firstOrNull { it.election.id == "presidentielle-2027" })
    }

    @Test
    fun aBallotWithoutItsPageSaysSoInsteadOfShowingAnEmptyScreen() = runComposeUiTest {
        setContent { PpfTheme { ScrutinPageContent(ElectionKind.MUNICIPALES, ScrutinContents.EMPTY, null, now, {}, {}, {}) } }
        onNodeWithTag(ScrutinPageTags.UNAVAILABLE).assertExists()
        onNodeWithTag(ScrutinPageTags.page(ElectionKind.MUNICIPALES)).assert(has("Élections municipales"))
    }

    /** Not a check: a camera, like ScreenshotTest. Writes the captures of the demonstration when PPF_SCREENSHOTS_DIR is set. */
    @Test
    fun capturesOfTheDemonstration() {
        if (directory == null) return
        runDesktopComposeUiTest(width = 412, height = 892) {
            show(ElectionKind.PRESIDENTIELLE)
            save("elections-scrutin-presidentielle-telephone-clair")
        }
        runDesktopComposeUiTest(width = 412, height = 2400) {
            show(ElectionKind.PRESIDENTIELLE, height = 2400)
            save("elections-scrutin-presidentielle-telephone-clair-page-entiere")
        }
        runDesktopComposeUiTest(width = 412, height = 2400) {
            show(ElectionKind.EUROPEENNES, height = 2400)
            save("elections-scrutin-europeennes-telephone-clair-page-entiere")
        }
        runDesktopComposeUiTest(width = 412, height = 2400) {
            show(ElectionKind.PRESIDENTIELLE, height = 2400, darkTheme = true)
            save("elections-scrutin-presidentielle-telephone-sombre-page-entiere")
        }
        // The text at 200 %: one column of cards, no name cut in the middle of a word.
        runDesktopComposeUiTest(width = 412, height = 2400) {
            show(ElectionKind.PRESIDENTIELLE, height = 2400, fontScale = 2f)
            save("elections-scrutin-presidentielle-telephone-clair-texte-200")
        }
        runDesktopComposeUiTest(width = 1280, height = 1600) {
            show(ElectionKind.PRESIDENTIELLE, width = 1280, height = 1600)
            save("elections-scrutin-presidentielle-ordinateur-clair")
        }
    }
}
