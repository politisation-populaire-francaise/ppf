package org.politisationpopulairefrancaise.core.team

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.publication.ServerPublicationPort
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.urne.Nip98
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * The review of testimonies by the moderation team in its own application (M5, AG-07; docs/integration/agir-temoignages.md,
 * section 11). The server cannot read a testimony: the application of a moderator fetches the envelopes and the
 * encrypted files, opens them on the device with the moderation key (never sent anywhere), and sends back either a
 * refusal with its reason, or the public version it signed (an editorial key) with the photos to publish.
 *
 * Every request is signed (NIP-98) by the application's account. The server accepts it only from the application
 * linked to an active member (D-258) holding `queue.agir.testimonies.decide`, during a review session that the member
 * opened in the back-office with their passkey (two hours at most).
 */
object TeamTestimonyApi {
    const val PATH: String = "/api/v1/team/testimonies"

    fun filePath(id: String): String = "$PATH/files/$id"

    fun approvePath(id: String): String = "$PATH/$id/approve"

    fun rejectPath(id: String): String = "$PATH/$id/reject"

    /** Body of an approval: photos are published files, cleaned on the device, a few megabytes each at most. */
    const val MAX_APPROVAL_BYTES: Long = 24L * 1024 * 1024

    const val MAX_REASON_LENGTH: Int = 1000

    /** Refusals of the server, in its own words: no session open (or expired), and the rest. */
    const val NO_REVIEW_SESSION: String = "no_review_session"

    val json: Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
    }
}

/** A testimony waiting for review, as the team receives it: still unreadable, the device opens it. */
@Serializable
data class TeamPendingTestimony(
    val id: String,
    @SerialName("received_at") val receivedAt: Long,
    val envelope: SignedEvent,
    val files: List<String>,
    @SerialName("original_given") val originalGiven: Boolean,
)

/** `POST …/{id}/approve`: the public version signed by an editorial key, and the photos it names (base64). */
@Serializable
data class TeamTestimonyApproval(
    val published: SignedEvent,
    val photos: List<String> = emptyList(),
    /** How many zones the moderator blurred in the photos (for the audit journal: a count, never what they hid). */
    @SerialName("blurred_zones") val blurredZones: Int = 0,
) {
    companion object {
        @OptIn(ExperimentalEncodingApi::class)
        fun of(published: SignedEvent, photos: List<ByteArray>, blurredZones: Int = 0): TeamTestimonyApproval =
            TeamTestimonyApproval(published, photos.map { Base64.Default.encode(it) }, blurredZones)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun photoBytes(): List<ByteArray>? = runCatching { photos.map { Base64.Default.decode(it) } }.getOrNull()
}

/** `POST …/{id}/reject`. */
@Serializable
data class TeamTestimonyRejection(val reason: String)

/** The answer to a decision: `approved` (with the id of the published content) or `rejected`. */
@Serializable
data class TeamTestimonyDecision(val id: String, val status: String, @SerialName("published_id") val publishedId: String? = null)

/** What the server answered to a request of the review. */
sealed interface TeamReviewAnswer<out T> {
    data class Ok<T>(val value: T) : TeamReviewAnswer<T>

    /** No review session is open for this application (or it expired): open one in the back-office. */
    data object NoSession : TeamReviewAnswer<Nothing>

    /** The server refused, with its stable [code] (`not_found`, `already_decided`, `refused`, …) and its [message]. */
    data class Refused(val code: String, val message: String?) : TeamReviewAnswer<Nothing>

    data object Unreachable : TeamReviewAnswer<Nothing>
}

/** The requests of the review; behind an interface for the tests of the screens. */
interface TeamTestimonyRemote {
    suspend fun pending(signer: EventSigner): TeamReviewAnswer<List<TeamPendingTestimony>>

    suspend fun file(signer: EventSigner, id: String): TeamReviewAnswer<ByteArray>

    suspend fun approve(signer: EventSigner, id: String, approval: TeamTestimonyApproval): TeamReviewAnswer<TeamTestimonyDecision>

    suspend fun reject(signer: EventSigner, id: String, reason: String): TeamReviewAnswer<TeamTestimonyDecision>
}

/** [TeamTestimonyRemote] over HTTP, every request signed by the application's account (NIP-98). */
class HttpTeamTestimonyRemote(private val client: HttpClient, private val baseUrl: String, private val now: () -> Long) : TeamTestimonyRemote {
    private val json = TeamTestimonyApi.json

    override suspend fun pending(signer: EventSigner): TeamReviewAnswer<List<TeamPendingTestimony>> = ask({ get(signer, TeamTestimonyApi.PATH) }) { response ->
        json.decodeFromString(ListSerializer(TeamPendingTestimony.serializer()), response.bodyAsText())
    }

    override suspend fun file(signer: EventSigner, id: String): TeamReviewAnswer<ByteArray> = ask({ get(signer, TeamTestimonyApi.filePath(id)) }) { it.bodyAsBytes() }

    override suspend fun approve(signer: EventSigner, id: String, approval: TeamTestimonyApproval): TeamReviewAnswer<TeamTestimonyDecision> =
        ask({ post(signer, TeamTestimonyApi.approvePath(id), json.encodeToString(TeamTestimonyApproval.serializer(), approval)) }) { decision(it) }

    override suspend fun reject(signer: EventSigner, id: String, reason: String): TeamReviewAnswer<TeamTestimonyDecision> =
        ask({ post(signer, TeamTestimonyApi.rejectPath(id), json.encodeToString(TeamTestimonyRejection.serializer(), TeamTestimonyRejection(reason))) }) { decision(it) }

    private suspend fun decision(response: HttpResponse): TeamTestimonyDecision = json.decodeFromString(TeamTestimonyDecision.serializer(), response.bodyAsText())

    private suspend fun get(signer: EventSigner, path: String): HttpResponse {
        val url = "$baseUrl$path"
        return client.get(url) { header(HttpHeaders.Authorization, Nip98.authorization(signer, url, "GET", null, now())) }
    }

    private suspend fun post(signer: EventSigner, path: String, body: String): HttpResponse {
        val url = "$baseUrl$path"
        val bytes = body.encodeToByteArray()
        return client.post(url) {
            header(HttpHeaders.Authorization, Nip98.authorization(signer, url, "POST", bytes, now()))
            contentType(ContentType.Application.Json)
            setBody(bytes)
        }
    }

    private suspend fun <T> ask(request: suspend () -> HttpResponse, read: suspend (HttpResponse) -> T): TeamReviewAnswer<T> = try {
        val response = request()
        when (response.status.value) {
            in 200..299 -> TeamReviewAnswer.Ok(read(response))
            else -> {
                val refusal = runCatching { json.decodeFromString(Refusal.serializer(), response.bodyAsText()) }.getOrNull()
                when {
                    refusal?.error == TeamTestimonyApi.NO_REVIEW_SESSION -> TeamReviewAnswer.NoSession
                    refusal?.error != null && response.status.value in 400..499 -> TeamReviewAnswer.Refused(refusal.error, refusal.message)
                    else -> TeamReviewAnswer.Unreachable
                }
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        TeamReviewAnswer.Unreachable
    }

    @Serializable
    private data class Refusal(val error: String? = null, val message: String? = null)

    companion object {
        /** The review on the server the application already publishes to. */
        fun of(port: ServerPublicationPort, now: () -> Long = ::currentEpochSeconds): HttpTeamTestimonyRemote = HttpTeamTestimonyRemote(port.client, port.baseUrl, now)
    }
}
