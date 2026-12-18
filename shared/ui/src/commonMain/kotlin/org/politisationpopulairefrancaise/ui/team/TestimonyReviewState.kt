package org.politisationpopulairefrancaise.ui.team

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.politisationpopulairefrancaise.core.agir.testimonies.OpenedTestimony
import org.politisationpopulairefrancaise.core.agir.testimonies.PublishedTestimony
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyReader
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyRecipients
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.identity.RecoveryPhrase
import org.politisationpopulairefrancaise.core.messaging.LocalMessagingSigner
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.team.TeamPendingTestimony
import org.politisationpopulairefrancaise.core.team.TeamReviewAnswer
import org.politisationpopulairefrancaise.core.team.TeamTestimonyApproval
import org.politisationpopulairefrancaise.core.team.TeamTestimonyRemote

/** Why the moderation key was not accepted. */
enum class KeyProblem { UNREADABLE, NOT_MODERATION }

/** Where the list of the review stands. */
enum class ReviewStatus { IDLE, LOADING, READY, NO_SESSION, UNREACHABLE }

/** Outcome of the last decision, shown under the testimony. */
enum class DecisionMessage { PUBLISHED, REJECTED, NO_SESSION, UNREACHABLE, REFUSED, ALREADY_DECIDED, TITLE_NEEDED, TEXT_NEEDED, REASON_NEEDED }

/** One testimony of the review, opened on the device (or not, when its envelope cannot be read with this key). */
class ReviewItem(val pending: TeamPendingTestimony, val opened: OpenedTestimony?) {
    val id: String get() = pending.id
}

/**
 * The review of testimonies by a moderator (M5, AG-07), on their own device: the moderation key is typed for the
 * session (twelve words or `nsec`) and kept in memory only, never written, never sent; the envelopes and files come
 * from the server ([TeamTestimonyRemote]), are opened here, and the decision goes back: a refusal with its reason,
 * or the public version signed by the application's account (an editorial key) with the photos kept.
 */
