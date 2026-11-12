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
import androidx.compose.ui.test.onAllNodesWithText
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
import org.politisationpopulairefrancaise.core.elections.scrutins.ExamplePolls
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
 * check: the sheet opens, each of its eight tabs composes and the widgets lead to their tabs. The rest is a camera (see ScreenshotTest): PNG files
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

    /** The fictitious polls of the ballots lot ([EXEMPLE] institutes), so that the « Popularité » widget shows its real shape. */
    private val examplePolls = ExamplePolls.catalog()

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
                    candidate?.let { CandidatePage(it, dependencies, onCompareWith = {}, onOpenParty = {}, onBack = {}, results = exampleResults, polls = examplePolls) }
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
        val node = onNodeWithTag(CandidateTags.tab(tab.ordinal))
        // On a wide screen the tabs wrap onto lines and nothing scrolls: bring the tab on screen only on a phone.
        runCatching { node.performScrollTo() }
        node.performClick()
        settle()
    }

    private fun ComposeUiTest.exists(tag: String): Boolean = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theSheetOpensAndEveryTabComposes() = withSheet(360, 760, dark = false) {
        CandidateWidget.dashboard.forEach { widget -> assertTrue(exists(CandidateTags.widget(widget.id)), "widget ${widget.id}") }
        // The candidacy declared in public (D-251), dated with who reported it: read from the bundled contents of the rubric.
        assertTrue(onAllNodesWithText("Candidature déclarée le", substring = true).fetchSemanticsNodes().isNotEmpty(), "the declared candidacy and its source")

        // « Programme »: « Transparence et engagements » first, then one card per theme (items of the list, reached by scrolling).
        openTab(CandidateTab.PROGRAMME)
        assertTrue(exists(CandidateTags.block("transparence")))
        onNodeWithTag(CandidateTags.LIST).performScrollToNode(hasTestTag(CandidateTags.details("theme-democratie")))
        settle()
        assertTrue(exists(CandidateTags.details("theme-democratie")))

        // « Votes publics »: the person's own votes, then those of the party.
        openTab(CandidateTab.PUBLIC_VOTES)
        assertTrue(exists(CandidateTags.VOTES_SEARCH), "a senator has a list of votes, with its search")
        onNodeWithTag(CandidateTags.votesView("parti")).performClick()
        settle()
        assertTrue(exists(CandidateTags.votesView("parti")))

        // « Discours »: the contradictions first, with words and a vote side by side.
        openTab(CandidateTab.SPEECH)
        assertTrue(exists(CandidateTags.block("contradictions")))
        assertTrue(exists(CandidateTags.entry("paroles-et-votes-discours-vote-alex-retraites")))

        // « Affaires judiciaires »: the four sections are there for everyone, the violences first; the acquittal without a domain in « Autres infractions ».
        openTab(CandidateTab.JUSTICE)
        assertTrue(exists(CandidateTags.section("violences-et-vss")))
        onNodeWithTag(CandidateTags.LIST).performScrollToNode(hasTestTag(CandidateTags.entry("justice-affaire-alex-relaxe")))
        settle()
        assertTrue(exists(CandidateTags.entry("justice-affaire-alex-relaxe")))

        // « Argent et intérêts »: the six sections are there for everyone, each said empty when it is.
        openTab(CandidateTab.MONEY)
        assertTrue(exists(CandidateTags.section("remunerations")))

        // « Parti »: the party of today and the parties of the career, each a link.
        openTab(CandidateTab.PARTY)
        assertTrue(exists(CandidateTags.PARTY_TODAY) && exists(CandidateTags.PARTY_HISTORY))
        assertTrue(exists(CandidateTags.partyLink("parti-exemple-c")), "the party is a link to its sheet")

        // « Historique »: one family at a time.
        openTab(CandidateTab.HISTORY)
        assertTrue(exists(CandidateTags.year(2026)))
        onNodeWithTag(CandidateTags.filter("justice")).performScrollTo().performClick()
        settle()
        assertTrue(exists(CandidateTags.entry("fait-affaire-alex-relaxe")))
        assertTrue(!exists(CandidateTags.entry("fait-vote-alex-revalorisation")), "only the family asked for")
        // The filters with many values are menus of one line, never screens of chips.
        onNodeWithTag(CandidateTags.FILTERS).performScrollTo().performClick()
        settle()
        assertTrue(exists(CandidateTags.choiceMenu("assemblee")) && exists(CandidateTags.choiceMenu("theme")), "a menu for the assemblies and the themes")

        // « Voir tout » of « Justice et probité » leads to its tab, and the way back returns to the dashboard instead of
        // leaving the sheet; « Popularité » opens its page of detail and comes back.
        openTab(CandidateTab.DASHBOARD)
        onNodeWithTag(CandidateTags.seeAll(CandidateWidget.JUSTICE.id)).performScrollTo().performClick()
        settle()
        assertTrue(exists(CandidateTags.section("violences-et-vss")))
        onNodeWithTag(CandidateTags.BACK).performClick()
        settle()
        assertTrue(exists(CandidateTags.widget(CandidateWidget.IDENTITY.id)), "the way back returns to the dashboard")
        openTab(CandidateTab.DASHBOARD)
        onNodeWithTag(CandidateTags.seeAll(CandidateWidget.POPULARITY.id)).performScrollTo().performClick()
        settle()
        assertTrue(exists(CandidateTags.detail("popularite")))
        onNodeWithTag(CandidateTags.DETAIL_BACK).performClick()
        settle()
        assertTrue(exists(CandidateTags.widget(CandidateWidget.IDENTITY.id)))
    }

    private fun dashboard(width: Int, height: Int, dark: Boolean, name: String, below: Boolean = false) {
        if (directory == null) return
        withSheet(width, height, dark) {
            save("candidat-tableau-de-bord-$name")
            if (!below) return@withSheet
            onNodeWithTag(CandidateTags.widget(CandidateWidget.POSITIONS.id)).performScrollTo()
            settle()
            save("candidat-tableau-de-bord-$name-suite-1")
            onNodeWithTag(CandidateTags.widget(CandidateWidget.PROGRAMME.id)).performScrollTo()
            settle()
            save("candidat-tableau-de-bord-$name-suite-2")
            onNodeWithTag(CandidateTags.widget(CandidateWidget.TRANSPARENCY.id)).performScrollTo()
            settle()
            save("candidat-tableau-de-bord-$name-suite-3")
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

    private fun tab(width: Int, height: Int, tab: CandidateTab, name: String, then: ComposeUiTest.() -> Unit = {}) {
        if (directory == null) return
        withSheet(width, height, dark = false) {
            openTab(tab)
            save(name)
            then()
        }
    }

    @Test
    fun historyPhoneLight() = tab(360, 760, CandidateTab.HISTORY, "candidat-historique-telephone-clair") {
        onNodeWithTag(CandidateTags.LIST).performScrollToNode(hasTestTag(CandidateTags.details("fait-discours-vote-alex-retraites")))
        settle()
        onNodeWithTag(CandidateTags.details("fait-discours-vote-alex-retraites")).performClick()
        settle()
        save("candidat-historique-telephone-clair-deplie")
        onNodeWithTag(CandidateTags.LIST).performScrollToNode(hasTestTag(CandidateTags.FILTERS))
        settle()
        onNodeWithTag(CandidateTags.FILTERS).performClick()
        settle()
        save("candidat-historique-telephone-clair-filtres")
    }

    @Test
    fun votesPhoneLight() = tab(360, 760, CandidateTab.PUBLIC_VOTES, "candidat-votes-publics-telephone-clair") {
        onNodeWithTag(CandidateTags.votesView("parti")).performClick()
        settle()
        save("candidat-votes-du-parti-telephone-clair")
    }

    @Test
    fun speechPhoneLight() = tab(360, 760, CandidateTab.SPEECH, "candidat-discours-telephone-clair")

    @Test
    fun speechDesktopLight() = tab(1000, 740, CandidateTab.SPEECH, "candidat-discours-ordinateur-clair")

    @Test
    fun justicePhoneLight() = tab(360, 760, CandidateTab.JUSTICE, "candidat-affaires-judiciaires-telephone-clair")

    @Test
    fun moneyPhoneLight() = tab(360, 760, CandidateTab.MONEY, "candidat-argent-interets-telephone-clair")

    @Test
    fun partyPhoneLight() = tab(360, 760, CandidateTab.PARTY, "candidat-parti-telephone-clair")

    @Test
    fun partyDesktopLight() = tab(1000, 740, CandidateTab.PARTY, "candidat-parti-ordinateur-clair")

    @Test
    fun popularityPhoneLight() {
        if (directory == null) return
        withSheet(360, 760, dark = false) {
            onNodeWithTag(CandidateTags.seeAll(CandidateWidget.POPULARITY.id)).performScrollTo().performClick()
            settle()
            save("candidat-popularite-telephone-clair")
        }
    }
}
