package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.db.PpfDatabase
import org.politisationpopulairefrancaise.core.identity.IdentityStore
import org.politisationpopulairefrancaise.core.identity.InMemoryIdentityStore
import org.politisationpopulairefrancaise.core.identity.RecoveryPhrase
import org.politisationpopulairefrancaise.core.identity.StoredIdentity
import org.politisationpopulairefrancaise.core.local.JvmDatabase
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.social.FeedInteractions
import org.politisationpopulairefrancaise.core.social.SavedPostStore
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.PpfApp
import org.politisationpopulairefrancaise.ui.components.AuthorDialogTags
import org.politisationpopulairefrancaise.ui.shell.openSpace
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Relaying (NIP-18), saving on the device (S-07) and the profile page (S-13, S-123), from the feed. */
@OptIn(ExperimentalTestApi::class)
class SocialPagesTest {

    private val phrase = RecoveryPhrase.parse("leader monkey parrot ring guide accident before fence cannon height naive bean")

    private fun ComposeUiTest.hasNode(tag: String): Boolean = onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.seesText(text: String): Boolean = onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty()

    private fun ComposeUiTest.inView(filter: FeedFilter, tag: String) =
        onAllNodes(hasTestTag(tag) and hasAnyAncestor(hasTestTag(FeedTags.LIST + filter.id)))

    private fun ComposeUiTest.launch(database: PpfDatabase, identity: IdentityStore = InMemoryIdentityStore()): LocalEventStore {
        val dependencies = AppDependencies.withDatabase(identity, database)
        setContent { Box(Modifier.requiredSize(1000.dp, 740.dp)) { PpfApp(dependencies) } }
        openSpace(Space.FIL)
        val store = dependencies.contentStore!!
        waitUntil(timeoutMillis = 10_000) { store.recent(kinds = listOf(1)).size == 5 }
        waitForIdle()
        waitUntil(timeoutMillis = 10_000) { seesText("des pétitions officielles sont ouvertes") }
        return store
    }

