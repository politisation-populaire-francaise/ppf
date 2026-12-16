package org.politisationpopulairefrancaise.ui.decider

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.ui.content.rememberContentLibrary
import org.politisationpopulairefrancaise.ui.elections.actes.ActsCandidate
import org.politisationpopulairefrancaise.ui.elections.actes.ActsPage
import org.politisationpopulairefrancaise.ui.elections.actes.ActsTags
import org.politisationpopulairefrancaise.ui.elections.actes.MeasuresResult
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.test.assertNotNull

/**
 * A camera for the screens of « Décider » redone in December 2026 (D-245, D-246): the result of the comparator
 * measure by measure with a contradiction, the page of all the acts, the home in three blocks and the page of the
 * petitions. PNG files are written only when `PPF_SCREENSHOTS_DIR` is set; the screens compose in every case.
 */
@OptIn(ExperimentalTestApi::class)
class DeciderUxScreenshotTest {
    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File)
    private val catalog = assertNotNull(ActsCatalog.parse(File("src/jvmTest/resources/composeResources/org.politisationpopulairefrancaise.ui.resources/files/actes/actes.json").readText()))
    private val candidates = listOf(
        ActsCandidate("alex-modele", "Alex Modèle"),
        ActsCandidate("camille-exemple", "Camille Exemple"),
        ActsCandidate("dominique-fictif", "Dominique Fictif"),
        ActsCandidate("sacha-temoin", "Sacha Témoin"),
    )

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

    private fun result(width: Int, height: Int, dark: Boolean, name: String) = runComposeUiTest {
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = dark) { MeasuresResult(catalog, candidates, "referendum-citoyen", onMeasure = {}, onOpenActs = { _, _ -> }) }
            }
        }
        settle()
        onNodeWithTag(ActsTags.RESULT).assertExists()
        save(name)
        // The card with a contradiction, brought into view.
        onNodeWithTag(ActsTags.RESULT).performScrollToNode(hasTestTag(ActsTags.card("camille-exemple")))
        settle()
        save("$name-contradiction")
    }

    @Test
    fun resultPhoneLight() = result(360, 760, dark = false, name = "decider-comparateur-resultat-telephone-clair")

    @Test
    fun resultPhoneDark() = result(360, 760, dark = true, name = "decider-comparateur-resultat-telephone-sombre")

    @Test
    fun resultDesktopLight() = result(1000, 740, dark = false, name = "decider-comparateur-resultat-ordinateur-clair")

    private fun acts(width: Int, height: Int, dark: Boolean, name: String) = runComposeUiTest {
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = dark) { ActsPage(catalog, candidates[1], "referendum-citoyen", onBack = {}) }
            }
        }
        settle()
        onNodeWithTag(ActsTags.PAGE).assertExists()
        save(name)
    }

    @Test
    fun actsPhoneLight() = acts(360, 760, dark = false, name = "decider-actes-telephone-clair")

    @Test
    fun actsPhoneDark() = acts(360, 760, dark = true, name = "decider-actes-telephone-sombre")

    @Test
    fun actsDesktopLight() = acts(1000, 740, dark = false, name = "decider-actes-ordinateur-clair")

    private fun home(width: Int, height: Int, dark: Boolean, name: String, section: String? = null) = runComposeUiTest {
        val dependencies = AppDependencies.withDatabase(InMemoryIdentityStore(), JvmDatabase.inMemory())
        val now = CivilDate(2026, 11, 7).toEpochDays() * 86_400 + 43_200
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = dark) {
                    val library = rememberContentLibrary(dependencies)
                    val state = rememberDeciderState(dependencies)
                    DeciderScreen(library, state, WindowClass.of(width.toFloat(), height.toFloat()), now = { now }, dependencies = dependencies)
                }
            }
        }
        waitUntil(timeoutMillis = 20_000) { onAllNodesWithTag(DeciderTags.card("pacte-election-exemple")).fetchSemanticsNodes().isNotEmpty() }
        settle()
        if (section != null) {
            onNodeWithTag(DeciderTags.open(section)).performScrollTo().performClick()
            settle()
            onNodeWithTag(DeciderTags.section(section)).assertExists()
        }
        save(name)
    }

    @Test
    fun homePhoneLight() = home(360, 760, dark = false, name = "decider-accueil-telephone-clair")

    @Test
    fun homePhoneDark() = home(360, 760, dark = true, name = "decider-accueil-telephone-sombre")

    @Test
    fun homeDesktopLight() = home(1000, 740, dark = false, name = "decider-accueil-ordinateur-clair")

    @Test
    fun petitionsPhoneLight() = home(360, 760, dark = false, name = "decider-petitions-telephone-clair", section = "petitions")
}
