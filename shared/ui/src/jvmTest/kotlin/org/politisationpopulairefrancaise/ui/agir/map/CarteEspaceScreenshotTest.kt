package org.politisationpopulairefrancaise.ui.agir.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runDesktopComposeUiTest
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.identity.StoredIdentity
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.notifications.NotificationCandidate
import org.politisationpopulairefrancaise.core.notifications.NotificationCategory
import org.politisationpopulairefrancaise.core.notifications.Notifications
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.account.MySpaceTags
import org.politisationpopulairefrancaise.ui.groups.RoomsFixtures
import org.politisationpopulairefrancaise.ui.notifications.NotificationCenterTags
import org.politisationpopulairefrancaise.ui.shell.AdaptiveShell
import org.politisationpopulairefrancaise.ui.shell.ShellTags
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import java.io.File
import javax.imageio.ImageIO
import kotlin.test.Test

/**
 * A map drawn by hand for the captures (the native map does not draw in JVM tests): a plain ground,
 * a few streets, and one dot per point, which answers a touch as the real one does.
 */
private class DrawnMapRenderer(private val dark: Boolean) : AgendaMapRenderer {
    @Composable
    override fun MapView(request: MapViewRequest, modifier: Modifier) {
        val ground = if (dark) Color(0xFF1B2230) else Color(0xFFE9EDF2)
        val street = if (dark) Color(0xFF2C3647) else Color(0xFFFFFFFF)
        val features = Json.parseToJsonElement(request.points).jsonObject["features"]!!.jsonArray.map { it.jsonObject["properties"]!!.jsonObject }
        BoxWithConstraints(modifier.background(ground)) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                for (i in 1..6) drawLine(street, Offset(0f, h * i / 7f + i * 9f), Offset(w, h * i / 7f - i * 14f), strokeWidth = 10f)
                for (i in 1..4) drawLine(street, Offset(w * i / 5f - 30f, 0f), Offset(w * i / 5f + 40f, h), strokeWidth = 10f)
            }
            features.forEachIndexed { index, p ->
                val address = p["address"]!!.jsonPrimitive.content
                val selected = p["selected"]?.jsonPrimitive?.content == "true"
                val x = maxWidth * (0.14f + 0.72f * ((index * 37 % 100) / 100f))
                val y = maxHeight * (0.24f + 0.34f * ((index * 53 % 100) / 100f))
                Box(
                    Modifier.offset(x, y).size(if (selected) 30.dp else 22.dp).clip(CircleShape)
                        .background(if (selected) request.colors.selectedStroke else request.colors.planned)
                        .clickable { request.onPoints(listOf(address)) }
                        .testTag("fake-point-" + address.substringAfterLast(':')),
                )
            }
        }
    }
}

/**
 * Not a check: a camera for the rubric « Carte » with a sheet open, « Mon espace » and the panel of
 * the notifications (D-245), on a 360 dp phone light and dark, a tablet and a computer. With
 * PPF_SCREENSHOTS_DIR set it writes its pictures there; without the variable it does nothing.
 */
@OptIn(ExperimentalTestApi::class)
class CarteEspaceScreenshotTest {
    private val directory: File? = System.getenv("PPF_SCREENSHOTS_DIR")?.takeIf { it.isNotBlank() }?.let { File(it) }

    private class Format(val name: String, val width: Int, val height: Int, val density: Float, val dark: Boolean)

    private val formats = listOf(
        Format("telephone-360-clair", 360, 760, 2f, false),
        Format("telephone-360-sombre", 360, 760, 2f, true),
        Format("tablette", 800, 1100, 1f, false),
        Format("ordinateur", 1280, 800, 1f, false),
    )

    private fun ComposeUiTest.save(name: String) {
        val dir = directory ?: return
        dir.mkdirs()
        ImageIO.write(onAllNodes(isRoot()).onLast().captureToImage().toAwtImage(), "png", File(dir, "$name.png"))
    }

