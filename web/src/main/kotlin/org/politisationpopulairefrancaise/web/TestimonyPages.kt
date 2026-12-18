package org.politisationpopulairefrancaise.web

import io.ktor.http.HttpStatusCode
import io.ktor.server.html.respondHtml
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import kotlinx.html.FlowContent
import kotlinx.html.HTML
import kotlinx.html.a
import kotlinx.html.article
import kotlinx.html.div
import kotlinx.html.dd
import kotlinx.html.dl
import kotlinx.html.dt
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.id
import kotlinx.html.img
import kotlinx.html.li
import kotlinx.html.ol
import kotlinx.html.p
import kotlinx.html.section
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.time
import kotlinx.html.ul
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.agir.AgirFormats
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.calls.CallResponse
import org.politisationpopulairefrancaise.core.agir.calls.CallType
import org.politisationpopulairefrancaise.core.agir.poster.AgirLinks
import org.politisationpopulairefrancaise.core.agir.testimonies.PublicTestimony
import org.politisationpopulairefrancaise.core.time.CivilDate
import java.net.URLEncoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Where the pages of the testimonies read the published testimonies (signed by an editorial key after review). */
fun interface TestimoniesSource {
    suspend fun testimonies(): List<PublicTestimony>
}

/** The addresses of the pages of the testimonies on the site. */
object TestimonyPaths {
    const val TESTIFY: String = "/agir/temoigner"
    const val PUBLISHED: String = "/agir/temoignages"
    const val FOLLOW_UP_ANCHOR: String = "suivi"

    /** The list of the open calls for witnesses (the filter of `/agir/appels` by type). */
    val CALLS_FOR_WITNESSES: String = "${AgirLinks.CALLS}?type=${CallType.TEMOINS.tagValue}"

    fun of(testimony: PublicTestimony): String = "$PUBLISHED/${URLEncoder.encode(testimony.slug, Charsets.UTF_8)}"

    /** « Je témoigne » for a call: the page that explains how to answer it in the application. */
    fun answering(call: Call): String = "$TESTIFY?appel=${URLEncoder.encode(call.address.toString(), Charsets.UTF_8)}"
}

private val PUBLISHED_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH)
private val PARIS_ZONE: ZoneId = ZoneId.of(AgirFormats.TIME_ZONE)
private const val MAX_ADDRESS_LENGTH: Int = 400

/** True for a call that asks for testimonies (its answer is « Témoigner »). */
fun Call.asksForTestimonies(): Boolean = type.response == CallResponse.TESTIFY

/** The open calls for witnesses, the nearest deadline first. */
fun openCallsForWitnesses(calls: List<Call>, now: Long = Instant.now().epochSecond): List<Call> = calls
    .filter { it.asksForTestimonies() && it.isOpen && (it.deadline == null || it.deadline!! >= now) }
    .sortedWith(compareBy<Call> { it.deadline ?: Long.MAX_VALUE }.thenBy { it.displayTitle })

/** The published testimony with [slug] (the `d` identifier), the newest when two share it; null when none. */
fun testimonyBySlug(slug: String, all: List<PublicTestimony>): PublicTestimony? =
    all.filter { it.slug == slug }.maxByOrNull { it.publishedAt }

/**
 * The pages of « Témoigner » readable without JavaScript: how to testify (`/agir/temoigner`, only in the application,
 * since the site cannot encrypt anything without script), the published testimonies (`/agir/temoignages`) and the page
 * of one of them (`/agir/temoignages/<identifier>`). The site never receives a testimony: no form here sends one.
 */
