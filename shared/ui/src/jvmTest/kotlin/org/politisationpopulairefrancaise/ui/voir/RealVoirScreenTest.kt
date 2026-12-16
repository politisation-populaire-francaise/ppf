package org.politisationpopulairefrancaise.ui.voir

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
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
import kotlin.coroutines.EmptyCoroutineContext
import kotlin.test.Test
import kotlin.time.Duration.Companion.minutes

/**
 * The lists of parties and persons of « Voir » with the real sheets of the server (D-278), from an invented package
 * marked [EXEMPLE]: the real ones in place of the [EXEMPLE] sheets, which stay one link away; without a server, the
 * [EXEMPLE] sheets as before.
 */
@OptIn(ExperimentalTestApi::class)
class RealVoirScreenTest {

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(1_500)
        waitForIdle()
    }

    private fun ComposeUiTest.waitFor(tag: String) {
        waitUntil(timeoutMillis = 20_000) { onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
        settle()
    }

    private fun ComposeUiTest.openParties(server: FakeRealServer?) {
        val dependencies = AppDependencies.withDatabase(InMemoryIdentityStore(), JvmDatabase.inMemory(), remote = server)
        setContent { Box(Modifier.requiredSize(420.dp, 900.dp)) { AdaptiveShell(dependencies) } }
        settle()
        openSpace(Space.VOIR)
        settle()
        openPillar("pouvoir")
        waitFor(VoirTags.seeAll("parties"))
    }

    @Test
    fun theRealPartiesReplaceTheExamplesWhichStayOneLinkAway() = runComposeUiTest(EmptyCoroutineContext, EmptyCoroutineContext, 4.minutes) {
        openParties(FakeRealServer(RealSheetsFixture.PACKAGE))
        // The real sheets arrive from the server: the list shows them.
        waitUntil(timeoutMillis = 20_000) {
            onNodeWithTag(VoirTags.seeAll("parties")).performScrollTo().performClick()
            settle()
            val real = onAllNodesWithTag(RealVoirTags.PARTIES).fetchSemanticsNodes().isNotEmpty()
            if (!real) onNodeWithTag(VoirTags.BACK).performClick()
            real
        }
        onNodeWithTag(RealTags.party("parti-essai")).assertExists()
        onNodeWithTag(RealTags.party("parti-nu")).assertExists()
        // A party opens its real sheet, and from it the sheet of its leader.
        onNodeWithTag(RealTags.party("parti-essai")).performClick()
        waitFor(RealSheetTags.PARTY)
        onNodeWithTag(RealTags.person("lou-essai")).performScrollTo().performClick()
        waitFor(RealSheetTags.PERSON)
        onNodeWithTag(VoirTags.BACK).performClick()
        settle()
        onNodeWithTag(VoirTags.BACK).performClick()
        settle()
        // The demonstration [EXEMPLE] one link away, and back.
        onNodeWithTag(RealVoirTags.DEMO).performScrollTo().performClick()
        waitFor(RealVoirTags.BACK_TO_REAL)
        onAllNodesWithTag(RealVoirTags.PARTIES).assertCountEquals(0)
        onNodeWithTag(RealVoirTags.BACK_TO_REAL).performClick()
        waitFor(RealVoirTags.PARTIES)
    }

    @Test
    fun withoutServerTheExampleListsStay() = runComposeUiTest(EmptyCoroutineContext, EmptyCoroutineContext, 4.minutes) {
        openParties(null)
        onNodeWithTag(VoirTags.seeAll("parties")).performScrollTo().performClick()
        settle()
        onAllNodesWithTag(RealVoirTags.PARTIES).assertCountEquals(0)
        onAllNodesWithTag(RealVoirTags.BACK_TO_REAL).assertCountEquals(0)
    }
}
