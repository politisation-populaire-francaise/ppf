package org.politisationpopulairefrancaise.core.elections.justice

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FactStatus
import org.politisationpopulairefrancaise.core.voir.ProcedureStage
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Justice in the « Élections » rubric (section 10.6 of the contract): the five domains, violences first, every public
 * accusation with its identified source and always alleged, and the same figures counted the same way for everyone.
 */
class JusticeTest {
    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex

    private fun address(slug: String) = ContentAddress(Article.KIND, author, slug)

    private fun block(slug: String, type: ArticleType, tags: List<List<String>>, title: String = "[EXEMPLE] $slug"): Article {
        val unsigned = Article.build(keys.publicKey, slug, title, null, emptyList(), type, ContentOrigin.HUMAN, 1_793_000_000, 1_794_000_000, "Corps.", extraTags = tags)
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    private val person = listOf(VoirTags.LINK, address("dominique-fictif").toString(), "", VoirTags.ROLE_PERSON)
    private val domain = listOf(JusticeTags.DOMAIN, "violences-sexistes-sexuelles")
    private val nature = listOf(AccusationTags.NATURE, "temoignage-public")
    private val date = listOf(AccusationTags.DATE, "2026-09")
    private val accuser = listOf(AccusationTags.ACCUSER, "[EXEMPLE] Deux anciennes collaboratrices, selon le Journal d’exemple")
    private val count = listOf(AccusationTags.ACCUSER_COUNT, "2")
    private fun source(url: String = "https://example.org/exemple/temoignages-dominique") =
        listOf(AccusationTags.SOURCE, "[EXEMPLE] Journal d’exemple", "2026-09-18", "[EXEMPLE] Deux anciennes collaboratrices témoignent", url)
    private val quote = listOf(AccusationTags.QUOTE, "[EXEMPLE] Elles décrivent des gestes déplacés lors de réunions en 2021.")
    private val response = listOf(AccusationTags.RESPONSE, "2026-09-19", "https://example.org/exemple/reponse-dominique", "[EXEMPLE] Je conteste fermement ces accusations.")
    private val outcome = listOf(AccusationTags.OUTCOME, "enquete", "2026-10-02", "https://example.org/exemple/enquete-ouverte")
    private val required = listOf(person, domain, nature, date, accuser, source())
    private val full = required + listOf(count, quote, response, outcome)

    private fun accusation(tags: List<List<String>>, type: ArticleType = ArticleType.ACCUSATION_PUBLIQUE) = PublicAccusation.from(block("accusation", type, tags))

    @Test
    fun aDisciplinarySanctionOrADecisionOfTheJudgeOfTheElectionIsNeverCountedAsAConviction() {
        listOf(ProcedureStage.DISCIPLINARY_SANCTION, ProcedureStage.ELECTION_JUDGE_DECISION).forEach { stage ->
            assertEquals(JusticeCount(nonPenalDecisions = 1), JusticeSummary.countOf(stage), stage.tagValue)
            assertTrue(!stage.penal && !stage.presumedInnocent && !stage.isFinalConviction && !stage.isOngoing, stage.tagValue)
        }
        val summary = JusticeSummary.of(listOf(JusticeCase(null, JusticeDomain.DUTIES, ProcedureStage.DISCIPLINARY_SANCTION)), emptyList())
        assertEquals(JusticeCount(nonPenalDecisions = 1), summary.of(JusticeDomain.DUTIES))
        assertEquals(0, summary.of(JusticeDomain.DUTIES).finalConvictions)
    }

    @Test
    fun theFiveDomainsAndTheSectionsKeepTheirOrderViolencesFirst() {
        assertEquals(
            listOf("violences", "violences-sexistes-sexuelles", "probite", "fonctions", "autres"),
            JusticeDomain.entries.map { it.tagValue },
        )
        assertEquals(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE, JusticeSection.ORDER.first())
        assertTrue(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE.highlighted && !JusticeSection.PROBITY.highlighted)
        assertEquals(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE, JusticeSection.of(JusticeDomain.SEXUAL_VIOLENCE))
        assertEquals(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE, JusticeSection.of(JusticeDomain.VIOLENCE))
        assertEquals(JusticeSection.DUTIES, JusticeSection.of(JusticeDomain.DUTIES))
        assertEquals(JusticeSection.OTHER, JusticeSection.of(null))
        // Every domain belongs to exactly one section.
        assertEquals(JusticeDomain.entries.toSet(), JusticeSection.entries.flatMap { it.domains }.toSet())
        assertEquals(JusticeDomain.entries.size, JusticeSection.entries.sumOf { it.domains.size })
    }

    @Test
    fun theDomainOfACaseIsReadFromItsTagOrFromTheDomainOfVoirWhenItSaysOne() {
        fun case(vararg tags: List<String>) = block(
            "affaire", ArticleType.FAIT,
            listOf(listOf(VoirTags.FACT, "affaire"), listOf(VoirTags.DATE, "2025-12-10"), listOf(VoirTags.FACT_STATUS, "etabli"), listOf(VoirTags.PROCEDURE, "condamnation-definitive"), person) + tags.toList(),
        )
        val voir = { article: Article -> VoirCatalog.from(listOf(article)) }
        fun read(article: Article) = JusticeCase.of(voir(article), address("dominique-fictif")).single()
        assertEquals(JusticeDomain.VIOLENCE, read(case(listOf(JusticeTags.DOMAIN, "violences"))).domain)
        assertEquals(ProcedureStage.FINAL_CONVICTION, read(case(listOf(JusticeTags.DOMAIN, "violences"))).stage)
        // The domain of « Voir » (D-161) when no domain of the rubric is written: probity and duties only.
        assertEquals(JusticeDomain.PROBITY, read(case(listOf(JusticeTags.VOIR_CASE_DOMAIN, "probite"))).domain)
        assertEquals(JusticeDomain.DUTIES, read(case(listOf(JusticeTags.VOIR_CASE_DOMAIN, "fonctions"))).domain)
        assertNull(read(case(listOf(JusticeTags.VOIR_CASE_DOMAIN, "vie-privee"))).domain)
        assertNull(read(case()).domain)
        // The domain of the rubric wins over the one of « Voir ».
        assertEquals(JusticeDomain.SEXUAL_VIOLENCE, read(case(listOf(JusticeTags.DOMAIN, "violences-sexistes-sexuelles"), listOf(JusticeTags.VOIR_CASE_DOMAIN, "vie-privee"))).domain)
        assertEquals(JusticeSection.OTHER, read(case()).section)
    }

    @Test
    fun anAccusationIsReadWithItsIdentifiedSourceItsAnswerWhatFollowedAndIsAlwaysAlleged() {
        val read = assertNotNull(accusation(full))
        assertEquals(address("dominique-fictif"), read.person)
        assertEquals(JusticeDomain.SEXUAL_VIOLENCE, read.domain)
        assertEquals(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE, read.section)
        assertEquals(AccusationNature.PUBLIC_TESTIMONY, read.nature)
        assertEquals(PartialDate(2026, 9), read.date)
        assertTrue(read.accuser.startsWith("[EXEMPLE] Deux anciennes collaboratrices, selon"))
        assertEquals(2, read.accuserCount)
        assertEquals(AccusationSource("[EXEMPLE] Journal d’exemple", CivilDate(2026, 9, 18), "[EXEMPLE] Deux anciennes collaboratrices témoignent", "https://example.org/exemple/temoignages-dominique"), read.source)
        assertEquals(AccusationResponse(CivilDate(2026, 9, 19), "https://example.org/exemple/reponse-dominique", "[EXEMPLE] Je conteste fermement ces accusations."), read.response)
        assertEquals(AccusationFollowUp(AccusationOutcome.INVESTIGATION, CivilDate(2026, 10, 2), "https://example.org/exemple/enquete-ouverte"), read.followUp)
        assertEquals(FactStatus.ALLEGED, read.status)
        assertTrue(read.isExample)
        // Whatever followed, it stays alleged.
        assertEquals(FactStatus.ALLEGED, assertNotNull(accusation(required + listOf(listOf(AccusationTags.OUTCOME, "condamnation", "2027-01-15", "https://example.org/exemple/jugement")))).status)
        // The minimal accusation: nothing known to have followed, no number, no answer.
        val minimal = assertNotNull(accusation(required))
        assertEquals(AccusationFollowUp(AccusationOutcome.NONE_KNOWN, null, null), minimal.followUp)
        assertNull(minimal.accuserCount)
        assertNull(minimal.response)
        assertNull(minimal.quote)
        assertNull(minimal.case)
        // The fictional accusation built in code gives the same values as the signed format.
        assertEquals(read.copy(article = null, person = address("dominique-fictif")), ExampleJustice.accusations(author).first())
    }

    @Test
    fun anAccusationWithoutAnIdentifiedSourceIsNeverRead() {
        // No source; a source without its medium, its day, its exact title or its https page.
        assertNull(accusation(required - setOf(source())))
        assertNull(accusation(required.map { if (it == source()) listOf(AccusationTags.SOURCE, "", "2026-09-18", "[EXEMPLE] Titre", "https://example.org/exemple/a") else it }))
        assertNull(accusation(required.map { if (it == source()) listOf(AccusationTags.SOURCE, "[EXEMPLE] Journal", "", "[EXEMPLE] Titre", "https://example.org/exemple/a") else it }))
        assertNull(accusation(required.map { if (it == source()) listOf(AccusationTags.SOURCE, "[EXEMPLE] Journal", "2026-09-18", "", "https://example.org/exemple/a") else it }))
        assertNull(accusation(required.map { if (it == source()) source(url = "http://example.org/exemple/a") else it }))
        assertNull(accusation(required.map { if (it == source()) source(url = "") else it }))
    }

    @Test
    fun anAccusationMissingItsPersonItsDomainItsNatureItsDateOrItsAccuserIsNotRead() {
        listOf(person, domain, nature, date, accuser).forEach { removed -> assertNull(accusation(required - setOf(removed)), "without ${removed.first()}") }
        // Unknown domain, nature; a date that cannot be read.
        assertNull(accusation(required.map { if (it == domain) listOf(JusticeTags.DOMAIN, "vie-privee") else it }))
        assertNull(accusation(required.map { if (it == nature) listOf(AccusationTags.NATURE, "rumeur") else it }))
        assertNull(accusation(required.map { if (it == date) listOf(AccusationTags.DATE, "septembre 2026") else it }))
        // A number of accusers that is not a positive whole number; a quotation too long.
        assertNull(accusation(required + listOf(listOf(AccusationTags.ACCUSER_COUNT, "0"))))
        assertNull(accusation(required + listOf(listOf(AccusationTags.ACCUSER_COUNT, "plusieurs"))))
        assertNull(accusation(required + listOf(listOf(AccusationTags.QUOTE, "a".repeat(PublicAccusation.MAX_QUOTE_LENGTH + 1)))))
        // An answer without its page or its words; an unknown follow-up; a known follow-up without its page.
        assertNull(accusation(required + listOf(listOf(AccusationTags.RESPONSE, "2026-09-19", "", "[EXEMPLE] Je conteste."))))
        assertNull(accusation(required + listOf(listOf(AccusationTags.RESPONSE, "2026-09-19", "https://example.org/exemple/r", ""))))
        assertNull(accusation(required + listOf(listOf(AccusationTags.OUTCOME, "oubliee", "", ""))))
        assertNull(accusation(required + listOf(listOf(AccusationTags.OUTCOME, "relaxe", "2027-01-15", ""))))
        assertNotNull(accusation(required + listOf(listOf(AccusationTags.OUTCOME, "aucune-connue", "", ""))))
        // Two persons, two cases, another type.
        assertNull(accusation(required + listOf(listOf(VoirTags.LINK, address("alex-modele").toString(), "", VoirTags.ROLE_PERSON))))
        val case = { slug: String -> listOf(VoirTags.LINK, address(slug).toString(), "", AccusationTags.ROLE_CASE) }
        assertEquals(address("affaire-1"), accusation(required + listOf(case("affaire-1")))?.case)
        assertNull(accusation(required + listOf(case("affaire-1"), case("affaire-2"))))
        assertNull(accusation(required, type = ArticleType.FAIT))
        assertEquals(5, accusation(required + listOf(listOf(AccusationTags.ACCUSER_COUNT, "5")))?.accuserCount)
    }

    @Test
    fun theFiguresAreCountedTheSameWayForEveryoneWithEverySectionPresent() {
        // The fictional cases: an acquittal (probity), a final conviction (violence), a conviction under appeal (probity),
        // an investigation without domain; the fictional accusations: one for sexist and sexual violence, one for probity.
        val summary = JusticeSummary.of(ExampleJustice.cases(author), ExampleJustice.accusations(author))
        assertEquals(JusticeCount(finalConvictions = 1, publicAccusations = 1), summary.of(JusticeSection.VIOLENCE_AND_SEXUAL_VIOLENCE))
        assertEquals(JusticeCount(finalConvictions = 1), summary.of(JusticeDomain.VIOLENCE))
        assertEquals(JusticeCount(publicAccusations = 1), summary.of(JusticeDomain.SEXUAL_VIOLENCE))
        // The conviction under appeal is a procedure under way; the accusation followed by the acquittal counts as an accusation too.
        assertEquals(JusticeCount(ongoingProcedures = 1, publicAccusations = 1, endedWithoutConviction = 1), summary.of(JusticeSection.PROBITY))
        assertEquals(JusticeCount(), summary.of(JusticeSection.DUTIES))
        assertTrue(summary.of(JusticeSection.DUTIES).isEmpty)
        // The case without domain is counted under « Autres infractions », and said.
        assertEquals(JusticeCount(ongoingProcedures = 1), summary.of(JusticeSection.OTHER))
        assertEquals(1, summary.unclassifiedCases)
        // Nothing published: every section is there, with zeros.
        val empty = JusticeSummary.of(emptyList(), emptyList())
        assertEquals(JusticeSection.entries.toSet(), empty.bySection.keys)
        assertEquals(JusticeDomain.entries.toSet(), empty.byDomain.keys)
        assertTrue(empty.bySection.values.all { it.isEmpty })
        // Each stage counts in one figure only.
        assertEquals(JusticeCount(finalConvictions = 1), JusticeSummary.countOf(ProcedureStage.FINAL_CONVICTION))
        listOf(ProcedureStage.ACQUITTAL, ProcedureStage.DISMISSAL, ProcedureStage.NO_FURTHER_ACTION).forEach { assertEquals(JusticeCount(endedWithoutConviction = 1), JusticeSummary.countOf(it)) }
        listOf(ProcedureStage.INVESTIGATION, ProcedureStage.INDICTMENT, ProcedureStage.TRIAL, ProcedureStage.FIRST_INSTANCE_CONVICTION, ProcedureStage.APPEAL)
            .forEach { assertEquals(JusticeCount(ongoingProcedures = 1), JusticeSummary.countOf(it)) }
    }

    @Test
    fun theCatalogListsTheAccusationsOfAPersonTheMostRecentFirst() {
        val older = block("accusation-ancienne", ArticleType.ACCUSATION_PUBLIQUE, required.map { if (it == date) listOf(AccusationTags.DATE, "2019") else if (it == source()) source(url = "https://example.org/exemple/ancienne") else it })
        val catalog = PublicAccusationCatalog.from(listOf(older, block("accusation", ArticleType.ACCUSATION_PUBLIQUE, full)))
        assertEquals(listOf(PartialDate(2026, 9), PartialDate(2019)), catalog.of(address("dominique-fictif")).map { it.date })
        assertTrue(catalog.of(address("alex-modele")).isEmpty())
        assertEquals(listOf(ArticleType.ACCUSATION_PUBLIQUE), PublicAccusationCatalog.TYPES)
        assertEquals(2, ExampleJustice.accusations(author).size)
    }
}
