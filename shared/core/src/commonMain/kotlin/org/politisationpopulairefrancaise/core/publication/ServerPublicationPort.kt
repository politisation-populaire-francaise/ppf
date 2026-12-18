package org.politisationpopulairefrancaise.core.publication

import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataPackage
import io.ktor.client.HttpClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsBytes
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.agir.calls.SlotApi
import org.politisationpopulairefrancaise.core.agir.calls.SlotClient
import org.politisationpopulairefrancaise.core.agir.calls.SlotCounts
import org.politisationpopulairefrancaise.core.agir.calls.SlotEnvelopes
import org.politisationpopulairefrancaise.core.agir.calls.SlotOutcome
import org.politisationpopulairefrancaise.core.agir.calls.SlotRemoval
import org.politisationpopulairefrancaise.core.agir.calls.SlotSignupAnswer
import org.politisationpopulairefrancaise.core.agir.calls.SlotSignupRequest
import org.politisationpopulairefrancaise.core.agir.calls.SlotWithdrawal
import org.politisationpopulairefrancaise.core.contact.CaseApi
import org.politisationpopulairefrancaise.core.contact.CaseCreation
import org.politisationpopulairefrancaise.core.contact.CaseSender
import org.politisationpopulairefrancaise.core.contact.ReportOutcome
import org.politisationpopulairefrancaise.core.decider.ComparatorPhotos
import org.politisationpopulairefrancaise.core.elus.ElusReader
import org.politisationpopulairefrancaise.core.groups.Group
import org.politisationpopulairefrancaise.core.identity.AccountRecovery
import org.politisationpopulairefrancaise.core.identity.AccountStatus
import org.politisationpopulairefrancaise.core.identity.AccountStatusResult
import org.politisationpopulairefrancaise.core.identity.NoticeCheck
import org.politisationpopulairefrancaise.core.revendications.ProposalState
import org.politisationpopulairefrancaise.core.revendications.ProposalStatusSource
import org.politisationpopulairefrancaise.core.revendications.ProposalStatuses
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.core.urne.Nip98
import org.politisationpopulairefrancaise.core.social.SocialVideos
import org.politisationpopulairefrancaise.core.social.UploadAnswer
import org.politisationpopulairefrancaise.core.social.VideoUploadClient
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentFormat
import org.politisationpopulairefrancaise.core.territoires.TerritoiresReader

/**
 * The phase 1 adapter of the publication port: the platform's own server, through its signed-events
 * API (POST and GET /api/v1/events, GET /api/v1/groups, GET /api/v1/elus). Network failures become
 * [PublicationResult.Unavailable], [FetchResult.Unavailable], [GroupsResult.Unavailable] or
 * [ElusDownload.Unavailable] so that
 * callers keep the event and retry later.
 */
