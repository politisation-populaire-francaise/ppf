package org.politisationpopulairefrancaise.server.decider

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.server.TEST_RELAY
import org.politisationpopulairefrancaise.server.agir.AgirFixtures.testAgir
import org.politisationpopulairefrancaise.server.events.PublicationPolicy
import org.politisationpopulairefrancaise.server.module
import org.politisationpopulairefrancaise.server.testRevendications
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.web.decider.candidats.bundled
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The pages of the candidates and of the comparator served by the whole application, from the fictional set
 * bundled with the site: readable without script, strict policy unchanged, kept out of the search engines.
 */
class CandidateRoutesTest {

    private fun ApplicationTestBuilder.start() {
        application { module(null, PublicationPolicy(setOf(EditorialTrust.EXAMPLE_EDITOR)), TEST_RELAY, testRevendications(), testAgir(), candidateData = DeciderData.bundled()) }
    }

    private suspend fun HttpClient.response(path: String, status: HttpStatusCode = HttpStatusCode.OK): Pair<HttpResponse, String> {
        val response: HttpResponse = get(path)
        val body = response.bodyAsText()
        assertEquals(status, response.status, "$path: $body")
        assertTrue(response.contentType()?.match(ContentType.Text.Html) == true, path)
        assertFalse(body.contains("<script", ignoreCase = true), path)
        assertFalse(body.contains("style=\""), "$path: no inline style (the CSP forbids it)")
        val csp = response.headers["Content-Security-Policy"].orEmpty()
        assertTrue(csp.contains("script-src 'self'") && csp.contains("style-src 'self'"), csp)
        assertFalse(csp.contains("unsafe-inline") || csp.contains("unsafe-eval"), csp)
        // Nothing is loaded from another server: the sources are plain links only.
        assertFalse(Regex("""<(img|link|iframe|form|source|video|audio)[^>]*(src|href|action)="https?://""").containsMatchIn(body), path)
        return response to body
    }

    @Test
    fun thePagesAboutCandidatesAreServedAndKeptOutOfSearchEngines() = testApplication {
        start()
        val paths = listOf(
            "/decider/elections",
            "/decider/comparer",
            "/decider/comparer?c=alex-modele&c=camille-exemple&m=referendum-citoyen",
            "/decider/candidats/camille-exemple",
            "/decider/candidats/camille-exemple/actes/referendum-citoyen",
            "/decider/candidats/camille-exemple/actes/referendum-citoyen?type=votes",
            "/decider/partis/parti-fictif-a",
        )
        for (path in paths) {
            val (response, body) = client.response(path)
            assertEquals("noindex, nofollow", response.headers["X-Robots-Tag"], path)
            assertTrue(body.contains("<meta name=\"robots\" content=\"noindex, nofollow\">"), path)
            assertTrue(body.contains("Rédigé par l’IA, en cours de relecture"), path)
            assertTrue(body.contains("<a href=\"/signaler\">Signaler une erreur</a>"), path)
            assertTrue(body.contains("[EXEMPLE]"), path)
            assertFalse(body.lowercase().contains("mensonge"), path)
        }
        val (_, compare) = client.response(paths[2])
        assertTrue(compare.contains("S’est contredit"))
        assertTrue(compare.contains("Mesure 1 sur 7"))
        // The page where an error is reported exists.
        client.response("/signaler")
    }

    @Test
    fun anUnknownCandidateOrMeasureIsNotFoundAndAnUnknownSelectionAsksAgain() = testApplication {
        start()
        client.response("/decider/candidats/personne-inconnue", HttpStatusCode.NotFound)
        client.response("/decider/candidats/camille-exemple/actes/mesure-inconnue", HttpStatusCode.NotFound)
        client.response("/decider/partis/parti-inconnu", HttpStatusCode.NotFound)
        val (_, picker) = client.response("/decider/comparer?c=personne-inconnue")
        assertTrue(picker.contains("Aucun des candidats demandés"))
        assertTrue(picker.contains("<form"))
    }

    @Test
    fun theFullMenuAndTheOldAddressesStillAnswer() = testApplication {
        start()
        val (menu, body) = client.response("/menu")
        assertNull(menu.headers["X-Robots-Tag"], "an ordinary page stays indexable")
        assertTrue(body.contains("<h1>Menu complet</h1>"))
        // Without a database the agenda has no page; every other address of the shell answers.
        val paths = listOf("/", "/en-direct", "/agir", "/appels", "/fil", "/carte", "/messages", "/mon-espace", "/aide", "/decider", "/revendications", "/comprendre", "/voir", "/mentions-legales")
        val missing = paths.filter { client.get(it).status != HttpStatusCode.OK }
        assertTrue(missing.isEmpty(), "addresses that no longer answer: $missing")
        paths.forEach { client.response(it) }
    }
}