fun Route.testimonyPages(testimonies: TestimoniesSource?, calls: CallsSource?) {
    get(TestimonyPaths.TESTIFY) {
        val open = calls?.calls()?.let { openCallsForWitnesses(it) }.orEmpty()
        // Only an address that names one of the open calls is used: nothing typed in the address bar is shown back.
        val wanted = call.request.queryParameters["appel"]?.trim()?.take(MAX_ADDRESS_LENGTH)
        val answering = wanted?.let { address -> open.firstOrNull { it.address.toString() == address } }
        call.respondHtml { testifyDocument(open, answering, hasPublished = testimonies != null) }
    }
    if (testimonies != null) {
        get(TestimonyPaths.PUBLISHED) {
            val all = testimonies.testimonies()
            call.respondHtml { testimoniesDocument(all) }
        }
        get("${TestimonyPaths.PUBLISHED}/{slug}") {
            val found = testimonyBySlug(call.parameters["slug"].orEmpty(), testimonies.testimonies())
            if (found == null) {
                call.respondHtml(HttpStatusCode.NotFound) { testimonyNotFoundDocument() }
            } else {
                val answered = found.callAddress?.let { address -> calls?.calls()?.firstOrNull { it.address.toString() == address } }
                call.respondHtml { testimonyDocument(found, answered) }
            }
        }
    }
}

/** How to testify: only in the application, why, what happens to a testimony, the open calls for witnesses. */
fun HTML.testifyDocument(openCalls: List<Call>, answering: Call?, hasPublished: Boolean = true) {
    siteLayout(pageTitle = "Témoigner", currentSpace = Space.AGIR, currentPath = TestimonyPaths.TESTIFY) {
        h1 { +"Témoigner" }
        p(classes = "lead") { +"Vous avez vu ou vécu quelque chose qui doit être connu ? Racontez-le avec une photo si vous en avez une. Votre témoignage est relu et anonymisé par l’équipe de modération avant toute publication." }
        if (answering != null) {
            section(classes = "tint tint-green") {
                attributes["aria-labelledby"] = "reponse-appel"
                h2 { id = "reponse-appel"; +"Vous répondez à l’appel « ${answering.title.trim()} »" }
                p { +"Ouvrez cet appel dans l’application Politisation Populaire Française, puis touchez « Je témoigne ». Votre témoignage sera rattaché à cet appel." }
                p { a(href = callPath(answering)) { +"Relire l’appel" } }
            }
        }
        section {
            attributes["aria-labelledby"] = "ou-temoigner"
            h2 { id = "ou-temoigner"; +"On témoigne dans l’application, pas sur le site" }
            p { +"Le site fonctionne sans JavaScript : il ne peut rien chiffrer. Un témoignage envoyé depuis le site partirait en clair, c’est pourquoi le site ne propose aucun formulaire pour témoigner." }
            p { +"Dans l’application, votre récit et votre photo sont chiffrés sur votre téléphone, avant l’envoi, pour la seule équipe de modération. Notre serveur ne voit qu’une enveloppe fermée." }
            p(classes = "app-only") { +"Disponible dans l’application Politisation Populaire Française." }
        }
        section {
            attributes["aria-labelledby"] = "etapes"
            h2 { id = "etapes"; +"Ce qui se passe quand vous témoignez" }
            ol {
                li { +"Les métadonnées de la photo (lieu GPS, date, modèle du téléphone) sont effacées sur votre téléphone, avant l’envoi. Vous pouvez aussi flouter les visages." }
                li { +"Le récit et la photo sont chiffrés sur votre téléphone pour l’équipe de modération." }
                li { +"Une personne de l’équipe relit le témoignage et retire ce qui pourrait identifier quelqu’un. Rien n’est publié sans cette relecture humaine." }
                li { +"S’il est publié, le témoignage paraît sans votre nom ni votre pseudonyme. La liste des personnes qui ont témoigné n’est jamais publique." }
            }
        }
        section {
            attributes["aria-labelledby"] = "original"
            h2 { id = "original"; +"L’original pour les avocats partenaires" }
            p { +"Si vous le souhaitez, vous pouvez confier l’original intact de votre photo, utile comme preuve. Il est chiffré à part, pour la conservation des preuves que seuls les avocats partenaires peuvent ouvrir ; l’équipe de modération n’y a pas accès. Sinon, l’original reste sur votre téléphone." }
        }
        section {
            attributes["aria-labelledby"] = TestimonyPaths.FOLLOW_UP_ANCHOR
            h2 { id = TestimonyPaths.FOLLOW_UP_ANCHOR; +"Suivre mes témoignages" }
            p { +"Dans l’application, la rubrique « Mes témoignages » montre où en est chacun de vos dépôts, de l’envoi à la décision de l’équipe. Le site, lui, ne sait pas qui a témoigné." }
        }
        section {
            attributes["aria-labelledby"] = "appels-temoins"
            h2 { id = "appels-temoins"; +"Appels à témoins ouverts" }
            if (openCalls.isEmpty()) {
                p { +"Aucun appel à témoins n’est ouvert en ce moment. Vous pouvez témoigner sans répondre à un appel." }
            } else {
                ul {
                    openCalls.forEach { item ->
                        li {
                            a(href = callPath(item)) { +item.title.trim() }
                            +" · ${item.territory}"
                        }
                    }
                }
            }
            p { a(href = TestimonyPaths.CALLS_FOR_WITNESSES) { +"Tous les appels à témoins" } }
        }
        if (hasPublished) {
            p { a(href = TestimonyPaths.PUBLISHED) { +"Lire les témoignages publiés" } }
        }
    }
}

