package org.politisationpopulairefrancaise.server.backoffice

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.request.uri
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.InputType
import kotlinx.html.button
import kotlinx.html.code
import kotlinx.html.div
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.li
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.serialization.Serializable
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.urne.Nip98
import org.politisationpopulairefrancaise.core.urne.Nip98ReplayGuard
import org.politisationpopulairefrancaise.server.api.ApiError
import org.politisationpopulairefrancaise.server.relay.RateLimiter
import java.time.Clock
import java.time.Instant
import java.util.UUID
import javax.sql.DataSource

/** The application linked to a team account: its public key (hex) and when the member gave it. */
data class TeamAppLink(val accountId: UUID, val appPubkey: String, val linkedAt: Instant)

/**
 * « Mon application » (D-258): the public key of the application of a team member, so that this application
 * shows « Administration » at the end of its menu. The link opens no right: the back-office keeps its own
 * sign-in and its tunnel. Table `team_app_link` (V24).
 */
class TeamAppLinks(private val dataSource: DataSource) {
    sealed interface SetOutcome {
        data object Done : SetOutcome

        /** The key is already linked to another account. */
        data object Taken : SetOutcome
    }

    fun of(accountId: UUID): TeamAppLink? = dataSource.connection.use { connection ->
        connection.prepareStatement("SELECT account_id, app_pubkey, linked_at FROM team_app_link WHERE account_id = ?").use { statement ->
            statement.setUuid(1, accountId)
            statement.executeQuery().use { rows -> if (rows.next()) TeamAppLink(rows.uuid("account_id")!!, rows.getString("app_pubkey"), rows.instant("linked_at")!!) else null }
        }
    }

    /** Links [appPubkey] (64 lowercase hexadecimal characters) to [accountId], replacing its previous link. */
    fun set(accountId: UUID, appPubkey: String, now: Instant): SetOutcome = dataSource.transaction { connection ->
        require(isHexKey(appPubkey)) { "A public key in hexadecimal" }
        // The links of removed accounts are useless: they go at the first occasion.
        connection.prepareStatement("DELETE FROM team_app_link WHERE account_id IN (SELECT id FROM team_account WHERE status = 'removed')").use { it.executeUpdate() }
        val taken = connection.prepareStatement("SELECT 1 FROM team_app_link WHERE app_pubkey = ? AND account_id <> ?").use { statement ->
            statement.setString(1, appPubkey)
            statement.setUuid(2, accountId)
            statement.executeQuery().use { it.next() }
        }
        if (taken) return@transaction SetOutcome.Taken
        connection.prepareStatement(
            "INSERT INTO team_app_link (account_id, app_pubkey, linked_at) VALUES (?, ?, ?) " +
                "ON CONFLICT (account_id) DO UPDATE SET app_pubkey = EXCLUDED.app_pubkey, linked_at = EXCLUDED.linked_at",
        ).use { statement ->
            statement.setUuid(1, accountId)
            statement.setString(2, appPubkey)
            statement.setInstant(3, now)
            statement.executeUpdate()
        }
        SetOutcome.Done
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
}

/**
 * The page « Mon application » of every member: give the public key of one's application, see it, remove it.
 * Each change goes to the journal (the key itself is public, it is written there shortened).
 */
class TeamAppLinkSection(private val links: TeamAppLinks, private val clock: Clock) : BackOfficeSection {
    override val id: String = ID
    override val title: String = TeamAppLinkTexts.TITLE
    override val permission: String = Permissions.ACCOUNT_SELF

