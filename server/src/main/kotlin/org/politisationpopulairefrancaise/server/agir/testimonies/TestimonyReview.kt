package org.politisationpopulairefrancaise.server.agir.testimonies

import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.contentLength
import io.ktor.server.request.httpMethod
import io.ktor.server.request.receiveChannel
import io.ktor.server.request.uri
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.utils.io.readRemaining
import kotlinx.io.readByteArray
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.a
import kotlinx.html.button
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.id
import kotlinx.html.li
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.strong
import org.politisationpopulairefrancaise.core.publication.HeldStatus
import org.politisationpopulairefrancaise.core.team.TeamPendingTestimony
import org.politisationpopulairefrancaise.core.team.TeamTestimonyApi
import org.politisationpopulairefrancaise.core.team.TeamTestimonyApproval
import org.politisationpopulairefrancaise.core.team.TeamTestimonyDecision
import org.politisationpopulairefrancaise.core.team.TeamTestimonyRejection
import org.politisationpopulairefrancaise.core.urne.Nip98
import org.politisationpopulairefrancaise.core.urne.Nip98ReplayGuard
import org.politisationpopulairefrancaise.server.api.ApiError
import org.politisationpopulairefrancaise.server.backoffice.BackOfficeSection
import org.politisationpopulairefrancaise.server.backoffice.Notice
import org.politisationpopulairefrancaise.server.backoffice.Permissions
import org.politisationpopulairefrancaise.server.backoffice.SectionContext
import org.politisationpopulairefrancaise.server.backoffice.SectionRoutes
import org.politisationpopulairefrancaise.server.backoffice.TeamActor
import org.politisationpopulairefrancaise.server.backoffice.TeamAppLinkSection
import org.politisationpopulairefrancaise.server.backoffice.TeamAppLinks
import org.politisationpopulairefrancaise.server.backoffice.dateTime
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.server.relay.RateLimiter
import java.time.Clock
import java.time.Instant
import java.util.UUID

/**
 * The review sessions of the testimonies (M5; docs/integration/agir-temoignages.md, section 11): a moderator opens
 * one in the back-office, with a passkey verified less than five minutes before, for the application linked to their
 * account (D-258); for [DURATION_SECONDS], that application may fetch the encrypted testimonies and send decisions.
 * In memory only: a restart closes every session (the moderator opens another one). One session per account.
 */
class TestimonyReviewSessions(private val clock: Clock) {
    data class Session(val accountId: UUID, val appPubkey: String, val expiresAt: Instant)

    private val sessions = HashMap<UUID, Session>()

    @Synchronized
    fun open(accountId: UUID, appPubkey: String): Session {
        val session = Session(accountId, appPubkey, clock.instant().plusSeconds(DURATION_SECONDS))
        sessions[accountId] = session
        return session
    }

    @Synchronized
    fun close(accountId: UUID): Boolean = sessions.remove(accountId) != null

    /** The open session of [accountId], if it has not expired. */
    @Synchronized
    fun of(accountId: UUID): Session? {
        val now = clock.instant()
        sessions.values.removeIf { !it.expiresAt.isAfter(now) }
        return sessions[accountId]
    }

    /** The open session whose application key is [appPubkey], if any. */
    @Synchronized
    fun byKey(appPubkey: String): Session? {
        val now = clock.instant()
        sessions.values.removeIf { !it.expiresAt.isAfter(now) }
        return sessions.values.firstOrNull { it.appPubkey == appPubkey }
    }

    companion object {
        const val DURATION_SECONDS: Long = 2 * 3600
    }
}

/**
 * « Relire dans l'application »: the page of the back-office where a moderator opens or closes their review session.
 * Opening is a sensitive action (passkey verified less than five minutes before). The journal keeps the account,
 * never the key of the application.
 */
class TestimonyReviewSection(private val links: TeamAppLinks, private val sessions: TestimonyReviewSessions) : BackOfficeSection {
    override val id: String = ID
    override val title: String = TestimonyReviewTexts.TITLE
    override val permission: String = Permissions.queueDecide(TestimonyQueue.ID)

