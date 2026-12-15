package org.politisationpopulairefrancaise.ui.endirect

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.testTag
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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.PpfApp
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.content.rememberContentLibrary
import org.politisationpopulairefrancaise.ui.shell.ShellTags
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.VoirDestination
import org.politisationpopulairefrancaise.ui.voir.VoirState
import org.politisationpopulairefrancaise.ui.voir.VoirTags
import org.politisationpopulairefrancaise.ui.voir.rememberVoirState
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.politisationpopulairefrancaise.core.endirect.LiveBlock
import org.politisationpopulairefrancaise.core.endirect.LiveBoard
import org.politisationpopulairefrancaise.core.endirect.LivePreset
import kotlin.test.assertNotNull
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import org.politisationpopulairefrancaise.core.endirect.LiveNow
import org.politisationpopulairefrancaise.core.endirect.LiveNowFilter
import org.politisationpopulairefrancaise.core.endirect.LiveNowItem
import org.politisationpopulairefrancaise.core.endirect.LiveNowKind
import org.politisationpopulairefrancaise.ui.shell.openSpace

/** "En direct", from the contents bundled with the application, on a fixed day (7 November 2026). */
@OptIn(ExperimentalTestApi::class)
class EnDirectScreenTest {

    private val noon7November: Long = CivilDate(2026, 11, 7).toEpochDays() * 86_400 + 43_200

    private fun dependencies() = AppDependencies(
        identityStore = InMemoryIdentityStore(),
        contentStore = LocalEventStore(JvmDatabase.inMemory()),
        editorialTrust = EditorialTrust.bundledExamples(),
    )

    private class Seen {
        var library: ContentLibrary? = null
        var voir: VoirState? = null
        val navigations = mutableListOf<Space>()
    }

