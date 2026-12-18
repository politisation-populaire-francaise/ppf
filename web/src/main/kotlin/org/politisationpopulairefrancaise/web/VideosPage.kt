package org.politisationpopulairefrancaise.web

import io.ktor.server.html.respondHtml
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.html.a
import kotlinx.html.article
import kotlinx.html.h1
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.time
import kotlinx.html.video
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.social.SocialVideos
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** The publications of the feed that show a video, newest first (D-280); those withheld by the moderation are never served. */
fun interface VideoPostsSource {
    suspend fun videos(): List<SignedEvent>
}

/** The address of the view « Vidéos » of « Ensemble » on the site. */
const val VIDEOS_PATH: String = "/fil/videos"

private val DATE = DateTimeFormatter.ofPattern("d MMMM yyyy 'à' HH'h'mm", Locale.FRENCH).withZone(ZoneId.of("Europe/Paris"))

/**
 * « Vidéos » on the site: the published videos, each in the browser's own player (no script, nothing
 * starts by itself, nothing is downloaded before the play button: `preload="none"`, for weak
 * connections). The file comes from our server only.
 */
fun Route.videosPage(source: VideoPostsSource?) {
    get(VIDEOS_PATH) {
        val posts = source?.videos().orEmpty().filter(SocialVideos::hasIndexedVideo).take(PAGE_SIZE)
        call.respondHtml {
            siteLayout(pageTitle = "Vidéos", currentSpace = Space.FIL, currentPath = VIDEOS_PATH) {
                h1 { +"Vidéos" }
                p {
                    +"Les vidéos publiées par les citoyens et les collectifs dans le fil d’« Ensemble ». "
                    +"Rien ne se lance tout seul et rien n’est téléchargé avant d’appuyer sur lecture. "
                    +"Pour publier une vidéo, utilisez l’application (Android ou ordinateur) : les informations cachées du fichier (lieu, date, modèle du téléphone) y sont retirées avant l’envoi."
                }
                if (posts.isEmpty()) {
                    p(classes = "muted") { +"Aucune vidéo publiée pour l’instant." }
                }
                section(classes = "video-list") {
                    for (event in posts) {
                        val video = SocialVideos.firstVideo(event) ?: continue
                        article(classes = "video-post") {
                            p(classes = "video-meta") {
                                a(href = profilePath(event.pubkey)) { +shortKey(event.pubkey) }
                                +" · "
                                time {
                                    attributes["datetime"] = Instant.ofEpochSecond(event.createdAt).toString()
                                    +DATE.format(Instant.ofEpochSecond(event.createdAt))
                                }
                            }
                            video(classes = "video-player") {
                                attributes["controls"] = "controls"
                                attributes["preload"] = "none"
                                attributes["playsinline"] = "playsinline"
                                attributes["src"] = "${SocialVideos.PATH}/${video.sha256}"
                                attributes["type"] = video.mimeType
                                // Shown by browsers that cannot play the file.
                                +"Votre navigateur ne lit pas cette vidéo."
                            }
                            p(classes = "muted") { a(href = "${SocialVideos.PATH}/${video.sha256}") { +"Télécharger la vidéo" } }
                            if (event.content.isNotBlank()) p(classes = "video-caption") { +event.content.trim() }
                            p(classes = "muted") {
                                +(video.durationSeconds?.let { "Durée : ${it / 60} min ${(it % 60).toString().padStart(2, '0')} s · " } ?: "")
                                +"${(video.size + 999_999) / 1_000_000} Mo"
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val PAGE_SIZE = 30

private fun shortKey(hex: String): String = runCatching { PublicKey.fromHex(hex).npub }.getOrNull()?.let { it.take(12) + "…" + it.takeLast(6) } ?: hex.take(8)
