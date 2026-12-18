package org.politisationpopulairefrancaise.web

import kotlinx.html.html
import kotlinx.html.stream.createHTML
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.testimonies.PublicTestimony
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The pages of « Témoigner » on the site: no form that sends a testimony, the published ones, the calls for witnesses. */
class TestimonyPagesTest {
    private val caller = "a".repeat(64)
    private val team = "d".repeat(64)
    private val photoSha = "e".repeat(64)

    private fun witnessCall(): Call = requireNotNull(
        Call.from(
            SignedEvent(
                id = "b".repeat(64), pubkey = caller, createdAt = 1, kind = Call.KIND,
                tags = listOf(
                    listOf("d", "temoins-exemple"),
                    listOf("ppf-type", "appel"),
                    listOf("title", "[EXEMPLE] Témoins de la manifestation du 5 décembre"),
                    listOf("ppf-call-type", "temoins"),
                    listOf("ppf-territory", "Lyon"),
                ),
                content = "[EXEMPLE] Vous étiez place Bellecour ?",
                sig = "c".repeat(128),
            ),
        ),
    )

    private fun testimony(slug: String, title: String, publishedAt: Long, callAddress: String? = null, photo: Boolean = false): PublicTestimony =
        requireNotNull(
            PublicTestimony.from(
                SignedEvent(
                    id = "b".repeat(64),
                    pubkey = team, createdAt = publishedAt, kind = 30023,
                    tags = buildList {
                        add(listOf("d", slug))
                        add(listOf("ppf-type", "temoignage"))
                        add(listOf("title", title))
                        add(listOf("published_at", publishedAt.toString()))
                        add(listOf("ppf-fact-date", "2026-12-05"))
                        add(listOf("ppf-fact-time", "18 h 30"))
                        add(listOf("location", "[EXEMPLE] Place Bellecour, Lyon"))
                        callAddress?.let { add(listOf("a", it)) }
                        if (photo) add(listOf("imeta", "x $photoSha", "m image/jpeg", "dim 1200x800"))
                    },
                    content = "[EXEMPLE] Première ligne du récit.\nDeuxième ligne <b>du récit</b>.",
                    sig = "c".repeat(128),
                ),
            ),
        )

    @Test
    fun theHowToPageExplainsTheAppAndNeverOffersAFormThatSendsATestimony() {
        val call = witnessCall()
        val html = createHTML().html { testifyDocument(listOf(call), answering = call) }
        assertFalse(html.contains("<form"), "no testimony is ever sent in clear from the site")
        assertFalse(html.contains("<script"))
        assertTrue(html.contains("Vous répondez à l’appel « [EXEMPLE] Témoins de la manifestation du 5 décembre »"))
        assertTrue(html.contains("chiffrés sur votre téléphone"))
        assertTrue(html.contains("id=\"suivi\""), "« Mes témoignages » points here")
        assertTrue(html.contains("href=\"/agir/appels/$caller/temoins-exemple\""))
        assertTrue(html.contains("href=\"/agir/appels?type=temoins\""))
        assertTrue(html.contains("avocats partenaires"))
    }

    @Test
    fun theListShowsTheNewestFirstWithAThumbnailAndItsAltText() {
        val older = testimony("ancien-exemple", "[EXEMPLE] Ancien témoignage", 1_795_000_000)
        val newer = testimony("recent-exemple", "[EXEMPLE] Récent <témoignage>", 1_796_000_000, photo = true)
        val html = createHTML().html { testimoniesDocument(listOf(older, newer)) }
        assertTrue(html.contains("2 témoignages publiés"))
        assertTrue(html.indexOf("/agir/temoignages/recent-exemple") < html.indexOf("/agir/temoignages/ancien-exemple"))
        assertTrue(html.contains("Récent &lt;témoignage&gt;"))
        assertTrue(html.contains("src=\"/api/v1/media/$photoSha\""))
        assertTrue(html.contains("alt=\"Photo jointe au témoignage « [EXEMPLE] Récent &lt;témoignage&gt; »\""), html)
        assertTrue(html.contains("5 décembre 2026"))
        assertFalse(html.contains(team), "the editor key is never shown")
    }

    @Test
    fun theDetailShowsTheTextThePhotoTheReviewAndTheCallItAnswers() {
        val call = witnessCall()
        val item = testimony("recit-exemple", "[EXEMPLE] Ce que j’ai vu", 1_796_000_000, call.address.toString(), photo = true)
        val html = createHTML().html { testimonyDocument(item, call) }
        assertTrue(html.contains("<p>[EXEMPLE] Première ligne du récit.</p>"))
        assertTrue(html.contains("Deuxième ligne &lt;b&gt;du récit&lt;/b&gt;."))
        assertTrue(html.contains("width=\"1200\""))
        assertTrue(html.contains("height=\"800\""))
        assertTrue(html.contains("relu et anonymisé par l’équipe de modération"))
        assertTrue(html.contains("href=\"/agir/appels/$caller/temoins-exemple\""))
        assertTrue(html.contains("5 décembre 2026 à 18 h 30"))
        assertFalse(html.contains("<form"))
    }

    @Test
    fun anUnknownIdentifierFindsNothingAndTheNotFoundPageSaysSo() {
        val all = listOf(testimony("recit-exemple", "[EXEMPLE] Récit", 1_796_000_000))
        assertNull(testimonyBySlug("inconnu", all))
        assertEquals("recit-exemple", testimonyBySlug("recit-exemple", all)?.slug)
        val html = createHTML().html { testimonyNotFoundDocument() }
        assertTrue(html.contains("Témoignage introuvable"))
    }

    @Test
    fun aCallForWitnessesListsItsPublishedAnswersAndLinksToJeTemoigne() {
        val call = witnessCall()
        val answer = testimony("reponse-exemple", "[EXEMPLE] Réponse à l’appel", 1_796_000_000, call.address.toString())
        val other = testimony("autre-exemple", "[EXEMPLE] Sans appel", 1_796_000_100)
        val answers = PublicTestimony.answering(call.address.toString(), listOf(answer, other))
        val html = createHTML().html { callDocument(call, answers) }
        assertTrue(html.contains("Témoignages publiés en réponse"))
        assertTrue(html.contains("href=\"/agir/temoignages/reponse-exemple\""))
        assertFalse(html.contains("autre-exemple"))
        assertTrue(html.contains("n’est jamais publique"))
        assertTrue(html.contains("href=\"/agir/temoigner?appel=30023%3A$caller%3Atemoins-exemple\""), html)
        val empty = createHTML().html { callDocument(call) }
        assertTrue(empty.contains("Aucun témoignage n’a encore été publié en réponse à cet appel."))
    }

    @Test
    fun theWitnessGroupOfTheMenuLinksEveryPage() {
        val html = createHTML().html { testimoniesDocument(emptyList()) }
        assertTrue(html.contains("Aucun témoignage publié pour le moment"))
        listOf("/agir/temoigner", "/agir/appels?type=temoins", "/agir/temoignages", "/agir/temoigner#suivi").forEach { href ->
            assertTrue(html.contains("href=\"$href\""), href)
        }
    }
}