    private fun each(block: ComposeUiTest.(Format, @Composable (@Composable () -> Unit) -> Unit) -> Unit) {
        if (directory == null) return
        for (format in formats) {
            runDesktopComposeUiTest(width = (format.width * format.density).toInt(), height = (format.height * format.density).toInt()) {
                block(format) { content ->
                    CompositionLocalProvider(LocalDensity provides Density(format.density, 1f)) {
                        PpfTheme(darkTheme = format.dark) { content() }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.has(tag: String) = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theMapWithASheetAndTheList() = each { format, frame ->
        val paris = "rassemblement-services-publics-paris-2026-11-14"
        setContent {
            frame {
                CompositionLocalProvider(LocalAgendaMapRenderer provides DrawnMapRenderer(format.dark)) {
                    TestCarte(MapDevice(), format.width, format.height, dark = format.dark)
                }
            }
        }
        waitUntil(timeoutMillis = 60_000) { has("fake-point-$paris") }
        save("carte-${format.name}")
        onNodeWithTag("fake-point-$paris").performClick()
        waitForIdle()
        save("carte-feuille-${format.name}")
        onNodeWithTag(AgendaMapTags.SELECTION_CLOSE).performClick()
        waitForIdle()
        onNodeWithTag(AgendaMapTags.SWITCH).performClick()
        waitForIdle()
        save("carte-liste-${format.name}")
    }

    private fun device(): Pair<AppDependencies, Notifications> {
        val database = JvmDatabase.inMemory()
        val identityStore = InMemoryIdentityStore(StoredIdentity.of(RoomsFixtures.phrase.deriveKeys(), RoomsFixtures.phrase))
        val notifications = Notifications(database, identityStore, remote = null, notifier = null)
        return AppDependencies.withDatabase(identityStore, database, notifications = notifications) to notifications
    }

    @Test
    fun mySpace() = each { format, frame ->
        val (dependencies, _) = device()
        setContent { frame { AdaptiveShell(dependencies) } }
        waitForIdle()
        onNodeWithTag(ShellTags.navItem(Space.MON_ESPACE)).performClick()
        waitUntil(timeoutMillis = 60_000) { has(MySpaceTags.HEADER) }
        waitForIdle()
        save("mon-espace-${format.name}")
        onNodeWithTag(MySpaceTags.TO_SETTINGS).performClick()
        waitForIdle()
        save("mon-espace-reglages-${format.name}")
    }

    @Test
    fun theNotifications() = each { format, frame ->
        val (dependencies, notifications) = device()
        val now = currentEpochSeconds()
        val day = 24 * 3600L
        notifications.center.add(
            listOf(
                NotificationCandidate("vote:1", NotificationCategory.VOTES, "[EXEMPLE] Nouvelle pétition à signer", createdAt = now - 60),
                NotificationCandidate("team:1", NotificationCategory.TEAM, "[EXEMPLE] Réponse de l’équipe à votre signalement", createdAt = now - 120),
                NotificationCandidate("vote:2", NotificationCategory.VOTES, "[EXEMPLE] Résultat d’un vote", createdAt = now - day),
                NotificationCandidate("vote:3", NotificationCategory.VOTES, "[EXEMPLE] Vote ouvert dans votre commune", createdAt = now - 3 * day),
                NotificationCandidate("team:2", NotificationCategory.TEAM, "[EXEMPLE] Bienvenue dans la bêta", createdAt = now - 12 * day),
            ),
        )
        notifications.center.markRead("vote:2")
        notifications.center.markRead("team:2")
        setContent { frame { AdaptiveShell(dependencies) } }
        waitUntil(timeoutMillis = 60_000) { notifications.center.unreadCount() == 3L }
        waitForIdle()
        onNodeWithTag(ShellTags.NOTIFICATIONS).performClick()
        waitUntil(timeoutMillis = 20_000) { has(NotificationCenterTags.SCREEN) }
        waitForIdle()
        save("notifications-${format.name}")
    }

    @Test
    fun theNotificationsEmpty() = each { format, frame ->
        if (format.name != "telephone-360-clair") return@each
        val (dependencies, _) = device()
        setContent { frame { AdaptiveShell(dependencies) } }
        waitForIdle()
        onNodeWithTag(ShellTags.NOTIFICATIONS).performClick()
        waitUntil(timeoutMillis = 20_000) { has(NotificationCenterTags.EMPTY) }
        save("notifications-vide-${format.name}")
    }
}
