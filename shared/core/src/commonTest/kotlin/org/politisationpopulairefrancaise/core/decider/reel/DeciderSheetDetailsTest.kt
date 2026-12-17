package org.politisationpopulairefrancaise.core.decider.reel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The optional parts of the sheets (D-278), read from invented files marked [EXEMPLE]. */
class DeciderSheetDetailsTest {
    private fun source(slug: String) = """{"titre": "[EXEMPLE] $slug", "url": "https://example.org/exemple/$slug"}"""

    private fun data(person: String, party: String): DeciderData {
        val files = mapOf(
            "index.json" to """{"schema": "ppf-decider-reel/1", "personnes": [{"fichier": "personnes/p.json"}], "partis": [{"fichier": "partis/y.json"}]}""",
            "actes.json" to DeciderDataFixtures.ACTS,
            "personnes/p.json" to """{"schema": "ppf-decider-reel/1", "slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai",
              "candidature": {"statut": "candidat-declare"}, $person}""",
            "partis/y.json" to """{"schema": "ppf-decider-reel/1", "slug": "parti-essai", "nom": "[EXEMPLE] Parti", $party}""",
        )
        return DeciderData.parse { files[it] }
    }

    @Test
    fun aSheetWithoutTheOptionalPartsHasNone() {
        val data = data(""""justice": []""", """"personnes": []""")
        assertEquals(PersonDetails.NONE, data.persons.single().details)
        assertEquals(PartyDetails.NONE, data.parties.single().details)
        assertNull(data.persons.single().details.headline)
    }

    @Test
    fun theCareerKeepsOnlyTheStepsWithASourceAndNeverDeducesACurrentFunction() {
        val data = data(
            """"parcours": [
              {"fonction": "[EXEMPLE] Ancienne fonction", "debut": "2014", "fin": "2020", "source": ${source("a")}},
              {"fonction": "[EXEMPLE] Sans fin connue", "debut": "2012", "source": ${source("b")}},
              {"fonction": "[EXEMPLE] Députée", "lieu": "[EXEMPLE] Circonscription", "debut": "2022-06", "en_cours": true, "sources": [{"url": "javascript:x"}, ${source("c")}]},
              {"fonction": "[EXEMPLE] Sans source", "en_cours": true},
              {"debut": "2001", "source": ${source("d")}}
            ]""",
            """"personnes": []""",
        )
        val career = data.persons.single().details.career
        assertEquals(listOf("[EXEMPLE] Députée", "[EXEMPLE] Ancienne fonction", "[EXEMPLE] Sans fin connue"), career.map { it.title })
        assertEquals(listOf(true, false, false), career.map { it.current })
        assertEquals("https://example.org/exemple/c", career.first().source.url)
        assertEquals("[EXEMPLE] Députée, [EXEMPLE] Circonscription", data.persons.single().details.headline)
        assertEquals("depuis juin 2022", career.first().period)
        assertEquals("2014 à 2020", career[1].period)
    }

    @Test
    fun theDeclarationsAndTheAccountsNeedTheirSource() {
        val data = data(
            """"fonction": "[EXEMPLE] Maire", "site_officiel": "https://example.org/exemple/site",
            "declarations_hatvp": [{"type": "interets", "publiee_le": "2022-10-03", "source": ${source("h")}}, {"type": "patrimoine"}],
            "comptes_campagne": [{"election": "[EXEMPLE] Législatives", "annee": 2022, "depenses_euros": 41250, "decision": "rejete", "source": ${source("c")}},
                                 {"election": "[EXEMPLE] Négatif", "depenses_euros": -3, "source": ${source("n")}}],
            "justice": [{"affaire": "[EXEMPLE] Affaire", "statut": "appel-en-cours", "domaine": "probite", "faits": "[EXEMPLE] Faits.", "etapes": []}]""",
            """"personnes": []""",
        )
        val person = data.persons.single()
        assertEquals("[EXEMPLE] Maire", person.details.headline)
        assertEquals("https://example.org/exemple/site", person.details.website)
        assertEquals(listOf("Déclaration d’intérêts"), person.details.hatvp.map { it.kindLabel })
        assertEquals("Compte rejeté", person.details.campaignAccounts.first().decisionLabel)
        assertEquals(41250L, person.details.campaignAccounts.first().spentEuros)
        // A negative amount is not read; the line stays with what it holds.
        assertNull(person.details.campaignAccounts[1].spentEuros)
        assertEquals("probite", person.justice.single().domain)
        assertEquals("[EXEMPLE] Faits.", person.justice.single().alleged)
    }

    @Test
    fun theLeadersOfAPartyAreTodayFirstAndTheEmptyYearsOfAccountsAreLeftOut() {
        val data = data(
            """"justice": []""",
            """"sigle": "PE", "fonde_le": "2016-04", "presentation": "[EXEMPLE] Présentation.",
            "dirigeants": [
              {"nom": "[EXEMPLE] Ancien", "fonction": "Président", "depuis": "2016", "jusqu_a": "2023", "source": ${source("a")}},
              {"nom": "[EXEMPLE] Lou Essai", "slug": "lou-essai", "fonction": "Présidente", "depuis": "2023", "source": ${source("b")}},
              {"nom": "[EXEMPLE] Sans source", "fonction": "Trésorier"}
            ],
            "instances": [{"nom": "[EXEMPLE] Bureau"}],
            "elus": [{"mandat": "Députés", "nombre": 12, "source": ${source("e")}}, {"mandat": "Sénateurs", "nombre": "douze", "source": ${source("f")}}],
            "finances": [{"annee": 2023, "source": ${source("g")}}, {"annee": 2024, "aide_publique_euros": 1250000, "source": ${source("h")}}],
            "personnes": [{"slug": "lou-essai", "nom": "[EXEMPLE] Lou Essai", "fonction": "Présidente"}]""",
        )
        val party = data.parties.single()
        val details = party.details
        assertEquals("PE", details.acronym)
        assertEquals("avril 2016", details.foundedOn?.toFrench())
        assertEquals(listOf("[EXEMPLE] Lou Essai"), details.currentLeaders.map { it.name })
        assertEquals(listOf("[EXEMPLE] Ancien"), details.formerLeaders.map { it.name })
        assertEquals("2016 à 2023", details.formerLeaders.single().period)
        assertEquals(listOf("[EXEMPLE] Bureau"), details.bodies.map { it.name })
        assertEquals(listOf(12), details.elected.map { it.count })
        assertEquals(listOf(2024), details.finances.map { it.year })
        assertEquals("Présidente", party.members.single().role)
    }

