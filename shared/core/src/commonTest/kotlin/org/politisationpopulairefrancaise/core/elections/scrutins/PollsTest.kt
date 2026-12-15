package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.identity.IdentityKeys
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The published polls (D-265): every mention of the law beside the figures, nothing computed, and nothing visible the
 * day before and the day of a round (loi n° 77-808, articles 2 and 11).
 */
class PollsTest {
    private val keys = IdentityKeys.generate()
    private val author = keys.publicKey.hex

    private fun sheet(slug: String) = ContentAddress(Article.KIND, author, slug)

    private val kind = listOf(ScrutinTags.KIND, "presidentielle")
    private val election = listOf(DeciderTags.ELECTION, "election-exemple", "[EXEMPLE] Élection présidentielle d’exemple", "2027-03-07")
    private val institute = listOf(PollTags.INSTITUTE, "[EXEMPLE] Institut d’exemple A")
    private val sponsor = listOf(PollTags.SPONSOR, "[EXEMPLE] Journal d’exemple")
    private val fieldwork = listOf(PollTags.FIELDWORK, "2026-10-12", "2026-10-13")
    private val sample = listOf(PollTags.SAMPLE, "1 000", "[EXEMPLE] personnes inscrites sur les listes électorales")
    private val method = listOf(PollTags.METHOD, "[EXEMPLE] Questionnaire en ligne, méthode des quotas")
    private val margins = listOf(PollTags.MARGINS, "[EXEMPLE] Marge d’erreur de 1,4 à 3,1 points selon le score")
    private val notice = listOf(PollTags.NOTICE, "https://example.org/exemple/notice-sondage-a")
    private val published = listOf(PollTags.PUBLISHED, "2026-10-15", "[EXEMPLE] Journal d’exemple", "https://example.org/exemple/sondage-a")
    private val first = listOf(PollTags.HYPOTHESIS, "h1", "1", "[EXEMPLE] Premier tour, cinq candidats testés")
    private val second = listOf(PollTags.HYPOTHESIS, "h2", "2", "[EXEMPLE] Second tour, Camille Exemple et Dominique Fictif")
    private fun score(hypothesis: String, slug: String?, name: String?, value: String) =
        listOf(PollTags.SCORE, hypothesis, slug?.let { sheet(it).toString() }.orEmpty(), name.orEmpty(), value)

    private val scores = listOf(
        score("h1", "alex-modele", null, "24,5"), score("h1", "camille-exemple", null, "27"), score("h1", "dominique-fictif", null, "22,5"),
        score("h1", "sacha-temoin", null, "16"), score("h1", null, "[EXEMPLE] Morgan Essai", "10"),
        score("h2", "camille-exemple", null, "51"), score("h2", "dominique-fictif", null, "49"),
    )
    private val mentions = listOf(kind, election, institute, sponsor, fieldwork, sample, method, margins, notice, published)
    private val full: List<List<String>> = mentions + listOf(first, second) + scores

    private fun article(tags: List<List<String>>, type: ArticleType = ArticleType.SONDAGE, slug: String = "sondage-a", updatedAt: Long = 1_794_000_000): Article {
        val unsigned = Article.build(keys.publicKey, slug, "[EXEMPLE] Sondage", null, emptyList(), type, ContentOrigin.HUMAN, 1_793_000_000, updatedAt, "Corps.", extraTags = tags)
        return Article.from(SignedEvent(unsigned.idHex(), unsigned.pubkey, unsigned.createdAt, unsigned.kind, unsigned.tags, unsigned.content, "0".repeat(128)))!!
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0) = ParisTime.toEpochSeconds(CivilDate(year, month, day), hour, minute)

