package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.time.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The curve of the published polls (section 10.6 of the contract), on the fictional polls of [ExamplePolls.seriesPolls].
 * Every expected value below is computed by hand in the comments.
 *
 * Voting intentions of the first round (alex, camille, dominique, sacha, morgan), by publication:
 * - institute A, interviews ended 13 October, published 15 October: 24,5 ; 27,0 ; 22,5 ; 16,0 ; 10,0
 * - institute B, ended 4 November, published 5 November: 25,0 ; 26,0 ; 23,5 ; 15,5 ; 10,0
 * - institute C, ended 8 November, published 9 November: 24,0 ; 27,5 ; 23,0 ; 15,0 ; 10,5
 * - institute A again, ended 10 November, published 11 November: 25,5 ; 26,5 ; 22,5 ; 15,0 ; 10,5
 */
class PollSeriesTest {
    private val author = "cd".repeat(32)
    private val rounds = ExamplePolls.ROUNDS
    private val now = ParisTime.toEpochSeconds(CivilDate(2026, 11, 12), 12, 0)

    private fun sheet(slug: String) = ExampleElectionResults.sheet(slug, author)

    private fun series(from: CivilDate? = null, at: Long = now) =
        AverageOfPollsMethod.series(ExamplePolls.seriesCatalog(author), ExamplePolls.ELECTION_ID, at, rounds, from)

    @Test
    fun theAverageIsDrawnOnlyOnTheDaysItCanBeComputedWithTheValueTheMethodGaveThatDay() {
        val computed = assertIs<PollSeriesResult.Computed>(series())
        val voting = computed.votingIntentions
        assertEquals(CivilDate(2026, 11, 12), voting.computedOn)
        assertNull(voting.periodFrom)
        assertFalse(voting.candidateListsDiffer)
        // 15 October: A only. 5 November: A and B, two institutes. Neither gives an average.
        // 9 November: A (15 Oct.), B and C. Alex (24,5 + 25,0 + 24,0) / 3 = 24,5.
        // 11 November: the later A replaces the earlier one. Alex (25,5 + 25,0 + 24,0) / 3 = 24,83, shown 24,8.
        val alex = voting.averageOf(sheet("alex-modele"))!!
        assertEquals(listOf(CivilDate(2026, 11, 9), CivilDate(2026, 11, 11)), alex.points.map { it.day })
        assertEquals(listOf(245, 248), alex.points.map { it.mean.tenths })
        assertEquals(listOf(3, 3), alex.points.map { it.instituteCount })
        // Camille: (27,0 + 26,0 + 27,5) / 3 = 26,83 → 26,8 ; then (26,5 + 26,0 + 27,5) / 3 = 26,67 → 26,7.
        assertEquals(listOf(268, 267), voting.averageOf(sheet("camille-exemple"))!!.points.map { it.mean.tenths })
        // Dominique: (22,5 + 23,5 + 23,0) / 3 = 23,0 ; then (22,5 + 23,5 + 23,0) / 3 = 23,0.
        assertEquals(listOf(230, 230), voting.averageOf(sheet("dominique-fictif"))!!.points.map { it.mean.tenths })
        // Sacha: (16,0 + 15,5 + 15,0) / 3 = 15,5 ; then (15,0 + 15,5 + 15,0) / 3 = 15,17 → 15,2.
        assertEquals(listOf(155, 152), voting.averageOf(sheet("sacha-temoin"))!!.points.map { it.mean.tenths })
        // The candidate without a sheet, named by the polls: (10,0 + 10,0 + 10,5) / 3 = 10,17 → 10,2 ; then (10,5 + 10,0 + 10,5) / 3 = 10,33 → 10,3.
        val morgan = voting.averages.single { it.candidate == null }
        assertEquals(ExampleElectionResults.NAME_WITHOUT_SHEET, morgan.name)
        assertEquals(listOf(102, 103), morgan.points.map { it.mean.tenths })
        // Five lines, shown by name, never by figure.
        assertEquals(5, voting.averages.size)
        assertEquals(
            listOf("alex-modele", "camille-exemple", "dominique-fictif", "[EXEMPLE] Morgan Essai", "sacha-temoin"),
            voting.averagesByName { it.identifier }.map { line -> line.displayName { it.identifier } },
        )
    }

    @Test
    fun everyPublishedFirstRoundFigureIsARawPointOnTheDayItsInterviewsEnded() {
        val voting = assertIs<PollSeriesResult.Computed>(series()).votingIntentions
        // Four voting-intention polls, five candidates each; the second round of A and the barometers are not points of this curve.
        assertEquals(20, voting.points.size)
        val alex = voting.pointsOf(sheet("alex-modele"))
        assertEquals(listOf("2026-10-13", "2026-11-04", "2026-11-08", "2026-11-10"), alex.map { it.day.toIso() })
        assertEquals(listOf(245, 250, 240, 255), alex.map { it.share.tenths })
        assertEquals(
            listOf("[EXEMPLE] Institut d’exemple A", "[EXEMPLE] Institut d’exemple B", "[EXEMPLE] Institut d’exemple C", "[EXEMPLE] Institut d’exemple A"),
            alex.map { it.institute },
        )
        assertTrue(voting.points.all { it.hypothesis.round == 1 && it.poll.measure == PollMeasure.VOTING_INTENTION })
        // Each point opens its poll, with every mention.
        assertTrue(alex.first().poll.noticeUrl.startsWith("https://"))
    }

