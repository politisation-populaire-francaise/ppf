package org.politisationpopulairefrancaise.ui.feed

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
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.account.rememberAccountSession
import org.politisationpopulairefrancaise.ui.content.rememberContentLibrary
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * Not a check: a camera. With PPF_SCREENSHOTS_DIR set, writes the feed and the videos of « Ensemble »
 * (D-247) without the navigation around them, at phone and desktop sizes, to compare with the mock-ups.
 */
@OptIn(ExperimentalTestApi::class)
class EnsembleScreenshotTest {
    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let(::File)

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private fun feed(width: Int, height: Int, dark: Boolean, prefix: String) = runComposeUiTest {
        if (directory == null) return@runComposeUiTest
        val dependencies = AppDependencies.withDatabase(InMemoryIdentityStore(), JvmDatabase.inMemory())
        setContent {
            Box(Modifier.requiredSize(width.dp, height.dp)) {
                PpfTheme(darkTheme = dark) {
                    FeedScreen(rememberContentLibrary(dependencies), rememberAccountSession(dependencies.identityStore), WindowClass.of(width.toFloat(), height.toFloat()), onNavigate = {})
                }
            }
        }
        waitUntil(timeoutMillis = 20_000) { onAllNodesWithTag(FeedTags.LIVE).fetchSemanticsNodes().isNotEmpty() }
        waitForIdle()
        save("$prefix-fil")
        // Further down: the carousel, then the publications without media.
        val list = FeedTags.LIST + FeedFilter.ALL.id
        for (index in 3..6) {
            runCatching { onNodeWithTag(list).performScrollToIndex(index) }
            waitForIdle()
            save("$prefix-fil-$index")
        }
    }

    private fun videos(width: Int, height: Int, prefix: String) = runComposeUiTest {
        if (directory == null) return@runComposeUiTest
        setContent { Box(Modifier.requiredSize(width.dp, height.dp)) { PpfTheme(darkTheme = false) { VideosScreen(WindowClass.of(width.toFloat(), height.toFloat())) } } }
        waitForIdle()
        save("$prefix-videos")
    }

    @Test
    fun feedPhoneLight() = feed(360, 760, dark = false, prefix = "telephone-clair")

    @Test
    fun feedPhoneDark() = feed(360, 760, dark = true, prefix = "telephone-sombre")

    @Test
    fun feedDesktop() = feed(1000, 740, dark = false, prefix = "ordinateur-clair")

    @Test
    fun videosPhone() = videos(360, 760, prefix = "telephone")

    @Test
    fun videosDesktop() = videos(1000, 740, prefix = "ordinateur")
}
