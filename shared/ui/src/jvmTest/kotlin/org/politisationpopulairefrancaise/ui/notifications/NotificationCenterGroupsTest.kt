package org.politisationpopulairefrancaise.ui.notifications

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.notifications.NotificationCandidate
import org.politisationpopulairefrancaise.core.notifications.NotificationCategory
import org.politisationpopulairefrancaise.core.notifications.NotificationEntry
import org.politisationpopulairefrancaise.core.notifications.Notifications
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The notification centre as rows grouped by day (D-245): today, yesterday, this week, older; the
 * unread ones counted in the heading of their day and marked with a dot; the kinds as text tabs.
 */
@OptIn(ExperimentalTestApi::class)
class NotificationCenterGroupsTest {
    private val day = 24 * 3600L

    // Friday 13 November 2026, 10 h in Paris.
    private val friday = 1_794_560_400L

    private fun entry(id: String, createdAt: Long, read: Boolean = false, category: NotificationCategory = NotificationCategory.VOTES) =
        NotificationEntry(id, category, "[EXEMPLE] $id", detail = null, target = null, createdAt = createdAt, read = read)

    @Test
    fun theDaysAreThoseOfParis() {
        assertEquals(NotificationDay.TODAY, NotificationDay.of(friday, friday))
        // 9 h 59 earlier is still Friday (0 h 01); 10 h 01 earlier is Thursday.
        assertEquals(NotificationDay.TODAY, NotificationDay.of(friday - 10 * 3600 + 60, friday))
        assertEquals(NotificationDay.YESTERDAY, NotificationDay.of(friday - 10 * 3600 - 60, friday))
        assertEquals(NotificationDay.YESTERDAY, NotificationDay.of(friday - day, friday))
        assertEquals(NotificationDay.THIS_WEEK, NotificationDay.of(friday - 2 * day, friday))
        assertEquals(NotificationDay.THIS_WEEK, NotificationDay.of(friday - 6 * day, friday))
        assertEquals(NotificationDay.OLDER, NotificationDay.of(friday - 7 * day, friday))
        // A clock that went back: an entry « of tomorrow » is of today.
        assertEquals(NotificationDay.TODAY, NotificationDay.of(friday + 2 * day, friday))
    }

    @Test
    fun theGroupsKeepTheOrderAndDropTheEmptyOnes() {
        val entries = listOf(
            entry("a", friday - 60),
            entry("b", friday - 3600),
            entry("c", friday - 3 * day),
            entry("d", friday - 20 * day),
        )
        val groups = NotificationDay.group(entries, friday)
        assertEquals(listOf(NotificationDay.TODAY, NotificationDay.THIS_WEEK, NotificationDay.OLDER), groups.map { it.first })
        assertEquals(listOf("a", "b"), groups[0].second.map { it.id })
        assertEquals(listOf("c"), groups[1].second.map { it.id })
        assertTrue(NotificationDay.group(emptyList(), friday).isEmpty())
    }

    private fun ComposeUiTest.has(tag: String) = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    @Test
    fun theScreenShowsTheDaysTheUnreadDotsAndTheKindsAsTabs() = runComposeUiTest {
        val notifications = Notifications(JvmDatabase.inMemory(), InMemoryIdentityStore(), remote = null, notifier = null)
        // The store drops what is older than its retention on the real clock: the entries are placed from now.
        val now = currentEpochSeconds()
        notifications.center.add(
            listOf(
                NotificationCandidate("vote:1", NotificationCategory.VOTES, "[EXEMPLE] Nouvelle pétition", createdAt = now),
                NotificationCandidate("team:1", NotificationCategory.TEAM, "[EXEMPLE] Réponse de l’équipe", createdAt = now),
                NotificationCandidate("vote:2", NotificationCategory.VOTES, "[EXEMPLE] Résultat d’un vote", createdAt = now - day),
                NotificationCandidate("vote:3", NotificationCategory.VOTES, "[EXEMPLE] Vote ouvert", createdAt = now - 10 * day),
            ),
        )
        notifications.center.markRead("vote:2")
        val center = NotificationCenterState(notifications).also { it.reload() }
        setContent {
            PpfTheme(darkTheme = false) {
                Box(Modifier.requiredSize(360.dp, 900.dp)) {
                    NotificationCenterScreen(center, WindowClass.of(widthDp = 360f, heightDp = 900f), onBack = {}, onOpen = {}, onSettings = {}, now = now)
                }
            }
        }
        waitForIdle()
        // Three days, each with its heading; the unread ones are counted in words.
        onNodeWithTag(NotificationCenterTags.DAY + "today").assertTextContains("Aujourd’hui · 2 non lues")
        onNodeWithTag(NotificationCenterTags.DAY + "yesterday").assertTextContains("Hier")
        onNodeWithTag(NotificationCenterTags.DAY + "older").performScrollTo().assertTextContains("Plus ancien · 1 non lue")
        assertTrue(!has(NotificationCenterTags.DAY + "this_week"))
        val tops = listOf("today", "yesterday", "older").map { onNodeWithTag(NotificationCenterTags.DAY + it).fetchSemanticsNode().positionInRoot.y }
        assertEquals(tops.sorted(), tops)
        // The dot of the unread ones, and none on what was read.
        assertTrue(has(NotificationCenterTags.UNREAD + "vote:1"))
        assertTrue(!has(NotificationCenterTags.UNREAD + "vote:2"))
        // The kinds are text tabs: « Toutes » first, then one per kind present.
        onNodeWithTag(NotificationCenterTags.KIND + "all").assertIsSelected()
        onNodeWithTag(NotificationCenterTags.KIND + "team").performClick()
        waitForIdle()
        assertTrue(has(NotificationCenterTags.ENTRY + "team:1"))
        assertTrue(!has(NotificationCenterTags.ENTRY + "vote:1"))
        assertTrue(!has(NotificationCenterTags.DAY + "yesterday"))
        onNodeWithTag(NotificationCenterTags.KIND + "all").performClick()
        waitForIdle()
        // « Tout marquer comme lu » is a link of text; afterwards no dot is left.
        onNodeWithTag(NotificationCenterTags.MARK_ALL).performScrollTo().performClick()
        waitForIdle()
        assertTrue(!has(NotificationCenterTags.UNREAD + "vote:1"))
        onNodeWithTag(NotificationCenterTags.DAY + "today").assertTextContains("Aujourd’hui")
    }
}
