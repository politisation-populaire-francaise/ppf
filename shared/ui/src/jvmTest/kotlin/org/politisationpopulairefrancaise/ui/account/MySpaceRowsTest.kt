package org.politisationpopulairefrancaise.ui.account

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.identity.StoredIdentity
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.notifications.Notifications
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.PpfApp
import org.politisationpopulairefrancaise.ui.groups.RoomsFixtures
import org.politisationpopulairefrancaise.ui.notifications.NotificationsTags
import org.politisationpopulairefrancaise.ui.shell.ShellTags
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * « Mon espace » as the user finds it (D-245): the header, the citizen path, then one row per kind
 * of setting, folded until touched. Every setting is still there, and loosening a setting of
 * privacy still warns first, with a button to confirm and one to keep the protection (principle 10).
 */
@OptIn(ExperimentalTestApi::class)
class MySpaceRowsTest {
    private fun ComposeUiTest.has(tag: String) = onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.open(width: Int = 360): Notifications {
        val database = JvmDatabase.inMemory()
        val identityStore = InMemoryIdentityStore(StoredIdentity.of(RoomsFixtures.phrase.deriveKeys(), RoomsFixtures.phrase))
        val notifications = Notifications(database, identityStore, remote = null, notifier = null)
        val dependencies = AppDependencies.withDatabase(identityStore, database, notifications = notifications, requestNotificationPermission = { it(true) })
        setContent { Box(Modifier.requiredSize(width.dp, 800.dp)) { PpfApp(dependencies) } }
        waitForIdle()
        onNodeWithTag(ShellTags.navItem(Space.MON_ESPACE)).performClick()
        waitUntil(timeoutMillis = 20_000) { has(MySpaceTags.HEADER) && has(MySpaceTags.section(MySpaceSection.NOTIFICATIONS)) }
        return notifications
    }

    @Test
    fun theSettingsAreRowsFoldedUntilTouched() = runComposeUiTest {
        open()
        onNodeWithTag(MySpaceTags.HEADER).assertExists()
        assertTrue(has(MySpaceTags.PSEUDONYM))
        assertTrue(has(DashboardTags.CONTINUE), "the citizen path and its one filled button")
        // One row per kind of setting, nothing unfolded.
        MySpaceSection.entries.forEach { assertTrue(has(MySpaceTags.section(it)), it.name) }
        assertFalse(has(NotificationsTags.CARD))
        assertFalse(has(AccountTags.PUBLIC_KEY))
        assertFalse(has(AccountTags.SIGN_OUT))
        // A touch unfolds a row, a second one folds it again.
        onNodeWithTag(MySpaceTags.section(MySpaceSection.ACCOUNT)).performScrollTo().performClick()
        waitForIdle()
        assertTrue(has(AccountTags.PUBLIC_KEY))
        assertTrue(has(AccountTags.SIGN_OUT))
        onNodeWithTag(MySpaceTags.section(MySpaceSection.ACCOUNT)).performScrollTo().performClick()
        waitForIdle()
        assertFalse(has(AccountTags.PUBLIC_KEY))
        // The gear of the title leads to the rows.
        onNodeWithTag(MySpaceTags.TO_SETTINGS).performClick()
        waitForIdle()
        onNodeWithTag(MySpaceTags.section(MySpaceSection.HELP)).performScrollTo().performClick()
        waitForIdle()
        assertTrue(has(MY_SPACE_VERSION_TAG))
    }

    @Test
    fun looseningAPrivacySettingStillWarnsFirstWithConfirmAndCancel() = runComposeUiTest {
        val notifications = open()
        onNodeWithTag(MySpaceTags.section(MySpaceSection.NOTIFICATIONS)).performScrollTo().performClick()
        waitUntil(timeoutMillis = 10_000) { has(NotificationsTags.DETAILS) }
        // Delivered at its most protective level.
        onNodeWithTag(NotificationsTags.DETAILS).performScrollTo().assertIsOff()
        onNodeWithTag(NotificationsTags.DETAILS).performClick()
        waitForIdle()
        // The warning, with its two buttons; « keep » changes nothing.
        assertTrue(has(NotificationsTags.WARNING_CONFIRM))
        onNodeWithTag(NotificationsTags.WARNING_KEEP).performClick()
        waitForIdle()
        onNodeWithTag(NotificationsTags.DETAILS).performScrollTo().assertIsOff()
        assertFalse(notifications.settings.load().showDetails)
        // Confirmed, the setting is loosened; it goes back without any warning.
        onNodeWithTag(NotificationsTags.DETAILS).performClick()
        waitForIdle()
        onNodeWithTag(NotificationsTags.WARNING_CONFIRM).performClick()
        waitForIdle()
        onNodeWithTag(NotificationsTags.DETAILS).performScrollTo().assertIsOn()
        assertTrue(notifications.settings.load().showDetails)
        onNodeWithTag(NotificationsTags.DETAILS).performClick()
        waitForIdle()
        assertFalse(has(NotificationsTags.WARNING_CONFIRM))
        assertFalse(notifications.settings.load().showDetails)
    }
}