    @Test
    fun theBarometersAreOneSeriesPerInstituteAndPerQuestionNeverMergedNorAveraged() {
        val computed = assertIs<PollSeriesResult.Computed>(series())
        // Institute A asked one question, institute D another: two series, in alphabetical order of the institutes.
        assertEquals(listOf(ExamplePolls.OPINION_QUESTION, ExamplePolls.TRUST_QUESTION), computed.popularity.map { it.question })
        assertEquals(listOf("[EXEMPLE] Institut d’exemple A", "[EXEMPLE] Institut d’exemple D"), computed.popularity.map { it.institute })
        val trust = computed.popularity.last()
        // The two barometers of D: interviews ended 5 and 10 November, figures as published, nothing computed.
        assertEquals(listOf("2026-11-05" to 410, "2026-11-10" to 400), trust.pointsOf(sheet("alex-modele")).map { it.day.toIso() to it.share.tenths })
        assertEquals(listOf("2026-11-05" to 380, "2026-11-10" to 390), trust.pointsOf(sheet("camille-exemple")).map { it.day.toIso() to it.share.tenths })
        assertEquals(listOf(350), computed.popularity.first().pointsOf(sheet("alex-modele")).map { it.share.tenths })
        // A barometer never enters the average of the voting intentions, even of the same institute.
        assertEquals(PollShare(248), computed.votingIntentions.averageOf(sheet("alex-modele"))!!.points.last().mean)
        // The barometers of one person; nobody else's points.
        val camille = computed.popularityOf(sheet("camille-exemple"))
        assertEquals(2, camille.size)
        assertTrue(camille.all { series -> series.points.all { it.concerns(sheet("camille-exemple")) } })
        assertTrue(computed.popularityOf(sheet("sacha-temoin")).isEmpty())
    }

    @Test
    fun thePeriodLimitsWhatIsDrawnButEachAverageStillLooksBackOverItsThirtyDays() {
        val voting = assertIs<PollSeriesResult.Computed>(series(from = CivilDate(2026, 11, 1))).votingIntentions
        assertEquals(CivilDate(2026, 11, 1), voting.periodFrom)
        // A of 13 October is no longer drawn, but it still counts on 9 November, inside its thirty days.
        assertEquals(15, voting.points.size)
        assertEquals(listOf(245, 248), voting.averageOf(sheet("alex-modele"))!!.points.map { it.mean.tenths })
        // From 10 November: the average of 11 November only; the barometers of D from their point of 10 November.
        val late = assertIs<PollSeriesResult.Computed>(series(from = CivilDate(2026, 11, 10)))
        assertEquals(listOf(CivilDate(2026, 11, 11)), late.votingIntentions.averageOf(sheet("alex-modele"))!!.points.map { it.day })
        assertEquals(listOf(CivilDate(2026, 11, 10)), late.popularity.single().points.map { it.day }.distinct())
        // Before any publication: nothing to draw, said by empty lists.
        val early = assertIs<PollSeriesResult.Computed>(series(at = ParisTime.toEpochSeconds(CivilDate(2026, 10, 14), 12, 0))).votingIntentions
        assertTrue(early.averages.isEmpty())
        assertTrue(early.points.isEmpty())
        assertTrue(early.isEmpty)
    }

    @Test
    fun nothingIsDrawnTheDayBeforeAndTheDayOfARound() {
        assertEquals(PollSeriesResult.Hidden, series(at = ParisTime.toEpochSeconds(CivilDate(2027, 3, 6), 0, 0)))
        assertEquals(PollSeriesResult.Hidden, series(at = ParisTime.toEpochSeconds(CivilDate(2027, 3, 7), 21, 0)))
        assertEquals(PollSeriesResult.Hidden, series(at = ParisTime.toEpochSeconds(CivilDate(2027, 3, 20), 9, 0)))
        assertIs<PollSeriesResult.Computed>(series(at = ParisTime.toEpochSeconds(CivilDate(2027, 3, 8), 0, 0)))
    }

    @Test
    fun theFictionalPollsOfTheCurveAreReadTheSameWayAsSignedOnes() {
        val polls = ExamplePolls.seriesPolls(author)
        assertEquals(7, polls.size)
        assertEquals(4, polls.count { it.measure == PollMeasure.VOTING_INTENTION })
        assertTrue(polls.filter { it.measure == PollMeasure.POPULARITY }.all { poll -> poll.hypotheses.all { it.round == null } })
        // Their first-round figures add up to 100 %.
        assertTrue(polls.filter { it.measure == PollMeasure.VOTING_INTENTION }.all { poll -> poll.hypotheses.filter { it.round == 1 }.all { h -> h.scores.sumOf { it.share.tenths } == 1_000 } })
        // The two polls of [ExamplePolls.polls] are unchanged: two institutes, no average.
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), AverageOfPollsMethod.compute(ExamplePolls.catalog(author), ExamplePolls.ELECTION_ID, now, rounds))
    }
}