class TestimonyReviewState(
    private val remote: TeamTestimonyRemote?,
    private val recipients: TestimonyRecipients = TestimonyRecipients.EXAMPLE,
    private val io: CoroutineDispatcher = Dispatchers.Default,
) {
    private var keys: IdentityKeys? = null
    private var moderation: LocalMessagingSigner? = null

    var unlocked: Boolean by mutableStateOf(false)
        private set
    var keyProblem: KeyProblem? by mutableStateOf(null)
        private set
    var status: ReviewStatus by mutableStateOf(ReviewStatus.IDLE)
        private set
    var items: List<ReviewItem> by mutableStateOf(emptyList())
        private set
    var selected: ReviewItem? by mutableStateOf(null)
        private set

    /** The photos of [selected], decrypted on the device; null while loading. */
    var photos: List<ByteArray>? by mutableStateOf(null)
        private set

    /** The public version being prepared. */
    var title: String by mutableStateOf("")
    var text: String by mutableStateOf("")
    var keepPhotos: Boolean by mutableStateOf(true)
    var reason: String by mutableStateOf("")
    var busy: Boolean by mutableStateOf(false)
        private set
    var message: DecisionMessage? by mutableStateOf(null)
        private set

    val available: Boolean get() = remote != null

    /** Whether the key typed is the example one (development): its secret is public. */
    val isExampleKey: Boolean get() = recipients.isExample

    /** Reads the moderation key from twelve words or an `nsec`; true when it is the one testimonies are encrypted for. */
    fun unlock(typed: String): Boolean {
        val candidate = runCatching {
            val text = typed.trim()
            if (text.startsWith("nsec1")) IdentityKeys.fromNsec(text) else RecoveryPhrase.parse(text).deriveKeys()
        }.getOrNull()
        if (candidate == null) {
            keyProblem = KeyProblem.UNREADABLE
            return false
        }
        if (candidate.publicKey != recipients.moderation) {
            candidate.destroy()
            keyProblem = KeyProblem.NOT_MODERATION
            return false
        }
        lock()
        keys = candidate
        moderation = LocalMessagingSigner(candidate)
        keyProblem = null
        unlocked = true
        return true
    }

    /** Forgets the key and everything opened with it. */
    fun lock() {
        keys?.destroy()
        keys = null
        moderation = null
        unlocked = false
        items = emptyList()
        close()
        status = ReviewStatus.IDLE
    }

    suspend fun load(account: EventSigner) {
        val signer = moderation ?: return
        val server = remote ?: return
        status = ReviewStatus.LOADING
        when (val answer = server.pending(account)) {
            is TeamReviewAnswer.Ok -> {
                items = withContext(io) {
                    answer.value.map { pending -> ReviewItem(pending, runCatching { TestimonyReader.open(pending.envelope, signer) }.getOrNull()) }
                }
                selected = selected?.let { current -> items.firstOrNull { it.id == current.id } }
                status = ReviewStatus.READY
            }
            TeamReviewAnswer.NoSession -> status = ReviewStatus.NO_SESSION
            else -> status = ReviewStatus.UNREACHABLE
        }
    }

    suspend fun open(account: EventSigner, item: ReviewItem) {
        selected = item
        message = null
        reason = ""
        keepPhotos = true
        val opened = item.opened
        text = opened?.text.orEmpty()
        title = ""
        photos = null
        if (opened == null) {
            photos = emptyList()
            return
        }
        val server = remote ?: return
        val decrypted = mutableListOf<ByteArray>()
        for (media in opened.media) {
            when (val file = server.file(account, media.fileId)) {
                is TeamReviewAnswer.Ok -> runCatching { withContext(io) { TestimonyReader.decrypt(file.value, media) } }.getOrNull()?.let(decrypted::add)
                TeamReviewAnswer.NoSession -> status = ReviewStatus.NO_SESSION
                else -> Unit
            }
        }
        if (selected?.id == item.id) photos = decrypted
    }

    fun close() {
        selected = null
        photos = null
        title = ""
        text = ""
        reason = ""
        message = null
    }

    /** Publishes the public version: [title] and [text] as edited, the photos if kept, the facts as the witness gave them. */
    suspend fun publish(account: EventSigner) {
        val item = selected ?: return
        val opened = item.opened ?: return
        val server = remote ?: return
        if (title.isBlank()) return run { message = DecisionMessage.TITLE_NEEDED }
        if (text.isBlank()) return run { message = DecisionMessage.TEXT_NEEDED }
        val kept = if (keepPhotos) photos.orEmpty() else emptyList()
        busy = true
        try {
            val photoList = kept.map { bytes ->
                val media = opened.media.firstOrNull()
                PublishedTestimony.Photo(bytes, media?.width, media?.height)
            }
            val unsigned = PublishedTestimony.unsigned(
                editor = account.publicKey,
                title = title.trim(),
                text = text.trim(),
                factDate = opened.factDate,
                factTime = opened.factTime,
                place = opened.place,
                callAddress = opened.callAddress,
                photos = photoList,
            )
            val published = account.sign(unsigned)
            decided(item, server.approve(account, item.id, TeamTestimonyApproval.of(published, kept)), DecisionMessage.PUBLISHED)
        } finally {
            busy = false
        }
    }

    /** Refuses with [reason], which the witness will read in « Mes témoignages ». */
    suspend fun reject(account: EventSigner) {
        val item = selected ?: return
        val server = remote ?: return
        if (reason.isBlank()) return run { message = DecisionMessage.REASON_NEEDED }
        busy = true
        try {
            decided(item, server.reject(account, item.id, reason.trim()), DecisionMessage.REJECTED)
        } finally {
            busy = false
        }
    }

    private fun decided(item: ReviewItem, answer: TeamReviewAnswer<*>, success: DecisionMessage) {
        message = when (answer) {
            is TeamReviewAnswer.Ok -> success
            TeamReviewAnswer.NoSession -> DecisionMessage.NO_SESSION
            TeamReviewAnswer.Unreachable -> DecisionMessage.UNREACHABLE
            is TeamReviewAnswer.Refused -> if (answer.code == "already_decided") DecisionMessage.ALREADY_DECIDED else DecisionMessage.REFUSED
        }
        if (answer is TeamReviewAnswer.Ok || (answer as? TeamReviewAnswer.Refused)?.code == "already_decided") {
            items = items.filterNot { it.id == item.id }
            val kept = message
            close()
            message = kept
        }
    }
}
