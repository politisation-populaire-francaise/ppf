package org.politisationpopulairefrancaise.core.agir.testimonies

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.messaging.MessagingSigner
import org.politisationpopulairefrancaise.core.publication.HeldStatus
import org.politisationpopulairefrancaise.core.publication.ServerPublicationPort
import org.politisationpopulairefrancaise.core.signing.LocalEventSigner
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.core.urne.Nip98

/** The body of `POST /api/v1/testimonies`: two envelopes, the names of the files already sent, the digests to timestamp. */
@Serializable
data class TestimonySubmission(
    val envelope: SignedEvent,
    @SerialName("evidence_envelope") val evidenceEnvelope: SignedEvent? = null,
    val files: List<String> = emptyList(),
    @SerialName("evidence_files") val evidenceFiles: List<String> = emptyList(),
    val stamps: List<String> = emptyList(),
    /**
     * The public key that may withdraw this testimony (hex), derived from the witness's key for this envelope only
     * ([TestimonyWithdrawal.keysFor]): it proves the request comes from the witness without telling who they are.
     */
    @SerialName("withdrawal_key") val withdrawalKey: String? = null,
)

/** What is sent for one testimony, as kept on the device until the server has it: the request and the encrypted files. */
class OutgoingTestimony(val submission: TestimonySubmission, val files: Map<String, ByteArray>) {
    val id: String get() = submission.envelope.id
}

/** Where a testimony stands, as `GET /api/v1/testimonies/status` tells its witness. */
@Serializable
data class TestimonyState(
    /** The id of the envelope for the moderation team. */
    val id: String,
    val status: HeldStatus,
    /** Seconds since 1970, rounded down to the hour (the exact moment is not kept). */
    @SerialName("received_at") val receivedAt: Long,
    @SerialName("decided_at") val decidedAt: Long? = null,
    /** The team's reason, for a refusal. */
    val reason: String? = null,
    /** The id of the published testimony (kind 30023, signed by the team), once approved. */
    val published: String? = null,
)

sealed interface TestimonySendResult {
    data class Sent(val id: String) : TestimonySendResult

    /** The server refused it for good ([code] as in the API); sending it again changes nothing. */
    data class Refused(val code: String) : TestimonySendResult

    /** Not reachable or busy: the testimony stays on the device, to be sent again. */
    data class Unavailable(val cause: Throwable? = null) : TestimonySendResult
}

sealed interface TestimonyStatuses {
    data class Known(val states: List<TestimonyState>) : TestimonyStatuses

    data class Unavailable(val cause: Throwable? = null) : TestimonyStatuses
}

/** The way testimonies leave the device; [ServerTestimonyTransport] in the applications, a fake in tests. */
interface TestimonyTransport {
    suspend fun send(testimony: OutgoingTestimony): TestimonySendResult

    suspend fun statuses(ids: List<String>): TestimonyStatuses

    /**
     * Withdraws the testimony [id] (envelope), the request signed by [account]'s withdrawal key for it
     * ([TestimonyWithdrawal]); [published], the id of its publication, is asked too once the envelope is gone.
     */
    suspend fun withdraw(id: String, account: MessagingSigner, published: String? = null): TestimonyWithdrawResult = TestimonyWithdrawResult.Unavailable

    companion object {
        const val MAX_IDS: Int = 20
    }
}

/**
 * The platform's server: each encrypted file first (`POST /api/v1/testimonies/files`, raw bytes),
 * then the envelopes (`POST /api/v1/testimonies`). Sending again after a failure is harmless: a
 * file is named by its SHA-256 and an envelope by its id.
 */
