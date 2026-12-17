package org.politisationpopulairefrancaise.web.decider.candidats

import kotlinx.html.HTML
import kotlinx.html.html
import kotlinx.html.stream.createHTML
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.web.voir.realPartiesDocument
import org.politisationpopulairefrancaise.web.voir.realPersonsDocument
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * The real sheets on the site (D-278), from invented files marked [EXEMPLE] read as real data (`origine` « ia »):
 * the optional parts in folded sections with their sources together, nothing written for an absent part, and the
 * lists of « Voir » leading to the real sheets.
 */
class RealSheetPagesTest {
    private fun source(slug: String) = """{"editeur": "[EXEMPLE] Éditeur", "titre": "[EXEMPLE] $slug", "url": "https://example.org/exemple/$slug", "consulte_le": "2026-12-16"}"""

    private val files = mapOf(
        "index.json" to """{"schema": "ppf-decider-reel/1", "consulte_le": "2026-12-16",
          "personnes": [{"fichier": "personnes/lou.json"}, {"fichier": "personnes/noa.json"}],
          "partis": [{"fichier": "partis/pe.json"}, {"fichier": "partis/nu.json"}]}""",
        "actes.json" to """{"format": "ppf-actes/1", "origine": "ia", "themes": [], "mesures": [], "actes": []}""",
        "personnes/lou.json" to """{"schema": "ppf-decider-reel/1", "slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai",
          "fonction": "[EXEMPLE] Députée de la circonscription d’essai",
          "candidature": {"statut": "candidat-declare", "declaree_le": "2026-05-02", "sources": [${source("annonce")}]},
          "parti": {"slug": "parti-essai", "nom": "[EXEMPLE] Parti d’essai"},
          "parcours": [{"fonction": "[EXEMPLE] Députée", "debut": "2022-06", "en_cours": true, "source": ${source("mandat")}},
                       {"fonction": "[EXEMPLE] Sans source", "debut": "2001"}],
          "declarations_hatvp": [{"type": "interets", "publiee_le": "2022-10-03", "source": ${source("hatvp")}}],
          "resultats_elections": [{"election": "[EXEMPLE] Élection présidentielle de 2022", "date": "2022-04-10", "tour": 1, "voix": 1234567, "pourcentage": "3,45", "source": ${source("resultat")}}],
          "sondages": [{"institut": "[EXEMPLE] Institut", "commanditaire": "[EXEMPLE] Journal", "terrain_debut": "2026-11-12", "terrain_fin": "2026-11-13", "echantillon": 1500, "notice": "1", "source": ${source("notice")}}],
          "revue_de_presse": [{"titre": "[EXEMPLE] Un article", "media": "[EXEMPLE] Média", "date": "2026-09-18", "url": "https://example.org/exemple/article"}],
          "justice": [{"affaire": "[EXEMPLE] Affaire", "statut": "appel-en-cours", "definitive": false, "faits": "[EXEMPLE] Faits reprochés.",
            "etapes": [{"date": "2025-03-10", "description": "[EXEMPLE] Jugement.", "source": ${source("jugement")}}]}]}""",
        "personnes/noa.json" to """{"schema": "ppf-decider-reel/1", "slug": "noa-maquette", "nom": "[EXEMPLE] Noa Maquette",
          "candidature": {"statut": "candidature-evoquee"}, "justice": []}""",
        "partis/pe.json" to """{"schema": "ppf-decider-reel/1", "slug": "parti-essai", "nom": "[EXEMPLE] Parti d’essai", "sigle": "PE",
          "dirigeants": [{"nom": "[EXEMPLE] Lou Essai", "slug": "lou-essai", "fonction": "Présidente", "depuis": "2023", "source": ${source("direction")}}],
          "elus": [{"mandat": "Députés", "nombre": 12, "au": "2026-12-01", "source": ${source("elus")}}],
          "finances": [{"annee": 2024, "aide_publique_euros": 1250000, "source": ${source("comptes")}}],
          "personnes": [{"slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai", "statut": "candidat-declare", "fonction": "Présidente"}],
          "sources": [${source("parti")}]}""",
        "partis/nu.json" to """{"schema": "ppf-decider-reel/1", "slug": "parti-nu", "nom": "[EXEMPLE] Parti sans détail", "personnes": []}""",
    )
    private val data = DeciderData.parse { files[it] }

    private fun render(block: HTML.() -> Unit): String = createHTML().html(block = block)

    private fun checkPage(html: String) {
        assertTrue(html.contains("<meta name=\"robots\" content=\"noindex, nofollow\">"))
        assertTrue(html.contains("Rédigé par l’IA, en cours de relecture"))
        assertFalse(html.contains("<script", ignoreCase = true), "readable without script")
        assertFalse(html.contains("style=\""), "no inline style")
        assertFalse(html.contains("—"), "no em dash")
        assertFalse(html.contains("non renseigné", ignoreCase = true), "an absent part shows nothing")
        assertFalse(html.contains("mensonge", ignoreCase = true))
    }