    @Test
    fun resultsPollsAndPressNeedTheirFieldsAndComeTheLatestFirst() {
        val data = data(
            """"resultats_elections": [
              {"election": "[EXEMPLE] Présidentielle", "date": "2022-04-10", "tour": 1, "voix": 1234, "pourcentage": "3,45", "source": ${source("r1")}},
              {"election": "[EXEMPLE] Présidentielle", "date": "2022-04-24", "tour": 2, "voix": 5678, "pourcentage": "51,2", "issue": "[EXEMPLE] élue", "source": ${source("r2")}},
              {"election": "[EXEMPLE] Législatives", "date": "2017-06-11", "tour": 1, "territoire": "[EXEMPLE] 1re circonscription", "voix": -4, "pourcentage": "<script>", "source": ${source("r3")}},
              {"election": "[EXEMPLE] Sans date", "source": ${source("r4")}},
              {"election": "[EXEMPLE] Sans source", "date": "2020-03-15"}
            ],
            "sondages": [
              {"institut": "[EXEMPLE] Institut A", "commanditaire": "[EXEMPLE] Journal", "terrain_debut": "2026-11-12", "terrain_fin": "2026-11-13", "echantillon": 1500, "notice": "1", "source": ${source("s1")}},
              {"institut": "[EXEMPLE] Institut B", "terrain_fin": "2026-12-03", "echantillon": 0, "source": ${source("s2")}},
              {"institut": "[EXEMPLE] Sans fin", "terrain_debut": "2026-10-01", "source": ${source("s3")}}
            ],
            "sondages_note": "[EXEMPLE] Note.",
            "revue_de_presse": [
              {"titre": "[EXEMPLE] Article ancien", "media": "[EXEMPLE] Média", "date": "2025-01-02", "url": "https://example.org/exemple/p1"},
              {"titre": "[EXEMPLE] Article récent", "media": "[EXEMPLE] Média", "date": "2026-09-18", "url": "https://example.org/exemple/p2"},
              {"titre": "[EXEMPLE] Doublon", "media": "[EXEMPLE] Média", "date": "2026-09-18", "url": "https://example.org/exemple/p2"},
              {"titre": "[EXEMPLE] Sans média", "url": "https://example.org/exemple/p3"},
              {"titre": "[EXEMPLE] Adresse refusée", "media": "[EXEMPLE] Média", "url": "javascript:x"}
            ]""",
            """"personnes": []""",
        )
        val details = data.persons.single().details
        assertEquals(listOf("2022-04-24", "2022-04-10", "2017-06-11"), details.electionResults.map { it.date.toIso() })
        assertEquals("[EXEMPLE] Présidentielle, 2e tour", details.electionResults.first().title)
        assertEquals("[EXEMPLE] élue", details.electionResults.first().outcome)
        // A negative number of votes and a share that is not a number are not read; the line stays with the rest.
        assertNull(details.electionResults.last().votes)
        assertNull(details.electionResults.last().share)
        assertEquals(listOf("[EXEMPLE] Institut B", "[EXEMPLE] Institut A"), details.polls.map { it.institute })
        assertNull(details.polls.first().sample)
        assertEquals("du 12 novembre 2026 au 13 novembre 2026", details.polls.last().fieldwork)
        assertEquals("3 décembre 2026", details.polls.first().fieldwork)
        assertEquals("[EXEMPLE] Note.", details.pollsNote)
        assertEquals(listOf("[EXEMPLE] Article récent", "[EXEMPLE] Article ancien"), details.press.map { it.title })
        assertEquals("[EXEMPLE] Média", details.press.first().source.publisher)
    }

    @Test
    fun theSearchFindsByNameWithoutAccentsAndNothingForAnEmptyQuery() {
        val data = data(""""fonction": "[EXEMPLE] Députée"""", """"sigle": "PE", "personnes": []""")
        assertEquals(listOf("lou-essai"), DeciderSearch.persons(data, "lou ESSAI").map { it.slug })
        assertEquals(listOf("lou-essai"), DeciderSearch.persons(data, "deputee").map { it.slug })
        assertEquals(listOf("parti-essai"), DeciderSearch.parties(data, "pe").map { it.slug })
        assertTrue(DeciderSearch.persons(data, "  ").isEmpty())
        assertTrue(DeciderSearch.persons(data, "exemple").isEmpty(), "the [EXEMPLE] mark is not a name")
    }

    @Test
    fun amountsAreWrittenInFullWithFrenchSpaces() {
        assertEquals("1 250 000 €", eurosText(1_250_000))
        assertEquals("0 €", eurosText(0))
        assertFalse(eurosText(41250).contains(" "))
    }
}
