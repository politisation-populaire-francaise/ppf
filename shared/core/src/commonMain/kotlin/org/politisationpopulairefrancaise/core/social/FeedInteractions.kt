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
 *   `p` of the author). Comments are not shown as publications of the feed.
 */
object FeedInteractions {
    const val REACTION: Int = 7
    const val LIKE: String = "+"

    /** A comment is short: the feed is not a place for long texts (the server bounds events anyway). */
    const val MAX_COMMENT_LENGTH: Int = 1_000

    fun likeTags(post: SignedEvent): List<List<String>> =
        listOf(listOf("e", post.id), listOf("p", post.pubkey), listOf("k", post.kind.toString()))

    fun commentTags(post: SignedEvent): List<List<String>> =
        listOf(listOf("e", post.id, "", "root"), listOf("p", post.pubkey))

    fun deletionTags(reaction: SignedEvent): List<List<String>> =
        listOf(listOf("e", reaction.id), listOf("k", REACTION.toString()))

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

    /**
     * Who likes each publication: one like per account (several reactions of the same key count once),
     * without the reactions their author deleted ([deletions], kind 5 of the same key).
     */
    fun likers(reactions: List<SignedEvent>, deletions: List<SignedEvent>): Map<String, Set<String>> {
        val deleted = deletions.filter { it.kind == EventKinds.DELETION_REQUEST }
            .flatMap { deletion -> deletion.tagValues("e").map { it to deletion.pubkey } }
            .toSet()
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