/** The published testimonies, newest first. */
fun HTML.testimoniesDocument(testimonies: List<PublicTestimony>) {
    val shown = testimonies.sortedByDescending { it.publishedAt }
    siteLayout(pageTitle = "Témoignages publiés", currentSpace = Space.AGIR, currentPath = TestimonyPaths.PUBLISHED, wide = true) {
        h1 { +"Témoignages publiés" }
        p(classes = "muted") { +"Relus et anonymisés par l’équipe de modération avant publication." }
        section {
            attributes["aria-labelledby"] = "temoignages-results"
            h2 {
                id = "temoignages-results"
                +when (shown.size) {
                    0 -> "Aucun témoignage publié pour le moment"
                    1 -> "1 témoignage publié"
                    else -> "${shown.size} témoignages publiés"
                }
            }
            div(classes = "object-grid") {
                shown.forEach { item ->
                    article(classes = "object-card") {
                        testimonyCover(item, thumbnail = true)
                        div(classes = "object-body") {
                            testimonyKicker(item)
                            h3 { a(href = TestimonyPaths.of(item)) { +item.title } }
                        }
                    }
                }
            }
        }
        p { a(href = TestimonyPaths.TESTIFY) { +"Comment témoigner" } }
    }
}

/** One published testimony: its text, when and where, its photos, the call it answers. */
fun HTML.testimonyDocument(item: PublicTestimony, answered: Call?) {
    siteLayout(pageTitle = item.title, currentSpace = Space.AGIR, currentPath = TestimonyPaths.PUBLISHED) {
        p { a(href = TestimonyPaths.PUBLISHED) { +"Tous les témoignages" } }
        article(classes = "object-card") {
            div(classes = "cover cover-green") { icon("camera") }
            div(classes = "object-body") {
                testimonyKicker(item)
                h1 { +item.title }
                dl {
                    item.factDate?.let { day -> dt { +"Date des faits" }; dd { +(frenchDay(day) + (item.factTime?.let { " à $it" } ?: "")) } }
                    if (item.factDate == null) item.factTime?.let { hour -> dt { +"Heure des faits" }; dd { +hour } }
                    item.place?.let { place -> dt { +"Lieu" }; dd { +place } }
                    dt { +"Publié le" }
                    dd { publishedDay(item.publishedAt) }
                }
                item.text.lines().filter { it.isNotBlank() }.forEach { line -> p { +line.trim() } }
            }
        }
        if (item.photos.isNotEmpty()) {
            section {
                attributes["aria-labelledby"] = "photos"
                h2 { id = "photos"; +(if (item.photos.size == 1) "Photo" else "Photos") }
                item.photos.forEachIndexed { index, photo ->
                    div(classes = "cover") {
                        img(src = photo.path, alt = photoAlt(item, index)) {
                            photo.width?.let { width = it.toString() }
                            photo.height?.let { height = it.toString() }
                            attributes["loading"] = "lazy"
                        }
                    }
                }
            }
        }
        p(classes = "muted") { +"Ce témoignage a été relu et anonymisé par l’équipe de modération avant sa publication. Les métadonnées de la photo ont été effacées sur le téléphone du témoin." }
        if (answered != null) {
            p {
                +"En réponse à l’appel à témoins "
                a(href = callPath(answered)) { +"« ${answered.title.trim()} »" }
            }
        }
        p { a(href = TestimonyPaths.TESTIFY) { +"Témoigner à votre tour" } }
    }
}

