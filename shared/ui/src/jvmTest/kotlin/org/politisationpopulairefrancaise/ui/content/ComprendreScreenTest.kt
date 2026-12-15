package org.politisationpopulairefrancaise.ui.content

import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.ui.shell.openSpace
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.comprendre.ComprendreTheme
import org.politisationpopulairefrancaise.ui.PpfApp
import org.politisationpopulairefrancaise.ui.shell.ShellTags
import kotlin.test.Test
import kotlin.test.assertEquals

/** The practical guides bundled with the application, read offline from the local database. */
@OptIn(ExperimentalTestApi::class)
class ComprendreScreenTest {

    private fun dependencies(trust: EditorialTrust = EditorialTrust.bundledExamples()) = AppDependencies(
        identityStore = InMemoryIdentityStore(),
        contentStore = LocalEventStore(JvmDatabase.inMemory()),
        editorialTrust = trust,
    )

    private fun ComposeUiTest.openComprendre(dependencies: AppDependencies, width: Int, height: Int) {
        setContent { Box(Modifier.requiredSize(width.dp, height.dp)) { PpfApp(dependencies) } }
        // The menu in seven rubrics (D-240): « Accueil de Comprendre », under its rubric.
        openSpace(Space.COMPRENDRE)
        if (width < 600) {
            // Let the menu finish closing, otherwise its scrim swallows the next click.
            mainClock.advanceTimeBy(2_000)
            waitForIdle()
        }
    }

    private fun ComposeUiTest.waitForGuides() {
        // The guides are listed in their rubric, « Connaître ses droits » (D-245: the home shows rows).
        openComprendreRubric(ComprendreSection.RIGHTS)
        waitUntil(timeoutMillis = 60_000) {
            onAllNodesWithTag(ContentTags.GUIDE_CARD + "garde-a-vue").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    fun bundledGuidesAreListedAndReadableOffline() = runComposeUiTest {
        val dependencies = dependencies()
        openComprendre(dependencies, width = 1000, height = 740)
        waitForGuides()
        assertEquals(34, dependencies.contentStore!!.byTag(listOf(30023), "ppf-type", "fiche-pratique").size)
        onNodeWithTag(ContentTags.GUIDE_CARD + "droits-en-manifestation").assertExists()
        onNodeWithTag(ContentTags.GUIDE_CARD + "filmer-les-forces-de-l-ordre").assertExists()
        closeComprendreRubric()
        onNodeWithText("Hors ligne", substring = true).performScrollTo().assertExists()
        onNodeWithTag(ContentTags.REFRESH).assertDoesNotExist()
        openComprendreRubric(ComprendreSection.RIGHTS)

        // Wide window: the guide opens beside the list, no back button.
        onNodeWithTag(ContentTags.GUIDE_CARD + "garde-a-vue").performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ContentTags.GUIDE_DETAIL).assertExists()
        onNodeWithTag(ContentTags.GUIDE_LIST).assertExists()
        onNodeWithTag(ContentTags.BACK).assertDoesNotExist()
        // The outline names the section, and the section itself follows.
        assertEquals(2, onAllNodesWithText("Durée").fetchSemanticsNodes().size)
        onNodeWithTag(ContentTags.GUIDE_DETAIL).assert(hasAnyDescendant(hasText("Fiche pratique · Mis à jour le 9 novembre 2026 · Produit avec l’aide d’une IA", substring = true)))
        onNodeWithTag(ContentTags.GUIDE_DETAIL).assert(hasAnyDescendant(hasText("Garde à vue : vos droits")))
    }

    @Test
    fun phoneShowsOnePaneWithABackButton() = runComposeUiTest {
        openComprendre(dependencies(), width = 360, height = 700)
        waitForGuides()
        onNodeWithTag(ContentTags.GUIDE_CARD + "garde-a-vue").performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ContentTags.GUIDE_DETAIL).assertExists()
        onNodeWithTag(ContentTags.GUIDE_LIST).assertDoesNotExist()
        onNodeWithTag(ContentTags.BACK).performClick()
        waitForIdle()
        onNodeWithTag(ContentTags.GUIDE_LIST).assertExists()
        onNodeWithTag(ContentTags.GUIDE_DETAIL).assertDoesNotExist()
    }

    @Test
    fun contentsFromUntrustedAuthorsAreNeverShown() = runComposeUiTest {
        val dependencies = dependencies(trust = EditorialTrust(emptySet()))
        openComprendre(dependencies, width = 1000, height = 740)
        openComprendreRubric(ComprendreSection.RIGHTS)
        waitUntil(timeoutMillis = 60_000) {
            onAllNodesWithText("Aucune fiche disponible pour l’instant.").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals(0, dependencies.contentStore!!.count())
        onNodeWithTag(ContentTags.GUIDE_CARD + "garde-a-vue").assertDoesNotExist()
    }

    /** « Je veux comprendre… » and the search narrow the home to the matching contents, offline. */
    @Test
    fun themesAndSearchNarrowTheHome() = runComposeUiTest {
        val dependencies = dependencies()
        openComprendre(dependencies, width = 1000, height = 740)
        waitForGuides()
        closeComprendreRubric()
        onNodeWithTag(ComprendreTags.RESULTS).assertDoesNotExist()

        onNodeWithTag(ComprendreTags.THEME + ComprendreTheme.WORK.key).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ComprendreTags.RESULTS).assertExists()
        onNodeWithTag(ContentTags.GUIDE_CARD + "licenciement-et-prud-hommes").assertExists()
        onNodeWithTag(ContentTags.GUIDE_CARD + "garde-a-vue").assertDoesNotExist()

        onNodeWithTag(ComprendreTags.THEME + "tout").performScrollTo().performClick()
        onNodeWithTag(ComprendreTags.SEARCH).performScrollTo().performTextInput("referé")
        waitForIdle()
        onNodeWithTag(ContentTags.GUIDE_CARD + "contester-une-decision-de-l-administration").assertExists()
        onNodeWithTag(ContentTags.GUIDE_CARD + "licenciement-et-prud-hommes").assertDoesNotExist()
    }

    /** A guide shows its « En bref » whole, then its first sections; the rest waits behind « Tout lire »; the sources stay. */
    @Test
    fun aGuideShowsItsSummaryWholeThenTheLongTextBehindToutLire() = runComposeUiTest {
        openComprendre(dependencies(), width = 360, height = 700)
        waitForGuides()
        onNodeWithTag(ContentTags.GUIDE_CARD + "garde-a-vue").performScrollTo().performClick()
        waitForIdle()
        // The five lines of « En bref » are all there, down to the last one.
        onNodeWithTag(ContentTags.SUMMARY).assert(hasAnyDescendant(hasText("refuser de le signer", substring = true)))
        onNodeWithTag(ContentTags.OUTLINE).assert(hasAnyDescendant(hasText("Durée")))
        onNodeWithTag(ContentTags.SOURCES).assertExists()
        val before = onAllNodesWithText("Durée").fetchSemanticsNodes().size
        onNodeWithTag(ContentTags.READ_ALL).performScrollTo().assert(hasText("Tout lire", substring = true)).performClick()
        waitForIdle()
        onNodeWithTag(ContentTags.READ_ALL).assert(hasText("Réduire"))
        assertEquals(before, onAllNodesWithText("Durée").fetchSemanticsNodes().size)
    }
}
