package org.politisationpopulairefrancaise.ui.content

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.editorial.ContentLookup
import org.politisationpopulairefrancaise.core.editorial.DeviceContentLookup
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.local.LocalStoreOutcome
import org.politisationpopulairefrancaise.core.publication.FetchResult
import org.politisationpopulairefrancaise.core.publication.RemoteEvents
import org.politisationpopulairefrancaise.core.publication.RemoteFilter
import org.politisationpopulairefrancaise.core.revendications.ProposalState
import org.politisationpopulairefrancaise.core.revendications.ProposalStatus
import org.politisationpopulairefrancaise.core.revendications.ProposalStatusSource
import org.politisationpopulairefrancaise.core.revendications.ProposalStatuses
import org.politisationpopulairefrancaise.core.revendications.checks.ProposalReport
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.signing.sign
import org.politisationpopulairefrancaise.core.social.FollowStore
import org.politisationpopulairefrancaise.core.sync.SyncReport
import org.politisationpopulairefrancaise.core.sync.SyncService
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.resources.Res
import kotlin.random.Random

/** Where the contents come from and whether the server could be reached. */
sealed interface LibraryStatus {
    data object Loading : LibraryStatus

    /** No database on this platform yet: nothing can be shown. */
    data object Unavailable : LibraryStatus

    /** No server configured: only the contents bundled with the application and the user's own. */
    data object Offline : LibraryStatus

    data class Synced(val pulled: Int) : LibraryStatus

    /** The server did not answer; what the device already holds is shown. */
    data object Unreachable : LibraryStatus
}

/** Where one of the user's own demands stands, as the device knows it. */
enum class OwnDemandState {
    /** Signed and kept on the device; it leaves with the next synchronization that reaches the server. */
    WAITING,

    /** Received by the server, waiting for the team's review (also shown while the server has not answered yet). */
    IN_REVIEW,

    /** On the wall. */
    PUBLISHED,

    /** The team did not publish it; the reason says why. */
    NOT_PUBLISHED,
}

/** One of the user's own demands, with what the server said about it. */
data class OwnDemand(
    val article: Article,
    val state: OwnDemandState,
    /** The team's reason, for a demand not published. */
    val reason: String? = null,
    /** The automatic checks the server ran (the AI model's opinions appear here once it is in service). */
    val report: ProposalReport? = null,
)

/** A short publication of the feed, as the screen needs it. */
data class FeedPost(
    val event: SignedEvent,
    /** Written by a trusted editorial account (shown with the PPF badge). */
    val editorial: Boolean,
    /** Not yet accepted by the server. */
    val pending: Boolean,
    /** The account that relayed it (NIP-18), when it is shown as a relay; null for the publication itself. */
    val repostedBy: String? = null,
    /** The id of that relay. */
    val repostId: String? = null,
    /** When it entered the feed: the date of the relay, or of the publication. */
    val shownAt: Long = event.createdAt,
) {
    val id: String get() = event.id

    /** Unique in a list: a publication and its relays are distinct items. */
    val key: String get() = repostId ?: event.id

    /** The account whose feed this item belongs to: who relayed it, or its author. */
    val shownBy: String get() = repostedBy ?: event.pubkey
    val topics: List<String> get() = event.tagValues("t")

    /** The video of the publication (D-280), when it carries one. */
    val video: org.politisationpopulairefrancaise.core.social.VideoAttachment? get() = org.politisationpopulairefrancaise.core.social.SocialVideos.firstVideo(event)

    /** Example contents carry the marker required by the cahier des charges; it is shown as a badge. */
    val example: Boolean get() = event.content.trimStart().startsWith(EXAMPLE_MARKER)

    /** The text to display: the marker, when present, becomes the badge. */
    val text: String get() = event.content.trimStart().removePrefix(EXAMPLE_MARKER).trim()

    companion object {
        const val EXAMPLE_MARKER = "[EXEMPLE]"
    }
}

/**
 * The contents available on the device: those bundled with the application (imported once into the
 * local database), the user's own publications, and, when a server is configured, those pulled from
 * it. Every event is signature-checked before storage; practical guides are shown only when their
 * author is trusted.
 *
 * It also holds the accounts the user follows. That list is private (S-120): it is read from and
 * written to the device's [FollowStore] only, and the "Suivis" view is assembled here, on the
 * device. When a server is configured, the followed authors' publications are requested in
 * batches of at most [FOLLOW_BATCH] keys, in random order, so that no single request carries the
 * whole list. Without a [FollowStore] (tests, previews) the list lives in memory only.
 */