/**
 * The section of the page of a call for witnesses: the testimonies published in answer, never who testified,
 * and « Je témoigne ».
 */
internal fun FlowContent.callTestimoniesSection(item: Call, answers: List<PublicTestimony>) {
    section {
        attributes["aria-labelledby"] = "temoignages-publies"
        h2 { id = "temoignages-publies"; +"Témoignages publiés en réponse" }
        if (answers.isEmpty()) {
            p { +"Aucun témoignage n’a encore été publié en réponse à cet appel." }
        } else {
            ul {
                answers.forEach { answer ->
                    li {
                        a(href = TestimonyPaths.of(answer)) { +answer.title }
                        answer.factDate?.let { +" · ${frenchDay(it)}" }
                        answer.place?.let { +" · $it" }
                    }
                }
            }
        }
        p(classes = "muted") { +"Chaque témoignage est relu et anonymisé avant publication. La liste des personnes qui ont témoigné n’est jamais publique." }
        p { a(href = TestimonyPaths.answering(item)) { strong { +"Je témoigne" } } }
    }
}

private fun FlowContent.testimonyCover(item: PublicTestimony, thumbnail: Boolean) {
    val photo = item.photos.firstOrNull()
    if (photo == null || !thumbnail) {
        div(classes = "cover cover-green") { icon("camera") }
        return
    }
    div(classes = "cover") {
        img(src = photo.path, alt = photoAlt(item, 0)) {
            photo.width?.let { width = it.toString() }
            photo.height?.let { height = it.toString() }
            attributes["loading"] = "lazy"
        }
    }
}

private fun FlowContent.testimonyKicker(item: PublicTestimony) {
    p(classes = "kicker") {
        span(classes = "meaning m-green") { +"Témoignage" }
        item.factDate?.let { +" · ${frenchDay(it)}" }
        item.place?.let { +" · $it" }
    }
}

private fun photoAlt(item: PublicTestimony, index: Int): String =
    if (item.photos.size > 1) "Photo ${index + 1} jointe au témoignage « ${item.title} »" else "Photo jointe au témoignage « ${item.title} »"

private fun frenchDay(iso: String): String = CivilDate.parseIso(iso)?.toFrench() ?: iso

private fun FlowContent.publishedDay(seconds: Long) {
    val moment = Instant.ofEpochSecond(seconds).atZone(PARIS_ZONE)
    time {
        attributes["datetime"] = moment.toLocalDate().toString()
        +PUBLISHED_DAY.format(moment)
    }
}

internal fun HTML.testimonyNotFoundDocument() {
    siteLayout(pageTitle = "Témoignage introuvable", currentSpace = Space.AGIR) {
        h1 { +"Témoignage introuvable" }
        p { +"Ce témoignage n’existe pas ou n’est plus publié." }
        p { a(href = TestimonyPaths.PUBLISHED) { +"Voir les témoignages publiés" } }
    }
}
