package org.politisationpopulairefrancaise.core.team

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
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

/** The question itself, signed with the account of the application (NIP-98). */
fun interface TeamAccessRemote {
    suspend fun check(signer: EventSigner): TeamLinkAnswer
}

/** [TeamAccessRemote] over HTTP: `GET /api/v1/team/link` (D-258). */
class HttpTeamAccessRemote(private val client: HttpClient, private val baseUrl: String, private val now: () -> Long) : TeamAccessRemote {
    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun check(signer: EventSigner): TeamLinkAnswer = try {
        val url = "$baseUrl$PATH"
        val response = client.get(url) { header(HttpHeaders.Authorization, Nip98.authorization(signer, url, "GET", null, now())) }
        when (response.status.value) {
            200 -> TeamAccess.acceptableUrl(json.decodeFromString(Body.serializer(), response.bodyAsText()).url)?.let(TeamLinkAnswer::Linked) ?: TeamLinkAnswer.Unreachable
            404 -> TeamLinkAnswer.NotLinked
            else -> TeamLinkAnswer.Unreachable
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        TeamLinkAnswer.Unreachable
    }

    @Serializable
    private data class Body(val url: String)

    companion object {
        const val PATH: String = "/api/v1/team/link"
    }
}

/** Where the device keeps the address of the back-office once the access is on (one small private file). */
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

    /** Asks the server and turns the access on when it confirms. */
    suspend fun activate(signer: EventSigner): TeamLinkAnswer {
        val answer = remote?.check(signer) ?: TeamLinkAnswer.Unreachable
        if (answer is TeamLinkAnswer.Linked) save(answer.url)
        return answer
    }

    /** At launch: only when the access is on, checks it still holds; without an answer nothing changes. */
    suspend fun refresh(signer: EventSigner) {
        if (current.value == null) return
        when (val answer = remote?.check(signer) ?: TeamLinkAnswer.Unreachable) {
            is TeamLinkAnswer.Linked -> save(answer.url)
            TeamLinkAnswer.NotLinked -> save(null)
            TeamLinkAnswer.Unreachable -> Unit
        }
    }

    /** Turns the access off on this device (the link on the server is removed from the back-office). */
    fun deactivate() = save(null)

    private fun save(url: String?) {
        runCatching { store.write(url) }
        current.value = url
    }

    override val erasableId: String = "core-team-access"

    override suspend fun eraseFromDevice() {
        store.write(null)
        current.value = null
    }

    companion object {
        /** [value] when it is a plain https address (or a local one, in development); null otherwise. */
        fun acceptableUrl(value: String): String? {
            val url = value.trim().trimEnd('/')
            if (url.length > 200 || url.any { it.isWhitespace() || it == '"' || it == '\'' || it == '<' || it == '>' }) return null
            val host = when {
                url.startsWith("https://") -> url.removePrefix("https://")
                url.startsWith("http://localhost") -> url.removePrefix("http://")
                else -> return null
            }
            if (host.isEmpty() || host.contains('/') || host.contains('@') || host.contains('?') || host.contains('#')) return null
            return url
        }
    }
}
