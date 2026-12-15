package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * The rows of the messages (D-245): avatar, name, last message, time and a dot when something is
 * unread; a clock when the last message still waits for the server. Names are fictional [EXEMPLE].
 */
@OptIn(ExperimentalTestApi::class)
class PersonRowTest {

    @Test
    fun aRowShowsNameLastMessageTimeAndTheUnreadDot() = runComposeUiTest {
        var opened = ""
        setContent {
            Box(Modifier.requiredSize(360.dp, 400.dp)) {
                PpfTheme(darkTheme = false) {
                    Column {
                        PpfPersonRow(
                            title = "[EXEMPLE] Collectif du 11e", detail = "Léa : on se retrouve à 18 h 30 devant la mairie, côté marché", time = "14:02",
                            unread = true, unreadDescription = "2 messages non lus", unreadTag = "unread-1", onClick = { opened = "collectif" },
                            modifier = Modifier.testTag("row-1"),
                        ) { Avatar(seed = "a", letters = "C", size = 44.dp) }
                        PpfPersonRow(
                            title = "[EXEMPLE] Soignants en lutte", detail = "Le préavis est déposé", time = "hier", unreadTag = "unread-2",
                            pending = true, pendingDescription = "En attente d’envoi", onClick = { opened = "soignants" }, modifier = Modifier.testTag("row-2"),
                        ) { Avatar(seed = "b", letters = "S", size = 44.dp) }
                    }
                }
            }
        }
        waitForIdle()
        onNodeWithText("[EXEMPLE] Collectif du 11e").assertExists()
        onNodeWithText("Léa : on se retrouve à 18 h 30 devant la mairie, côté marché").assertExists()
        onNodeWithText("14:02").assertExists()
        onNodeWithTag("unread-1", useUnmergedTree = true).assertContentDescriptionEquals("2 messages non lus")
        // A read conversation has no dot; its pending message shows the clock.
        assertEquals(0, onAllNodesWithTag("unread-2", useUnmergedTree = true).fetchSemanticsNodes().size)
        onNodeWithContentDescription("En attente d’envoi", useUnmergedTree = true).assertExists()
        onNodeWithText("[EXEMPLE] Soignants en lutte").assertHasClickAction().performClick()
        assertEquals("soignants", opened)
    }
}
