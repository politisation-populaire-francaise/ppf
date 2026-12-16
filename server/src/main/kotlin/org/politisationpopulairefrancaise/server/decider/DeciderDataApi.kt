package org.politisationpopulairefrancaise.server.decider

import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import io.ktor.http.withCharset
import io.ktor.server.application.ApplicationCall
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.routing.Route
import io.ktor.server.routing.get
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataPackage
import org.politisationpopulairefrancaise.server.api.ApiError
import org.politisationpopulairefrancaise.server.elus.acceptsGzip
import org.politisationpopulairefrancaise.server.elus.ifNoneMatch
import org.politisationpopulairefrancaise.server.elus.sha256Hex
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

/** The package of the sheets of Décider, prepared once at the start: its bytes, their SHA-256, and the same compressed. */
class DeciderDataServed(text: String) {
    val bytes: ByteArray = text.encodeToByteArray()
    val sha256: String = sha256Hex(bytes)
    val gzip: ByteArray = ByteArrayOutputStream().also { out -> GZIPOutputStream(out).use { it.write(bytes) } }.toByteArray()
}

/**
 * GET /api/v1/decider/donnees (D-276): the package of the sheets of the candidates, of the parties, of the measures
 * and of the acts ([DeciderDataPackage]), the same for everyone, read without account. The application downloads it
 * whole and reads it on the device: the server never learns which candidate or which measure is looked at.
 *
 * `ETag: "<sha256>"`, `If-None-Match` answers `304`; gzip to a client that accepts it. `404 decider_data_absent`
 * when the server holds no real data (no PPF_DECIDER_DATA_DIR): the application then keeps its [EXEMPLE] sheets.
 * Nothing about the request is kept.
 */
fun Route.deciderDataApi(served: DeciderDataServed?) {
    get(DeciderDataPackage.PATH) {
        if (served == null) {
            return@get call.respond(HttpStatusCode.NotFound, ApiError("decider_data_absent", "This server holds no data on the candidates."))
        }
        call.response.header(HttpHeaders.ETag, "\"${served.sha256}\"")
        // Public data, the same for everyone: any cache may keep it, provided it checks it is current.
        call.response.header(HttpHeaders.CacheControl, "public, no-cache")
        call.response.header(HttpHeaders.Vary, HttpHeaders.AcceptEncoding)
        // Sheets on named persons: kept out of the search engines like the pages of the site.
        call.response.header("X-Robots-Tag", "noindex, nofollow")
        if (ifNoneMatch(call.request.headers[HttpHeaders.IfNoneMatch], served.sha256)) return@get call.respond(HttpStatusCode.NotModified)
        call.answer(served)
    }
}

private val JSON_UTF8: ContentType = ContentType.Application.Json.withCharset(Charsets.UTF_8)

private suspend fun ApplicationCall.answer(served: DeciderDataServed) {
    if (acceptsGzip(request.headers[HttpHeaders.AcceptEncoding])) {
        respond(GzipJson(served.gzip))
    } else {
        respondBytes(served.bytes, JSON_UTF8)
    }
}

/** The compressed body sent as it is, with its encoding. */
private class GzipJson(private val body: ByteArray) : OutgoingContent.ByteArrayContent() {
    override val contentType: ContentType = JSON_UTF8
    override val contentLength: Long = body.size.toLong()
    override val headers: Headers = headersOf(HttpHeaders.ContentEncoding, "gzip")

    override fun bytes(): ByteArray = body
}