    @Test
    fun aPublishedPercentageIsCopiedAsItIsWritten() {
        assertEquals(PollShare(245), PollShare.parse("24,5"))
        assertEquals(PollShare(245), PollShare.parse(" 24.5 % "))
        assertEquals(PollShare(270), PollShare.parse("27"))
        assertEquals(PollShare(1_000), PollShare.parse("100"))
        assertEquals(PollShare(0), PollShare.parse("0"))
        assertEquals("24,5 %", PollShare(245).toFrench())
        assertEquals("27 %", PollShare(270).toFrench())
        assertEquals("0,5 %", PollShare(5).toFrench())
        assertEquals(0.245f, PollShare(245).fraction)
        // Nothing is rounded for the institute: a second decimal, a sign or more than 100 is refused.
        listOf("24,55", "-3", "100,5", "101", "", "vingt", "24,", ",5", "1 000", null).forEach { assertNull(PollShare.parse(it), "$it") }
    }

    @Test
    fun aPollIsReadWithEveryMentionOfTheLawAndItsHypothesesApart() {
        val poll = assertNotNull(PublishedPoll.from(article(full)))
        assertEquals(ElectionKind.PRESIDENTIELLE, poll.kind)
        assertEquals("election-exemple", poll.election.id)
        assertEquals("[EXEMPLE] Institut d’exemple A", poll.institute)
        assertEquals("[EXEMPLE] Journal d’exemple", poll.sponsor)
        assertEquals(CivilDate(2026, 10, 12) to CivilDate(2026, 10, 13), poll.fieldworkFrom to poll.fieldworkTo)
        assertEquals(1_000, poll.sampleSize)
        assertEquals("[EXEMPLE] personnes inscrites sur les listes électorales", poll.sampleDescription)
        assertTrue(poll.method.contains("quotas"))
        assertTrue(poll.marginsMention.contains("Marge d’erreur"))
        assertEquals("https://example.org/exemple/notice-sondage-a", poll.noticeUrl)
        assertEquals(CivilDate(2026, 10, 15), poll.publishedOn)
        assertEquals("[EXEMPLE] Journal d’exemple", poll.publishedBy)
        assertEquals("https://example.org/exemple/sondage-a", poll.publicationUrl)
        assertTrue(poll.isExample)
        assertEquals(listOf("h1" to 1, "h2" to 2), poll.hypotheses.map { it.id to it.round })
        val h1 = assertNotNull(poll.hypothesis("h1"))
        assertEquals(5, h1.scores.size)
        assertEquals("24,5 %", h1.scoreOf(sheet("alex-modele"))?.share?.toFrench())
        // By name, never by score; a candidate without a sheet keeps the published name.
        assertEquals(
            listOf("alex-modele", "camille-exemple", "dominique-fictif", "[EXEMPLE] Morgan Essai", "sacha-temoin"),
            h1.scoresByName { it.identifier }.map { score -> score.displayName { it.identifier } },
        )
        // The scores of a candidate stay apart, one per hypothesis: nothing is averaged.
        assertEquals(listOf("h1" to 270, "h2" to 510), poll.scoresOf(sheet("camille-exemple")).map { it.hypothesis.id to it.score.share.tenths })
        assertEquals(listOf("h1"), poll.scoresOf(sheet("sacha-temoin")).map { it.hypothesis.id })
        assertTrue(poll.scoresOf(sheet("personne-inconnue")).isEmpty())
        // The fictional poll built in code gives the same values as the signed format.
        val example = ExamplePolls.polls(author).first()
        assertEquals(poll.hypotheses, example.hypotheses)
        assertEquals(poll.copy(article = null, sources = emptyList()), example)
    }

