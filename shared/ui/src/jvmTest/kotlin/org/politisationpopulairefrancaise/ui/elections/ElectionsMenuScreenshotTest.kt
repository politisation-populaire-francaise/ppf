package org.politisationpopulairefrancaise.ui.elections

import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.shell.AdaptiveShell
import org.politisationpopulairefrancaise.ui.shell.MenuRubric
import org.politisationpopulairefrancaise.ui.shell.ShellTags
import org.politisationpopulairefrancaise.ui.shell.rubricTag
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * Not a check: a camera. With PPF_SCREENSHOTS_DIR set, it writes the menu opened on the rubric
 * « Élections » (phone, light and dark; side bar of a computer) and the placeholder of its home,
 * to review the two lines that stand out. Without the variable it does nothing. Run with:
 *   PPF_SCREENSHOTS_DIR=captures gradlew :shared:ui:jvmTest --tests "*ElectionsMenuScreenshotTest*"
 */
@OptIn(ExperimentalTestApi::class)
class ElectionsMenuScreenshotTest {

    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
    }

    private fun capture(width: Int, height: Int, dark: Boolean, name: String, phone: Boolean) {
        if (directory == null) return
        runDesktopComposeUiTest(width = width, height = height) {
            val dependencies = AppDependencies.inMemory()
            setContent { PpfTheme(darkTheme = dark) { AdaptiveShell(dependencies) } }
            settle()
            if (phone) {
                onNodeWithTag(ShellTags.MENU_BUTTON).performClick()
                settle()
            }
            // The title « Élections » unfolds its nine lines and opens its home, the comparator.
            onNodeWithTag(rubricTag(MenuRubric.ELECTIONS)).performScrollTo().performClick()
            settle()
            onNodeWithTag(ShellTags.subItem(ElectionsScrutins.REFERENDUMS)).performScrollTo()
            settle()
            save(name)
            if (phone) {
                // The page behind the menu: a line closes the menu on its page.
                onNodeWithTag(ShellTags.subItem(ElectionsScrutins.PRESIDENTIELLE)).performClick()
                settle()
                save("$name-page-presidentielle")
            }
        }
    }

    // The window of a Galaxy A34 at its usual display size (411 x 891 dp).
    @Test
    fun menuOnAPhoneInLight() = capture(411, 891, dark = false, name = "elections-menu-telephone-clair", phone = true)

    @Test
    fun menuOnAPhoneInDark() = capture(411, 891, dark = true, name = "elections-menu-telephone-sombre", phone = true)

    @Test
    fun sideBarOnAComputer() = capture(1280, 900, dark = false, name = "elections-menu-ordinateur-clair", phone = false)
}