class ServerPublicationPort(
    internal val client: HttpClient,
    /** Origin of the server, without trailing slash, e.g. "https://politisation-populaire-francaise.org". */
    internal val baseUrl: String,
) : RemoteEvents, ProposalStatusSource, HeldStatusSource, CompromisedRefusals, CaseSender, SlotClient, VideoUploadClient {

    private val refused = MutableStateFlow<Set<String>>(emptySet())
    override val refusedAsCompromised: StateFlow<Set<String>> get() = refused

    /** `POST /api/v1/cases` (M30): a report of a content, or any case (S-38, D-234). */
    override suspend fun createCase(creation: CaseCreation): ReportOutcome {
        val response = try {
            client.post("$baseUrl${CaseApi.CASES}") {
                contentType(ContentType.Application.Json)
                setBody(CaseApi.json.encodeToString(CaseCreation.serializer(), creation))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ReportOutcome.Unreachable
        }
        return when (response.status.value) {
            in 200..299 -> ReportOutcome.Sent(creation.number)
            in 500..599 -> ReportOutcome.Unreachable
            else -> ReportOutcome.Refused(runCatching { json.decodeFromString(ApiErrorBody.serializer(), response.bodyAsText()).error }.getOrNull())
        }
    }

    /** `GET /api/v1/agir/slots?call=` (AP-11): the places taken in each slot; null without an answer. */
    override suspend fun counts(call: String): Map<String, Int>? = try {
        val response = client.get("$baseUrl${SlotApi.SLOTS}") { parameter("call", call) }
        if (response.status.value == 200) SlotApi.json.decodeFromString(SlotCounts.serializer(), response.bodyAsText()).slots else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** `POST /api/v1/agir/slots` (AP-11): a signup, encrypted for the organizer. */
    override suspend fun signUp(request: SlotSignupRequest): SlotOutcome = slotPost(SlotApi.SLOTS, SlotApi.json.encodeToString(SlotSignupRequest.serializer(), request)) { body ->
        val answer = SlotApi.json.decodeFromString(SlotSignupAnswer.serializer(), body)
        SlotOutcome.Done(answer.id, answer.taken)
    }

    /** `POST /api/v1/agir/slots/withdraw` (AP-11). */
    override suspend fun withdraw(withdrawal: SlotWithdrawal): SlotOutcome =
        slotPost(SlotApi.WITHDRAW, SlotApi.json.encodeToString(SlotWithdrawal.serializer(), withdrawal)) { SlotOutcome.Done(withdrawal.id, 0) }

    /** `GET /api/v1/agir/slots/signups?call=` (AP-11): the envelopes, for the organizer. */
    override suspend fun signups(call: String): List<SignedEvent>? = try {
        val response = client.get("$baseUrl${SlotApi.SIGNUPS}") { parameter("call", call) }
        if (response.status.value == 200) SlotApi.json.decodeFromString(SlotEnvelopes.serializer(), response.bodyAsText()).envelopes else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** `POST /api/v1/agir/slots/remove` (AP-11): the organizer removes a signup, signed by the key of the call (NIP-98). */
    override suspend fun remove(id: String, organizer: EventSigner): SlotOutcome {
        val body = SlotApi.json.encodeToString(SlotRemoval.serializer(), SlotRemoval(id))
        val authorization = Nip98.authorization(organizer, "$baseUrl${SlotApi.REMOVE}", "POST", body.encodeToByteArray(), currentEpochSeconds())
        return slotPost(SlotApi.REMOVE, body, authorization) { SlotOutcome.Done(id, 0) }
    }

    private suspend fun slotPost(path: String, body: String, authorization: String? = null, done: (String) -> SlotOutcome): SlotOutcome {
        val response = try {
            client.post("$baseUrl$path") {
                contentType(ContentType.Application.Json)
                authorization?.let { header(HttpHeaders.Authorization, it) }
                setBody(body)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return SlotOutcome.Unreachable
        }
        val text = response.bodyAsText()
        return when (response.status.value) {
            in 200..299 -> runCatching { done(text) }.getOrElse { SlotOutcome.Unreachable }
            in 500..599 -> SlotOutcome.Unreachable
            else -> {
                val code = runCatching { json.decodeFromString(ApiErrorBody.serializer(), text).error }.getOrNull()
                if (code == "full") SlotOutcome.Full else SlotOutcome.Refused(code)
            }
        }
    }

    override suspend fun publish(event: SignedEvent): PublicationResult {
        val response = try {
            client.post("$baseUrl/api/v1/events") {
                contentType(ContentType.Application.Json)
                setBody(event.toJson())
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return PublicationResult.Unavailable(e)
        }
        return when (response.status.value) {
            // 202: kept by the server for a review by the team before publication.
            202 -> PublicationResult.Accepted(event.id, heldForReview = true)
            in 200..299 -> PublicationResult.Accepted(event.id)
            // Rate limited: not a refusal of this event, keep it and retry after the delay the server gives;
            // except the daily limit of room creations (D-132), a refusal for today.
            429 -> {
                val body = runCatching { response.bodyAsText() }.getOrNull()
                if (body != null && body.contains("\"too_many_groups\"")) {
                    rejection(event.id, body)
                } else {
                    PublicationResult.Unavailable(ServerException(429, response.headers["Retry-After"]?.trim()?.toLongOrNull()))
                }
            }
            in 500..599 -> PublicationResult.Unavailable(ServerException(response.status.value))
            else -> rejection(event.id, runCatching { response.bodyAsText() }.getOrNull()).also { refusal ->
                if (refusal.reason == RejectionReason.ACCOUNT_COMPROMISED) refused.value = refused.value + event.pubkey
            }
        }
    }

    override suspend fun fetchAccountStatus(pubkey: String): AccountStatusResult {
        require(pubkey.length == 64 && pubkey.all { it in '0'..'9' || it in 'a'..'f' }) { "A public key in lowercase hexadecimal" }
        val response = try {
            client.get("$baseUrl/api/v1/accounts/$pubkey/status")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return AccountStatusResult.Unavailable(e)
        }
        if (response.status.value !in 200..299) return AccountStatusResult.Unavailable(ServerException(response.status.value))
        return try {
            AccountStatusResult.Known(accountStatus(response.bodyAsText()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AccountStatusResult.Unavailable(e)
        }
    }

    override suspend fun fetch(filter: RemoteFilter): FetchResult = fetchEvents(filter, emptyList())

    override suspend fun fetchByTags(tags: List<TagFilter>, filter: RemoteFilter): FetchResult = fetchEvents(filter, tags)

    private suspend fun fetchEvents(filter: RemoteFilter, tags: List<TagFilter>): FetchResult {
        require(tags.size <= TagFilter.MAX_PER_REQUEST) { "The server accepts at most ${TagFilter.MAX_PER_REQUEST} tag filters per request" }
        val response: HttpResponse = try {
            client.get("$baseUrl/api/v1/events") {
                applyFilter(filter)
                tags.forEach { parameter("tag", it.parameter) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return FetchResult.Unavailable(e)
        }
        if (response.status.value !in 200..299) return FetchResult.Unavailable(ServerException(response.status.value))
        val events = try {
            json.decodeFromString(ListSerializer(SignedEvent.serializer()), response.bodyAsText())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return FetchResult.Unavailable(e)
        }
        return FetchResult.Events(events)
    }

    override suspend fun proposalStatuses(ids: List<String>): ProposalStatuses {
        require(ids.size <= ProposalStatusSource.MAX_IDS) { "At most ${ProposalStatusSource.MAX_IDS} ids per request" }
        if (ids.isEmpty()) return ProposalStatuses.Known(emptyList())
        val response: HttpResponse = try {
            client.get("$baseUrl/api/v1/revendications/proposals") {
                ids.forEach { parameter("id", it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ProposalStatuses.Unavailable(e)
        }
        if (response.status.value !in 200..299) return ProposalStatuses.Unavailable(ServerException(response.status.value))
        return try {
            ProposalStatuses.Known(json.decodeFromString(ListSerializer(ProposalState.serializer()), response.bodyAsText()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ProposalStatuses.Unavailable(e)
        }
    }

    /** `GET /api/v1/group-creations?id=…`: where the author's held room creations stand (D-132). */
    override suspend fun fetchCreationStates(ids: List<String>): HeldStatuses {
        require(ids.size <= HeldStatusSource.MAX_IDS) { "At most ${HeldStatusSource.MAX_IDS} ids per request" }
        if (ids.isEmpty()) return HeldStatuses.Known(emptyList())
        val response = try {
            client.get("$baseUrl/api/v1/group-creations") { ids.forEach { parameter("id", it) } }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return HeldStatuses.Unavailable(e)
        }
        if (response.status.value !in 200..299) return HeldStatuses.Unavailable(ServerException(response.status.value))
        return try {
            HeldStatuses.Known(json.decodeFromString(ListSerializer(HeldState.serializer()), response.bodyAsText()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HeldStatuses.Unavailable(e)
        }
    }

    /** `GET /api/v1/held?id=…`: where the author's held contents stand (contract of the Agir space). */
    override suspend fun heldStatuses(ids: List<String>): HeldStatuses {
        require(ids.size <= HeldStatusSource.MAX_IDS) { "At most ${HeldStatusSource.MAX_IDS} ids per request" }
        if (ids.isEmpty()) return HeldStatuses.Known(emptyList())
        val response: HttpResponse = try {
            client.get("$baseUrl/api/v1/held") {
                ids.forEach { parameter("id", it) }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return HeldStatuses.Unavailable(e)
        }
        if (response.status.value !in 200..299) return HeldStatuses.Unavailable(ServerException(response.status.value))
        return try {
            HeldStatuses.Known(json.decodeFromString(ListSerializer(HeldState.serializer()), response.bodyAsText()))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            HeldStatuses.Unavailable(e)
        }
    }

    /** `GET /api/v1/groups?q=…&territory=…&limit=…`: the rooms of collectives known to the server. */
    override suspend fun fetchGroups(query: String?, territory: String?, limit: Int): GroupsResult {
        val response: HttpResponse = try {
            client.get("$baseUrl/api/v1/groups") {
                query?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("q", it) }
                territory?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("territory", it) }
                parameter("limit", limit)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return GroupsResult.Unavailable(e)
        }
        if (response.status.value !in 200..299) return GroupsResult.Unavailable(ServerException(response.status.value))
        val groups = try {
            parseGroups(response.bodyAsText())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return GroupsResult.Unavailable(e)
        }
        return GroupsResult.Groups(groups)
    }

    /**
     * `GET /api/v1/elus` or `GET /api/v1/elus/{code}`: the exact bytes of the body, which the caller
     * checks against the index. The sha256 already held goes in `If-None-Match` (the server's ETag).
     */
    override suspend fun fetchElus(code: String?, etag: String?): ElusDownload {
        require(code == null || ElusReader.isPackageCode(code)) { "Not a package code of the directory: $code" }
        val response: HttpResponse = try {
            client.get(elusUrl(baseUrl, code)) {
                etag?.trim()?.takeIf { it.isNotEmpty() }?.let { header(HttpHeaders.IfNoneMatch, "\"$it\"") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ElusDownload.Unavailable(e)
        }
        val body = if (response.status.value in 200..299) {
            try {
                response.bodyAsBytes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return ElusDownload.Unavailable(e)
            }
        } else {
            null
        }
        return elusAnswer(response.status.value, body, response.headers[HttpHeaders.ETag], isPackage = code != null)
    }

    /** `GET /api/v1/decider/donnees` (D-277): the exact bytes of the package, which the caller reads. */
    override suspend fun fetchDeciderData(etag: String?): ElusDownload {
        val response: HttpResponse = try {
            client.get("$baseUrl${DeciderDataPackage.PATH}") {
                etag?.trim()?.takeIf { it.isNotEmpty() }?.let { header(HttpHeaders.IfNoneMatch, "\"$it\"") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ElusDownload.Unavailable(e)
        }
        val body = if (response.status.value in 200..299) {
            try {
                response.bodyAsBytes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return ElusDownload.Unavailable(e)
            }
        } else {
            null
        }
        return elusAnswer(response.status.value, body, response.headers[HttpHeaders.ETag], isPackage = true)
    }

    /** `GET /api/v1/territoires` or `GET /api/v1/territoires/{code}`: the exact bytes, which the caller checks. */
    override suspend fun fetchTerritoires(code: String?, etag: String?): ElusDownload {
        require(code == null || TerritoiresReader.isPackageCode(code)) { "Not a package code of the referential: $code" }
        val url = if (code == null) "$baseUrl/api/v1/territoires" else "$baseUrl/api/v1/territoires/$code"
        val response: HttpResponse = try {
            client.get(url) {
                etag?.trim()?.takeIf { it.isNotEmpty() }?.let { header(HttpHeaders.IfNoneMatch, "\"$it\"") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return ElusDownload.Unavailable(e)
        }
        val body = if (response.status.value in 200..299) {
            try {
                response.bodyAsBytes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return ElusDownload.Unavailable(e)
            }
        } else {
            null
        }
        return elusAnswer(response.status.value, body, response.headers[HttpHeaders.ETag], isPackage = code != null)
    }

    /**
     * `GET /api/v1/parlement` or `GET /api/v1/parlement/{name}`: the exact bytes of the body, which
     * the caller checks (signature of the index, sha256 of a package). The sha256 already held goes
     * in `If-None-Match` (the server's ETag).
     */
    override suspend fun fetchParliament(name: String?, etag: String?): OpenDataDownload {
        require(name == null || ParliamentFormat.isPackageName(name)) { "Not a package name of the open data: $name" }
        val response: HttpResponse = try {
            client.get(parliamentUrl(baseUrl, name)) {
                etag?.trim()?.takeIf { it.isNotEmpty() }?.let { header(HttpHeaders.IfNoneMatch, "\"$it\"") }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return OpenDataDownload.Unavailable(e)
        }
        val body = if (response.status.value in 200..299) {
            try {
                response.bodyAsBytes()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return OpenDataDownload.Unavailable(e)
            }
        } else {
            null
        }
        return parliamentAnswer(response.status.value, body, response.headers[HttpHeaders.ETag], isPackage = name != null)
    }

    override fun videoUrl(sha256: String): String = "$baseUrl${SocialVideos.PATH}/$sha256"

    override suspend fun fetchMedia(sha256: String): ByteArray? = try {
        val response = client.get(videoUrl(sha256))
        if (response.status.value in 200..299) response.bodyAsBytes().takeIf { it.size <= SocialVideos.MAX_IMAGE_BYTES } else null
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    /** `GET /api/v1/social/media/{sha256}/upload`: where an upload stands (404: nothing received yet). */
    override suspend fun uploadState(sha256: String): UploadAnswer = try {
        val response = client.get("${videoUrl(sha256)}/upload")
        uploadAnswer(response.status.value, runCatching { response.bodyAsText() }.getOrNull(), response.headers[HttpHeaders.RetryAfter], absentIsEmpty = true)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        UploadAnswer.Unreachable()
    }

    /** `PUT /api/v1/social/media/{sha256}?offset=&total=&type=`: one piece, signed by its author (NIP-98, the URL and the piece's hash). */
    override suspend fun sendChunk(sha256: String, mimeType: String, offset: Long, total: Long, chunk: ByteArray, signer: EventSigner): UploadAnswer = try {
        val url = "${videoUrl(sha256)}?offset=$offset&total=$total&type=${mimeType.replace("/", "%2F")}"
        val authorization = Nip98.authorization(signer, url, "PUT", chunk, currentEpochSeconds())
        val response = client.put(url) {
            header(HttpHeaders.Authorization, authorization)
            contentType(ContentType.Application.OctetStream)
            setBody(chunk)
        }
        uploadAnswer(response.status.value, runCatching { response.bodyAsText() }.getOrNull(), response.headers[HttpHeaders.RetryAfter], absentIsEmpty = false)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        UploadAnswer.Unreachable()
    }

    override suspend fun fetchComparatorPhoto(sha256: String): ByteArray? {
        require(ComparatorPhotos.isSha256(sha256)) { "Not a SHA-256: $sha256" }
        return try {
            val response: HttpResponse = client.get(baseUrl + ComparatorPhotos.path(sha256))
            if (response.status.value in 200..299) response.bodyAsBytes().takeIf { it.size <= ComparatorPhotos.MAX_BYTES } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private fun HttpRequestBuilder.applyFilter(filter: RemoteFilter) {
        filter.kinds.forEach { parameter("kind", it) }
        filter.authors.forEach { parameter("author", it) }
        filter.identifiers.forEach { parameter("identifier", it) }
        filter.since?.let { parameter("since", it) }
        filter.until?.let { parameter("until", it) }
        parameter("limit", filter.limit)
    }

    /** A server answer that is not a final decision on the event; [retryAfterSeconds] comes from `Retry-After` when given. */
    class ServerException(val status: Int, val retryAfterSeconds: Long? = null) : RuntimeException("Server answered $status")

    @Serializable
    private data class ApiErrorBody(val error: String, val message: String = "", val existing: String? = null, val similar: List<SimilarRoom> = emptyList())

    /** One entry of `GET /api/v1/groups`; a description without a name falls back to its id. */
    @Serializable
    private data class GroupBody(
        val id: String,
        val name: String? = null,
        val about: String? = null,
        val picture: String? = null,
        val territory: String? = null,
        val charter: String? = null,
        val public: Boolean = true,
        val open: Boolean = true,
        val event: SignedEvent,
        /** The latest edit of the name and presentation (D-131), already applied to `name` and `about`. */
        val edit: SignedEvent? = null,
    )

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /** The error codes of the server (docs/FORMATS.md, section 5) as reasons the caller can act on. */
        internal fun rejectionReason(code: String?): RejectionReason = when (code) {
            "invalid_signature" -> RejectionReason.INVALID_SIGNATURE
            "group_exists" -> RejectionReason.GROUP_EXISTS
            "group_taken" -> RejectionReason.GROUP_TAKEN
            "group_closed" -> RejectionReason.GROUP_CLOSED
            "group_not_found" -> RejectionReason.GROUP_NOT_FOUND
            "missing_territory" -> RejectionReason.MISSING_TERRITORY
            "missing_charter" -> RejectionReason.MISSING_CHARTER
            "missing_name" -> RejectionReason.MISSING_NAME
            "description_too_long" -> RejectionReason.DESCRIPTION_TOO_LONG
            "group_similar" -> RejectionReason.GROUP_SIMILAR
            "too_many_groups" -> RejectionReason.TOO_MANY_GROUPS
            "account_too_recent" -> RejectionReason.ACCOUNT_TOO_RECENT
            "organisation_name" -> RejectionReason.ORGANISATION_NAME
            "territory_fixed" -> RejectionReason.TERRITORY_FIXED
            "not_allowed" -> RejectionReason.NOT_ALLOWED
            "last_admin" -> RejectionReason.LAST_ADMIN
            "banned" -> RejectionReason.BANNED
            "reason_required" -> RejectionReason.REASON_REQUIRED
            "edit_not_allowed" -> RejectionReason.EDIT_NOT_ALLOWED
            "account_compromised" -> RejectionReason.ACCOUNT_COMPROMISED
            "recovery_already_set" -> RejectionReason.RECOVERY_ALREADY_SET
            "already_compromised" -> RejectionReason.ALREADY_COMPROMISED
            "successor_taken" -> RejectionReason.SUCCESSOR_TAKEN
            "invalid_commitment" -> RejectionReason.INVALID_COMMITMENT
            "invalid_notice" -> RejectionReason.INVALID_NOTICE
            "collective_needs_verified" -> RejectionReason.COLLECTIVE_NEEDS_VERIFIED
            "collective_immutable" -> RejectionReason.COLLECTIVE_IMMUTABLE
            "collective_role_required" -> RejectionReason.COLLECTIVE_ROLE_REQUIRED
            else -> RejectionReason.REFUSED
        }

        /**
         * A definitive refusal (a 4xx answer) from its body, `{"error":…,"message":…,"existing":…}`:
         * the reason and, for `group_exists` and `group_taken`, the room it points at. A body that is
         * missing or unreadable is a plain refusal. Separate from the HTTP call so that tests can
         * cover it without a mock engine.
         */
        internal fun rejection(eventId: String, body: String?): PublicationResult.Rejected {
            val error = body?.let { runCatching { json.decodeFromString(ApiErrorBody.serializer(), it) }.getOrNull() }
            val existing = error?.existing?.takeIf { Group.isValidId(it) }
            val similar = error?.similar.orEmpty().filter { Group.isValidId(it.id) }
            return PublicationResult.Rejected(eventId, rejectionReason(error?.error), existing, similar)
        }

        /**
         * The body of `GET /api/v1/accounts/<key>/status`. A notice that does not check out by itself
         * is dropped (the date and successor of the status stay, as the server said them).
         */
        internal fun accountStatus(body: String): AccountStatus {
            val status = json.decodeFromString(AccountStatus.serializer(), body)
            val notice = status.notice?.takeIf { AccountRecovery.parseNotice(it) is NoticeCheck.Valid }
            return status.copy(notice = notice)
        }

        /** The address of the index ([code] null) or of one package of the directory of elected officials. */
        internal fun elusUrl(baseUrl: String, code: String?): String =
            if (code == null) "$baseUrl/api/v1/elus" else "$baseUrl/api/v1/elus/$code"

        /**
         * The answer of the directory from its status: the body for a success, [ElusDownload.NotModified]
         * for 304, [ElusDownload.UnknownPackage] for a 404 on a package (a server without the
         * directory answers 404 to the index too: it is then unavailable), unavailable otherwise.
         * Separate from the HTTP call so that tests can cover it without a mock engine.
         */
        internal fun elusAnswer(status: Int, body: ByteArray?, etag: String?, isPackage: Boolean): ElusDownload = when {
            status == 304 -> ElusDownload.NotModified
            status in 200..299 && body != null -> ElusDownload.Body(body, etag?.trim()?.removePrefix("W/")?.trim('"'))
            status == 404 && isPackage -> ElusDownload.UnknownPackage
            else -> ElusDownload.Unavailable(ServerException(status))
        }

        /** The address of the index ([name] null) or of one package of the parliamentary open data. */
        internal fun parliamentUrl(baseUrl: String, name: String?): String =
            if (name == null) "$baseUrl/api/v1/parlement" else "$baseUrl/api/v1/parlement/$name"

        @Serializable
        internal class UploadStateBody(val received: Long = 0, val complete: Boolean = false, val error: String? = null)

        /**
         * The answer of the server to a piece or a question about an upload. 200/201 and 409 (`offset_mismatch`,
         * which says where the server stands) give the progress; 404 before any piece is "nothing yet"; 429 and
         * 5xx are pauses; any other refusal is final.
         */
        internal fun uploadAnswer(status: Int, body: String?, retryAfter: String?, absentIsEmpty: Boolean): UploadAnswer {
            val parsed = body?.let { runCatching { json.decodeFromString(UploadStateBody.serializer(), it) }.getOrNull() }
            return when {
                status in 200..299 && parsed != null -> UploadAnswer.Progress(parsed.received, parsed.complete)
                status == 409 && parsed != null && parsed.error == "offset_mismatch" -> UploadAnswer.Progress(parsed.received, parsed.complete)
                status == 404 && absentIsEmpty -> UploadAnswer.Progress(0, false)
                status == 429 || status >= 500 -> UploadAnswer.Unreachable(retryAfter?.trim()?.toLongOrNull())
                else -> UploadAnswer.Refused(parsed?.error ?: "http_$status")
            }
        }

        /** Like [elusAnswer], for the parliamentary open data. */
        internal fun parliamentAnswer(status: Int, body: ByteArray?, etag: String?, isPackage: Boolean): OpenDataDownload = when {
            status == 304 -> OpenDataDownload.NotModified
            status in 200..299 && body != null -> OpenDataDownload.Body(body, etag?.trim()?.removePrefix("W/")?.trim('"'))
            status == 404 && isPackage -> OpenDataDownload.UnknownPackage
            else -> OpenDataDownload.Unavailable(ServerException(status))
        }

        /** The body of `GET /api/v1/groups` as rooms. Separate from the HTTP call so that tests can cover it without a mock engine. */
        internal fun parseGroups(body: String): List<Group> =
            json.decodeFromString(ListSerializer(GroupBody.serializer()), body).map {
                Group(
                    id = it.id,
                    name = it.name?.takeIf { name -> name.isNotBlank() } ?: it.id,
                    about = it.about,
                    picture = it.picture,
                    territory = it.territory,
                    charter = it.charter,
                    public = it.public,
                    open = it.open,
                    event = it.event,
                    edit = it.edit,
                )
            }
    }
}