    override fun routes(routes: SectionRoutes) {
        routes.get("") {
            val link = links.of(actor.accountId)
            val notice = when (query["ok"]) {
                "linked" -> Notice(TeamAppLinkTexts.SAVED)
                "removed" -> Notice(TeamAppLinkTexts.REMOVED)
                else -> when (query["erreur"]) {
                    "key" -> Notice(TeamAppLinkTexts.BAD_KEY, error = true)
                    "taken" -> Notice(TeamAppLinkTexts.TAKEN, error = true)
                    else -> null
                }
            }
            respondPage(title, notice) {
                h1 { +title }
                p { +TeamAppLinkTexts.INTRO }
                section {
                    attributes["aria-labelledby"] = "bo-app-steps"
                    h2 { id = "bo-app-steps"; +TeamAppLinkTexts.STEPS_TITLE }
                    ol {
                        li { +TeamAppLinkTexts.STEP_1 }
                        li { +TeamAppLinkTexts.STEP_2 }
                        li { +TeamAppLinkTexts.STEP_3 }
                    }
                }
                if (link != null) {
                    section {
                        attributes["aria-labelledby"] = "bo-app-current"
                        h2 { id = "bo-app-current"; +TeamAppLinkTexts.CURRENT_TITLE }
                        p { code(classes = "bo-wrap") { +PublicKey.fromHex(link.appPubkey).npub } }
                        p {
                            +"${TeamAppLinkTexts.SINCE} "
                            dateTime(link.linkedAt)
                        }
                        form(action = path("retrait"), method = FormMethod.post) {
                            csrfInput(this)
                            button(type = ButtonType.submit, classes = "bo-button-secondary") { +TeamAppLinkTexts.REMOVE_BUTTON }
                        }
                    }
                }
                section {
                    attributes["aria-labelledby"] = "bo-app-form"
                    h2 { id = "bo-app-form"; +(if (link == null) TeamAppLinkTexts.FORM_TITLE else TeamAppLinkTexts.REPLACE_TITLE) }
                    form(action = path("lien"), method = FormMethod.post) {
                        csrfInput(this)
                        div(classes = "bo-field") {
                            label {
                                htmlFor = "bo-app-key"
                                +TeamAppLinkTexts.KEY_LABEL
                            }
                            input(type = InputType.text, name = "cle") {
                                id = "bo-app-key"
                                required = true
                                maxLength = "80"
                                attributes["autocomplete"] = "off"
                                attributes["spellcheck"] = "false"
                                attributes["aria-describedby"] = "bo-app-key-hint"
                            }
                            p(classes = "bo-hint") {
                                id = "bo-app-key-hint"
                                +TeamAppLinkTexts.KEY_HINT
                            }
                        }
                        button(type = ButtonType.submit, classes = "bo-button") { +TeamAppLinkTexts.SAVE_BUTTON }
                    }
                    p(classes = "bo-hint") { +TeamAppLinkTexts.WARNING }
                }
            }
        }
        routes.post("lien") { form ->
            val key = parseKey(form["cle"]) ?: return@post redirect(query = "erreur=key")
            when (links.set(actor.accountId, key, clock.nowSeconds())) {
                TeamAppLinks.SetOutcome.Taken -> redirect(query = "erreur=taken")
                TeamAppLinks.SetOutcome.Done -> {
                    audit("linked", actor.accountId.toString(), details = mapOf("key_start" to key.take(12)))
                    redirect(query = "ok=linked")
                }
            }
        }
        routes.post("retrait") { _ ->
            if (links.remove(actor.accountId)) audit("removed", actor.accountId.toString())
            redirect(query = "ok=removed")
        }
    }