    @Test
    fun theSheetOfAPersonFoldsItsSectionsWithTheirSourcesTogether() {
        assertFalse(data.isExample)
        val html = render { candidateDocument(data, assertNotNull(data.person("lou-essai"))) }
        checkPage(html)
        // The essential at the top, before the first section.
        val top = html.substringBefore("<section")
        assertTrue(top.contains("[EXEMPLE] Députée de la circonscription d’essai"), top)
        assertTrue(top.contains("href=\"/decider/partis/parti-essai\""), top)
        // Folded sections, readable without script; the first one to read is open.
        assertTrue(Regex("""<details open="open">\s*<summary>\s*<h2>Son programme""").containsMatchIn(html), html.substringAfter("id=\"programme\"").take(200))
        listOf("parcours", "justice", "argent").forEach { assertTrue(html.contains("id=\"$it\""), it) }
        assertTrue(html.contains("1 étape, dont 1 en cours"), "the line of the career")
        assertFalse(html.contains("[EXEMPLE] Sans source"), "a line without a source is left out")
        val career = html.substringAfter("id=\"parcours\"").substringBefore("</section>")
        assertTrue(career.contains("<ol class=\"source-notes\">"), career)
        assertTrue(career.contains("source 1"), career)
        assertTrue(html.contains("Faits reprochés : </strong>[EXEMPLE] Faits reprochés."))
        assertTrue(html.contains("Présomption d’innocence."))
        assertTrue(html.contains("Déclaration d’intérêts"))
        // Results, polls and press: their own folded sections, the figures of the polls never repeated.
        val results = html.substringAfter("id=\"resultats\"").substringBefore("</section>")
        assertTrue(results.contains("[EXEMPLE] Élection présidentielle de 2022, 1er tour"), results)
        assertTrue(results.contains("1\u202F234\u202F567 voix, 3,45\u00A0% des suffrages exprimés"), results)
        val polls = html.substringAfter("id=\"sondages\"").substringBefore("</section>")
        assertTrue(polls.contains("Terrain du 12 novembre 2026 au 13 novembre 2026"), polls)
        assertTrue(polls.contains("Échantillon : 1\u202F500 personnes"), polls)
        val press = html.substringAfter("id=\"presse\"").substringBefore("</section>")
        assertTrue(press.contains("href=\"https://example.org/exemple/article\""), press)
        assertTrue(press.contains("[EXEMPLE] Média · 18 septembre 2026"), press)
    }

    @Test
    fun aSheetWithoutTheOptionalPartsWritesNoneOfThem() {
        val html = render { candidateDocument(data, assertNotNull(data.person("noa-maquette"))) }
        checkPage(html)
        listOf("parcours", "resultats", "sondages", "presse").forEach { assertFalse(html.contains("id=\"$it\""), it) }
        // The parts every sheet has say in one line that nothing was found.
        assertTrue(html.contains("aucune procédure relevée"))
        val bare = render { partyDocument(data, assertNotNull(data.party("parti-nu"))) }
        checkPage(bare)
        listOf("direction", "elus", "finances", "instances").forEach { assertFalse(bare.contains("id=\"$it\""), it) }
    }

    @Test
    fun theSheetOfAPartyStartsWithItsLeaders() {
        val html = render { partyDocument(data, assertNotNull(data.party("parti-essai"))) }
        checkPage(html)
        assertTrue(html.contains("<h1>[EXEMPLE] Parti d’essai (PE)</h1>"))
        assertTrue(html.contains("Direction : [EXEMPLE] Lou Essai (présidente)"))
        assertTrue(html.indexOf("id=\"direction\"") < html.indexOf("id=\"membres\""))
        assertTrue(html.contains("12 députés"))
        assertTrue(html.contains("Aide publique : 1 250 000 €"))
        assertTrue(html.contains("href=\"/decider/candidats/lou-essai\""))
    }

    @Test
    fun theListsOfVoirLeadToTheRealSheetsAndKeepTheDemonstrationOneLinkAway() {
        val parties = render { realPartiesDocument(data) }
        checkPage(parties)
        assertEquals(2, Regex("href=\"/decider/partis/").findAll(parties).count())
        assertTrue(parties.contains("Direction : [EXEMPLE] Lou Essai"))
        assertTrue(parties.contains("href=\"/voir/partis?demonstration\""))
        assertTrue(parties.indexOf("[EXEMPLE] Parti d’essai") < parties.indexOf("[EXEMPLE] Parti sans détail"), "the order of the index")
        val persons = render { realPersonsDocument(data) }
        checkPage(persons)
        assertTrue(persons.contains("href=\"/decider/candidats/lou-essai\""))
        assertTrue(persons.contains("href=\"/decider/candidats/noa-maquette\""))
        assertTrue(persons.contains("href=\"/voir/personnes?demonstration\""))
    }

    /** Without the data of the server, no sheet and never fictional ones: the pages say the sheets come from the server (D-279). */
    @Test
    fun withoutTheDataOfTheServerThePagesSaySo() {
        val elections = createHTML().html { electionsDocument(DeciderData.EMPTY) }
        assertTrue(elections.contains(NO_SHEETS_YET), "the empty state is said")
        assertFalse(elections.contains("[EXEMPLE]"), "no fictional sheet")
        assertTrue(createHTML().html { realPartiesDocument(DeciderData.EMPTY) }.contains("Aucune fiche de parti publiée"))
    }
}