    override fun routes(routes: SectionRoutes) {
        routes.get("") { page(notice = null) }
        routes.post("ouvrir") { _ ->
            if (!requireFresh()) return@post
            val link = links.of(actor.accountId)
            if (link == null) {
                page(Notice(TestimonyReviewTexts.NO_APP, error = true))
                return@post
            }
            sessions.open(actor.accountId, link.appPubkey)
            audit("session_opened", actor.accountId.toString(), details = mapOf("hours" to (TestimonyReviewSessions.DURATION_SECONDS / 3600).toString()))
            page(Notice(TestimonyReviewTexts.OPENED))
        }
        routes.post("fermer") { _ ->
            if (sessions.close(actor.accountId)) audit("session_closed", actor.accountId.toString())
            page(Notice(TestimonyReviewTexts.CLOSED))
        }
    }

    private suspend fun SectionContext.page(notice: Notice?) {
        val link = links.of(actor.accountId)
        val session = sessions.of(actor.accountId)?.takeIf { it.appPubkey == link?.appPubkey }
        respondPage(title, notice) {
            h1 { +title }
            p { +TestimonyReviewTexts.INTRO }
            section {
                attributes["aria-labelledby"] = "bo-review-steps"
                h2 { id = "bo-review-steps"; +TestimonyReviewTexts.STEPS_TITLE }
                ol {
                    li {
                        +TestimonyReviewTexts.STEP_1
                        +" "
                        a(href = "/equipe/sections/${TeamAppLinkSection.ID}") { +TestimonyReviewTexts.STEP_1_LINK }
                    }
                    li { +TestimonyReviewTexts.STEP_2 }
                    li { +TestimonyReviewTexts.STEP_3 }
                    li { +TestimonyReviewTexts.STEP_4 }
                }
            }
            section {
                attributes["aria-labelledby"] = "bo-review-session"
                h2 { id = "bo-review-session"; +TestimonyReviewTexts.SESSION_TITLE }
                when {
                    link == null -> p { +TestimonyReviewTexts.NO_APP }
                    session != null -> {
                        p {
                            strong { +TestimonyReviewTexts.SESSION_OPEN }
                            +" "
                            dateTime(session.expiresAt)
                        }
                        form(action = path("fermer"), method = FormMethod.post) {
                            csrfInput(this)
                            button(type = ButtonType.submit, classes = "bo-button-secondary") { +TestimonyReviewTexts.CLOSE_BUTTON }
                        }
                    }
                    else -> {
                        p { +TestimonyReviewTexts.SESSION_NONE }
                        form(action = path("ouvrir"), method = FormMethod.post) {
                            csrfInput(this)
                            button(type = ButtonType.submit, classes = "bo-button") { +TestimonyReviewTexts.OPEN_BUTTON }
                        }
                    }
                }
                p(classes = "bo-hint") { +TestimonyReviewTexts.KEY_WARNING }
            }
        }
    }

    companion object {
        const val ID: String = "agir.temoignages"
    }
}