    companion object {
        const val ID: String = "application"

        /** The hexadecimal form of an `npub1…` or of 64 hexadecimal characters; null for anything else. */
        fun parseKey(value: String?): String? {
            val text = value?.trim().orEmpty()
            if (text.isEmpty() || text.length > 80) return null
            return runCatching { if (text.startsWith("npub1")) PublicKey.fromNpub(text).hex else text.lowercase() }.getOrNull()?.takeIf(::isHexKey)
        }
    }
}

@Serializable
data class TeamAppLinkResponse(val url: String)

/**
 * The only thing the public port says about the team, and only to the application of a member:
 * `GET /api/v1/team/link`, signed by the account of the application (NIP-98). `200` with the address of the
 * back-office when this key is the application of an active member, `404 not_linked` otherwise. An
 * application asks only after its holder chose « Équipe PPF » in « Mon espace »: the citizens' applications
 * never call it.
 */
fun Route.teamAppLinkApi(links: TeamAppLinks?, backOfficeOrigin: String?, publicUrl: String?, clock: Clock = Clock.systemUTC()) {
    val replay = Nip98ReplayGuard()
    val perKey = RateLimiter(REQUESTS_PER_MINUTE)
    get(TEAM_LINK_PATH) {
        val notLinked = suspend { call.respond(HttpStatusCode.NotFound, ApiError("not_linked", "This application is not linked to a team account.")) }
        if (links == null || backOfficeOrigin == null) return@get notLinked()
        val now = clock.instant().epochSecond
        val path = call.request.uri
        val matches: (String) -> Boolean = { u -> publicUrl?.let { u == it + path } ?: (u.substringAfter("://").substringAfter('/', "").let { "/$it" } == path) }
        val pubkey = when (val result = Nip98.verify(call.request.headers[HttpHeaders.Authorization], matches, "GET", null, now)) {
            is Nip98.Result.Invalid -> return@get call.respond(HttpStatusCode.Unauthorized, ApiError(result.reason, "The NIP-98 authorization is missing or invalid."))
            is Nip98.Result.Valid -> {
                if (!synchronized(replay) { replay.firstUse(result.eventId, now) }) {
                    return@get call.respond(HttpStatusCode.Unauthorized, ApiError("replayed_authorization", "This authorization was already used."))
                }
                result.pubkey
            }
        }
        when (val budget = perKey.tryAcquire(pubkey)) {
            is RateLimiter.Outcome.Limited -> {
                call.response.header(HttpHeaders.RetryAfter, budget.retryAfterSeconds.toString())
                return@get call.respond(HttpStatusCode.TooManyRequests, ApiError("rate_limited", "Too many requests from this account; try again later."))
            }
            RateLimiter.Outcome.Allowed -> Unit
        }
        val linked = withContext(Dispatchers.IO) { links.isLinkedToActiveMember(pubkey) }
        if (!linked) return@get notLinked()
        call.response.header(HttpHeaders.CacheControl, "no-store")
        call.respond(TeamAppLinkResponse(backOfficeOrigin))
    }
}

const val TEAM_LINK_PATH: String = "/api/v1/team/link"
private const val REQUESTS_PER_MINUTE: Int = 6

/** The French texts of « Mon application » (kept apart from [BackOfficeTexts]). */
object TeamAppLinkTexts {
    const val TITLE: String = "Mon application"
    const val INTRO: String =
        "Reliez votre application PPF à votre compte de l’équipe : l’entrée « Administration » apparaît alors à la fin de son menu et ouvre cet espace. " +
            "Ce lien ne donne aucun droit : la connexion par clé d’accès reste demandée ici."
    const val STEPS_TITLE: String = "Comment faire"
    const val STEP_1: String = "Dans l’application, ouvrez « Mon espace » puis « Équipe PPF » et copiez votre clé publique (elle commence par npub1)."
    const val STEP_2: String = "Collez-la ci-dessous et enregistrez."
    const val STEP_3: String = "Revenez dans l’application et touchez « Activer l’accès à l’administration »."
    const val CURRENT_TITLE: String = "Application reliée"
    const val SINCE: String = "Reliée depuis le"
    const val REMOVE_BUTTON: String = "Retirer le lien"
    const val FORM_TITLE: String = "Relier mon application"
    const val REPLACE_TITLE: String = "Relier une autre application"
    const val KEY_LABEL: String = "Clé publique de mon application"
    const val KEY_HINT: String = "Elle commence par npub1. Ce n’est jamais votre phrase secrète : ne la saisissez nulle part."
    const val SAVE_BUTTON: String = "Enregistrer"
    const val WARNING: String =
        "À savoir : le serveur saura que cette clé appartient à un membre de l’équipe. Si vous préférez garder votre compte personnel à part, utilisez un compte de l’application réservé à votre rôle dans l’équipe."
    const val SAVED: String = "Application reliée. Activez maintenant l’accès dans l’application."
    const val REMOVED: String = "Lien retiré. L’entrée « Administration » disparaîtra de l’application à sa prochaine ouverture."
    const val BAD_KEY: String = "Cette clé n’est pas reconnue. Copiez la clé publique affichée dans l’application (npub1…)."
    const val TAKEN: String = "Cette clé est déjà reliée à un autre compte de l’équipe."
}
