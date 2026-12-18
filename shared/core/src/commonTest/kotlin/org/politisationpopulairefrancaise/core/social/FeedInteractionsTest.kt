package org.politisationpopulairefrancaise.core.social

import kotlinx.coroutines.test.runTest
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.sign
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FeedInteractionsTest {
    private val alice = LocalEventSigner(IdentityKeys.generate())
    private val bob = LocalEventSigner(IdentityKeys.generate())

    @Test
    fun likesCountOncePerAccountAndATakenBackLikeNoLongerCounts() = runTest {
        val post = alice.sign(kind = EventKinds.TEXT_NOTE, content = "Grève jeudi")
        val aliceLike = alice.sign(kind = FeedInteractions.REACTION, content = "+", tags = FeedInteractions.likeTags(post))
        val bobLike = bob.sign(kind = FeedInteractions.REACTION, content = "+", tags = FeedInteractions.likeTags(post))
        val bobAgain = bob.sign(kind = FeedInteractions.REACTION, content = "+", tags = FeedInteractions.likeTags(post), createdAt = bobLike.createdAt + 1)
        val dislike = bob.sign(kind = FeedInteractions.REACTION, content = "-", tags = FeedInteractions.likeTags(post))
        assertEquals(mapOf(post.id to setOf(alice.publicKey.hex, bob.publicKey.hex)), FeedInteractions.likers(listOf(aliceLike, bobLike, bobAgain, dislike), emptyList()))
        // Alice takes hers back; Bob cannot delete Alice's like.
        val aliceTakesBack = alice.sign(kind = EventKinds.DELETION_REQUEST, content = "", tags = FeedInteractions.deletionTags(aliceLike))
        val bobForges = bob.sign(kind = EventKinds.DELETION_REQUEST, content = "", tags = FeedInteractions.deletionTags(bobLike).map { if (it[0] == "e") listOf("e", aliceLike.id) else it })
        assertEquals(mapOf(post.id to setOf(bob.publicKey.hex)), FeedInteractions.likers(listOf(aliceLike, bobLike, bobAgain), listOf(aliceTakesBack, bobForges)))
    }

    @Test
    fun commentsAreGroupedUnderTheirPublicationAndAreNotPublications() = runTest {
        val post = alice.sign(kind = EventKinds.TEXT_NOTE, content = "Grève jeudi")
        val first = bob.sign(kind = EventKinds.TEXT_NOTE, content = "J’y serai", tags = FeedInteractions.commentTags(post), createdAt = post.createdAt + 10)
        val second = alice.sign(kind = EventKinds.TEXT_NOTE, content = "Merci", tags = FeedInteractions.commentTags(post), createdAt = post.createdAt + 20)
        assertTrue(FeedInteractions.isComment(first))
        assertFalse(FeedInteractions.isComment(post))
        assertEquals(mapOf(post.id to listOf(first, second)), FeedInteractions.comments(listOf(second, post, first, first)))
    }
}
