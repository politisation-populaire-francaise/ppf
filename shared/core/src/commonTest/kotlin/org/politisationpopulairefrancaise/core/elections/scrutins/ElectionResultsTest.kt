package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirTags
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The ballots of the « Élections » rubric and the results of the past elections (`docs/integration/elections.md`). */
class ElectionResultsTest {
    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex

    private fun sheet(slug: String) = ContentAddress(Article.KIND, author, slug)

    private fun article(vararg tags: List<String>, type: ArticleType = ArticleType.RESULTATS_ELECTION, slug: String = "resultats", updatedAt: Long = 1_794_000_000): Article {
        val unsigned = Article.build(keys.publicKey, slug, "[EXEMPLE] Résultats", null, emptyList(), type, ContentOrigin.HUMAN, 1_793_000_000, updatedAt, "Corps.", extraTags = tags.toList())
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    private val kind = listOf(ScrutinTags.KIND, "presidentielle")
    private val election = listOf(DeciderTags.ELECTION, "election-exemple-precedente", "[EXEMPLE] Élection d’exemple précédente", "2022-03-06")
    private val round1 = listOf(ScrutinTags.RESULT_ROUND, "1", "2022-03-06", "1 000 000", "742000", "720000")
    private val round2 = listOf(ScrutinTags.RESULT_ROUND, "2", "2022-03-20", "1000000", "718000", "690000")
    private val source = listOf(VoirTags.SOURCE, "texte-officiel", "[EXEMPLE] Proclamation des résultats", "https://example.org/exemple/resultats", "2026-11-12")
    private fun score(round: Int, slug: String?, name: String?, votes: String) =
        listOf(ScrutinTags.SCORE, round.toString(), slug?.let { sheet(it).toString() }.orEmpty(), name.orEmpty(), votes)

    private val firstRoundScores = arrayOf(
        score(1, "alex-modele", null, "187200"),
        score(1, "camille-exemple", null, "201600"),
        score(1, "dominique-fictif", null, "165600"),
        score(1, "sacha-temoin", null, "108000"),
        score(1, null, "[EXEMPLE] Morgan Essai", "57600"),
    )
    private val secondRoundScores = arrayOf(score(2, "camille-exemple", null, "358800"), score(2, "dominique-fictif", null, "331200"))

    private fun full(): Article = article(kind, election, round2, round1, *firstRoundScores, *secondRoundScores, source)

    @Test
    fun theBallotsKeepTheOrderOfTheMenuAndTheirStableIdentifiers() {
        assertEquals(
            listOf("presidentielle", "legislatives", "europeennes", "regionales", "departementales", "municipales", "outre-mer-etranger", "referendums"),
            ElectionKind.menuOrder.map { it.id },
        )
        assertEquals(ElectionKind.ids, ElectionKind.menuOrder.map { it.id })
        assertEquals(ElectionKind.PRESIDENTIELLE, ElectionKind.menuOrder.first())
        assertEquals(ElectionKind.OUTRE_MER_ETRANGER, ElectionKind.fromId(" outre-mer-etranger "))
        assertNull(ElectionKind.fromId("senatoriales"))
        assertNull(ElectionKind.fromId(null))
        assertEquals(ElectionKind.entries.size, ElectionKind.ids.distinct().size)
    }

    @Test
    fun theShareOfTheValidVotesIsComputedAndRoundedLikeTheOfficialResults() {
        assertEquals("26,00 %", VoteShare.of(187_200, 720_000)?.toFrench())
        // 1 of 3: 33,333… %, rounded to 33,33 %; 2 of 3: 66,666… %, rounded to 66,67 %.
        assertEquals(VoteShare(3333), VoteShare.of(1, 3))
        assertEquals(VoteShare(6667), VoteShare.of(2, 3))
        // Exactly half a hundredth is rounded up: 1 of 20 000 is 0,005 %; just under is rounded down.
        assertEquals(VoteShare(1), VoteShare.of(1, 20_000))
        assertEquals(VoteShare(0), VoteShare.of(1, 20_001))
        assertEquals("0,01 %", VoteShare(1).toFrench())
        assertEquals("100,00 %", VoteShare.of(5, 5)?.toFrench())
        assertEquals("0,00 %", VoteShare.of(0, 5)?.toFrench())
        assertEquals(0.52f, VoteShare.of(358_800, 690_000)!!.fraction)
        assertNull(VoteShare.of(1, 0))
        assertNull(VoteShare.of(6, 5))
        assertNull(VoteShare.of(-1, 5))
        // The counts of a national election do not overflow.
        assertEquals(VoteShare(2785), VoteShare.of(9_783_058_000, 35_128_000_000))
        assertTrue(VoteShare(2785) > VoteShare(2315))
    }

    @Test
    fun resultsAreReadWithTheirRoundsTheirLinesAndTheirSource() {
        val results = assertNotNull(ElectionResults.from(full()))
        assertEquals(ElectionKind.PRESIDENTIELLE, results.kind)
        assertEquals("election-exemple-precedente", results.election.id)
        assertTrue(results.isExample)
        assertEquals(listOf(1, 2), results.rounds.map { it.number })
        assertEquals(CivilDate(2022, 3, 6), results.firstDay)
        val first = assertNotNull(results.round(1))
        assertEquals(1_000_000L, first.registered)
        assertEquals(742_000L, first.voters)
        assertEquals(720_000L, first.expressed)
        assertEquals(5, first.scores.size)
        assertTrue(first.isComplete)
        assertEquals("74,20 %", first.turnout?.toFrench())
        val camille = assertNotNull(first.scoreOf(sheet("camille-exemple")))
        assertEquals(201_600L, camille.votes)
        assertEquals("28,00 %", first.shareOf(camille)?.toFrench())
        // A candidate without a sheet in Voir is named by the results.
        val named = first.scores.single { it.sheet == null }
        assertEquals("[EXEMPLE] Morgan Essai", named.displayName { null })
        assertEquals("8,00 %", first.shareOf(named)?.toFrench())
        assertEquals(listOf(sheet("alex-modele"), sheet("camille-exemple"), sheet("dominique-fictif"), sheet("sacha-temoin")), results.sheets)
        assertEquals(CivilDate(2026, 11, 12), results.sources.single().date)
        assertTrue(results.warnings().isEmpty())
    }

    @Test
    fun theLinesAreShownByNameNeverByVotes() {
        val names = mapOf(
            sheet("alex-modele") to "[EXEMPLE] Alex Modèle",
            sheet("camille-exemple") to "[EXEMPLE] Camille Exemple",
            sheet("dominique-fictif") to "[EXEMPLE] Dominique Fictif",
            sheet("sacha-temoin") to "[EXEMPLE] Sacha Témoin",
        )
        val first = ElectionResults.from(full())!!.round(1)!!
        assertEquals(
            listOf("[EXEMPLE] Alex Modèle", "[EXEMPLE] Camille Exemple", "[EXEMPLE] Dominique Fictif", "[EXEMPLE] Morgan Essai", "[EXEMPLE] Sacha Témoin"),
            first.scoresByName { names[it] }.map { score -> score.displayName { names[it] } },
        )
    }

    @Test
    fun theVotesOfACandidateAreFoundRoundByRound() {
        val results = ElectionResults.from(full())!!
        val dominique = results.scoresOf(sheet("dominique-fictif"))
        assertEquals(listOf(1, 2), dominique.map { it.round.number })
        assertEquals(listOf("23,00 %", "48,00 %"), dominique.map { it.share?.toFrench() })
        // Not in the second round, and never a candidate: said by an empty list, never filled in.
        assertEquals(listOf(1), results.scoresOf(sheet("sacha-temoin")).map { it.round.number })
        assertTrue(results.scoresOf(sheet("personne-inconnue")).isEmpty())
    }

    @Test
    fun noResultIsShownBeforeTheLastPollingStationsClose() {
        val results = ElectionResults.from(full())!!
        val closingOfFirst = ParisTime.toEpochSeconds(CivilDate(2022, 3, 6), 20, 0)
        assertTrue(results.visibleRounds(closingOfFirst - 1).isEmpty())
        assertEquals(listOf(1), results.visibleRounds(closingOfFirst).map { it.number })
        val closingOfSecond = ParisTime.toEpochSeconds(CivilDate(2022, 3, 20), 20, 0)
        assertEquals(listOf(1), results.visibleRounds(closingOfSecond - 1).map { it.number })
        assertEquals(listOf(1, 2), results.visibleRounds(closingOfSecond).map { it.number })

        val catalog = ElectionResultsCatalog.from(listOf(full()))
        assertNull(catalog.latest(ElectionKind.PRESIDENTIELLE, closingOfFirst - 1))
        assertNotNull(catalog.latest(ElectionKind.PRESIDENTIELLE, closingOfFirst))
        assertNull(catalog.latest(ElectionKind.LEGISLATIVES, closingOfSecond))
        assertTrue(catalog.scoresOf(sheet("camille-exemple"), closingOfFirst - 1).isEmpty())
        assertEquals(listOf(1), catalog.scoresOf(sheet("camille-exemple"), closingOfSecond - 1).map { it.round.number })
        assertEquals(listOf(1, 2), catalog.scoresOf(sheet("camille-exemple"), closingOfSecond, ElectionKind.PRESIDENTIELLE).map { it.round.number })
        assertTrue(catalog.scoresOf(sheet("camille-exemple"), closingOfSecond, ElectionKind.EUROPEENNES).isEmpty())
    }

    @Test
    fun aBlockWithAWrongCountOrWithoutItsSourceIsNotReadAtAll() {
        // More votes than valid votes.
        assertNull(ElectionResults.from(article(kind, election, round1, *firstRoundScores, score(1, null, "[EXEMPLE] En trop", "1"), source)))
        // More valid votes than voters, more voters than registered voters.
        assertNull(ElectionResults.from(article(kind, election, listOf(ScrutinTags.RESULT_ROUND, "1", "2022-03-06", "1000000", "700000", "720000"), *firstRoundScores, source)))
        assertNull(ElectionResults.from(article(kind, election, listOf(ScrutinTags.RESULT_ROUND, "1", "2022-03-06", "700000", "742000", "720000"), *firstRoundScores, source)))
        // The same candidate twice in a round, by sheet or by name.
        assertNull(ElectionResults.from(article(kind, election, round1, score(1, "alex-modele", null, "10"), score(1, "alex-modele", null, "20"), source)))
        assertNull(ElectionResults.from(article(kind, election, round1, score(1, null, "[EXEMPLE] Morgan Essai", "10"), score(1, null, "[exemple] morgan essai", "20"), source)))
        // A line of a round that is not described, a round without any line, a candidate without sheet nor name.
        assertNull(ElectionResults.from(article(kind, election, round1, *firstRoundScores, *secondRoundScores, source)))
        assertNull(ElectionResults.from(article(kind, election, round1, round2, *firstRoundScores, source)))
        assertNull(ElectionResults.from(article(kind, election, round1, score(1, null, null, "10"), source)))
        // Votes that are not a whole number, an unknown ballot, no election, no source with its address.
        assertNull(ElectionResults.from(article(kind, election, round1, score(1, "alex-modele", null, "12,5"), source)))
        assertNull(ElectionResults.from(article(listOf(ScrutinTags.KIND, "senatoriales"), election, round1, *firstRoundScores, source)))
        assertNull(ElectionResults.from(article(kind, round1, *firstRoundScores, source)))
        assertNull(ElectionResults.from(article(kind, election, round1, *firstRoundScores)))
        assertNull(ElectionResults.from(article(kind, election, round1, *firstRoundScores, listOf(VoirTags.SOURCE, "texte-officiel", "Sans adresse", "", "2026-11-12"))))
        // The second round before the first, the same round twice.
        assertNull(ElectionResults.from(article(kind, election, round1, listOf(ScrutinTags.RESULT_ROUND, "2", "2022-03-06", "", "", "690000"), *firstRoundScores, *secondRoundScores, source)))
        assertNull(ElectionResults.from(article(kind, election, round1, round1, *firstRoundScores, source)))
        // Another type of content is not a result.
        assertNull(ElectionResults.from(article(kind, election, round1, *firstRoundScores, source, type = ArticleType.ELECTION)))
    }

    @Test
    fun anIncompleteRoundIsReadAndSaidToTheTeam() {
        val partial = assertNotNull(ElectionResults.from(article(kind, election, listOf(ScrutinTags.RESULT_ROUND, "1", "2022-03-06", "", "", "720000"), score(1, "alex-modele", null, "187200"), source)))
        val round = partial.round(1)!!
        assertFalse(round.isComplete)
        assertNull(round.registered)
        assertNull(round.turnout)
        assertEquals(1, partial.warnings().size)
    }

    @Test
    fun theCatalogKeepsTheLatestVersionAndPutsTheMostRecentElectionFirst() {
        val older = article(
            kind, listOf(DeciderTags.ELECTION, "election-plus-ancienne", "[EXEMPLE] Élection plus ancienne", "2017-03-05"),
            listOf(ScrutinTags.RESULT_ROUND, "1", "2017-03-05", "", "", "100"), score(1, "alex-modele", null, "40"), source, slug = "resultats-anciens",
        )
        val stale = article(kind, election, round1, score(1, "alex-modele", null, "1"), source, updatedAt = 1_793_500_000)
        val catalog = ElectionResultsCatalog.from(listOf(older, stale, full()))
        assertEquals(listOf("election-exemple-precedente", "election-plus-ancienne"), catalog.all.map { it.election.id })
        assertEquals(187_200L, catalog.ofElection("election-exemple-precedente")?.round(1)?.scoreOf(sheet("alex-modele"))?.votes)
        assertEquals(2, catalog.of(ElectionKind.PRESIDENTIELLE).size)
        assertTrue(catalog.of(ElectionKind.MUNICIPALES).isEmpty())
        val now = ParisTime.toEpochSeconds(CivilDate(2026, 11, 12), 12, 0)
        assertEquals(listOf("election-exemple-precedente", "election-plus-ancienne"), catalog.scoresOf(sheet("alex-modele"), now).map { it.results.election.id })
        assertEquals(listOf(ArticleType.RESULTATS_ELECTION), ElectionResultsCatalog.TYPES)
        assertTrue(ElectionResultsCatalog.EMPTY.isEmpty)
    }

    @Test
    fun theExampleBuiltInCodeGivesTheSameNumbersAsTheSignedFormat() {
        val read = ElectionResults.from(full())!!
        val example = ExampleElectionResults.results(author)
        assertEquals(read.rounds, example.rounds)
        assertEquals(read.kind, example.kind)
        assertEquals(read.election.id, example.election.id)
        assertTrue(example.isExample)
        assertTrue(example.rounds.all { it.isComplete })
        assertEquals(ExampleElectionResults.CANDIDATE_SLUGS.map { ExampleElectionResults.sheet(it, author) }.toSet(), example.sheets.toSet())
        assertEquals(ExampleElectionResults.NAME_WITHOUT_SHEET, example.round(1)!!.scores.single { it.sheet == null }.name)
        assertEquals(1, ExampleElectionResults.catalog(author).all.size)
    }
}
