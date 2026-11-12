package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateTab
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateWidget
import org.politisationpopulairefrancaise.core.elections.candidat.ScrutinResultsSource
import org.politisationpopulairefrancaise.core.elections.scrutins.ExampleElectionResults
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.content.rememberContentLibrary
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * The sheet of a candidate on a fictitious person of the bundled examples ([EXEMPLE] Alex Modèle). One real
 * check: the sheet opens and each of its four tabs composes. The rest is a camera (see ScreenshotTest): PNG files
 * are written to PPF_SCREENSHOTS_DIR when the variable is set, nothing otherwise.
 */
@OptIn(ExperimentalTestApi::class)
class CandidateScreenshotTest {

    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(1_500)
        waitForIdle()
    }

    /**
     * The fictitious results of the ballots lot ([EXEMPLE] previous presidential election), read as the application
     * will read them once their signed content is bundled: the tiles of the dashboard then show their real shape.
     */
    private val exampleResults = ScrutinResultsSource(ExampleElectionResults.catalog(), epochSeconds = 1_794_000_000)

    private fun blocks(store: LocalEventStore, type: ArticleType) = store.byTag(listOf(Article.KIND), Article.TAG_TYPE, type.tagValue, limit = 100)

    /** Opens the sheet of [EXEMPLE] Alex Modèle once the bundled examples are in the local copy, then runs [then]. */
    private fun withSheet(width: Int, height: Int, dark: Boolean, then: ComposeUiTest.() -> Unit) = runComposeUiTest {
        val dependencies = AppDependencies.withDatabase(InMemoryIdentityStore(), JvmDatabase.inMemory())
        val store = dependencies.contentStore!!
        var candidate by mutableStateOf<ContentAddress?>(null)
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = dark) {
                    // The content library imports the bundled examples, as the shell does at launch.
                    rememberContentLibrary(dependencies)
                    candidate?.let { CandidatePage(it, dependencies, onCompareWith = {}, onOpenParty = {}, onBack = {}, results = exampleResults) }
                }
            }
        }
        // « Décider » is imported after « Voir »: once its answers are there, everything the sheet reads is.
        waitUntil(timeoutMillis = 20_000) { blocks(store, ArticleType.ENGAGEMENT).isNotEmpty() && blocks(store, ArticleType.POSITION).isNotEmpty() }
        candidate = blocks(store, ArticleType.PERSONNE).mapNotNull(Article::from).first { it.slug == "alex-modele" }.address
        waitUntil(timeoutMillis = 20_000) { onAllNodesWithTag(CandidateTags.widget(CandidateWidget.IDENTITY.id)).fetchSemanticsNodes().isNotEmpty() }
        settle()
        then()
    }

    private fun ComposeUiTest.openTab(tab: CandidateTab) {
        onNodeWithTag(CandidateTags.tab(tab.ordinal)).performScrollTo().performClick()
        settle()
    }

    @Test
    fun theSheetOpensAndEveryTabComposes() = withSheet(360, 760, dark = false) {
        CandidateWidget.dashboard.forEach { widget ->
            assertTrue(onAllNodesWithTag(CandidateTags.widget(widget.id)).fetchSemanticsNodes().isNotEmpty(), "widget ${widget.id}")
        }
        openTab(CandidateTab.PROGRAMME)
        assertTrue(onAllNodesWithTag(CandidateTags.details("theme-democratie")).fetchSemanticsNodes().isNotEmpty())
        openTab(CandidateTab.VOTES_AND_WORDS)
        onNodeWithTag(CandidateTags.family("paroles-et-votes")).performClick()
        settle()
        assertTrue(onAllNodesWithTag(CandidateTags.entry("paroles-et-votes-discours-vote-alex-retraites")).fetchSemanticsNodes().isNotEmpty())
        openTab(CandidateTab.HISTORY)
        assertTrue(onAllNodesWithTag(CandidateTags.year(2026)).fetchSemanticsNodes().isNotEmpty())
        // « Voir tout » of a widget leads to its tab, already filtered.
        openTab(CandidateTab.DASHBOARD)
        onNodeWithTag(CandidateTags.seeAll(CandidateWidget.JUSTICE.id)).performScrollTo().performClick()
        settle()
        assertTrue(onAllNodesWithTag(CandidateTags.entry("fait-affaire-alex-relaxe")).fetchSemanticsNodes().isNotEmpty())
        assertTrue(onAllNodesWithTag(CandidateTags.entry("fait-vote-alex-revalorisation")).fetchSemanticsNodes().isEmpty(), "only the family asked for")
    }

    private fun dashboard(width: Int, height: Int, dark: Boolean, name: String, below: Boolean = false) {
        if (directory == null) return
        withSheet(width, height, dark) {
            save("candidat-tableau-de-bord-$name")
            if (!below) return@withSheet
            onNodeWithTag(CandidateTags.widget(CandidateWidget.HISTORY.id)).performScrollTo()
            settle()
            save("candidat-tableau-de-bord-$name-suite-1")
            onNodeWithTag(CandidateTags.widget(CandidateWidget.TRANSPARENCY.id)).performScrollTo()
            settle()
            save("candidat-tableau-de-bord-$name-suite-2")
        }
    }

    @Test
    fun dashboardPhoneLight() = dashboard(360, 760, dark = false, name = "telephone-clair", below = true)

    @Test
    fun dashboardPhoneDark() = dashboard(360, 760, dark = true, name = "telephone-sombre")

    @Test
    fun dashboardTabletLight() = dashboard(800, 1100, dark = false, name = "tablette-clair")

    @Test
    fun dashboardDesktopLight() = dashboard(1000, 740, dark = false, name = "ordinateur-clair")

    @Test
    fun historyPhoneLight() {
        if (directory == null) return
        withSheet(360, 760, dark = false) {
            openTab(CandidateTab.HISTORY)
            save("candidat-historique-telephone-clair")
            onNodeWithTag(CandidateTags.LIST).performScrollToNode(hasTestTag(CandidateTags.details("fait-discours-vote-alex-retraites")))
            settle()
            onNodeWithTag(CandidateTags.details("fait-discours-vote-alex-retraites")).performClick()
            settle()
            save("candidat-historique-telephone-clair-deplie")
        }
    }
}
