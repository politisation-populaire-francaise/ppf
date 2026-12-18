package org.politisationpopulairefrancaise.web

import io.ktor.http.HttpStatusCode
import io.ktor.server.html.respondHtml
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.html.a
import kotlinx.html.article
import kotlinx.html.code
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.time
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.signing.isLowercaseHex
import org.politisationpopulairefrancaise.core.social.SocialProfile
import org.politisationpopulairefrancaise.core.social.SocialVideos
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One item of the page of an account: a publication of its own, or one it relayed (with the date of the relay). */
data class ProfileItem(val event: SignedEvent, val relayedAt: Long? = null) {
    val shownAt: Long get() = relayedAt ?: event.createdAt
}

/** What the site shows of an account: its published profile, if any, and its publications and relays, newest first. */
data class SiteProfile(val pubkey: String, val profile: SocialProfile?, val items: List<ProfileItem>)

/** The page of an account; the moderation's withheld contents are never in it. */
fun interface ProfileSource {
    suspend fun profile(pubkeyHex: String): SiteProfile
}

/** Pages of accounts: `/fil/profil/<npub>`. */
const val PROFILE_PATH: String = "/fil/profil"

/** The address of the page of [pubkeyHex] on the site. */
fun profilePath(pubkeyHex: String): String = "$PROFILE_PATH/" + (runCatching { PublicKey.fromHex(pubkeyHex).npub }.getOrNull() ?: pubkeyHex)

private val DATE = DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH'h'mm", Locale.FRENCH).withZone(ZoneId.of("Europe/Paris"))

/**
 * The page of an account on the site (S-13, S-123), readable without JavaScript: its pseudonym and
 * presentation when it published them, its key, then its publications and relays. Never the accounts it
 * follows nor what it saved: they stay on its devices, the server does not have them.
 */
fun Route.profilePage(source: ProfileSource?) {
    get("$PROFILE_PATH/{key}") {
        val hex = keyOf(call.parameters["key"].orEmpty())
        if (hex == null || source == null) {
            call.respondHtml(HttpStatusCode.NotFound) {
                siteLayout(pageTitle = "Compte introuvable", currentSpace = Space.FIL, currentPath = PROFILE_PATH) {
                    h1 { +"Compte introuvable" }
                    p { +"Cette adresse ne désigne aucun compte. Une adresse de compte commence par « npub1 »." }
                }
            }
            return@get
        }
        val page = source.profile(hex)
        val npub = runCatching { PublicKey.fromHex(hex).npub }.getOrDefault(hex)
        val name = page.profile?.name?.takeIf { it.isNotBlank() } ?: (npub.take(12) + "…" + npub.takeLast(6))
        call.respondHtml {
            siteLayout(pageTitle = name, currentSpace = Space.FIL, currentPath = PROFILE_PATH) {
                h1 { +name }
                page.profile?.about?.takeIf { it.isNotBlank() }?.let { about -> p(classes = "profile-about") { +about } }
                p(classes = "muted") {
                    +"Clé publique du compte : "
                    code { +npub }
                }
                p(classes = "muted") {
                    +"Ses votes, ses soutiens, les comptes qu’il suit et ses enregistrés : jamais visibles. Ils restent sur ses appareils. "
                    +"Pour suivre ce compte ou le signaler, ouvrez sa page dans l’application Politisation Populaire Française : la liste de vos comptes suivis reste sur votre appareil. "
                    a(href = "/signaler") { +"Procédure de signalement" }
                }
                h2 { +"Publications et relais" }
                if (page.items.isEmpty()) p(classes = "muted") { +"Aucune publication pour l’instant." }
                section(classes = "profile-posts") {
                    for (item in page.items.take(PAGE_SIZE)) {
                        val event = item.event
                        article(classes = "profile-post") {
                            p(classes = "video-meta") {
                                if (item.relayedAt != null) {
                                    +"Relayé · "
                                    a(href = profilePath(event.pubkey)) { +shortKey(event.pubkey) }
                                    +" · "
                                }
                                time {
                                    attributes["datetime"] = Instant.ofEpochSecond(item.shownAt).toString()
                                    +DATE.format(Instant.ofEpochSecond(item.shownAt))
                                }
                            }
                            if (event.content.isNotBlank()) p { +event.content.trim() }
                            SocialVideos.firstVideo(event)?.let { video ->
                                p(classes = "muted") { a(href = "${SocialVideos.PATH}/${video.sha256}") { +"Voir la vidéo" } }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The hex key named by an `npub1…` or a 64-character hex key; null for anything else. */
internal fun keyOf(value: String): String? = when {
    isLowercaseHex(value, 64) -> value
    value.startsWith("npub1") -> runCatching { PublicKey.fromNpub(value).hex }.getOrNull()
    else -> null
}

private const val PAGE_SIZE = 50

private fun shortKey(hex: String): String = runCatching { PublicKey.fromHex(hex).npub }.getOrNull()?.let { it.take(12) + "…" + it.takeLast(6) } ?: hex.take(8)
