package org.politisationpopulairefrancaise.core.team

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.device.DeviceErasable
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.urne.Nip98

/** What the server answered to « is this application the one of a team member? ». */
sealed interface TeamLinkAnswer {
    /** Yes: [url] is the address of the team back-office. */
    data class Linked(val url: String) : TeamLinkAnswer

    /** No (or no longer): the key of this application is linked to no active team account. */
    data object NotLinked : TeamLinkAnswer

    /** No answer (no network, no server, an error): nothing is known. */
    data object Unreachable : TeamLinkAnswer
}

/** The two requests of the application about the team, both signed with its account (NIP-98). */
interface TeamAccessRemote {
    /** Is this application still the one of a team member? */
    suspend fun check(signer: EventSigner): TeamLinkAnswer

    /** Links this application to the member who was just shown [code] in the back-office; [TeamLinkAnswer.NotLinked] for a wrong code. */
    suspend fun link(signer: EventSigner, code: String): TeamLinkAnswer
}

/** [TeamAccessRemote] over HTTP: `GET /api/v1/team/link` (D-258). */
class HttpTeamAccessRemote(private val client: HttpClient, private val baseUrl: String, private val now: () -> Long) : TeamAccessRemote {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun check(signer: EventSigner): TeamLinkAnswer = ask {
        val url = "$baseUrl$PATH"
        client.get(url) { header(HttpHeaders.Authorization, Nip98.authorization(signer, url, "GET", null, now())) }
    }

    override suspend fun link(signer: EventSigner, code: String): TeamLinkAnswer = ask {
        val url = "$baseUrl$PATH"
        val body = json.encodeToString(Code.serializer(), Code(code))
        client.post(url) {
            header(HttpHeaders.Authorization, Nip98.authorization(signer, url, "POST", body.encodeToByteArray(), now()))
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }

    /**
     * « No » is believed only when the server says it in its own words (`not_linked`, `bad_code`): a 404 of a
     * proxy or of a server without this route, like any other failure, means nothing is known.
     */
    private suspend fun ask(request: suspend () -> HttpResponse): TeamLinkAnswer = try {
        val response = request()
        val text = response.bodyAsText()
        when (response.status.value) {
            200 -> runCatching { json.decodeFromString(Body.serializer(), text).url }.getOrNull()?.let(TeamAccess::acceptableUrl)?.let(TeamLinkAnswer::Linked) ?: TeamLinkAnswer.Unreachable
            404 -> if (runCatching { json.decodeFromString(Refusal.serializer(), text).error }.getOrNull() in REFUSALS) TeamLinkAnswer.NotLinked else TeamLinkAnswer.Unreachable
            else -> TeamLinkAnswer.Unreachable
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        TeamLinkAnswer.Unreachable
    }

    @Serializable
    private data class Body(val url: String)

    @Serializable
    private data class Code(val code: String)

    @Serializable
    private data class Refusal(val error: String? = null)

    companion object {
        const val PATH: String = "/api/v1/team/link"
        private val REFUSALS = setOf("not_linked", "bad_code")
    }
}

/** Where the device keeps the address of the back-office once the access is on (one small private file). */
/** [write] with null erases, and throws when it could not. */
class TeamAccessStore(val read: () -> String?, val write: (String?) -> Unit) {
    companion object {
        fun inMemory(initial: String? = null): TeamAccessStore {
            var value = initial
            return TeamAccessStore({ value }, { value = it })
        }
    }
}

/**
 * The entry « Administration » of the menu, for the team of PPF only (D-258). Off for everyone at first:
 * the application of a citizen never asks the server anything about the team. A member turns it on from
 * « Mon espace » after linking their application in the back-office; the server then confirms, and the
 * address of the back-office is kept on the device. At each launch an application whose access is on asks
 * again, so that a removed link makes the entry disappear. The entry opens the back-office in the browser:
 * it gives no right by itself (the back-office asks for its passkey).
 */
class TeamAccess(private val remote: TeamAccessRemote?, private val store: TeamAccessStore = TeamAccessStore.inMemory()) : DeviceErasable {
    private val current = MutableStateFlow(runCatching { store.read() }.getOrNull()?.let(::acceptableUrl))

    /** The address of the back-office when the access is on, null otherwise. */
    val url: StateFlow<String?> get() = current

    /** Whether a server can be asked at all (false in a build without server). */
    val available: Boolean get() = remote != null

    /** Counts every change asked by the person, so that a slow answer never undoes a later choice. */
    private var generation = 0

    /**
     * Turns the access on: with a [code] of the back-office, links this application first; without one, asks
     * whether it is already linked (a second device of the same account).
     */
    suspend fun activate(signer: EventSigner, code: String? = null): TeamLinkAnswer {
        val mine = ++generation
        val answer = when {
            remote == null -> TeamLinkAnswer.Unreachable
            code.isNullOrBlank() -> remote.check(signer)
            else -> remote.link(signer, code.trim())
        }
        if (answer is TeamLinkAnswer.Linked && mine == generation) save(answer.url)
        return answer
    }

    /** At launch: only when the access is on, checks it still holds; without an answer nothing changes. */
    suspend fun refresh(signer: EventSigner) {
        if (current.value == null) return
        val mine = generation
        val answer = remote?.check(signer) ?: TeamLinkAnswer.Unreachable
        // Turned off, erased or turned on again meanwhile: that choice stands.
        if (mine != generation || current.value == null) return
        when (answer) {
            is TeamLinkAnswer.Linked -> save(answer.url)
            TeamLinkAnswer.NotLinked -> save(null)
            TeamLinkAnswer.Unreachable -> Unit
        }
    }

    /** Turns the access off on this device (the link on the server is removed from the back-office). */
    fun deactivate() {
        generation++
        save(null)
    }

    private fun save(url: String?) {
        runCatching { store.write(url) }
        current.value = url
    }

    override val erasableId: String = "core-team-access"

    /** Throws when the file could not be erased ([TeamAccessStore.write] must throw then), as every erasable part. */
    override suspend fun eraseFromDevice() {
        generation++
        current.value = null
        store.write(null)
    }

    companion object {
        /** [value] when it is a plain https address (or a local one, in development); null otherwise. */
        fun acceptableUrl(value: String): String? {
            val url = value.trim().trimEnd('/')
            if (url.length > 200) return null
            val secure = url.startsWith("https://")
            if (!secure && !url.startsWith("http://")) return null
            val authority = url.substringAfter("://")
            val host = authority.substringBefore(':')
            val port = authority.substringAfter(':', "")
            if (authority.count { it == ':' } > 1 || (':' in authority && (port.isEmpty() || port.length > 5 || !port.all { it in '0'..'9' }))) return null
            if (host.isEmpty() || host.first() in ".-" || host.last() in ".-" || !host.all { it in 'a'..'z' || it in '0'..'9' || it == '.' || it == '-' }) return null
            if (!secure && host != "localhost" && host != "127.0.0.1") return null
            return url
        }
    }
}
