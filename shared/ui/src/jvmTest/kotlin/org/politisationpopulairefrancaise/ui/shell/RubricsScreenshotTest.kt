package org.politisationpopulairefrancaise.ui.shell

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

/**
 * Not a check: a camera (see ScreenshotTest). With PPF_SCREENSHOTS_DIR set, writes every view of
 * every rubric, the full menu, and the page each line of the menu opens, for a visual review.
 */
@OptIn(ExperimentalTestApi::class)
class RubricsScreenshotTest {

    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let { File(it, "rubriques") }

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private fun ComposeUiTest.settle(realMillis: Long = 250) {
        waitForIdle()
        // The bundled contents load on real threads, which the test clock does not drive.
        Thread.sleep(realMillis)
        waitForIdle()
        mainClock.advanceTimeBy(1_500)
        waitForIdle()
    }

    private fun ComposeUiTest.start(width: Int, height: Int, dark: Boolean) {
        val dependencies = AppDependencies.withDatabase(InMemoryIdentityStore(), JvmDatabase.inMemory())
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = dark) { AdaptiveShell(dependencies) }
            }
        }
        settle(realMillis = 3_000)
    }

    private fun views(width: Int, height: Int, dark: Boolean, prefix: String) = runDesktopComposeUiTest(width, height, testTimeout = 10.minutes) {
        if (directory == null) return@runDesktopComposeUiTest
        start(width, height, dark)
        for (rubric in Rubric.entries) {
            if (rubric.views.isEmpty()) {
                openRubric(rubric)
                settle()
                save("$prefix-${rubric.id}")
            }
            for (view in rubric.views) {
                openView(rubric, view.id)
                settle()
                save("$prefix-${rubric.id}-${view.id}")
            }
        }
        // The menu as it opens, then each rubric unfolded. Computers have it in their side bar.
        if (onAllNodesWithTag(ShellTags.MENU_BUTTON).fetchSemanticsNodes().isNotEmpty()) {
            openRubric(Rubric.INFORMER)
            settle()
            openMenu()
            save("$prefix-menu")
            for (group in FullMenu.groups.drop(1)) {
                toggleMenuRubric(group.rubric)
                settle()
                save("$prefix-menu-${group.id}")
            }
        }
    }

    /** Some lines open a page over the whole shell: back out of it before the next line. */
    private fun ComposeUiTest.leaveFullScreenPage() {
        repeat(3) {
            if (onAllNodesWithTag(ShellTags.MENU_BUTTON).fetchSemanticsNodes().isNotEmpty()) return
            val back = onAllNodesWithContentDescription("Retour", substring = true)
            if (back.fetchSemanticsNodes().isEmpty()) return
            back.onLast().performClick()
            settle()
        }
    }

    private fun ComposeUiTest.openMenu() {
        onNodeWithTag(ShellTags.MENU_BUTTON).performClick()
        settle()
    }

    private fun lines(width: Int, height: Int, dark: Boolean, prefix: String, only: Set<String>? = null) {
        if (directory == null) return
        // The lines announced « Bientôt » open nothing.
        // One start for several lines, as the bundled contents (hundreds of signed events) take a while to load;
        // not one for all, which outlasts the time a single test is given.
        val wanted = FullMenu.entries.filter { it.target != MenuTarget.Soon && (only == null || it.id in only) }
        for (some in wanted.chunked(LINES_PER_START)) {
            runDesktopComposeUiTest(width, height, testTimeout = 10.minutes) {
                start(width, height, dark)
                settle(realMillis = 15_000)
                for (entry in some) {
                    leaveFullScreenPage()
                    openMenuLine(entry.id)
                    settle(realMillis = 600)
                    save("$prefix-ligne-${entry.id}")
                }
            }
        }
    }

    @Test
    fun phoneLight() = views(360, 760, dark = false, prefix = "telephone-clair")

    @Test
    fun phoneDark() = views(360, 760, dark = true, prefix = "telephone-sombre")

    @Test
    fun tabletLight() = views(800, 1180, dark = false, prefix = "tablette-clair")

    @Test
    fun desktopLight() = views(1180, 780, dark = false, prefix = "ordinateur-1180-clair")

    @Test
    fun desktopDark() = views(1180, 780, dark = true, prefix = "ordinateur-1180-sombre")

    @Test
    fun wideDesktopLight() = views(1440, 900, dark = false, prefix = "ordinateur-1440-clair")

    @Test
    fun wideDesktopDark() = views(1440, 900, dark = true, prefix = "ordinateur-1440-sombre")

    /** The pages opened from the side bar of a computer: a practical sheet, a call, the agenda, the kit against harassment. */
    @Test
    fun desktopMenuLines() = lines(1180, 780, dark = false, prefix = "ordinateur-1180", only = DESKTOP_LINES)

    @Test
    fun desktopMenuLinesDark() = lines(1440, 900, dark = true, prefix = "ordinateur-1440-sombre", only = DESKTOP_LINES)

    @Test
    fun menuLines() = lines(360, 760, dark = false, prefix = "telephone")

    private companion object {
        const val LINES_PER_START = 12
        val DESKTOP_LINES = setOf("droits", "cinq-minutes", "kits", "harcelement", "manifestation", "organisations", "mes-elus", "petitions", "partis")
    }
}