    @Test
    fun withoutAnAccountRelayingExplainsWhyAndSavingStaysOnTheDevice() = runComposeUiTest {
        val database = JvmDatabase.inMemory()
        val store = launch(database)
        val post = store.recent(kinds = listOf(1)).first()
        val suffix = post.id.take(8)

        // Relaying is public and signed: without an account, a box says so; nothing is signed.
        inView(FeedFilter.ALL, PostTags.RELAY + suffix).onFirst().performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(RelayTags.NEED_ACCOUNT).assertExists()
        onNodeWithTag(RelayTags.CANCEL).performClick()
        waitForIdle()
        assertTrue(!hasNode(RelayTags.NEED_ACCOUNT))
        assertEquals(0, store.recent(kinds = listOf(FeedInteractions.REPOST)).size)

        // Saving needs no account: the id is kept on the device and the « Enregistrés » view shows it.
        inView(FeedFilter.ALL, PostTags.SAVE + suffix).onFirst().performScrollTo().assertIsNotSelected().performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { SavedPostStore(database).all() == listOf(post.id) }
        inView(FeedFilter.ALL, PostTags.SAVE + suffix).onFirst().assertIsSelected()
        chooseFeedView(FeedFilter.SAVED)
        waitUntil(timeoutMillis = 5_000) { inView(FeedFilter.SAVED, FeedTags.POST + suffix).fetchSemanticsNodes().isNotEmpty() }

        // Removed from there, it leaves the device too.
        inView(FeedFilter.SAVED, PostTags.SAVE + suffix).onFirst().performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { SavedPostStore(database).all().isEmpty() }
        waitUntil(timeoutMillis = 5_000) { inView(FeedFilter.SAVED, FeedTags.POST + suffix).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun withAnAccountARelayIsSignedShownInMyPublicationsAndTakenBack() = runComposeUiTest {
        val identity = InMemoryIdentityStore(StoredIdentity.of(phrase.deriveKeys(), phrase))
        val me = phrase.deriveKeys().publicKey.hex
        val store = launch(JvmDatabase.inMemory(), identity)
        val post = store.recent(kinds = listOf(1)).first()

        inView(FeedFilter.ALL, PostTags.RELAY + post.id.take(8)).onFirst().performScrollTo().performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { store.recent(kinds = listOf(FeedInteractions.REPOST)).any { it.pubkey == me } }
        val relay = store.recent(kinds = listOf(FeedInteractions.REPOST)).single()
        assertEquals(post.id, FeedInteractions.repostedPost(relay))
        assertEquals("", relay.content)

        // « Mes publications » shows the relay, marked as such.
        chooseFeedView(FeedFilter.MINE)
        waitUntil(timeoutMillis = 5_000) { inView(FeedFilter.MINE, PostTags.RELAYED_BY + relay.id.take(8)).fetchSemanticsNodes().isNotEmpty() }

        // Taken back: a deletion request of the relay, and it leaves the view.
        inView(FeedFilter.MINE, PostTags.RELAY + relay.id.take(8)).onFirst().assertIsSelected().performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { store.recent(kinds = listOf(EventKinds.DELETION_REQUEST)).any { relay.id in it.tagValues("e") } }
        waitUntil(timeoutMillis = 5_000) { inView(FeedFilter.MINE, PostTags.RELAYED_BY + relay.id.take(8)).fetchSemanticsNodes().isEmpty() }
    }

    @Test
    fun publishingOnesProfileAsksFirstAndCancellingPublishesNothing() = runComposeUiTest {
        val identity = InMemoryIdentityStore(StoredIdentity.of(phrase.deriveKeys(), phrase))
        val me = phrase.deriveKeys().publicKey.hex
        val store = launch(JvmDatabase.inMemory(), identity)
        waitUntil(timeoutMillis = 5_000) { hasNode(FeedTags.COMPOSER) }
        onAllNodesWithTag(FeedTags.COMPOSER).onFirst().performTextInput("[EXEMPLE] Ma note")
        onAllNodesWithTag(FeedTags.PUBLISH).onFirst().performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { seesText("Ma note") }
        val mine = store.pending().single { it.kind == 1 }

        onAllNodesWithTag(FeedTags.AUTHOR + mine.id.take(8)).onFirst().performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ProfileTags.SCREEN).assertExists()
        // One's own page never offers to follow oneself, and lists one's own publications.
        onNodeWithTag(AuthorDialogTags.FOLLOW).assertDoesNotExist()
        waitUntil(timeoutMillis = 5_000) { onAllNodes(hasTestTag(FeedTags.POST + mine.id.take(8)) and hasAnyAncestor(hasTestTag(ProfileTags.SCREEN))).fetchSemanticsNodes().isNotEmpty() }

        onNodeWithTag(ProfileTags.NAME_FIELD).performScrollTo().performTextInput("[EXEMPLE] Camille")
        onNodeWithTag(ProfileTags.ABOUT_FIELD).performTextInput("Syndiquée, Lyon")
        onNodeWithTag(ProfileTags.PUBLISH).performScrollTo().performClick()
        waitForIdle()
        // The warning first: cancelling publishes nothing.
        onNodeWithTag(ProfileTags.WARNING_CANCEL).performClick()
        waitForIdle()
        assertEquals(0, store.recent(kinds = listOf(EventKinds.METADATA)).size)

        onNodeWithTag(ProfileTags.PUBLISH).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(ProfileTags.WARNING_CONFIRM).performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { store.recent(kinds = listOf(EventKinds.METADATA)).any { it.pubkey == me } }
        assertEquals("""{"name":"[EXEMPLE] Camille","about":"Syndiquée, Lyon"}""", store.recent(kinds = listOf(EventKinds.METADATA)).single().content)
        waitUntil(timeoutMillis = 5_000) { hasNode(ProfileTags.MESSAGE) }

        // Taken back at once, without a warning: an empty profile replaces it.
        onNodeWithTag(ProfileTags.REMOVE).performScrollTo().performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { store.recent(kinds = listOf(EventKinds.METADATA)).singleOrNull()?.content == "{}" }
    }
}
