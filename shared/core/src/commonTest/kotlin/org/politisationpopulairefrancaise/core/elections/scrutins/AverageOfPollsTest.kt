package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The average of the published polls (owner's decision of 12 November 2026, sections 10.4 and 10.5 of the contract):
 * per candidate, one poll per institute over thirty days, three institutes at least, hidden with the polls, never a
 * rank; and the strict method, which only puts together polls that offered the same candidates.
 */
class AverageOfPollsTest {
    private val author = "ab".repeat(32)
    private val rounds = ExamplePolls.ROUNDS

    private fun sheet(slug: String) = ContentAddress(Article.KIND, author, slug)
    private fun at(year: Int, month: Int, day: Int, hour: Int = 12) = ParisTime.toEpochSeconds(CivilDate(year, month, day), hour, 0)

    private val names = listOf("alex-modele", "camille-exemple", "dominique-fictif")
    private val otherNames = listOf("alex-modele", "camille-exemple", "sacha-temoin")

    private fun hypothesis(id: String, round: Int?, candidates: List<String>, tenths: List<Int>) =
        PollHypothesis(id, round, "[EXEMPLE] Hypothèse $id", candidates.zip(tenths).map { (slug, value) -> PollScore(sheet(slug), null, PollShare(value)) })

    /** A fictional poll: a first-round hypothesis over [candidates] with [tenths], published on [published]. */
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
        hypotheses = listOf(hypothesis("h1", round, candidates, tenths)) + extra,
        sources = emptyList(),
    )

    private fun compute(polls: List<PublishedPoll>, now: Long = at(2026, 11, 12), strict: Boolean = false) =
        AverageOfPollsMethod.compute(PollCatalog.of(polls), ExamplePolls.ELECTION_ID, now, rounds, sameCandidatesOnly = strict)

    private val a = poll("A", CivilDate(2026, 11, 2), listOf(245, 400, 355))
    private val b = poll("B", CivilDate(2026, 11, 5), listOf(250, 390, 360))
    private val c = poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355))
    private val otherList = poll("C", CivilDate(2026, 11, 9), listOf(300, 400, 300), candidates = otherNames)

    @Test
    fun theMeanIsPlainAndRoundedToTheTenthAHalfGoingUp() {
        assertEquals(PollShare(248), AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(250), PollShare(250))))
        assertEquals(PollShare(249), AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(250), PollShare(251))))
        // 24,5 + 24,6 + 24,6 + 24,5 over four: 24,55, rounded up to 24,6.
        assertEquals(PollShare(246), AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(246), PollShare(246), PollShare(245))))
        assertEquals(PollShare(0), AverageOfPollsMethod.meanOf(listOf(PollShare(0), PollShare(0))))
        assertEquals("24,8 %", AverageOfPollsMethod.meanOf(listOf(PollShare(245), PollShare(250), PollShare(250))).toFrench())
        assertEquals(3, AverageOfPollsMethod.MIN_POLLS)
        assertEquals(30, AverageOfPollsMethod.PERIOD_DAYS)
        assertEquals(2, AverageOfPollsMethod.VERSION)
    }

    @Test
    fun threeInstitutesGiveOneLinePerCandidateWithTheFiguresBeside() {
        val computed = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c)))
        val average = computed.averages.single()
        assertEquals(3, average.instituteCount)
        assertEquals(1, average.round)
        // The same candidates in every poll: nothing to warn about.
        assertFalse(average.candidateListsDiffer)
        // The polls kept, the most recent first; the period of thirty days ending on the day of the calculation.
        assertEquals(listOf("[EXEMPLE] Institut C", "[EXEMPLE] Institut B", "[EXEMPLE] Institut A"), average.polls.map { it.poll.institute })
        assertEquals(CivilDate(2026, 10, 14) to CivilDate(2026, 11, 12), average.periodFrom to average.periodTo)
        assertEquals(CivilDate(2026, 11, 12), average.computedOn)
        // Alex: 25,0, 25,0 and 24,5 give 24,8 ; the published figures stay beside the mean, in the order of the polls.
        val alex = average.lineOf(sheet("alex-modele"))!!
        assertEquals(PollShare(248), alex.mean)
        assertEquals(listOf(250, 250, 245), alex.values.map { it.tenths })
        assertEquals(3, alex.instituteCount)
        assertEquals(listOf("[EXEMPLE] Institut C", "[EXEMPLE] Institut B", "[EXEMPLE] Institut A"), alex.polls.map { it.poll.institute })
        assertEquals(PollShare(395), average.lineOf(sheet("camille-exemple"))?.mean)
        assertEquals(PollShare(357), average.lineOf(sheet("dominique-fictif"))?.mean)
        // Shown by name, never by figure.
        assertEquals(names, average.linesByName { it.identifier }.map { line -> line.displayName { it.identifier } })
        assertEquals(1, computed.of(sheet("camille-exemple")).size)
        assertTrue(computed.of(sheet("sacha-temoin")).isEmpty())
    }

    @Test
    fun aCandidateTestedByFewerThanThreeInstitutesHasNoAverage() {
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b)))
        assertEquals(AverageOfPollsResult.NotEnough(found = 0, required = 3), compute(emptyList()))
        // The two fictional polls of the examples: two institutes only.
        assertEquals(
            AverageOfPollsResult.NotEnough(found = 2, required = 3),
            AverageOfPollsMethod.compute(ExamplePolls.catalog(author), ExamplePolls.ELECTION_ID, at(2026, 11, 12), rounds),
        )
        // Polls of another election are not counted.
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), electionId = "autre-election"))))
        // A second-round question or a question without a round is not a first-round voting intention.
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), round = 2))))
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), round = null))))
    }

    @Test
    fun whenTheListsOfCandidatesDifferEachCandidateIsAveragedOverThePollsThatTestedThemAndTheResultSaysSo() {
        // A and B offered Alex, Camille and Dominique; C offered Alex, Camille and Sacha.
        val computed = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, otherList)))
        val average = computed.averages.single()
        assertTrue(average.candidateListsDiffer)
        assertEquals(3, average.instituteCount)
        // Alex and Camille were tested by the three institutes.
        val alex = average.lineOf(sheet("alex-modele"))!!
        assertEquals(listOf(300, 250, 245), alex.values.map { it.tenths })
        assertEquals(PollShare(265), alex.mean)
        assertEquals(PollShare(397), average.lineOf(sheet("camille-exemple"))?.mean)
        // Dominique by two, Sacha by one: no average for them, and no line that would look like one.
        assertNull(average.lineOf(sheet("dominique-fictif")))
        assertNull(average.lineOf(sheet("sacha-temoin")))
        assertEquals(listOf("alex-modele", "camille-exemple"), average.linesByName { it.identifier }.map { it.candidate?.identifier })
    }

    @Test
    fun inOnePollTheFigureOfACandidateIsTheMeanOfTheHypothesesThatTestedThemRoundedOnlyAtTheEnd() {
        // C tested Alex and Camille twice in the first round: 25,0 then 27,0 for Alex; 39,5 then 73,0 for Camille.
        val twice = poll("C", CivilDate(2026, 11, 9), listOf(250, 395, 355), extra = listOf(hypothesis("h1b", 1, listOf("alex-modele", "camille-exemple"), listOf(270, 730))))
        // A second-round hypothesis in the same poll is ignored, whatever its figures.
        val withDuel = twice.copy(hypotheses = twice.hypotheses + hypothesis("h2", 2, listOf("alex-modele", "camille-exemple"), listOf(480, 520)))
        val average = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, withDuel))).averages.single()
        assertTrue(average.candidateListsDiffer)
        val alex = average.lineOf(sheet("alex-modele"))!!
        // Alex in C: (25,0 + 27,0) / 2 = 26,0 ; then (26,0 + 25,0 + 24,5) / 3 = 25,17, shown 25,2.
        assertEquals(listOf(260, 250, 245), alex.values.map { it.tenths })
        assertEquals(PollShare(252), alex.mean)
        assertEquals(listOf("h1", "h1b"), alex.polls.first().hypotheses.map { it.id })
        // Camille in C: (39,5 + 73,0) / 2 = 56,25 ; then (56,25 + 39,0 + 40,0) / 3 = 45,08, shown 45,1.
        val camille = average.lineOf(sheet("camille-exemple"))!!
        assertEquals(listOf(563, 390, 400), camille.values.map { it.tenths })
        assertEquals(PollShare(451), camille.mean)
        // Dominique was tested once in C: her published figure.
        assertEquals(listOf(355, 360, 355), average.lineOf(sheet("dominique-fictif"))?.values?.map { it.tenths })
    }

    @Test
    fun onlyTheMostRecentPollOfEachInstituteInThePeriodCounts() {
        // Two polls of the institute A: the later one replaces the earlier one, it does not add to it.
        val later = poll("A", CivilDate(2026, 11, 10), listOf(300, 400, 300))
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, later, b)))
        val computed = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, later, b, c)))
        assertEquals(listOf(300, 250, 250), computed.averages.single().lineOf(sheet("alex-modele"))?.values?.map { it.tenths })
        // A candidate the most recent poll of an institute did not test is not looked for in its earlier polls.
        val laterWithoutDominique = poll("A", CivilDate(2026, 11, 10), listOf(300, 400), candidates = listOf("alex-modele", "camille-exemple"))
        assertNull(assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, laterWithoutDominique, b, c))).averages.single().lineOf(sheet("dominique-fictif")))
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
    fun theStrictMethodOnlyPutsTogetherPollsThatOfferedExactlyTheSameCandidates() {
        // Another list of candidates is another question: not enough polls on any one of them.
        assertEquals(AverageOfPollsResult.NotEnough(found = 2, required = 3), compute(listOf(a, b, otherList), strict = true))
        val same = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c), strict = true)).averages.single()
        assertFalse(same.candidateListsDiffer)
        assertEquals(PollShare(248), same.lineOf(sheet("alex-modele"))?.mean)
        // Two lists with three institutes each give two averages, apart: a candidate has a line in each.
        val second = listOf("D", "E", "F").mapIndexed { index, name -> poll(name, CivilDate(2026, 11, 3 + index), listOf(300, 400, 300), candidates = otherNames) }
        val both = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c) + second, strict = true))
        assertEquals(2, both.averages.size)
        assertEquals(listOf(248, 300), both.of(sheet("alex-modele")).map { it.second.mean.tenths })
        assertEquals(1, both.of(sheet("dominique-fictif")).size)
        assertNull(both.averages.last().lineOf(sheet("dominique-fictif")))
        // The same six polls in the global method: one average, over the six institutes for Alex.
        val global = assertIs<AverageOfPollsResult.Computed>(compute(listOf(a, b, c) + second)).averages.single()
        assertTrue(global.candidateListsDiffer)
        assertEquals(6, global.lineOf(sheet("alex-modele"))?.instituteCount)
        assertEquals(3, global.lineOf(sheet("dominique-fictif"))?.instituteCount)
    }

    @Test
    fun theAverageIsHiddenTheDayBeforeAndTheDayOfARoundLikeThePolls() {
        val recent = listOf("A", "B", "C").mapIndexed { index, name -> poll(name, CivilDate(2027, 2, 20 + index), listOf(245, 400, 355)) }
        assertIs<AverageOfPollsResult.Computed>(compute(recent, at(2027, 3, 5, 23)))
        assertEquals(AverageOfPollsResult.Hidden, compute(recent, at(2027, 3, 6, 0)))
        assertEquals(AverageOfPollsResult.Hidden, compute(recent, at(2027, 3, 7, 21)))
        assertEquals(AverageOfPollsResult.Hidden, compute(recent, at(2027, 3, 7, 21), strict = true))
        assertIs<AverageOfPollsResult.Computed>(compute(recent, at(2027, 3, 8, 0)))
        // The second round is voted on Saturday 20 March overseas: hidden from Friday 19 March at 0 h.
        assertEquals(AverageOfPollsResult.Hidden, compute(recent, at(2027, 3, 19, 0)))
        // Without any poll it is still « hidden » during the silence, never « not enough »: nothing is said at all.
        assertEquals(AverageOfPollsResult.Hidden, compute(emptyList(), at(2027, 3, 6, 10)))
    }

    /** A poll of [institute] where Alex has [alex] (« <1 » allowed) and the two others a figure. */
    private fun withAlex(institute: String, day: Int, alex: String) = poll(institute, CivilDate(2026, 11, day), listOf(0, 600, 400)).let { base ->
        val h = base.hypotheses.single()
        base.copy(hypotheses = listOf(h.copy(scores = listOf(PollScore(sheet("alex-modele"), null, PollShare.parse(alex)!!)) + h.scores.drop(1))))
    }

    @Test
    fun theAverageRestsOnTheFiguresOnlyAndOnlyBoundsSayLessThan() {
        // Three figures and one bound: the mean of the three figures, the bound shown beside.
        val mixed = assertIs<AverageOfPollsResult.Computed>(compute(listOf(withAlex("A", 2, "2"), withAlex("B", 4, "3"), withAlex("C", 6, "4"), withAlex("D", 8, "<1"))))
        val alex = mixed.averages.single().lineOf(sheet("alex-modele"))!!
        assertEquals(PollShare(30), alex.mean)
        assertEquals(4, alex.instituteCount)
        assertEquals(3, alex.numericCount)
        assertFalse(alex.boundedOnly)
        assertEquals(PollShare(10, below = true), alex.values.first())
        // Only bounds in three polls: « moins de 1 % dans 3 sondages », the largest bound.
        val bounds = assertIs<AverageOfPollsResult.Computed>(compute(listOf(withAlex("A", 2, "<1"), withAlex("B", 4, "<0,5"), withAlex("C", 6, "<1"))))
        val onlyBounds = bounds.averages.single().lineOf(sheet("alex-modele"))!!
        assertTrue(onlyBounds.boundedOnly)
        assertEquals(PollShare(10, below = true), onlyBounds.mean)
        assertEquals("moins de 1 %", onlyBounds.mean.toFrench())
        assertEquals(3, onlyBounds.instituteCount)
        assertEquals(0, onlyBounds.numericCount)
        // Two figures and one bound: too few figures, and a bound is not a figure: no line for Alex.
        val tooFew = assertIs<AverageOfPollsResult.Computed>(compute(listOf(withAlex("A", 2, "2"), withAlex("B", 4, "3"), withAlex("C", 6, "<1"))))
        assertNull(tooFew.averages.single().lineOf(sheet("alex-modele")))
        assertEquals(PollShare(600), tooFew.averages.single().lineOf(sheet("camille-exemple"))?.mean)
        // The mean of figures leaves bounds out; only bounds give the largest one.
        assertEquals(PollShare(30), AverageOfPollsMethod.meanOf(listOf(PollShare(20), PollShare(40), PollShare(10, below = true))))
        assertEquals(PollShare(10, below = true), AverageOfPollsMethod.meanOf(listOf(PollShare(5, below = true), PollShare(10, below = true))))
    }

    @Test
    fun aBoundIsNeverDrawnOnTheLineOfTheAverage() {
        val catalog = PollCatalog.of(listOf(withAlex("A", 2, "<1"), withAlex("B", 4, "<1"), withAlex("C", 6, "<1")))
        val series = assertIs<PollSeriesResult.Computed>(AverageOfPollsMethod.series(catalog, ExamplePolls.ELECTION_ID, at(2026, 11, 12), rounds))
        assertNull(series.votingIntentions.averageOf(sheet("alex-modele")))
        assertEquals(1, series.votingIntentions.averageOf(sheet("camille-exemple"))?.points?.size)
        // The raw points keep the bound as published.
        assertTrue(series.votingIntentions.pointsOf(sheet("alex-modele")).all { it.share.below })
    }
}