    @Test
    fun aPollMissingOneOfItsMentionsIsNotReadAtAll() {
        // Each mention removed in turn: institute, sponsor, days, persons questioned, method, margins, notice, publication.
        listOf(kind, election, institute, sponsor, fieldwork, sample, method, margins, notice, published).forEach { removed ->
            assertNull(PublishedPoll.from(article(full - setOf(removed))), "without ${removed.first()}")
        }
        fun replacing(replaced: List<String>, by: List<String>) = article(full.map { if (it == replaced) by else it })
        // The notice and the page of the publication are https addresses.
        assertNull(PublishedPoll.from(replacing(notice, listOf(PollTags.NOTICE, "http://example.org/notice"))))
        assertNull(PublishedPoll.from(replacing(published, listOf(PollTags.PUBLISHED, "2026-10-15", "[EXEMPLE] Journal", "pas une adresse"))))
        assertNotNull(PublishedPoll.from(replacing(published, listOf(PollTags.PUBLISHED, "2026-10-15", "[EXEMPLE] Journal", ""))))
        assertNull(PublishedPoll.from(replacing(published, listOf(PollTags.PUBLISHED, "2026-10-15", "", ""))))
        // Days out of order: the last day before the first, a publication before the end of the interviews.
        assertNull(PublishedPoll.from(replacing(fieldwork, listOf(PollTags.FIELDWORK, "2026-10-13", "2026-10-12"))))
        assertNull(PublishedPoll.from(replacing(published, listOf(PollTags.PUBLISHED, "2026-10-12", "[EXEMPLE] Journal", ""))))
        assertNull(PublishedPoll.from(replacing(sample, listOf(PollTags.SAMPLE, "0", ""))))
        assertNull(PublishedPoll.from(replacing(sample, listOf(PollTags.SAMPLE, "mille", ""))))
        // A hypothesis without scores, a score of an unknown hypothesis, a score that cannot be read, a round that does not exist.
        assertNull(PublishedPoll.from(article(mentions + listOf(first, second) + scores.filter { it[1] == "h1" })))
        assertNull(PublishedPoll.from(article(mentions + listOf(first) + scores)))
        assertNull(PublishedPoll.from(article(full + listOf(score("h1", null, "[EXEMPLE] Autre", "trois")))))
        assertNull(PublishedPoll.from(replacing(second, listOf(PollTags.HYPOTHESIS, "h2", "3", "[EXEMPLE] Troisième tour"))))
        assertNull(PublishedPoll.from(article(mentions + scores)))
        // A candidate twice in a hypothesis, by sheet or by name; percentages far above 100 %.
        assertNull(PublishedPoll.from(article(mentions + listOf(second) + listOf(score("h2", "alex-modele", null, "10"), score("h2", "alex-modele", null, "12")))))
        assertNull(PublishedPoll.from(article(mentions + listOf(second) + listOf(score("h2", null, "[EXEMPLE] Morgan Essai", "10"), score("h2", null, "[exemple] morgan essai", "12")))))
        assertNull(PublishedPoll.from(article(mentions + listOf(second) + listOf(score("h2", "alex-modele", null, "60"), score("h2", "camille-exemple", null, "45")))))
        assertNotNull(PublishedPoll.from(article(mentions + listOf(second) + listOf(score("h2", "alex-modele", null, "50,5"), score("h2", "camille-exemple", null, "50,5")))))
        // The same hypothesis twice; another type of content.
        assertNull(PublishedPoll.from(article(full + listOf(first))))
        assertNull(PublishedPoll.from(article(full, type = ArticleType.RESULTATS_ELECTION)))
    }

