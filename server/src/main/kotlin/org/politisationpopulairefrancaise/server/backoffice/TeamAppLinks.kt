package org.politisationpopulairefrancaise.server.backoffice

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.contentLength
import io.ktor.server.request.httpMethod
import io.ktor.server.request.receiveText
import io.ktor.server.request.uri
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.RoutingCall
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.button
import kotlinx.html.code
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.id
import kotlinx.html.li
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.strong
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.urne.Nip98
import org.politisationpopulairefrancaise.core.urne.Nip98ReplayGuard
import org.politisationpopulairefrancaise.server.api.ApiError
import org.politisationpopulairefrancaise.server.relay.RateLimiter
import java.sql.SQLException
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.sql.DataSource

/** The application linked to a team account: its public key (hex) and when it was linked. */
data class TeamAppLink(val accountId: UUID, val appPubkey: String, val linkedAt: Instant)

/**
 * « Mon application » (D-258): the public key of the application of a team member, so that this application
 * shows « Administration » at the end of its menu. The link opens no right: the back-office keeps its own
 * sign-in and its tunnel. Table `team_app_link` (V24).
 */
class TeamAppLinks(private val dataSource: DataSource) {
    fun of(accountId: UUID): TeamAppLink? = dataSource.connection.use { connection ->
        connection.prepareStatement("SELECT account_id, app_pubkey, linked_at FROM team_app_link WHERE account_id = ?").use { statement ->
            statement.setUuid(1, accountId)
            statement.executeQuery().use { rows -> if (rows.next()) TeamAppLink(rows.uuid("account_id")!!, rows.getString("app_pubkey"), rows.instant("linked_at")!!) else null }
        }
    }

    /**
     * Links [appPubkey] (64 lowercase hexadecimal characters) to [accountId]. The caller has verified that the
     * holder of the key asked for it (a signed request carrying a code of the account): a key therefore moves
     * with its holder, and any link it had with another account ends. False when two requests collided (the
     * application tries again).
     */
    fun set(accountId: UUID, appPubkey: String, now: Instant): Boolean {
        require(isHexKey(appPubkey)) { "A public key in hexadecimal" }
        return try {
            dataSource.transaction { connection ->
                // The links of removed accounts are useless: they go at the first occasion.
                connection.prepareStatement("DELETE FROM team_app_link WHERE account_id IN (SELECT id FROM team_account WHERE status = 'removed')").use { it.executeUpdate() }
                connection.prepareStatement("DELETE FROM team_app_link WHERE app_pubkey = ? AND account_id <> ?").use { statement ->
                    statement.setString(1, appPubkey)
                    statement.setUuid(2, accountId)
                    statement.executeUpdate()
                }
                connection.prepareStatement(
                    "INSERT INTO team_app_link (account_id, app_pubkey, linked_at) VALUES (?, ?, ?) " +
                        "ON CONFLICT (account_id) DO UPDATE SET app_pubkey = EXCLUDED.app_pubkey, linked_at = EXCLUDED.linked_at",
                ).use { statement ->
                    statement.setUuid(1, accountId)
                    statement.setString(2, appPubkey)
                    statement.setInstant(3, now)
                    statement.executeUpdate()
                }
                true
            }
        } catch (e: SQLException) {
            if (e.sqlState == UNIQUE_VIOLATION) false else throw e
        }
    }

    /** Removes the link of [accountId]; false when there was none. */
    fun remove(accountId: UUID): Boolean = dataSource.connection.use { connection ->
        connection.prepareStatement("DELETE FROM team_app_link WHERE account_id = ?").use { statement ->
            statement.setUuid(1, accountId)
            statement.executeUpdate() > 0
        }
    }

    /** Whether [appPubkey] is the application of an active team account. */
    fun isLinkedToActiveMember(appPubkey: String): Boolean = dataSource.connection.use { connection ->
        connection.prepareStatement(
            "SELECT 1 FROM team_app_link l JOIN team_account a ON a.id = l.account_id WHERE l.app_pubkey = ? AND a.status = 'active'",
        ).use { statement ->
            statement.setString(1, appPubkey)
            statement.executeQuery().use { it.next() }
        }
    }

    private companion object {
        const val UNIQUE_VIOLATION = "23505"
    }
}