class ContentLibrary(
    private val store: LocalEventStore?,
    private val trust: EditorialTrust,
    private val remote: RemoteEvents?,
    private val scope: CoroutineScope,
    private val follows: FollowStore? = null,
    /** The publications saved for later (S-07), on the device only; null keeps them in memory (tests, previews). */
    private val saves: org.politisationpopulairefrancaise.core.social.SavedPostStore? = null,
    /** Shuffles the followed keys before batching them; injectable so that tests can check the order. */
    private val random: Random = Random.Default,
) {
    /** Writes to the device's list of followed accounts happen one at a time, in the order the user acted. */
    private val followWrites = Mutex()

    var status: LibraryStatus by mutableStateOf(LibraryStatus.Loading)
        private set

    var guides: List<Article> by mutableStateOf(emptyList())
        private set

    var selected: Article? by mutableStateOf(null)
        private set

    var posts: List<FeedPost> by mutableStateOf(emptyList())
        private set

    /**
     * The published demands of the wall (M11), newest first: those of the trusted editorial
     * accounts, those the server serves (it publishes a citizen's demand only after the team's
     * review, D-030), and the user's own once published.
     */
    var revendications: List<Article> by mutableStateOf(emptyList())
        private set

    /** The user's own demands, published or not, with their state (the "Mes revendications" view). */
    var myRevendications: List<OwnDemand> by mutableStateOf(emptyList())
        private set

    /** The key of the account on this device (lowercase hex), to tell the user's own demands apart. */
    private var accountKey: String? = null

    /** What the server said about the user's proposals, by event id; kept in memory, asked again at each refresh. */
    private var proposalStates: Map<String, ProposalState> = emptyMap()

    var selectedRevendication: Article? by mutableStateOf(null)
        private set

    /**
     * Everything "Voir" shows (D-034): indicators, sourced facts, public persons, bills, movements of
     * the world, dossiers and rights of reply, from the trusted editorial accounts only.
     */
    var voir: VoirCatalog by mutableStateOf(VoirCatalog.EMPTY)
        private set

    /**
     * Everything "Décider" shows: the official petitions relayed, the democratic pacts and the
     * answers of the candidates, from the trusted editorial accounts only.
     */
    var decider: DeciderCatalog by mutableStateOf(DeciderCatalog.EMPTY)
        private set

    /** The number of comments of the debate of each demand, by its address (DE-20), read from the copy of the device. */
    var debateCounts: Map<String, Int> by mutableStateOf(emptyMap())
        private set

    /** The citizen deliberations (DE-25: the measures of the Pacte), opened by the team, contributions reviewed by the server. */
    var deliberations: List<org.politisationpopulairefrancaise.core.decider.DeliberationBoard> by mutableStateOf(emptyList())
        private set

    /**
     * The publications the user likes. With an account, likes are public and signed (D-132, question 25:
     * « On met en public les j'aime »), sent to the server and counted from it; without an account they
     * stay on the device, as before.
     */
    var liked: Set<String> by mutableStateOf(emptySet())
        private set

    /** Likes kept on the device by someone without an account. */
    private var localLikes: Set<String> = emptySet()

    /** The key that signed the user's likes, when the account was not announced by [setAccount] (tests, previews). */
    private var likeKey: String? = null

    /** Who likes each publication (public keys), counted from the public reactions the device holds. */
    var likers: Map<String, Set<String>> by mutableStateOf(emptyMap())
        private set

    /** The comments of each publication (public, signed, moderated: D-132), oldest first. */
    var comments: Map<String, List<SignedEvent>> by mutableStateOf(emptyMap())
        private set

    /** Who relays each publication (public keys), counted from the public relays the device holds (NIP-18). */
    var reposters: Map<String, Set<String>> by mutableStateOf(emptyMap())
        private set

    /** The publications the user relays. */
    val reposted: Set<String> get() = (accountKey ?: likeKey)?.let { key -> reposters.filterValues { key in it }.keys }.orEmpty()

    fun repostCount(postId: String): Int = reposters[postId]?.size ?: 0

    /** The published profiles (pseudonym and presentation) of the accounts, by public key (S-13). */
    var profiles: Map<String, org.politisationpopulairefrancaise.core.social.SocialProfile> by mutableStateOf(emptyMap())
        private set

    /** The id of the newest profile event of each account: what « Signaler » names on a profile page. */
    var profileIds: Map<String, String> by mutableStateOf(emptyMap())
        private set

    /** The ids of the publications saved for later, newest first. Private: they stay on the device (S-07). */
    var saved: List<String> by mutableStateOf(emptyList())
        private set

    /** The saved publications the device holds, in the order they were saved. */
    var savedPosts: List<FeedPost> by mutableStateOf(emptyList())
        private set

    fun isSaved(postId: String): Boolean = postId in saved

    /** How many accounts like [postId]; a like kept on the device counts for one. */
    fun likeCount(postId: String): Int = (likers[postId]?.size ?: 0) + if (postId in localLikes && accountKey !in likers[postId].orEmpty()) 1 else 0

    /** Public keys (lowercase hex) of the accounts the user follows. Private: never sent as a list. */
    var followed: Set<String> by mutableStateOf(emptySet())
        private set

    /**
     * The publications of the followed accounts, newest first, assembled on the device from the
     * local copy. They are a subset of [posts] (the most recent notes), which is enough for now;
     * a dedicated query by author will replace this when the feed grows.
     */
    val followedPosts: List<FeedPost> get() = posts.filter { it.shownBy in followed }

    /**
     * « Vérifier un contenu PPF » (S-141) on the device, even offline: the trusted editorial keys and the local
     * copy of the contents; null without a local copy (tests, previews).
     */
    fun checkLookup(): ContentLookup? = store?.let { DeviceContentLookup(it, trust) }

    /**
     * A demand already carried by the movement and gathered by the team (MVP 1, « Du mouvement »): the mark
     * counts only on a demand signed by a trusted editorial key, never on a citizen's.
     */
    /** The organisations that publicly support a demand (« Également portée par »), on a demand of the team only. */
    fun demandSupporters(article: Article): List<String> =
        if (trust.isTrusted(article.author)) org.politisationpopulairefrancaise.core.revendications.MovementDemands.supporters(article) else emptyList()

    fun movementCarriers(article: Article): List<String>? {
        val demands = org.politisationpopulairefrancaise.core.revendications.MovementDemands
        if (!trust.isTrusted(article.author) || !demands.isMarked(article)) return null
        return demands.carriers(article)
    }

    /**
     * The debate of [demand] (DE-20): the comments the server holds, asked by the tag of the demand and kept on the
     * device, plus those of the device not sent yet; the newest first. Offline, the copy of the device only.
     */
    suspend fun debateOf(demand: Article): List<org.politisationpopulairefrancaise.core.revendications.DebateComment> = withContext(Dispatchers.Default) {
        val debate = org.politisationpopulairefrancaise.core.revendications.DemandDebate
        val address = demand.address.toString()
        val fetched = when (
            val result = remote?.fetchByTags(
                listOf(org.politisationpopulairefrancaise.core.publication.TagFilter(debate.TAG_ROOT, address)),
                RemoteFilter(kinds = listOf(debate.KIND), limit = 200),
            )
        ) {
            is FetchResult.Events -> result.events.filter { it.verify() }.onEach { store?.store(it) }
            else -> emptyList()
        }
        val local = store?.byTag(listOf(debate.KIND), debate.TAG_ROOT, address, limit = 500).orEmpty()
        debate.of(local + fetched, demand.address)
    }

    /** Publishes a comment of the debate, kept on the device first (offline-first), sent by the screen itself. */
    suspend fun sendDebate(
        signer: EventSigner,
        demand: Article,
        stance: org.politisationpopulairefrancaise.core.revendications.DebateStance,
        text: String,
    ): org.politisationpopulairefrancaise.core.publication.PublicationResult {
        val unsigned = org.politisationpopulairefrancaise.core.revendications.DemandDebate.build(signer.publicKey, demand.address, stance, text, org.politisationpopulairefrancaise.core.time.currentEpochSeconds())
        val event = signer.sign(unsigned)
        val local = store
        val unavailable = org.politisationpopulairefrancaise.core.publication.PublicationResult.Unavailable()
        if (local == null) return remote?.publish(event) ?: unavailable
        withContext(Dispatchers.Default) { local.storeSending(event) }
        val result = local.sending(event) { remote?.publish(event) ?: unavailable }
        when (result) {
            is org.politisationpopulairefrancaise.core.publication.PublicationResult.Accepted -> withContext(Dispatchers.Default) { local.markPublished(event.id) }
            is org.politisationpopulairefrancaise.core.publication.PublicationResult.Rejected -> withContext(Dispatchers.Default) { local.delete(event.id) }
            else -> Unit
        }
        return result
    }

    fun start() {
        if (store == null) {
            status = LibraryStatus.Unavailable
            return
        }
        scope.launch {
            loadFollowed()
            saved = saves?.let { withContext(Dispatchers.Default) { it.all() } }.orEmpty()
            importBundledContents(store)
            reload(store)
            if (remote == null) status = LibraryStatus.Offline else pull(store, remote)
        }
    }

    fun isFollowed(pubkeyHex: String): Boolean = pubkeyHex in followed

    /** Whether [pubkeyHex] is one of the trusted editorial accounts of PPF. */
    fun isEditorial(pubkeyHex: String): Boolean = trust.isTrusted(pubkeyHex)

    /** The state of one of the user's own demands; null for anyone else's. */
    fun ownDemand(article: Article): OwnDemand? = myRevendications.firstOrNull { it.article.event.id == article.event.id }

    /**
     * Tells the library which account is on the device (null after the keys are erased), so that the
     * user's own demands are told apart and their review followed.
     */
    fun setAccount(pubkeyHex: String?) {
        if (pubkeyHex == accountKey) return
        accountKey = pubkeyHex
        proposalStates = emptyMap()
        val store = store ?: return
        scope.launch {
            reload(store)
            val source = remote as? ProposalStatusSource ?: return@launch
            if (refreshProposalStates(source)) reload(store)
        }
    }

    /** Called after the proposal form sent a demand: shows it at once among the user's own and asks where it stands. */
    fun onDemandSent() {
        val store = store ?: return
        scope.launch {
            reload(store)
            val source = remote as? ProposalStatusSource ?: return@launch
            if (refreshProposalStates(source)) reload(store)
        }
    }

    /**
     * Follows an account: the list is updated on the device at once and, when a server is
     * configured, that author's recent publications are fetched (one batch of one key: the rest of
     * the list stays home) so that the "Suivis" view fills. Anything but a valid key is ignored.
     */
    fun follow(pubkeyHex: String) {
        if (!FollowStore.isValidKey(pubkeyHex) || pubkeyHex in followed) return
        followed = followed + pubkeyHex
        scope.launch {
            persistFollowed { it.follow(pubkeyHex) }
            val store = store ?: return@launch
            val remote = remote ?: return@launch
            if (pullAuthors(store, remote, listOf(pubkeyHex)).pulled > 0) reload(store)
        }
    }

    fun unfollow(pubkeyHex: String) {
        if (pubkeyHex !in followed) return
        followed = followed - pubkeyHex
        scope.launch { persistFollowed { it.unfollow(pubkeyHex) } }
    }

    fun toggleFollow(pubkeyHex: String) {
        if (pubkeyHex in followed) unfollow(pubkeyHex) else follow(pubkeyHex)
    }

    /** Forgets every followed account, on the device too: called when the user erases the keys. */
    fun clearFollowed() {
        followed = emptySet()
        scope.launch { persistFollowed { it.clear() } }
    }

    private suspend fun persistFollowed(write: (FollowStore) -> Unit) {
        val follows = follows ?: return
        followWrites.withLock { withContext(Dispatchers.Default) { write(follows) } }
    }

    /** Asks the server again (no effect without a server). */
    fun refresh() {
        val store = store ?: return
        val remote = remote ?: return
        scope.launch { pull(store, remote) }
    }

    fun open(article: Article) {
        selected = article
    }

    fun close() {
        selected = null
    }

    fun openRevendication(revendication: Article) {
        selectedRevendication = revendication
    }

    /** Opens the demand of a content address (`kind:pubkey:identifier`), published or one of the user's own. */
    fun openAddress(address: String) {
        val all = revendications + myRevendications.map { it.article }
        all.firstOrNull { it.address.toString() == address }?.let { selectedRevendication = it }
    }

    fun closeRevendication() {
        selectedRevendication = null
    }

    /** Without an account: a like on the device only. */
    fun toggleLike(postId: String) {
        localLikes = if (postId in localLikes) localLikes - postId else localLikes + postId
        liked = if (postId in liked) liked - postId else liked + postId
    }

    /**
     * With an account: a public like (NIP-25) or, when the user already likes it, the deletion of their
     * reactions (NIP-09). Kept on the device first, sent as soon as the server answers.
     */
    suspend fun toggleLike(signer: EventSigner, post: SignedEvent) {
        val store = store ?: return toggleLike(post.id)
        val me = signer.publicKey.hex
        likeKey = me
        val mine = withContext(Dispatchers.Default) {
            store.byTag(listOf(org.politisationpopulairefrancaise.core.social.FeedInteractions.REACTION), "e", post.id, limit = 50)
                .filter { it.pubkey == me && org.politisationpopulairefrancaise.core.social.FeedInteractions.likedPost(it) == post.id }
        }
        if (me in likers[post.id].orEmpty() || post.id in liked) {
            for (reaction in mine) {
                val deletion = signer.sign(kind = EventKinds.DELETION_REQUEST, content = "", tags = org.politisationpopulairefrancaise.core.social.FeedInteractions.deletionTags(reaction))
                withContext(Dispatchers.Default) { store.store(deletion, pending = true) }
            }
        } else {
            val like = signer.sign(kind = org.politisationpopulairefrancaise.core.social.FeedInteractions.REACTION, content = org.politisationpopulairefrancaise.core.social.FeedInteractions.LIKE, tags = org.politisationpopulairefrancaise.core.social.FeedInteractions.likeTags(post))
            withContext(Dispatchers.Default) { store.store(like, pending = true) }
        }
        reload(store)
        remote?.let { remote ->
            SyncService(store, remote).publishPending()
            reload(store)
        }
    }

    /** A public comment under [post] (NIP-10), sent as soon as the server answers. False when empty or too long. */
    suspend fun comment(signer: EventSigner, post: SignedEvent, text: String): Boolean {
        val store = store ?: return false
        val content = text.trim()
        if (content.isEmpty() || content.length > org.politisationpopulairefrancaise.core.social.FeedInteractions.MAX_COMMENT_LENGTH) return false
        val event = signer.sign(kind = EventKinds.TEXT_NOTE, content = content, tags = org.politisationpopulairefrancaise.core.social.FeedInteractions.commentTags(post))
        withContext(Dispatchers.Default) { store.store(event, pending = true) }
        reload(store)
        remote?.let { remote ->
            SyncService(store, remote).publishPending()
            reload(store)
        }
        return true
    }

    /**
     * With an account: relays [post] (NIP-18) or, when the user already relays it, takes the relay back
     * (NIP-09). Kept on the device first, sent as soon as the server answers.
     */
    suspend fun toggleRepost(signer: EventSigner, post: SignedEvent) {
        val store = store ?: return
        val feed = org.politisationpopulairefrancaise.core.social.FeedInteractions
        val me = signer.publicKey.hex
        likeKey = me
        val mine = withContext(Dispatchers.Default) {
            feed.activeReposts(
                store.byTag(listOf(feed.REPOST), "e", post.id, limit = 50).filter { it.pubkey == me },
                store.byTag(listOf(EventKinds.DELETION_REQUEST), "k", feed.REPOST.toString(), limit = 5_000).filter { it.pubkey == me },
            ).filter { feed.repostedPost(it) == post.id }
        }
        if (mine.isNotEmpty()) {
            for (repost in mine) {
                val deletion = signer.sign(kind = EventKinds.DELETION_REQUEST, content = "", tags = feed.deletionTags(repost))
                withContext(Dispatchers.Default) { store.store(deletion, pending = true) }
            }
        } else {
            val repost = signer.sign(kind = feed.REPOST, content = "", tags = feed.repostTags(post))
            withContext(Dispatchers.Default) { store.store(repost, pending = true) }
        }
        reload(store)
        remote?.let { remote ->
            SyncService(store, remote).publishPending()
            reload(store)
        }
    }

    /** Saves [postId] for later, or removes it from the saved ones: on the device only, nothing is sent. */
    fun toggleSave(postId: String) {
        if (postId in saved) {
            saved = saved - postId
            scope.launch { persistSaved { it.remove(postId) } }
        } else {
            if (!org.politisationpopulairefrancaise.core.social.SavedPostStore.isValidId(postId)) return
            saved = listOf(postId) + saved
            scope.launch { persistSaved { it.save(postId) } }
        }
        val store = store ?: return
        scope.launch { reload(store) }
    }

    /** Forgets every saved publication, on the device too (quick erase, keys erased). */
    suspend fun clearSaved() {
        saved = emptyList()
        savedPosts = emptyList()
        persistSaved { it.clear() }
    }

    private suspend fun persistSaved(write: (org.politisationpopulairefrancaise.core.social.SavedPostStore) -> Unit) {
        val saves = saves ?: return
        followWrites.withLock { withContext(Dispatchers.Default) { write(saves) } }
    }

    /**
     * The page of an account (S-123): its recent profile, publications and relays are asked from the
     * server (one key, like following one) and kept on the device; then those the device holds are
     * returned, newest first. Offline, the copy of the device only. Its followed accounts and saved
     * publications are never asked: they stay on its devices.
     */
    suspend fun accountPosts(pubkeyHex: String, refresh: Boolean = true): List<FeedPost> {
        val store = store ?: return posts.filter { it.shownBy == pubkeyHex }
        val feed = org.politisationpopulairefrancaise.core.social.FeedInteractions
        if (refresh && FollowStore.isValidKey(pubkeyHex)) {
            remote?.fetch(RemoteFilter(kinds = listOf(EventKinds.METADATA, EventKinds.TEXT_NOTE, feed.REPOST, EventKinds.DELETION_REQUEST), authors = listOf(pubkeyHex), limit = FOLLOW_FETCH_LIMIT))
                ?.let { result ->
                    if (result is FetchResult.Events) {
                        val stored = withContext(Dispatchers.Default) { result.events.count { it.pubkey == pubkeyHex && it.verify() && store.store(it) == LocalStoreOutcome.STORED } }
                        if (stored > 0) reload(store)
                    }
                }
        }
        return withContext(Dispatchers.Default) {
            val pendingIds = store.pending().map { it.id }.toSet()
            val notes = store.recent(kinds = listOf(EventKinds.TEXT_NOTE), limit = 1_000)
            val own = notes.filter { it.pubkey == pubkeyHex && !feed.isComment(it) }
                .map { FeedPost(it, editorial = trust.isTrusted(it.pubkey), pending = it.id in pendingIds) }
            val relays = repostItems(
                store,
                store.recent(kinds = listOf(feed.REPOST), limit = 5_000).filter { it.pubkey == pubkeyHex },
                store.recent(kinds = listOf(EventKinds.DELETION_REQUEST), limit = 5_000),
                notes.associateBy { it.id },
                pendingIds,
            )
            (own + relays).sortedByDescending { it.shownAt }
        }
    }

    /** The newest published profile event of [pubkeyHex] on the device. */
    private fun profileEvent(store: LocalEventStore, pubkeyHex: String): SignedEvent? =
        store.recent(kinds = listOf(EventKinds.METADATA), limit = 5_000).filter { it.pubkey == pubkeyHex }.maxByOrNull { it.createdAt }

    /**
     * Publishes the user's profile (S-13): a pseudonym and a presentation, public once sent. Empty
     * fields take the profile back (an empty profile replaces the previous one). False when too long.
     */
    suspend fun publishProfile(signer: EventSigner, name: String, about: String): Boolean {
        val store = store ?: return false
        val profile = org.politisationpopulairefrancaise.core.social.SocialProfile
        if (!profile.fits(name, about)) return false
        val previous = withContext(Dispatchers.Default) { profileEvent(store, signer.publicKey.hex) }
        // A replaceable event: the newest wins, so the new one must be strictly newer than the previous.
        val createdAt = maxOf(org.politisationpopulairefrancaise.core.time.currentEpochSeconds(), (previous?.createdAt ?: 0) + 1)
        val event = signer.sign(
            org.politisationpopulairefrancaise.core.signing.UnsignedEvent(
                pubkey = signer.publicKey.hex,
                createdAt = createdAt,
                kind = EventKinds.METADATA,
                tags = profile.tags(previous),
                content = profile.content(name, about),
            ),
        )
        withContext(Dispatchers.Default) { store.store(event, pending = true) }
        reload(store)
        remote?.let { remote ->
            SyncService(store, remote).publishPending()
            reload(store)
        }
        return true
    }

    /** Signs and stores a short note; it leaves for the server as soon as one answers. */
    suspend fun publishNote(signer: EventSigner, text: String): Boolean {
        val store = store ?: return false
        val content = text.trim()
        if (content.isEmpty()) return false
        val event = signer.sign(kind = EventKinds.TEXT_NOTE, content = content)
        withContext(Dispatchers.Default) { store.store(event, pending = true) }
        reload(store)
        remote?.let { remote ->
            SyncService(store, remote).publishPending()
            reload(store)
        }
        return true
    }

    /** Where the videos go and come from: the server, when one is configured (D-280). */
    private val videoClient: org.politisationpopulairefrancaise.core.social.VideoUploadClient?
        get() = remote as? org.politisationpopulairefrancaise.core.social.VideoUploadClient

    /** True when this device can send a video (a server is configured). */
    val canSendVideos: Boolean get() = store != null && videoClient != null

    /** The photos already fetched, by SHA-256 (named by their content, they never change); a few only. */
    private val mediaCache = LinkedHashMap<String, ByteArray>()

    /** The bytes of a published photo, from the cache or the server; null without a server or an answer. */
    suspend fun fetchMedia(sha256: String): ByteArray? {
        mediaCache[sha256]?.let { return it }
        val bytes = videoClient?.fetchMedia(sha256) ?: return null
        if (org.politisationpopulairefrancaise.core.media.MediaDigest.sha256Hex(bytes) != sha256) return null
        mediaCache[sha256] = bytes
        while (mediaCache.size > 24) mediaCache.remove(mediaCache.keys.first())
        return bytes
    }

    /** The address a player reads a video from; null without a server. */
    fun videoUrl(sha256: String): String? = videoClient?.videoUrl(sha256)

    /**
     * Sends a prepared video piece by piece (it resumes where the server stopped), then signs and
     * publishes the publication that shows it: the server refuses a publication whose video it does
     * not hold, so the order matters. The text may be empty.
     */
    suspend fun publishVideo(
        signer: EventSigner,
        text: String,
        video: org.politisationpopulairefrancaise.core.social.SocialVideos.Prepared,
        uploader: org.politisationpopulairefrancaise.core.social.VideoUploader? = null,
        onProgress: (sent: Long, total: Long) -> Unit = { _, _ -> },
    ): org.politisationpopulairefrancaise.core.social.UploadOutcome {
        val store = store ?: return org.politisationpopulairefrancaise.core.social.UploadOutcome.Refused("no_store")
        val client = videoClient ?: return org.politisationpopulairefrancaise.core.social.UploadOutcome.Refused("no_server")
        val outcome = (uploader ?: org.politisationpopulairefrancaise.core.social.VideoUploader(client)).upload(video, signer, onProgress)
        if (outcome != org.politisationpopulairefrancaise.core.social.UploadOutcome.Done) return outcome
        val attachment = video.attachment.copy(url = client.videoUrl(video.attachment.sha256))
        val event = signer.sign(kind = EventKinds.TEXT_NOTE, content = text.trim(), tags = attachment.tags())
        withContext(Dispatchers.Default) { store.store(event, pending = true) }
        reload(store)
        remote?.let { remote ->
            SyncService(store, remote).publishPending()
            reload(store)
        }
        return outcome
    }

    private suspend fun importBundledContents(store: LocalEventStore) {
        for (path in BUNDLED_FILES) {
            val bytes = runCatching { Res.readBytes(path) }.getOrNull() ?: continue
            val events = runCatching { json.decodeFromString(ListSerializer(SignedEvent.serializer()), bytes.decodeToString()) }.getOrNull() ?: continue
            withContext(Dispatchers.Default) {
                events.filter { it.verify() && trust.isTrusted(it.pubkey) }.forEach { store.store(it) }
            }
        }
    }

    private suspend fun pull(store: LocalEventStore, remote: RemoteEvents) {
        status = LibraryStatus.Loading
        val sync = SyncService(store, remote)
        val up = sync.publishPending()
        // The comments of the debates (DE-20) come with the contents, for the counts of the wall.
        var report = up + sync.pull(kinds = listOf(Article.KIND, EventKinds.TEXT_NOTE, org.politisationpopulairefrancaise.core.revendications.DemandDebate.KIND))
        // The public likes, relays and their withdrawals (D-132, NIP-18), counted on the device, and the published profiles.
        report += sync.pull(kinds = listOf(org.politisationpopulairefrancaise.core.social.FeedInteractions.REACTION, EventKinds.DELETION_REQUEST, org.politisationpopulairefrancaise.core.social.FeedInteractions.REPOST, EventKinds.METADATA))
        // The batches of followed authors never travel in the same pass as a publication of the user:
        // a server could otherwise tie them to its author. After a publication they wait for the next refresh.
        if (up.reachable && up.published == 0) report += pullFollowed(store, remote)
        (remote as? ProposalStatusSource)?.let { refreshProposalStates(it) }
        reload(store)
        status = if (report.reachable) LibraryStatus.Synced(report.pulled) else LibraryStatus.Unreachable
    }

    /**
     * Asks the server where the user's sent demands stand, at most [ProposalStatusSource.MAX_IDS]
     * ids per request. Only ids travel; the server knows them already. True when something changed.
     */
    private suspend fun refreshProposalStates(source: ProposalStatusSource): Boolean {
        val ids = myRevendications.filter { it.state != OwnDemandState.WAITING && !trust.isTrusted(it.article.author) }.map { it.article.event.id }
        if (ids.isEmpty()) return false
        var fresh = proposalStates
        for (batch in ids.chunked(ProposalStatusSource.MAX_IDS)) {
            when (val answer = source.proposalStatuses(batch)) {
                is ProposalStatuses.Unavailable -> break
                // Once published, a demand's id is public and the server no longer serves its report:
                // the one received while it waited is kept for its author.
                is ProposalStatuses.Known -> fresh = fresh + answer.states.filter { it.id in batch }.associate { state ->
                    val previous = fresh[state.id]?.report
                    state.id to if (state.report == null && previous != null) state.copy(report = previous) else state
                }
            }
        }
        val changed = fresh != proposalStates
        proposalStates = fresh
        return changed
    }

    private suspend fun loadFollowed() {
        val follows = follows ?: return
        followed = withContext(Dispatchers.Default) { follows.all().toSet() }
    }

    /**
     * Asks for the recent publications of every followed account, by batches of at most
     * [FOLLOW_BATCH] keys taken in random order: the server never receives the whole list in one
     * request, and the order says nothing about when each account was followed.
     */
    private suspend fun pullFollowed(store: LocalEventStore, remote: RemoteEvents): SyncReport {
        val keys = followed.toList()
        if (keys.isEmpty()) return SyncReport()
        return pullAuthors(store, remote, keys.shuffled(random))
    }

    /**
     * Fetches the recent notes of [authors] through the existing `author` parameter of the events
     * API, [FOLLOW_BATCH] keys per request. Only authentic events from the requested authors are
     * kept. The first unreachable batch stops the round; the rest waits for the next refresh.
     */
    private suspend fun pullAuthors(store: LocalEventStore, remote: RemoteEvents, authors: List<String>): SyncReport {
        var report = SyncReport()
        for (batch in authors.chunked(FOLLOW_BATCH)) {
            val wanted = batch.toSet()
            val filter = RemoteFilter(kinds = listOf(EventKinds.TEXT_NOTE), authors = batch, limit = FOLLOW_FETCH_LIMIT)
            when (val result = remote.fetch(filter)) {
                is FetchResult.Unavailable -> return report.copy(reachable = false)
                is FetchResult.Events -> {
                    val stored = withContext(Dispatchers.Default) {
                        result.events.count { it.pubkey in wanted && it.verify() && store.store(it) == LocalStoreOutcome.STORED }
                    }
                    report = report.copy(pulled = report.pulled + stored)
                }
            }
        }
        return report
    }

    private suspend fun reload(store: LocalEventStore) {
        val fresh = withContext(Dispatchers.Default) {
            val guides = store.byTag(listOf(Article.KIND), Article.TAG_TYPE, ArticleType.FICHE_PRATIQUE.tagValue, limit = 200)
                .filter { trust.isTrusted(it.pubkey) }
                .mapNotNull(Article::from)
                .sortedBy { it.title.lowercase() }
            val pendingIds = store.pending().map { it.id }.toSet()
            val key = accountKey
            val all = store.byTag(listOf(Article.KIND), Article.TAG_TYPE, ArticleType.REVENDICATION.tagValue, limit = 200)
                .mapNotNull(Article::from)
                .sortedWith(compareByDescending<Article> { it.updatedAt }.thenBy { it.title.lowercase() })
            val own = all.filter { it.author == key }.map { article -> ownDemandOf(article, pendingIds) }
            val publishedOwn = own.filter { it.state == OwnDemandState.PUBLISHED }.map { it.article.event.id }.toSet()
            // Someone else's demand reaches the device only from the server, which serves published demands
            // only; the user's own are shown on the wall once published.
            val demands = all.filter { it.author != key || it.event.id in publishedOwn }
            val notes = store.recent(kinds = listOf(EventKinds.TEXT_NOTE), limit = 1_000)
            // Comments answer a publication: they are shown under it, never as publications of the feed.
            val feed = org.politisationpopulairefrancaise.core.social.FeedInteractions
            val ownPosts = notes.filterNot(feed::isComment).take(100)
                .map { FeedPost(it, editorial = trust.isTrusted(it.pubkey), pending = it.id in pendingIds) }
            val deletions = store.recent(kinds = listOf(EventKinds.DELETION_REQUEST), limit = 5_000)
            val reposts = store.recent(kinds = listOf(feed.REPOST), limit = 5_000)
            val notesById = notes.associateBy { it.id }
            // A relay shows the publication it names, when the device holds it; a withdrawn relay is no longer shown.
            val relayed = repostItems(store, reposts, deletions, notesById, pendingIds).take(100)
            val posts = (ownPosts + relayed).sortedByDescending { it.shownAt }
            val comments = feed.comments(notes)
            val likers = feed.likers(store.recent(kinds = listOf(feed.REACTION), limit = 5_000), deletions)
            val reposters = feed.reposters(reposts, deletions)
            val profileEvents = store.recent(kinds = listOf(EventKinds.METADATA), limit = 5_000)
            val profiles = org.politisationpopulairefrancaise.core.social.SocialProfile.latest(profileEvents)
            val profileIds = profileEvents.sortedByDescending { it.createdAt }.distinctBy { it.pubkey }.associate { it.pubkey to it.id }
            val savedPosts = saved.mapNotNull { id -> (notesById[id] ?: store.find(id))?.takeIf { it.kind == EventKinds.TEXT_NOTE } }
                .map { FeedPost(it, editorial = trust.isTrusted(it.pubkey), pending = it.id in pendingIds) }
            // "Voir" shows only what the editorial team signed: no one else can publish a fact about a person.
            val voirBlocks = VoirCatalog.TYPES.flatMap { type -> store.byTag(listOf(Article.KIND), Article.TAG_TYPE, type.tagValue, limit = VOIR_LIMIT) }
                .filter { trust.isTrusted(it.pubkey) }
                .mapNotNull(Article::from)
            // The same for "Décider": no one but the editorial team can relay a petition or record an answer to the pact.
            val deciderBlocks = DeciderCatalog.TYPES.flatMap { type -> store.byTag(listOf(Article.KIND), Article.TAG_TYPE, type.tagValue, limit = VOIR_LIMIT) }
                .filter { trust.isTrusted(it.pubkey) }
                .mapNotNull(Article::from)
            // The deliberations: opened by the team only; propositions and amendments reach the device from the
            // server, which serves a citizen's contribution only after the review of a person.
            val deliberationEvents = org.politisationpopulairefrancaise.core.decider.DeliberationBoard.TYPES.flatMap { type -> store.byTag(listOf(Article.KIND), Article.TAG_TYPE, type, limit = VOIR_LIMIT) }
            val deliberations = org.politisationpopulairefrancaise.core.decider.DeliberationBoard.from(deliberationEvents.filter { it.verify() }) { trust.isTrusted(it) }
            val debate = org.politisationpopulairefrancaise.core.revendications.DemandDebate
            val debateCounts = store.recent(kinds = listOf(debate.KIND), limit = 5_000).mapNotNull(debate::parse)
                .distinctBy { it.id }.groupingBy { it.demand.toString() }.eachCount()
            Reloaded(guides, demands, own, posts, VoirCatalog.from(voirBlocks), DeciderCatalog.from(deciderBlocks), deliberations, debateCounts, comments, likers, reposters, profiles, savedPosts, profileIds)
        }
        val freshGuides = fresh.guides
        val freshDemands = fresh.demands to fresh.own
        guides = freshGuides
        revendications = freshDemands.first
        myRevendications = freshDemands.second
        posts = fresh.posts
        voir = fresh.voir
        decider = fresh.decider
        deliberations = fresh.deliberations
        debateCounts = fresh.debateCounts
        comments = fresh.comments
        likers = fresh.likers
        reposters = fresh.reposters
        profiles = fresh.profiles
        profileIds = fresh.profileIds
        savedPosts = fresh.savedPosts
        val key = accountKey ?: likeKey
        liked = if (key == null) localLikes else fresh.likers.filterValues { key in it }.keys + localLikes
        selected = selected?.let { current -> freshGuides.firstOrNull { it.address == current.address } }
        selectedRevendication = selectedRevendication?.let { current ->
            freshDemands.first.firstOrNull { it.address == current.address } ?: freshDemands.second.firstOrNull { it.article.address == current.address }?.article
        }
    }

    /** The relays still standing, each shown as the publication it names (when the device holds it), newest first. */
    private fun repostItems(
        store: LocalEventStore,
        reposts: List<SignedEvent>,
        deletions: List<SignedEvent>,
        notesById: Map<String, SignedEvent>,
        pendingIds: Set<String>,
    ): List<FeedPost> {
        val feed = org.politisationpopulairefrancaise.core.social.FeedInteractions
        return feed.activeReposts(reposts, deletions).mapNotNull { repost ->
            val id = feed.repostedPost(repost) ?: return@mapNotNull null
            val original = (notesById[id] ?: store.find(id))?.takeIf { it.kind == EventKinds.TEXT_NOTE && !feed.isComment(it) } ?: return@mapNotNull null
            FeedPost(original, editorial = trust.isTrusted(original.pubkey), pending = repost.id in pendingIds, repostedBy = repost.pubkey, repostId = repost.id, shownAt = repost.createdAt)
        }
    }

    private fun ownDemandOf(article: Article, pendingIds: Set<String>): OwnDemand {
        val known = proposalStates[article.event.id]
        return when {
            article.event.id in pendingIds -> OwnDemand(article, OwnDemandState.WAITING)
            // A member of the editorial team publishes directly.
            trust.isTrusted(article.author) -> OwnDemand(article, OwnDemandState.PUBLISHED)
            known?.status == ProposalStatus.APPROVED -> OwnDemand(article, OwnDemandState.PUBLISHED, report = known.report)
            known?.status == ProposalStatus.REJECTED -> OwnDemand(article, OwnDemandState.NOT_PUBLISHED, reason = known.reason, report = known.report)
            else -> OwnDemand(article, OwnDemandState.IN_REVIEW, report = known?.report)
        }
    }

    companion object {
        /** At most this many followed keys per request to the server. */
        const val FOLLOW_BATCH: Int = 20

        /** Recent notes asked for per batch of followed authors. */
        const val FOLLOW_FETCH_LIMIT: Int = 100

        /** At most this many blocks of each "Voir" type are read from the local copy. */
        const val VOIR_LIMIT: Int = 1_000

        private val BUNDLED_FILES = listOf(
            "files/contents/fiches.json",
            "files/contents/parcours.json",
            "files/contents/comprendre.json",
            // The glossary (D-048); absent or empty until its entries are written: nothing is then spotted.
            "files/contents/glossaire.json",
            "files/contents/revendications.json",
            "files/contents/fil.json",
            "files/contents/voir.json",
            "files/contents/decider.json",
        )
        private val json = Json { ignoreUnknownKeys = true }
    }
}

/** What one reload of the local copy produces. */
private class Reloaded(
    val guides: List<Article>,
    val demands: List<Article>,
    val own: List<OwnDemand>,
    val posts: List<FeedPost>,
    val voir: VoirCatalog,
    val decider: DeciderCatalog,
    val deliberations: List<org.politisationpopulairefrancaise.core.decider.DeliberationBoard> = emptyList(),
    val debateCounts: Map<String, Int> = emptyMap(),
    val comments: Map<String, List<SignedEvent>> = emptyMap(),
    val likers: Map<String, Set<String>> = emptyMap(),
    val reposters: Map<String, Set<String>> = emptyMap(),
    val profiles: Map<String, org.politisationpopulairefrancaise.core.social.SocialProfile> = emptyMap(),
    val savedPosts: List<FeedPost> = emptyList(),
    val profileIds: Map<String, String> = emptyMap(),
)

@Composable
fun rememberContentLibrary(dependencies: AppDependencies): ContentLibrary {
    val scope = rememberCoroutineScope()
    return remember(dependencies) {
        ContentLibrary(dependencies.contentStore, dependencies.editorialTrust, dependencies.remote, scope, follows = dependencies.followStore, saves = dependencies.savedPostStore).also { it.start() }
    }
}