    @Test
    fun noPollIsVisibleTheDayBeforeAndTheDayOfARound() {
        val catalog = PollCatalog.from(listOf(article(full)))
        val rounds = ExamplePolls.ROUNDS
        assertEquals(1, catalog.size)
        // Friday 5 March 2027, 23 h 59: still visible. Saturday 6 March, 0 h: hidden, until the end of Sunday 7 March.
        assertEquals(1, catalog.visible(at(2027, 3, 5, 23, 59), rounds).size)
        assertTrue(catalog.visible(at(2027, 3, 6, 0), rounds).isEmpty())
        assertTrue(catalog.visible(at(2027, 3, 7, 12), rounds).isEmpty())
        // After the polling stations close, the comparator opens again; the polls wait for the end of the day.
        assertFalse(rounds.first().isFrozen(at(2027, 3, 7, 20, 1)))
        assertTrue(catalog.visible(at(2027, 3, 7, 20, 1), rounds).isEmpty())
        assertTrue(catalog.visible(at(2027, 3, 7, 23, 59), rounds).isEmpty())
        assertEquals(1, catalog.visible(at(2027, 3, 8, 0), rounds).size)
        // The second round is voted on Saturday 20 March overseas: the silence starts on Friday 19 March at 0 h.
        assertEquals(1, catalog.visible(at(2027, 3, 18, 23, 59), rounds).size)
        assertTrue(catalog.visible(at(2027, 3, 19, 0), rounds).isEmpty())
        assertTrue(catalog.visible(at(2027, 3, 21, 23, 59), rounds).isEmpty())
        assertEquals(1, catalog.visible(at(2027, 3, 22, 0), rounds).size)
        assertEquals(2, PollFreeze.frozenRound(at(2027, 3, 20, 9), rounds)?.number)
        assertNull(PollFreeze.frozenRound(at(2027, 3, 10, 9), rounds))
        // A round of any other election hides them as well; the scores of a candidate follow the same rule.
        val other = listOf(ElectionRound(1, CivilDate(2026, 12, 6), CivilDate(2026, 12, 6), 20, 0))
        assertTrue(catalog.visible(at(2026, 12, 5, 10), other).isEmpty())
        assertTrue(catalog.visibleScoresOf(sheet("camille-exemple"), at(2027, 3, 6, 10), rounds).isEmpty())
        assertEquals(2, catalog.visibleScoresOf(sheet("camille-exemple"), at(2027, 3, 1, 10), rounds).size)
        assertTrue(catalog.visibleOf("election-exemple", at(2027, 3, 7, 8), rounds).isEmpty())
        assertEquals(1, catalog.visibleOf("election-exemple", at(2027, 3, 1, 8), rounds).size)
        assertTrue(catalog.visibleOf("autre-election", at(2027, 3, 1, 8), rounds).isEmpty())
        // Without any round on the device nothing can be frozen: the polls of a date still to come stay hidden anyway.
        assertEquals(1, catalog.visible(at(2026, 10, 15, 0), emptyList()).size)
        assertTrue(catalog.visible(at(2026, 10, 14, 23, 59), emptyList()).isEmpty())
    }

    @Test
    fun theCatalogKeepsTheLatestVersionAndListsTheMostRecentPublicationFirst() {
        val later = article(
            full.map { if (it == published) listOf(PollTags.PUBLISHED, "2026-11-05", "[EXEMPLE] Radio d’exemple", "") else if (it == institute) listOf(PollTags.INSTITUTE, "[EXEMPLE] Institut d’exemple B") else it },
            slug = "sondage-b",
        )
        val stale = article(full.map { if (it == sample) listOf(PollTags.SAMPLE, "500", "") else it }, updatedAt = 1_793_500_000)
        val catalog = PollCatalog.from(listOf(stale, article(full), later))
        val visible = catalog.visible(at(2026, 11, 12, 12), ExamplePolls.ROUNDS)
        assertEquals(listOf("[EXEMPLE] Institut d’exemple B", "[EXEMPLE] Institut d’exemple A"), visible.map { it.institute })
        assertEquals(1_000, visible.last().sampleSize)
        assertEquals(listOf(ArticleType.SONDAGE), PollCatalog.TYPES)
        assertEquals(0, PollCatalog.EMPTY.size)
        assertEquals(2, ExamplePolls.catalog(author).visible(at(2026, 11, 12, 12), ExamplePolls.ROUNDS).size)
        assertTrue(ExamplePolls.catalog(author).visible(at(2027, 3, 6, 12), ExamplePolls.ROUNDS).isEmpty())
    }

