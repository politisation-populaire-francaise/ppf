package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The average of the published polls (owner's decision of 12 November 2026, section 10.4 of the contract): one same
 * question, one poll per institute, three polls at least, hidden with the polls, and never a rank.
 */
class AverageOfPollsTest {
    private val author = "ab".repeat(32)
    private val rounds = ExamplePolls.ROUNDS

    private fun sheet(slug: String) = ContentAddress(Article.KIND, author, slug)
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12) = ParisTime.toEpochSeconds(CivilDate(year, month, day), hour, 0)

    private val names = listOf("alex-modele", "camille-exemple", "dominique-fictif")

    /** A fictional poll: a first-round hypothesis over [names] with [tenths], published on [published]. */
    private fun poll(
        institute: String,
        published: CivilDate,
        tenths: List<Int>,
        candidates: List<String> = names,
        round: Int? = 1,
        extra: List<PollHypothesis> = emptyList(),
        notice: String = "https://example.org/exemple/notice",
        electionId: String = ExamplePolls.ELECTION_ID,
    ) = PublishedPoll(
        article = null,
        kind = ElectionKind.PRESIDENTIELLE,
        election = Election(electionId, ExamplePolls.ELECTION_LABEL, CivilDate(2027, 3, 7)),
        institute = "[EXEMPLE] Institut $institute",
        sponsor = "[EXEMPLE] Journal d’exemple",
        fieldworkFrom = published,
        fieldworkTo = published,
        sampleSize = 1_000,
        sampleDescription = null,
        method = "[EXEMPLE] En ligne",
        marginsMention = "[EXEMPLE] Marge d’erreur",
        noticeUrl = notice,
        publishedOn = published,
        publishedBy = "[EXEMPLE] Journal d’exemple",
        publicationUrl = null,
        hypotheses = listOf(PollHypothesis("h1", round, "[EXEMPLE] Hypothèse", candidates.zip(tenths).map { (slug, value) -> PollScore(sheet(slug), null, PollShare(value)) })) + extra,
        sources = emptyList(),
    )

    private fun compute(polls: List<PublishedPoll>, now: Long = at(2026, 11, 12)) = AverageOfPollsMethod.compute(PollCatalog.of(polls), ExamplePolls.ELECTION_ID, now, rounds)

    private val a = poll("A", CivilDate(2026, 11, 2), listOf(245, 400, 355))
    private val b = poll("B", CivilDate(2026, 11, 5), listOf(250, 390, 360))
    private val c = poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355))

    @Test
    fun theMeanIsPlainAndRoundedToTheTenthAHalfGoingUp() {
        assertEquals(PollShare(248), AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(250), PollShare(250))))
        assertEquals(PollShare(249), AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(250), PollShare(251))))
        // 24,5 + 24,6 + 24,6 + 24,5 over four: 24,55, rounded up to 24,6.
        assertEquals(PollShare(246), AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(246), PollShare(246), PollShare(245))))
        assertEquals("24,8 %", AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(250), PollShare(250))).toFrench())
        assertEquals(3, AverageOfPollsMethod.MIN_POLLS)
        assertEquals(30, AverageOfPollsMethod.PERIOD_DAYS)
    }

    @Test
    fun threePollsOfThreeInstitutesOnTheSameQuestionGiveOneLinePerCandidateWithTheFiguresBeside() {
        val computed = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c)))
        val average = computed.averages.single()
        assertEquals(3, average.instituteCount)
        assertEquals(1, average.round)
        // The polls kept, the most recent first; the period of thirty days ending on the day of the calculation.
        assertEquals(listOf("[EXEMPLE] Institut C", "[EXEMPLE] Institut B", "[EXEMPLE] Institut A"), average.polls.map { it.poll.institute })
        assertEquals(CivilDate(2026, 10, 14) to CivilDate(2026, 11, 12), average.periodFrom to average.periodTo)
        assertEquals(CivilDate(2026, 11, 12), average.computedOn)
        // Alex: 25,0, 25,0 and 24,5 give 24,8 ; the published figures stay beside the mean, in the order of the polls.
        val alex = average.lineOf(sheet("alex-modele"))!!
        assertEquals(PollShare(248), alex.mean)
        assertEquals(listOf(250, 250, 245), alex.values.map { it.tenths })
        assertEquals(PollShare(395), average.lineOf(sheet("camille-exemple"))?.mean)
        assertEquals(PollShare(357), average.lineOf(sheet("dominique-fictif"))?.mean)
        // Shown by name, never by figure.
        assertEquals(names, average.linesByName { it.identifier }.map { line -> line.displayName { it.identifier } })
        assertEquals(1, computed.of(sheet("camille-exemple")).size)
        assertTrue(computed.of(sheet("sacha-temoin")).isEmpty())
    }

    @Test
    fun belowThreePollsNothingIsComputed() {
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b)))
        assertEquals(AverageOfPollsResult.NotEnough(found = 0, required = 3), compute(emptyList()))
        // The two fictional polls of the examples: two institutes only.
        assertEquals(
            AverageOfPollsResult.NotEnough(found = 2, required = 3),
            AverageOfPollsMethod.compute(ExamplePolls.catalog(author), ExamplePolls.ELECTION_ID, at(2026, 11, 12), rounds),
        )
        // Polls of another election are not counted.
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), electionId = "autre-election"))))
    }

    @Test
    fun onlyTheMostRecentPollOfEachInstituteInThePeriodCounts() {
        // Two polls of the institute A: the later one replaces the earlier one, it does not add to it.
        val later = poll("A", CivilDate(2026, 11, 10), listOf(300, 400, 300))
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, later, b)))
        val computed = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, later, b, c)))
        assertEquals(listOf(300, 250, 250), computed.averages.single().lineOf(sheet("alex-modele"))?.values?.map { it.tenths })
        // A poll first published before the period is left out: 13 October is the day before it starts.
        val old = poll("D", CivilDate(2026, 10, 13), listOf(100, 500, 400))
        assertEquals(3, assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c, old))).averages.single().instituteCount)
        val firstDay = poll("D", CivilDate(2026, 10, 14), listOf(100, 500, 400))
        assertEquals(4, assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c, firstDay))).averages.single().instituteCount)
        // A poll dated after the day of the calculation is not visible, so not counted; one without a notice neither.
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 13), listOf(250, 395, 355)))))
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), notice = ""))))
    }

    @Test
    fun differentQuestionsAreNeverMixed() {
        // Another list of candidates, a second round, a question without a round: three other questions.
        val otherList = poll("C", CivilDate(2026, 11, 9), listOf(300, 400, 300), candidates = listOf("alex-modele", "camille-exemple", "sacha-temoin"))
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, otherList)))
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), round = 2))))
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), round = null))))
        // A second-round hypothesis in the same polls is ignored, whatever its figures.
        val duel = PollHypothesis("h2", 2, "[EXEMPLE] Second tour", listOf(PollScore(sheet("alex-modele"), null, PollShare(480)), PollScore(sheet("camille-exemple"), null, PollShare(520))))
        val withDuels = listOf(a, b, c).map { it.copy(hypotheses = it.hypotheses + duel) }
        val computed = assertIs<AverageOfPollsResult.Computed>(compute(withDuels))
        assertEquals(1, computed.averages.size)
        assertEquals(PollShare(248), computed.averages.single().lineOf(sheet("alex-modele"))?.mean)
        // Two questions with three institutes each give two averages, apart: a candidate has a line in each.
        val second = listOf("D", "E", "F").mapIndexed { index, name ->
            poll(name, CivilDate(2026, 11, 3 + index), listOf(300, 400, 300), candidates = listOf("alex-modele", "camille-exemple", "sacha-temoin"))
        }
        val both = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c) + second))
        assertEquals(2, both.averages.size)
        assertEquals(listOf(248, 300), both.of(sheet("alex-modele")).map { it.second.mean.tenths })
        assertEquals(1, both.of(sheet("dominique-fictif")).size)
        assertNull(both.averages.last().lineOf(sheet("dominique-fictif")))
    }

    @Test
    fun theAverageIsHiddenTheDayBeforeAndTheDayOfARoundLikeThePolls() {
        val recent = listOf("A", "B", "C").mapIndexed { index, name -> poll(name, CivilDate(2027, 2, 20 + index), listOf(245, 400, 355)) }
        assertIs<AverageOfPollsResult.Computed>(compute(recent, at(2027, 3, 5, 23)))
        assertEquals(AverageOfPollsResult.Hidden, compute(recent, at(2027, 3, 6, 0)))
        assertEquals(AverageOfPollsResult.Hidden, compute(recent, at(2027, 3, 7, 21)))
        assertIs<AverageOfPollsResult.Computed>(compute(recent, at(2027, 3, 8, 0)))
        // The second round is voted on Saturday 20 March overseas: hidden from Friday 19 March at 0 h.
        assertEquals(AverageOfPollsResult.Hidden, compute(recent, at(2027, 3, 19, 0)))
        // Without any poll it is still « hidden » during the silence, never « not enough »: nothing is said at all.
        assertEquals(AverageOfPollsResult.Hidden, compute(emptyList(), at(2027, 3, 6, 10)))
    }
}