/**
 * The one-time codes that prove, when an application asks to be linked, that its holder is signed in to the
 * back-office as a given member: shown once on « Mon application », typed in the application, valid ten
 * minutes, usable once. In memory only (a restart forgets them: the member asks for another one); only
 * their SHA-256 is kept. One code per account at a time.
 */
class TeamAppLinkCodes(private val clock: Clock) {
    private class Pending(val accountId: UUID, val expiresAt: Instant)

    private val pending = HashMap<String, Pending>()

    /** A fresh code for [accountId] (its previous one stops working), in two groups of four characters. */
    @Synchronized
    fun issue(accountId: UUID): String {
        val now = clock.instant()
        pending.values.removeIf { it.accountId == accountId || !it.expiresAt.isAfter(now) }
        val bytes = Tokens.randomBytes(CODE_LENGTH)
        val code = String(CharArray(CODE_LENGTH) { ALPHABET[(bytes[it].toInt() and 0xff) % ALPHABET.length] })
        pending[Tokens.hash(code)] = Pending(accountId, now.plusSeconds(VALIDITY_SECONDS))
        return code.chunked(4).joinToString("-")
    }

    /** The account that asked for [typed], once: null for an unknown, used or expired code. */
    @Synchronized
    fun redeem(typed: String): UUID? {
        val code = normalize(typed) ?: return null
        val found = pending.remove(Tokens.hash(code)) ?: return null
        return found.accountId.takeIf { found.expiresAt.isAfter(clock.instant()) }
    }

    companion object {
        /** Without the characters that are mistaken for one another (0 and O, 1 and I and L): 31 symbols, 8 of them. */
        const val ALPHABET: String = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        const val CODE_LENGTH: Int = 8
        const val VALIDITY_SECONDS: Long = 600

        /** The code as issued, from what a person typed (spaces, dashes, lowercase); null when it cannot be one. */
        fun normalize(typed: String): String? {
            if (typed.length > 40) return null
            val code = typed.uppercase().filter { it != '-' && !it.isWhitespace() }
            return code.takeIf { it.length == CODE_LENGTH && it.all(ALPHABET::contains) }
        }
    }
}

/**
 * The page « Mon application » of every member: ask for a code to type in one's application, see the linked
 * application, remove the link. The journal keeps the fact and the account, never any part of the key: the
 * link between a pseudonymous account and a member is readable only while it exists, in `team_app_link`.
 */
class TeamAppLinkSection(private val links: TeamAppLinks, private val codes: TeamAppLinkCodes) : BackOfficeSection {
    override val id: String = ID
    override val title: String = TeamAppLinkTexts.TITLE
    override val permission: String = Permissions.ACCOUNT_SELF

    override fun routes(routes: SectionRoutes) {
        routes.get("") { page(removed = query["ok"] == "removed", code = null) }
        // The code is shown in the answer to the post itself, never in an address.
        routes.post("code") { _ ->
            val code = codes.issue(actor.accountId)
            audit("code_issued", actor.accountId.toString())
            page(removed = false, code = code)
        }
        routes.post("retrait") { _ ->
            if (links.remove(actor.accountId)) audit("removed", actor.accountId.toString())
            redirect(query = "ok=removed")
        }
    }