class ServerTestimonyTransport(private val client: HttpClient, private val baseUrl: String) : TestimonyTransport {
    override suspend fun send(testimony: OutgoingTestimony): TestimonySendResult {
        try {
            val submission = testimony.submission
            for (id in submission.files + submission.evidenceFiles) {
                val bytes = testimony.files[id] ?: return TestimonySendResult.Refused("missing_file")
                val response = client.post("$baseUrl/api/v1/testimonies/files") {
                    contentType(ContentType.Application.OctetStream)
                    setBody(bytes)
                }
                when (response.status.value) {
                    in 200..299 -> Unit
                    429, in 500..599 -> return TestimonySendResult.Unavailable()
                    else -> return TestimonySendResult.Refused(errorCode(response.bodyAsText()))
                }
            }
            val response = client.post("$baseUrl/api/v1/testimonies") {
                contentType(ContentType.Application.Json)
                setBody(TestimonyJson.encodeToString(TestimonySubmission.serializer(), submission))
            }
            return when (response.status.value) {
                in 200..299 -> TestimonySendResult.Sent(testimony.id)
                429, in 500..599 -> TestimonySendResult.Unavailable()
                else -> TestimonySendResult.Refused(errorCode(response.bodyAsText()))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return TestimonySendResult.Unavailable(e)
        }
    }

    override suspend fun statuses(ids: List<String>): TestimonyStatuses {
        require(ids.size in 1..TestimonyTransport.MAX_IDS) { "1 to ${TestimonyTransport.MAX_IDS} ids per request" }
        return try {
            val response = client.get("$baseUrl/api/v1/testimonies/status") { ids.forEach { parameter("id", it) } }
            if (response.status.value !in 200..299) return TestimonyStatuses.Unavailable()
            TestimonyStatuses.Known(TestimonyJson.decodeFromString(ListSerializer(TestimonyState.serializer()), response.bodyAsText()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            TestimonyStatuses.Unavailable(e)
        }
    }

    override suspend fun withdraw(id: String, account: MessagingSigner, published: String?): TestimonyWithdrawResult {
        val keys = TestimonyWithdrawal.keysFor(account, id) ?: return TestimonyWithdrawResult.NotWithdrawable
        return try {
            val signer = LocalEventSigner(keys)
            suspend fun ask(target: String): Int {
                val url = baseUrl + TestimonyWithdrawal.path(target)
                val authorization = Nip98.authorization(signer, url, "POST", null, currentEpochSeconds())
                return client.post(url) { header(HttpHeaders.Authorization, authorization) }.status.value
            }
            var status = ask(id)
            // The envelope goes after its retention; a publication stays withdrawable under its own id.
            if (status == 404 && published != null) status = ask(published)
            when (status) {
                in 200..299, 404 -> TestimonyWithdrawResult.Withdrawn
                401, 403 -> TestimonyWithdrawResult.NotWithdrawable
                else -> TestimonyWithdrawResult.Unavailable
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            TestimonyWithdrawResult.Unavailable
        } finally {
            keys.destroy()
        }
    }

    /** The published testimonies withdrawn by their witnesses (ids), or null when the server does not answer. */
    suspend fun withdrawnPublished(): List<String>? = try {
        val response = client.get(baseUrl + TestimonyWithdrawal.WITHDRAWN_PATH)
        if (response.status.value == 200) TestimonyJson.decodeFromString(ListSerializer(String.serializer()), response.bodyAsText()) else null
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    private fun errorCode(body: String): String = runCatching {
        TestimonyJson.decodeFromString(ErrorBody.serializer(), body).error
    }.getOrNull() ?: "refused"

    @Serializable
    private data class ErrorBody(val error: String)

    /**
     * A published photo (`GET /api/v1/media/<sha256>`), or null when the server does not answer it. The caller checks
     * the SHA-256 of what it receives before showing it: the address names the content.
     */
    suspend fun publishedPhoto(sha256: String): ByteArray? = try {
        if (sha256.length != 64 || !sha256.all { it in '0'..'9' || it in 'a'..'f' }) {
            null
        } else {
            val response = client.get("$baseUrl${TestimonyFormats.MEDIA_PATH}$sha256")
            if (response.status.value == 200) response.bodyAsBytes().takeIf { it.size <= MAX_PUBLISHED_PHOTO_BYTES } else null
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    companion object {
        /** A published photo is a cleaned copy of 2048 pixels at most: a few megabytes. */
        const val MAX_PUBLISHED_PHOTO_BYTES: Int = 16 * 1024 * 1024

        /** The transport of the server the application already publishes to. */
        fun of(port: ServerPublicationPort): ServerTestimonyTransport = ServerTestimonyTransport(port.client, port.baseUrl)
    }
}

/** The JSON of the testimony API, the same on the device and on the server. */
val TestimonyJson: Json = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    explicitNulls = false
}