    @Test
    fun aBoundedScoreIsKeptAsPublishedAndNeverCountedAsANumber() {
        assertEquals(PollShare(10, below = true), PollShare.parse("<1"))
        assertEquals(PollShare(5, below = true), PollShare.parse(" < 0,5 % "))
        assertEquals("moins de 1 %", PollShare(10, below = true).toFrench())
        assertEquals("moins de 0,5 %", PollShare(5, below = true).toFrench())
        assertTrue(PollShare(10).isNumeric && !PollShare(10, below = true).isNumeric)
        // A bound of zero, a bound with a second decimal, a doubled sign: refused.
        listOf("<0", "<0,25", "<<1", "< ", ">1").forEach { assertNull(PollShare.parse(it), it) }
        // Bounds do not enter the check of the total: 99 % of figures and three « <1 » are read.
        val bounded = listOf(
            score("h1", "alex-modele", null, "50"), score("h1", "camille-exemple", null, "49"),
            score("h1", "dominique-fictif", null, "<1"), score("h1", "sacha-temoin", null, "<1"), score("h1", null, "[EXEMPLE] Morgan Essai", "<0,5"),
        )
        val poll = assertNotNull(PublishedPoll.from(article(mentions + listOf(first) + bounded)))
        assertEquals(PollShare(10, below = true), poll.hypothesis("h1")?.scoreOf(sheet("sacha-temoin"))?.share)
    }

    @Test
    fun nonResponsesAreKeptApartAndTheDayOfTheNoticeMayStandForThePublication() {
        val nonResponse = listOf(PollTags.NONRESPONSE, "[EXEMPLE] Ne se prononcent pas", "18", "ensemble des personnes interrogées", "h1")
        val poll = assertNotNull(PublishedPoll.from(article(full + listOf(nonResponse, listOf(PollTags.NONRESPONSE, "[EXEMPLE] Abstention", "<1", "", "")))))
        assertEquals(
            listOf(
                PollNonResponse("[EXEMPLE] Ne se prononcent pas", PollShare(180), "ensemble des personnes interrogées", "h1"),
                PollNonResponse("[EXEMPLE] Abstention", PollShare(10, below = true), null, null),
            ),
            poll.nonResponses,
        )
        // Never among the scores: the hypothesis keeps its five candidates.
        assertEquals(5, poll.hypothesis("h1")?.scores?.size)
        // A non-response without its label or its value, or about a hypothesis that does not exist: the poll is not read.
        assertNull(PublishedPoll.from(article(full + listOf(listOf(PollTags.NONRESPONSE, "", "18", "", "")))))
        assertNull(PublishedPoll.from(article(full + listOf(listOf(PollTags.NONRESPONSE, "[EXEMPLE] Ne se prononcent pas", "beaucoup", "", "")))))
        assertNull(PublishedPoll.from(article(full + listOf(listOf(PollTags.NONRESPONSE, "[EXEMPLE] Ne se prononcent pas", "18", "", "h9")))))
        // The day of the notice, said so; the medium may then be missing. Without that basis the medium is required.
        fun replacing(new: List<String>) = article(full.map { if (it == published) new else it })
        val notice = assertNotNull(PublishedPoll.from(replacing(listOf(PollTags.PUBLISHED, "2026-10-15", "", "", "notice"))))
        assertTrue(notice.publishedOnIsNoticeDate)
        assertNull(notice.publishedBy)
        assertNull(notice.publicationUrl)
        assertFalse(assertNotNull(PublishedPoll.from(article(full))).publishedOnIsNoticeDate)
        assertNull(PublishedPoll.from(replacing(listOf(PollTags.PUBLISHED, "2026-10-15", "", "", ""))))
        assertNull(PublishedPoll.from(replacing(listOf(PollTags.PUBLISHED, "2026-10-15", "[EXEMPLE] Journal", "", "rumeur"))))
    }
}