    private suspend fun SectionContext.page(removed: Boolean, code: String?) {
        val link = links.of(actor.accountId)
        respondPage(title, if (removed) Notice(TeamAppLinkTexts.REMOVED) else null) {
            h1 { +title }
            p { +TeamAppLinkTexts.INTRO }
            if (code != null) {
                section(classes = "bo-notice") {
                    attributes["aria-labelledby"] = "bo-app-code"
                    h2 { id = "bo-app-code"; +TeamAppLinkTexts.CODE_TITLE }
                    p { strong { code(classes = "bo-code") { +code } } }
                    p { +TeamAppLinkTexts.CODE_HINT }
                }
            }
            section {
                attributes["aria-labelledby"] = "bo-app-steps"
                h2 { id = "bo-app-steps"; +TeamAppLinkTexts.STEPS_TITLE }
                ol {
                    li { +TeamAppLinkTexts.STEP_1 }
                    li { +TeamAppLinkTexts.STEP_2 }
                    li { +TeamAppLinkTexts.STEP_3 }
                }
                form(action = path("code"), method = FormMethod.post) {
                    csrfInput(this)
                    button(type = ButtonType.submit, classes = "bo-button") { +(if (code == null) TeamAppLinkTexts.CODE_BUTTON else TeamAppLinkTexts.CODE_AGAIN_BUTTON) }
                }
                p(classes = "bo-hint") { +TeamAppLinkTexts.WARNING }
            }
            if (link != null) {
                section {
                    attributes["aria-labelledby"] = "bo-app-current"
                    h2 { id = "bo-app-current"; +TeamAppLinkTexts.CURRENT_TITLE }
                    div {
                        p { code(classes = "bo-wrap") { +PublicKey.fromHex(link.appPubkey).npub } }
                        p {
                            +"${TeamAppLinkTexts.SINCE} "
                            dateTime(link.linkedAt)
                        }
                    }
                    form(action = path("retrait"), method = FormMethod.post) {
                        csrfInput(this)
                        button(type = ButtonType.submit, classes = "bo-button-secondary") { +TeamAppLinkTexts.REMOVE_BUTTON }
                    }
                }
            }
        }
    }

    companion object {
        const val ID: String = "application"
    }
}

@Serializable
data class TeamAppLinkResponse(val url: String)

@Serializable
data class TeamAppLinkRequest(val code: String)

/**
 * The only thing the public port says about the team, and only to the application of a member; both requests
 * are signed by the account of the application (NIP-98), so the key is always proven, never typed:
 *
 * - `POST /api/v1/team/link` with `{"code": "…"}`: links this application to the member who was just shown
 *   that code in the back-office; `200` with the address of the back-office, `404 bad_code` otherwise.
 * - `GET /api/v1/team/link`: `200` with the address when this key is the application of an active member,
 *   `404 not_linked` otherwise.
 *
 * `503 team_link_unavailable` when the back-office is off: an application never reads that as « unlinked ».
 * An application asks only after its holder chose « Équipe PPF » in « Mon espace »: the citizens'
 * applications never call these. [onLinked] writes the journal (the route has no session of the team).
 */