    private fun ComposeUiTest.show(
        width: Int,
        upcoming: Boolean = false,
        dark: Boolean = false,
        store: LiveBoardStore? = null,
        happening: List<LiveNowEntry> = emptyList(),
        board: Boolean = true,
        now: Long = noon7November,
    ): Seen {
        val seen = Seen()
        val dependencies = dependencies()
        setContent {
            PpfTheme(darkTheme = dark) {
                Box(Modifier.requiredSize(width.dp, 740.dp)) {
                    val library = rememberContentLibrary(dependencies)
                    val voir = rememberVoirState(dependencies)
                    seen.library = library
                    seen.voir = voir
                    EnDirectScreen(
                        library,
                        voir,
                        onNavigate = { seen.navigations += it },
                        upcoming = if (upcoming) ({ modifier -> Text("[EXEMPLE] Manifestation à venir", modifier.testTag("agenda-slot")) }) else null,
                        now = { now },
                        board = rememberLiveBoardState(store),
                        happening = happening,
                    )
                }
            }
        }
        // The landing screen is ready when « À la une » has its first row; the board lives behind « Tout voir ».
        waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(EnDirectTags.top(0)).fetchSemanticsNodes().isNotEmpty() }
        if (board) {
            onNodeWithTag(EnDirectTags.BOARD).performScrollTo().performClick()
            waitUntil(timeoutMillis = 10_000) { onAllNodesWithTag(LiveBoardTags.VIEWS).fetchSemanticsNodes().isNotEmpty() }
        }
        return seen
    }

    @Test
    fun theComingVoteIsAnAlertThatOpensTheBillInVoir() = runComposeUiTest {
        val seen = show(400)
        // The motion of censure on the budget is voted on 12 November: five days later.
        val first = onNodeWithTag(EnDirectTags.alert(0))
        first.assert(hasText("Vote dans 5 jours"))
        first.assert(hasText("Projet de loi de finances pour 2027"))
        onNodeWithTag(EnDirectTags.alert(1)).assert(hasText("Projet de loi relatif à l'ordre public lors des manifestations"))
        first.performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf(Space.VOIR), seen.navigations)
        val current = assertNotNull(seen.voir!!.current) as VoirDestination.Item
        assertEquals("plf-2027", current.address.identifier)
    }

    @Test
    fun keyFiguresOfVoirOpenTheirPage() = runComposeUiTest {
        val seen = show(400)
        onNodeWithTag(EnDirectTags.FIGURES).assert(hasAnyDescendant(hasText("Manifestants lors des journées nationales")))
        onNodeWithTag(VoirTags.card("manifestants-journees")).performScrollTo().performClick()
        waitForIdle()
        assertEquals(listOf(Space.VOIR), seen.navigations)
        assertEquals("manifestants-journees", (seen.voir!!.current as VoirDestination.Item).address.identifier)
    }

    @Test
    fun theDemandOfTheMomentOpensInTheWall() = runComposeUiTest {
        val seen = show(400)
        onNodeWithTag(EnDirectTags.HEADLINE).performScrollTo()
        onNode(hasClickAction() and hasAnyAncestor(hasTestTag(EnDirectTags.HEADLINE))).performClick()
        waitForIdle()
        assertEquals(listOf(Space.REVENDICATIONS), seen.navigations)
        assertNotNull(seen.library!!.selectedRevendication)
    }

    @Test
    fun liveNewsChronologyAndTheAgendaPlace() = runComposeUiTest {
        show(1000, upcoming = true)
        onNodeWithTag(EnDirectTags.LIVE).assertExists()
        onNodeWithTag(EnDirectTags.NEWS).performScrollTo().assertExists()
        onNodeWithTag(EnDirectTags.CHRONOLOGY).performScrollTo().assert(hasAnyDescendant(hasText("Quatrième journée nationale, la plus suivie depuis septembre")))
        onNodeWithTag("agenda-slot").performScrollTo().assertExists()
    }

    @Test
    fun theViewsAndTheBlocksAreChosenAndKeptOnTheDevice() = runComposeUiTest {
        val store = InMemoryLiveBoardStore()
        show(400, store = store)
        // « Politique » opens on the alerts, without the key figures.
        onNodeWithTag(LiveBoardTags.view(LivePreset.POLITIQUE.id)).performClick()
        waitForIdle()
        onNodeWithTag(EnDirectTags.FIGURES).assertDoesNotExist()
        onNodeWithTag(LiveBoardTags.CUSTOMIZE).performClick()
        onNodeWithTag(LiveBoardTags.remove(LiveBlock.ALERTS)).performScrollTo().performClick()
        onNodeWithTag(LiveBoardTags.add(LiveBlock.FIGURES)).performScrollTo().performClick()
        onNodeWithTag(LiveBoardTags.DONE).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(LiveBoardTags.EDITOR).assertDoesNotExist()
        onNodeWithTag(EnDirectTags.ALERTS).assertDoesNotExist()
        onNodeWithTag(EnDirectTags.FIGURES).performScrollTo().assertExists()
        // Kept on the device, to be found again at the next opening.
        val kept = LiveBoard.decode(store.load())
        assertEquals(LivePreset.POLITIQUE.id, kept.selected.id)
        assertTrue(LiveBlock.FIGURES in kept.selected.blocks && LiveBlock.ALERTS !in kept.selected.blocks)
    }

    @Test
    fun withoutTheAgendaALineSaysItIsComing() = runComposeUiTest {
        show(400)
        onNodeWithText("Les prochaines mobilisations s’afficheront ici", substring = true).performScrollTo().assertExists()
    }

    @Test
    fun theShellOpensEnDirectFromItsEntry() = runComposeUiTest {
        setContent { Box(Modifier.requiredSize(1000.dp, 740.dp)) { PpfApp(dependencies()) } }
        openSpace(Space.EN_DIRECT)
        waitForIdle()
        onNodeWithTag(EnDirectTags.SCREEN).assertExists()
    }

    private fun item(index: Int, kind: LiveNowKind = LiveNowKind.MOBILISATION, start: Long = noon7November - 600L * (index + 1), end: Long = noon7November + 3_600) =
        LiveNowItem("test-$index", kind, "[TEST] Chose en cours $index", start, end)

    @Test
    fun theLandingScreenHasThreeBlocksAndTheBoardBehindToutVoir() = runComposeUiTest {
        val seen = show(400, board = false, happening = listOf(LiveNowEntry(item(0)) {}))
        // Something is happening: the red frame is there, then the countdown, then « À la une ».
        onNodeWithTag(EnDirectTags.NOW).assertExists()
        // 7 November 2026 to 18 April 2027: 162 days.
        onNodeWithTag(EnDirectTags.COUNTDOWN).assert(hasText("J-162"))
        onNodeWithTag(EnDirectTags.COUNTDOWN).assert(hasText("date annoncée", substring = true))
        assertEquals(MAX_HEADLINES, (0..5).count { onAllNodesWithTag(EnDirectTags.top(it)).fetchSemanticsNodes().isNotEmpty() })
        onNodeWithTag(EnDirectTags.top(0)).assert(hasAnyDescendant(hasText("Vote dans 5 jours")) or hasText("Vote dans 5 jours"))
        // None of the former blocks is on the landing screen; all of them are behind « Tout voir ».
        onNodeWithTag(EnDirectTags.ALERTS).assertDoesNotExist()
        onNodeWithTag(LiveBoardTags.VIEWS).assertDoesNotExist()
        onNodeWithTag(EnDirectTags.SEE_ALL).performScrollTo()
        onNodeWithText("Tout voir").performClick()
        waitForIdle()
        onNodeWithTag(LiveBoardTags.VIEWS).assertExists()
        onNodeWithTag(EnDirectTags.ALERTS).assertExists()
        onNodeWithTag(EnDirectTags.BACK).performClick()
        waitForIdle()
        onNodeWithTag(EnDirectTags.COUNTDOWN).assertExists()
        onNodeWithTag(EnDirectTags.COUNTDOWN).performClick()
        assertEquals(listOf(Space.DECIDER), seen.navigations)
    }

    @Test
    fun theCarouselNeverShowsMoreThanFiveThings() = runComposeUiTest {
        val opened = mutableListOf<String>()
        val nine = (0 until 9).map { index -> item(index).let { LiveNowEntry(it) { opened += it.id } } }
        show(400, happening = nine, board = false)
        onNodeWithTag(EnDirectTags.NOW).assertExists()
        assertEquals(LiveNow.MAX_ITEMS, (0..12).count { onAllNodesWithTag(EnDirectTags.nowDot(it)).fetchSemanticsNodes().isNotEmpty() })
        // The latest started comes first; touching the page opens it; a dot jumps to its page.
        onNodeWithTag(EnDirectTags.nowItem(0)).assert(hasAnyDescendant(hasText("[TEST] Chose en cours 0")) or hasText("[TEST] Chose en cours 0"))
        onNodeWithTag(EnDirectTags.nowItem(0)).performClick()
        assertEquals(listOf("test-0"), opened)
        onNodeWithTag(EnDirectTags.nowDot(3)).performClick()
        waitForIdle()
        onNodeWithTag(EnDirectTags.nowItem(3)).assertExists()
    }

    @Test
    fun theFrameDisappearsWhenNothingIsHappening() = runComposeUiTest {
        // Ten days later the bundled live posts are over, and what is given has ended or not started.
        val later = noon7November + 10 * 86_400
        val over = LiveNowEntry(item(0, start = later - 7_200, end = later - 60)) {}
        val coming = LiveNowEntry(item(1, start = later + 60, end = later + 7_200)) {}
        show(400, happening = listOf(over, coming), board = false, now = later)
        onNodeWithTag(EnDirectTags.NOW).assertDoesNotExist()
        onNodeWithTag(EnDirectTags.NOW_HIDDEN).assertDoesNotExist()
        onNodeWithTag(EnDirectTags.COUNTDOWN).assertExists()
    }

    @Test
    fun theKindsShownAreChosenInASheetAndKeptOnTheDevice() = runComposeUiTest {
        val store = InMemoryLiveBoardStore()
        val later = noon7November + 10 * 86_400
        fun at(index: Int, kind: LiveNowKind) = LiveNowEntry(item(index, kind, start = later - 600L * (index + 1), end = later + 3_600)) {}
        show(400, store = store, happening = listOf(at(0, LiveNowKind.STRIKE), at(1, LiveNowKind.PARLIAMENT)), board = false, now = later)
        onNodeWithTag(EnDirectTags.nowDot(1)).assertExists()
        onNodeWithTag(EnDirectTags.NOW_FILTER).assert(hasText("Tout") or hasAnyDescendant(hasText("Tout")))
        onNodeWithTag(EnDirectTags.NOW_FILTER).performClick()
        waitForIdle()
        onNodeWithTag(EnDirectTags.nowKind(LiveNowKind.STRIKE)).performClick()
        waitForIdle()
        // One thing left: no dots any more, and the choice is written on the device.
        onNodeWithTag(EnDirectTags.nowDot(1)).assertDoesNotExist()
        assertEquals(LiveNowKind.entries.toSet() - LiveNowKind.STRIKE, LiveBoard.decode(store.load()).now.kinds)
        onNodeWithTag(EnDirectTags.nowKind(LiveNowKind.PARLIAMENT)).performClick()
        waitForIdle()
        // Everything happening is now outside the choice: the frame is gone, one line leads back to the choice.
        onNodeWithTag(EnDirectTags.NOW).assertDoesNotExist()
        onNodeWithTag(EnDirectTags.NOW_HIDDEN).assertExists()
    }

    @Test
    fun theChoiceIsFoundAgainAtTheNextOpening() = runComposeUiTest {
        val store = InMemoryLiveBoardStore(LiveBoard.default().withNow(LiveNowFilter(setOf(LiveNowKind.PARLIAMENT))).encode())
        val later = noon7November + 10 * 86_400
        val strike = LiveNowEntry(item(0, LiveNowKind.STRIKE, start = later - 600, end = later + 3_600)) {}
        val vote = LiveNowEntry(item(1, LiveNowKind.PARLIAMENT, start = later - 900, end = later + 3_600)) {}
        show(400, store = store, happening = listOf(strike, vote), board = false, now = later)
        onNodeWithTag(EnDirectTags.nowItem(0)).assert(hasAnyDescendant(hasText("[TEST] Chose en cours 1")) or hasText("[TEST] Chose en cours 1"))
        onNodeWithTag(EnDirectTags.nowDot(0)).assertDoesNotExist()
        onNodeWithTag(EnDirectTags.NOW_FILTER).assert(hasText("Ma sélection") or hasAnyDescendant(hasText("Ma sélection")))
    }

    /** Not a check: writes captures when PPF_SCREENSHOTS_DIR is set (see ScreenshotTest). */
    @Test
    fun captures() {
        val directory = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File) ?: return
        directory.mkdirs()
        listOf(Triple(360, false, "telephone-clair"), Triple(360, true, "telephone-sombre"), Triple(1000, false, "ordinateur-clair")).forEach { (width, dark, prefix) ->
            runComposeUiTest {
                show(
                    width,
                    dark = dark,
                    board = false,
                    happening = listOf(
                        "[EXEMPLE] Manifestation en cours, place de la République à Marseille",
                        "[EXEMPLE] Grève reconductible dans les transports de la métropole",
                        "[EXEMPLE] Vote solennel du projet de loi de finances à l'Assemblée nationale",
                    ).mapIndexed { index, title -> LiveNowEntry(item(index, LiveNowKind.entries[index]).copy(title = title)) {} },
                )
                waitForIdle()
                ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(directory, "$prefix-en-direct.png"))
                if (width < 600) {
                    onNodeWithTag(EnDirectTags.BOARD).performScrollTo().performClick()
                    waitForIdle()
                    ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(directory, "$prefix-en-direct-suite.png"))
                }
            }
        }
    }
}
