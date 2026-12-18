package org.politisationpopulairefrancaise.core.social

import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.SignedEvent

/**
 * Likes and comments of the feed, as Nostr events (decision of the owner, D-132, question 25: « On
 * met en public les j'aime » ; comments public, signed, moderated):
 *
 * - a like is a reaction (NIP-25, kind 7, content `+`) naming the publication (`e`), its author (`p`)
 *   and its kind (`k`); taking it back is a deletion request (NIP-09, kind 5) naming the reaction;
 * - a comment is a short note (kind 1) answering the publication (NIP-10: `e` with the `root` marker,
 *   `p` of the author). Comments are not shown as publications of the feed;
 * - a relay is a repost (NIP-18, kind 6) naming the publication (`e`), its author (`p`) and its kind (`k`).
 *   Its content stays empty on purpose: a copy of the text inside the relay would outlive a decision of
 *   the moderation on the original. Taking it back is a deletion request (NIP-09), like a like.
 */
object FeedInteractions {
    const val REACTION: Int = 7
    const val LIKE: String = "+"
    const val REPOST: Int = 6

    /** A comment is short: the feed is not a place for long texts (the server bounds events anyway). */
    const val MAX_COMMENT_LENGTH: Int = 1_000

    fun likeTags(post: SignedEvent): List<List<String>> =
        listOf(listOf("e", post.id), listOf("p", post.pubkey), listOf("k", post.kind.toString()))

    fun commentTags(post: SignedEvent): List<List<String>> =
        listOf(listOf("e", post.id, "", "root"), listOf("p", post.pubkey))

    fun repostTags(post: SignedEvent): List<List<String>> =
        listOf(listOf("e", post.id, ""), listOf("p", post.pubkey), listOf("k", post.kind.toString()))

    /** The deletion request (NIP-09) of one of the user's own reactions or relays. */
    fun deletionTags(event: SignedEvent): List<List<String>> =
        listOf(listOf("e", event.id), listOf("k", event.kind.toString()))

    /** A note that answers another one (any `e` tag): a comment, never a publication of the feed. */
    fun isComment(event: SignedEvent): Boolean = event.kind == EventKinds.TEXT_NOTE && event.tags.any { it.size >= 2 && it[0] == "e" }

    /** The publication a comment answers: the `e` marked `root`, else the first `e`. */
    fun commentedPost(event: SignedEvent): String? {
        if (event.kind != EventKinds.TEXT_NOTE) return null
        val es = event.tags.filter { it.size >= 2 && it[0] == "e" }
        return (es.firstOrNull { it.getOrNull(3) == "root" } ?: es.firstOrNull())?.get(1)
    }

    /** The publication a like is about (NIP-25: the last `e`), or null when the reaction is not a like. */
    fun likedPost(event: SignedEvent): String? {
        if (event.kind != REACTION || event.content != LIKE) return null
        return event.tags.lastOrNull { it.size >= 2 && it[0] == "e" }?.get(1)
    }

    /** The publication a relay is about (NIP-18: the first `e`), or null for anything but a relay. */
    fun repostedPost(event: SignedEvent): String? {
        if (event.kind != REPOST) return null
        return event.tags.firstOrNull { it.size >= 2 && it[0] == "e" }?.get(1)
    }

    /** The relays still standing: one per account and publication (the newest), without those their author deleted. */
    fun activeReposts(reposts: List<SignedEvent>, deletions: List<SignedEvent>): List<SignedEvent> {
        val deleted = deletedBy(deletions)
        return reposts
            .filter { it.kind == REPOST && (it.id to it.pubkey) !in deleted && repostedPost(it) != null }
            .sortedByDescending { it.createdAt }
            .distinctBy { repostedPost(it) to it.pubkey }
    }

    /** Who relays each publication (public keys). */
    fun reposters(reposts: List<SignedEvent>, deletions: List<SignedEvent>): Map<String, Set<String>> =
        activeReposts(reposts, deletions)
            .groupBy({ repostedPost(it)!! }, { it.pubkey })
            .mapValues { it.value.toSet() }

    /** The (event id, author) pairs a deletion request names: only the author of an event may delete it. */
    private fun deletedBy(deletions: List<SignedEvent>): Set<Pair<String, String>> =
        deletions.filter { it.kind == EventKinds.DELETION_REQUEST }
            .flatMap { deletion -> deletion.tagValues("e").map { it to deletion.pubkey } }
            .toSet()

    /**
     * Who likes each publication: one like per account (several reactions of the same key count once),
     * without the reactions their author deleted ([deletions], kind 5 of the same key).
     */
    fun likers(reactions: List<SignedEvent>, deletions: List<SignedEvent>): Map<String, Set<String>> {
        val deleted = deletedBy(deletions)
        return reactions
            .filter { (it.id to it.pubkey) !in deleted }
            .mapNotNull { reaction -> likedPost(reaction)?.let { it to reaction.pubkey } }
            .groupBy({ it.first }, { it.second })
            .mapValues { it.value.toSet() }
    }

    /** The comments of each publication, oldest first, one per id. */
    fun comments(notes: List<SignedEvent>): Map<String, List<SignedEvent>> =
        notes.filter(::isComment).distinctBy { it.id }
            .mapNotNull { note -> commentedPost(note)?.let { it to note } }
            .groupBy({ it.first }, { it.second })
            .mapValues { entry -> entry.value.sortedWith(compareBy<SignedEvent> { it.createdAt }.thenBy { it.id }) }
}
