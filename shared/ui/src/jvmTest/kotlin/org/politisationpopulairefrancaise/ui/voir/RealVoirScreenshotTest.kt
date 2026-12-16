package org.politisationpopulairefrancaise.ui.voir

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
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.elections.reel.FakeRealServer
import org.politisationpopulairefrancaise.ui.elections.reel.RealSheetTags
import org.politisationpopulairefrancaise.ui.elections.reel.RealSheetsFixture
import org.politisationpopulairefrancaise.ui.elections.reel.RealTags
import org.politisationpopulairefrancaise.ui.shell.AdaptiveShell
import org.politisationpopulairefrancaise.ui.shell.openSpace
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

/**
 * Not a check: a camera for the real sheets in « Voir » (D-278), from the invented package [RealSheetsFixture]
 * served by a fake server (every name marked [EXEMPLE]). Writes PNG files to PPF_SCREENSHOTS_DIR when the variable is
 * set; does nothing otherwise. Phone, tablet and computer, light and dark.
 */
@OptIn(ExperimentalTestApi::class)
class RealVoirScreenshotTest {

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

    private fun ComposeUiTest.waitFor(tag: String) {
        waitUntil(timeoutMillis = 20_000) { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        settle()
    }

    private fun ComposeUiTest.unfold(id: String) {
        if (onAllNodesWithTag(RealSheetTags.sectionToggle(id)).fetchSemanticsNodes().isEmpty()) return
        onNodeWithTag(RealSheetTags.sectionToggle(id)).performScrollTo().performClick()
        settle()
    }

    private fun capture(width: Int, height: Int, dark: Boolean, prefix: String) =
        runComposeUiTest(EmptyCoroutineContext, EmptyCoroutineContext, 4.minutes) {
            if (directory == null) return@runComposeUiTest
            val dependencies = AppDependencies.withDatabase(InMemoryIdentityStore(), JvmDatabase.inMemory(), remote = FakeRealServer(RealSheetsFixture.PACKAGE))
            setContent { Box(Modifier.requiredSize(width.dp, height.dp)) { PpfTheme(darkTheme = dark) { AdaptiveShell(dependencies) } } }
            settle()
            openSpace(Space.VOIR)
            settle()
            openPillar("pouvoir")
            settle()
            waitFor(VoirTags.seeAll("parties"))
            onNodeWithTag(VoirTags.seeAll("parties")).performScrollTo().performClick()
            waitFor(RealVoirTags.PARTIES)
            save("$prefix-reel-partis")
            onNodeWithTag(RealTags.party("parti-essai")).performClick()
            waitFor(RealSheetTags.PARTY)
            save("$prefix-reel-fiche-parti")
            onNodeWithTag(RealTags.person("lou-essai")).performScrollTo().performClick()
            waitFor(RealSheetTags.PERSON)
            save("$prefix-reel-fiche-personne")
            listOf("programme", "parcours", "justice", "argent").forEach { unfold(it) }
            onNodeWithTag(RealSheetTags.section("programme")).performScrollTo()
            settle()
            save("$prefix-reel-fiche-personne-depliee")
            onNodeWithTag(RealSheetTags.section("argent")).performScrollTo()
            settle()
            save("$prefix-reel-fiche-personne-argent")
        }

    @Test
    fun phoneLight() = capture(360, 760, dark = false, prefix = "telephone-clair")

    @Test
    fun phoneDark() = capture(360, 760, dark = true, prefix = "telephone-sombre")

    @Test
    fun tabletLight() = capture(800, 1100, dark = false, prefix = "tablette-clair")

    @Test
    fun desktopLight() = capture(1440, 900, dark = false, prefix = "ordinateur-clair")

    @Test
    fun desktopDark() = capture(1440, 900, dark = true, prefix = "ordinateur-sombre")
}