/** The French texts of the review session (kept apart from the back-office texts). */
object TestimonyReviewTexts {
    const val TITLE: String = "Relire les témoignages"
    const val INTRO: String =
        "Les témoignages sont chiffrés sur le téléphone des témoins pour la clé de l’équipe de modération : le serveur ne peut pas les lire. " +
            "On les lit, on les anonymise et on les publie dans l’application de l’équipe, qui les déchiffre sur votre appareil."
    const val STEPS_TITLE: String = "Comment faire"
    const val STEP_1: String = "Reliez une fois votre application à votre compte de l’équipe :"
    const val STEP_1_LINK: String = "Mon application"
    const val STEP_2: String = "Ouvrez ci-dessous une séance de relecture. Elle dure deux heures et ne vaut que pour l’application reliée."
    const val STEP_3: String = "Dans l’application, ouvrez « Mon espace », « Équipe PPF », puis « Relire les témoignages », et saisissez la clé de modération (elle reste sur votre appareil, le temps de la séance)."
    const val STEP_4: String = "Pour chaque témoignage : lisez, retirez du texte ce qui permettrait d’identifier quelqu’un, gardez ou retirez la photo, puis publiez, ou refusez avec un motif qui sera montré au témoin."
    const val SESSION_TITLE: String = "Ma séance de relecture"
    const val SESSION_NONE: String = "Aucune séance ouverte."
    const val SESSION_OPEN: String = "Séance ouverte jusqu’au"
    const val OPEN_BUTTON: String = "Ouvrir une séance de deux heures"
    const val CLOSE_BUTTON: String = "Fermer la séance maintenant"
    const val NO_APP: String = "Aucune application n’est reliée à votre compte : reliez-la d’abord dans « Mon application »."
    const val OPENED: String = "Séance ouverte pour deux heures. Vous pouvez relire dans l’application."
    const val CLOSED: String = "Séance fermée."
    const val KEY_WARNING: String =
        "La clé de modération ne doit jamais être saisie ailleurs que dans l’application de l’équipe, ni envoyée par message. Chaque témoignage ouvert et chaque décision sont inscrits au journal."
}

/** Writes one line of the journal for an action of the review (the base writes it; the route has no session of the back-office). */
fun interface TestimonyReviewJournal {
    fun record(actor: TeamActor, action: String, target: String?, reason: String?, details: Map<String, String>)
}

/**
 * The review API of the moderation team's application, on the public port (contract in [TeamTestimonyApi]):
 *
 * - `GET /api/v1/team/testimonies`: the pending testimonies, envelopes and names of their encrypted files;
 * - `GET /api/v1/team/testimonies/files/{sha256}`: one encrypted file of a pending testimony;
 * - `POST /api/v1/team/testimonies/{id}/approve`: publishes the public version, signed by an editorial key;
 * - `POST /api/v1/team/testimonies/{id}/reject`: refuses with a reason shown to the witness.
 *
 * Every request is signed (NIP-98) by a key that has an open review session ([TestimonyReviewSessions]), is still
 * the application linked to that account, whose account is active and holds the permission of the queue. Anything
 * else answers `403 no_review_session` (the same answer whatever failed). Every listing, file and decision is in the
 * journal. `503 testimonies_unavailable` when the testimonies or the back-office are off.
 */
