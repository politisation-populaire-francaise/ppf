package org.politisationpopulairefrancaise.server.decider

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataPackage
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.server.TEST_RELAY
import org.politisationpopulairefrancaise.server.agir.AgirFixtures.testAgir
import org.politisationpopulairefrancaise.server.events.PublicationPolicy
import org.politisationpopulairefrancaise.server.module
import org.politisationpopulairefrancaise.server.testRevendications
import org.politisationpopulairefrancaise.web.decider.candidats.bundled
import java.util.zip.GZIPInputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** `GET /api/v1/decider/donnees` (D-276): the package of the sheets, with and without real data on the server. */
class DeciderDataApiTest {

    /** The fictional set of the site, presented as real data: every person in it is still an [EXEMPLE]. */
    private val packageText: String by lazy {
        val loader = javaClass.classLoader
        fun read(name: String): String? = loader.getResourceAsStream("decider-exemple/$name")?.use { it.readBytes().toString(Charsets.UTF_8) }
        val index = assertNotNull(read(DeciderDataPackage.INDEX))
        val files = DeciderDataPackage.namesOf(index).mapNotNull { name ->
            read(name)?.let { text -> name to if (name == DeciderDataPackage.ACTS) text.replaceFirst("\"origine\": \"exemple\"", "\"origine\": \"ia\"") else text }
        }
        DeciderDataPackage.encode(files)
    }

    private fun ApplicationTestBuilder.start(candidatePackage: String?) {
        application {
            module(
                null, PublicationPolicy(setOf(EditorialTrust.EXAMPLE_EDITOR)), TEST_RELAY, testRevendications(), testAgir(),
                candidateData = DeciderData.bundled(), candidatePackage = candidatePackage,
            )
        }
    }

    @Test
    fun withoutRealDataTheServerSaysItHasNone() = testApplication {
        start(null)
        val response = client.get(DeciderDataPackage.PATH)
        assertEquals(HttpStatusCode.NotFound, response.status)
        assertTrue(response.bodyAsText().contains("decider_data_absent"))
    }

    @Test
    fun withRealDataThePackageIsServedWithItsDigest() = testApplication {
        start(packageText)
        val response = client.get(DeciderDataPackage.PATH)
        assertEquals(HttpStatusCode.OK, response.status)
        val body = response.bodyAsText()
        val data = assertNotNull(DeciderDataPackage.decode(body))
        assertEquals(5, data.persons.size)
        val etag = assertNotNull(response.headers[HttpHeaders.ETag])
        assertEquals("\"${DeciderDataServed(packageText).sha256}\"", etag)
        assertEquals("noindex, nofollow", response.headers["X-Robots-Tag"])

        val again = client.get(DeciderDataPackage.PATH) { header(HttpHeaders.IfNoneMatch, etag) }
        assertEquals(HttpStatusCode.NotModified, again.status)

        val compressed = client.get(DeciderDataPackage.PATH) { header(HttpHeaders.AcceptEncoding, "gzip") }
        assertEquals("gzip", compressed.headers[HttpHeaders.ContentEncoding])
        assertEquals(body, GZIPInputStream(compressed.readRawBytes().inputStream()).use { it.readBytes().toString(Charsets.UTF_8) })
    }
}