fun Route.teamAppLinkApi(
    links: TeamAppLinks?,
    codes: TeamAppLinkCodes?,
    backOfficeOrigin: String?,
    publicUrl: String?,
    clock: Clock = Clock.systemUTC(),
    onLinked: (UUID) -> Unit = {},
) {
    val replay = Nip98ReplayGuard()
    val perKey = RateLimiter(REQUESTS_PER_MINUTE)
    // Every guess of a code counts here, whatever key signs it: 40 bits of code against 20 tries a minute.
    val guesses = RateLimiter(CODE_TRIES_PER_MINUTE, maxTrackedKeys = 1)
    val json = Json { ignoreUnknownKeys = true }

    suspend fun RoutingCall.limited(budget: RateLimiter.Outcome): Boolean {
        if (budget !is RateLimiter.Outcome.Limited) return false
        response.header(HttpHeaders.RetryAfter, budget.retryAfterSeconds.toString())
        respond(HttpStatusCode.TooManyRequests, ApiError("rate_limited", "Too many requests; try again later."))
        return true
    }

    /** The key behind the NIP-98 authorization of this request, or null after answering 401 or 429. */
    suspend fun RoutingCall.account(body: String?): String? {
        val now = clock.instant().epochSecond
        val path = request.uri
        val matches: (String) -> Boolean = { u -> publicUrl?.let { u == it + path } ?: (u.substringAfter("://").substringAfter('/', "").let { "/$it" } == path) }
        return when (val result = Nip98.verify(request.headers[HttpHeaders.Authorization], matches, request.httpMethod.value, body?.encodeToByteArray(), now)) {
            is Nip98.Result.Invalid -> {
                respond(HttpStatusCode.Unauthorized, ApiError(result.reason, "The NIP-98 authorization is missing or invalid."))
                null
            }
            is Nip98.Result.Valid -> when {
                !synchronized(replay) { replay.firstUse(result.eventId, now) } -> {
                    respond(HttpStatusCode.Unauthorized, ApiError("replayed_authorization", "This authorization was already used."))
                    null
                }
                limited(perKey.tryAcquire(result.pubkey)) -> null
                else -> result.pubkey
            }
        }
    }

    suspend fun RoutingCall.unavailable() = respond(HttpStatusCode.ServiceUnavailable, ApiError("team_link_unavailable", "The team back-office is not available on this server."))

    get(TEAM_LINK_PATH) {
        if (links == null || backOfficeOrigin == null) return@get call.unavailable()
        val pubkey = call.account(null) ?: return@get
        if (!withContext(Dispatchers.IO) { links.isLinkedToActiveMember(pubkey) }) {
            return@get call.respond(HttpStatusCode.NotFound, ApiError("not_linked", "This application is not linked to a team account."))
        }
        call.response.header(HttpHeaders.CacheControl, "no-store")
        call.respond(TeamAppLinkResponse(backOfficeOrigin))
    }

    post(TEAM_LINK_PATH) {
        if (links == null || codes == null || backOfficeOrigin == null) return@post call.unavailable()
        if ((call.request.contentLength() ?: 0) > LINK_MAX_BODY_BYTES) return@post call.respond(HttpStatusCode.PayloadTooLarge, ApiError("too_large", "The body is too large."))
        val body = call.receiveText()
        if (body.length > LINK_MAX_BODY_BYTES) return@post call.respond(HttpStatusCode.PayloadTooLarge, ApiError("too_large", "The body is too large."))
        val pubkey = call.account(body) ?: return@post
        if (call.limited(guesses.tryAcquire("all"))) return@post
        val badCode = suspend { call.respond(HttpStatusCode.NotFound, ApiError("bad_code", "This code is unknown, already used or expired.")) }
        val typed = runCatching { json.decodeFromString(TeamAppLinkRequest.serializer(), body).code }.getOrNull() ?: return@post badCode()
        val accountId = codes.redeem(typed) ?: return@post badCode()
        val linked = withContext(Dispatchers.IO) {
            // An account cut or removed since the code was shown links nothing.
            links.set(accountId, pubkey, clock.nowSeconds()) && links.isLinkedToActiveMember(pubkey).also { active -> if (active) onLinked(accountId) else links.remove(accountId) }
        }
        if (!linked) return@post badCode()
        call.response.header(HttpHeaders.CacheControl, "no-store")
        call.respond(TeamAppLinkResponse(backOfficeOrigin))
    }
}

const val TEAM_LINK_PATH: String = "/api/v1/team/link"
private const val REQUESTS_PER_MINUTE: Int = 6
private const val CODE_TRIES_PER_MINUTE: Int = 20
private const val LINK_MAX_BODY_BYTES: Long = 512

/** The French texts of « Mon application » (kept apart from [BackOfficeTexts]). */
object TeamAppLinkTexts {
    const val TITLE: String = "Mon application"
    const val INTRO: String =
        "Reliez votre application PPF à votre compte de l’équipe : l’entrée « Administration » apparaît alors à la fin de son menu et ouvre cet espace. " +
            "Ce lien ne donne aucun droit : la connexion par clé d’accès reste demandée ici."
    const val STEPS_TITLE: String = "Comment faire"
    const val STEP_1: String = "Demandez un code ci-dessous. Il est valable dix minutes et ne sert qu’une fois."
    const val STEP_2: String = "Dans l’application, ouvrez « Mon espace », puis « Équipe PPF », tout en bas."
    const val STEP_3: String = "Saisissez le code et touchez « Activer l’accès à l’administration »."
    const val CODE_BUTTON: String = "Obtenir un code"
    const val CODE_AGAIN_BUTTON: String = "Obtenir un autre code"
    const val CODE_TITLE: String = "Votre code"
    const val CODE_HINT: String = "Saisissez-le dans l’application dans les dix minutes. Il ne s’affichera plus : en cas de besoin, demandez-en un autre."
    const val CURRENT_TITLE: String = "Application reliée"
    const val SINCE: String = "Reliée depuis le"
    const val REMOVE_BUTTON: String = "Retirer le lien"
    const val WARNING: String =
        "À savoir : le serveur saura que le compte de cette application appartient à un membre de l’équipe. Si vous préférez garder votre compte personnel à part, utilisez un compte de l’application réservé à votre rôle dans l’équipe."
    const val REMOVED: String = "Lien retiré. L’entrée « Administration » disparaîtra de l’application à sa prochaine ouverture."
}