fun Route.teamTestimonyApi(
    space: TestimonySpace?,
    sessions: TestimonyReviewSessions?,
    links: TeamAppLinks?,
    actorOf: (UUID) -> TeamActor?,
    journal: TestimonyReviewJournal,
    publicUrl: String?,
    clock: Clock = Clock.systemUTC(),
) {
    val replay = Nip98ReplayGuard()
    val perKey = RateLimiter(REVIEW_REQUESTS_PER_MINUTE)
    val json = TeamTestimonyApi.json
    val permission = Permissions.queueDecide(TestimonyQueue.ID)

    suspend fun RoutingCall.unavailable() =
        respond(HttpStatusCode.ServiceUnavailable, ApiError("testimonies_unavailable", "The review of testimonies is not open on this server."))

    suspend fun RoutingCall.noSession() =
        respond(HttpStatusCode.Forbidden, ApiError(TeamTestimonyApi.NO_REVIEW_SESSION, "Open a review session in the back-office first."))

    /** The member behind this request, or null after answering. */
    suspend fun RoutingCall.reviewer(body: ByteArray?): TeamActor? {
        if (sessions == null || links == null) return null.also { unavailable() }
        val now = clock.instant().epochSecond
        val path = request.uri
        val matches: (String) -> Boolean = { u -> publicUrl?.let { u == it + path } ?: (u.substringAfter("://").substringAfter('/', "").let { "/$it" } == path) }
        var session: TestimonyReviewSessions.Session? = null
        val result = Nip98.verify(
            request.headers[HttpHeaders.Authorization], matches, request.httpMethod.value, body, now,
            acceptsSigner = { key -> sessions.byKey(key)?.also { session = it } != null },
        )
        when (result) {
            is Nip98.Result.Invalid -> {
                if (result.reason == Nip98.UNKNOWN_SIGNER) noSession() else respond(HttpStatusCode.Unauthorized, ApiError(result.reason, "The NIP-98 authorization is missing or invalid."))
                return null
            }
            is Nip98.Result.Valid -> {
                if (!synchronized(replay) { replay.firstUse(result.eventId, now) }) {
                    respond(HttpStatusCode.Unauthorized, ApiError("replayed_authorization", "This authorization was already used."))
                    return null
                }
                val budget = perKey.tryAcquire(result.pubkey)
                if (budget is RateLimiter.Outcome.Limited) {
                    response.header(HttpHeaders.RetryAfter, budget.retryAfterSeconds.toString())
                    respond(HttpStatusCode.TooManyRequests, ApiError("rate_limited", "Too many requests; try again later."))
                    return null
                }
                val open = session ?: return null.also { noSession() }
                val actor = withContext(Dispatchers.IO) {
                    // The link may have moved or the account been cut since the session was opened: both end it.
                    val stillLinked = links.of(open.accountId)?.appPubkey == result.pubkey
                    if (stillLinked) actorOf(open.accountId)?.takeIf { it.has(permission) } else null
                }
                if (actor == null) {
                    sessions.close(open.accountId)
                    noSession()
                    return null
                }
                response.header(HttpHeaders.CacheControl, "no-store")
                return actor
            }
        }
    }

    /** Before reading a body (up to [TeamTestimonyApi.MAX_APPROVAL_BYTES]): the signing key must have a session open. */
    @OptIn(ExperimentalEncodingApi::class)
    fun RoutingCall.mayHaveSession(): Boolean {
        val header = request.headers[HttpHeaders.Authorization]?.takeIf { it.startsWith("${Nip98.SCHEME} ") && it.length <= Nip98.MAX_HEADER_LENGTH } ?: return false
        val key = runCatching { SignedEvent.fromJson(Base64.Default.decode(header.removePrefix("${Nip98.SCHEME} ").trim()).decodeToString()).pubkey }.getOrNull() ?: return false
        return sessions?.byKey(key) != null
    }

    suspend fun RoutingCall.readBody(): ByteArray? {
        val declared = request.contentLength()
        if (declared != null && declared > TeamTestimonyApi.MAX_APPROVAL_BYTES) return null
        val bytes = receiveChannel().readRemaining(TeamTestimonyApi.MAX_APPROVAL_BYTES + 1).readByteArray()
        return bytes.takeIf { it.size <= TeamTestimonyApi.MAX_APPROVAL_BYTES }
    }

    suspend fun RoutingCall.tooLarge() = respond(HttpStatusCode.PayloadTooLarge, ApiError("too_large", "The body is too large."))

    suspend fun RoutingCall.decided(id: String, result: DecisionResult, actor: TeamActor, action: String, reason: String?, details: Map<String, String> = emptyMap()) {
        val outcome = when (result) {
            is DecisionResult.Approved -> "approved"
            DecisionResult.Rejected -> "rejected"
            DecisionResult.NotFound -> "not_found"
            DecisionResult.AlreadyDecided -> "already_decided"
            is DecisionResult.Refused -> "refused"
        }
        withContext(Dispatchers.IO) { journal.record(actor, action, id, reason, mapOf("outcome" to outcome) + details) }
        when (result) {
            is DecisionResult.Approved -> respond(TeamTestimonyDecision(id, "approved", result.publishedId))
            DecisionResult.Rejected -> respond(TeamTestimonyDecision(id, "rejected"))
            DecisionResult.NotFound -> respond(HttpStatusCode.NotFound, ApiError("not_found", "No such testimony (decided, erased or unknown)."))
            DecisionResult.AlreadyDecided -> respond(HttpStatusCode.Conflict, ApiError("already_decided", "This testimony was already decided."))
            is DecisionResult.Refused -> respond(HttpStatusCode.BadRequest, ApiError("refused", result.reason))
        }
    }

    get(TeamTestimonyApi.PATH) {
        space ?: return@get call.unavailable()
        val actor = call.reviewer(null) ?: return@get
        val pending = withContext(Dispatchers.IO) { space.pending() }
        withContext(Dispatchers.IO) { journal.record(actor, "listed", null, null, mapOf("count" to pending.size.toString())) }
        call.respond(pending.map { TeamPendingTestimony(it.id, it.receivedAt, it.envelope, it.files, it.evidenceId != null) })
    }

    get("${TeamTestimonyApi.PATH}/files/{sha256}") {
        space ?: return@get call.unavailable()
        val actor = call.reviewer(null) ?: return@get
        val id = call.parameters["sha256"].orEmpty()
        val notFound = suspend { call.respond(HttpStatusCode.NotFound, ApiError("not_found", "No encrypted file of a pending testimony with this name.")) }
        if (!MediaDigest.isHex(id)) return@get notFound()
        val owner = withContext(Dispatchers.IO) { space.pending().firstOrNull { id in it.files } } ?: return@get notFound()
        val bytes = withContext(Dispatchers.IO) { space.encryptedFile(id) } ?: return@get notFound()
        withContext(Dispatchers.IO) { journal.record(actor, "file_read", owner.id, null, emptyMap()) }
        call.respondBytes(bytes, ContentType.Application.OctetStream)
    }

    post("${TeamTestimonyApi.PATH}/{id}/approve") {
        space ?: return@post call.unavailable()
        if (sessions == null || links == null) return@post call.unavailable()
        if (!call.mayHaveSession()) return@post call.noSession()
        val body = call.readBody() ?: return@post call.tooLarge()
        val actor = call.reviewer(body) ?: return@post
        val id = call.parameters["id"].orEmpty()
        if (!MediaDigest.isHex(id)) return@post call.respond(HttpStatusCode.NotFound, ApiError("not_found", "No such testimony."))
        val approval = runCatching { json.decodeFromString(TeamTestimonyApproval.serializer(), body.decodeToString()) }.getOrNull()
        val photos = approval?.photoBytes()
        if (approval == null || photos == null || photos.size > TestimonySpace.MAX_FILES) {
            return@post call.respond(HttpStatusCode.BadRequest, ApiError("malformed", "The body is not an approval."))
        }
        val result = withContext(Dispatchers.IO) { space.approve(id, approval.published, photos) }
        // Counts only: how many photos and how many zones the moderator blurred, never what they hid.
        val counts = mapOf("photos" to photos.size.toString(), "blurred_zones" to approval.blurredZones.coerceIn(0, 999).toString())
        call.decided(id, result, actor, "approve", null, counts)
    }

    post("${TeamTestimonyApi.PATH}/{id}/reject") {
        space ?: return@post call.unavailable()
        if (sessions == null || links == null) return@post call.unavailable()
        if (!call.mayHaveSession()) return@post call.noSession()
        val body = call.readBody() ?: return@post call.tooLarge()
        val actor = call.reviewer(body) ?: return@post
        val id = call.parameters["id"].orEmpty()
        if (!MediaDigest.isHex(id)) return@post call.respond(HttpStatusCode.NotFound, ApiError("not_found", "No such testimony."))
        val reason = runCatching { json.decodeFromString(TeamTestimonyRejection.serializer(), body.decodeToString()).reason.trim() }.getOrNull()
        if (reason.isNullOrEmpty() || reason.length > TestimonySpace.MAX_REASON_LENGTH) {
            return@post call.respond(HttpStatusCode.BadRequest, ApiError("reason_required", "A reason of 1 to ${TestimonySpace.MAX_REASON_LENGTH} characters is needed."))
        }
        val current = withContext(Dispatchers.IO) { space.find(id) }
        val result = if (current == null) DecisionResult.NotFound else if (current.status != HeldStatus.PENDING) DecisionResult.AlreadyDecided else withContext(Dispatchers.IO) { space.reject(id, reason) }
        call.decided(id, result, actor, "reject", reason)
    }
}

private const val REVIEW_REQUESTS_PER_MINUTE: Int = 120
