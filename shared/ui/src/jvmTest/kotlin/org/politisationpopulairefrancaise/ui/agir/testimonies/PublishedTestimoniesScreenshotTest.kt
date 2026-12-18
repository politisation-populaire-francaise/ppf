package org.politisationpopulairefrancaise.ui.agir.testimonies

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runDesktopComposeUiTest
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.runBlocking
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.agir.testimonies.PublicTestimony
import org.politisationpopulairefrancaise.core.agir.testimonies.PublishedTestimony
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.publication.InMemoryPublicationPort
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.ui.agir.awaitTag
import org.politisationpopulairefrancaise.ui.agir.calls.NOW
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * Not a check: a camera (see ScreenshotTest). With PPF_SCREENSHOTS_DIR set, writes « Témoignages
 * publiés » (the list, then the page of a testimony) on a phone, a tablet and a computer.
 */
@OptIn(ExperimentalTestApi::class)
class PublishedTestimoniesScreenshotTest {
    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let { File(it, "temoignages-publies") }

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private fun shoot(width: Int, height: Int, dark: Boolean, prefix: String) = runDesktopComposeUiTest(width, height) {
        if (directory == null) return@runDesktopComposeUiTest
        val editor = LocalEventSigner(IdentityKeys.generate())
        val server = InMemoryPublicationPort()
        val events = runBlocking {
            listOf(
                PublishedTestimony.unsigned(
                    editor.publicKey, "[EXEMPLE] Contrôle devant la mairie",
                    "[EXEMPLE] Récit fictif d’un contrôle devant la mairie, relu et anonymisé par l’équipe de modération.",
                    factDate = "2026-11-05", factTime = "14:30", place = "[EXEMPLE] Place de la mairie", now = NOW - 3_600,
                ),
                PublishedTestimony.unsigned(
                    editor.publicKey, "[EXEMPLE] Rassemblement dispersé",
                    "[EXEMPLE] Récit fictif d’un rassemblement dispersé en fin de journée.",
                    factDate = "2026-11-03", place = "[EXEMPLE] Quai de la gare", now = NOW - 7_200,
                ),
            ).map { editor.sign(it).also { event -> server.publish(event) } }
        }
        setContent {
            val scope = rememberCoroutineScope()
            val library = remember { PublishedTestimoniesLibrary(LocalEventStore(JvmDatabase.inMemory()), EditorialTrust(setOf(editor.publicKey.hex)), server, scope) }
            PpfTheme(darkTheme = dark) {
                Box(Modifier.requiredSize(width.dp, height.dp)) {
                    PublishedTestimoniesScreen(library, WindowClass.of(width.toFloat(), height.toFloat()), onBack = {}, onTestify = {}, callTitle = { null })
                }
            }
        }
        val first = requireNotNull(PublicTestimony.from(events.first())).slug
        awaitTag(PublishedTestimoniesTags.ITEM + first)
        save("$prefix-liste")
        onNodeWithTag(PublishedTestimoniesTags.ITEM + first).performClick()
        awaitTag(PublishedTestimoniesTags.DETAIL)
        save("$prefix-page")
    }

    @Test
    fun phone() = shoot(360, 760, dark = false, prefix = "telephone-clair")

    @Test
    fun phoneDark() = shoot(360, 760, dark = true, prefix = "telephone-sombre")

    @Test
    fun tablet() = shoot(800, 1180, dark = false, prefix = "tablette-clair")

    @Test
    fun desktop() = shoot(1180, 780, dark = false, prefix = "ordinateur-clair")
}
