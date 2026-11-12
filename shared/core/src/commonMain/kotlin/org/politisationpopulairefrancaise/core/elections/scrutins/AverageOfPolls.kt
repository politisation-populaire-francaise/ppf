package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog

/*
 * The average of the published polls (decision of the owner of 12 November 2026, « je valide tes précautions »,
 * `docs/integration/elections.md`, sections 10.4 and 10.5; method in plain French: `docs/integration/
 * elections-moyenne-sondages.md`).
 *
 * An average is not a poll: it questions nobody. In the code and on the screens it is never called a poll; the
 * screens show it apart from the list of the polls, under the sentence « Moyenne des sondages publiés, calculée par
 * PPF. Ni un sondage au sens de la loi du 19 juillet 1977, ni une prévision. », with its method and the published
 * figures it comes from. No trend, no rank, nobody « ahead »: one figure per candidate, shown in alphabetical order.
 * Only first-round voting intentions are averaged: popularity barometers, whose questions differ, never are.
 */

/**
 * One poll kept for an average. [hypotheses] are the first-round hypotheses read in it (one in the strict method,
 * every one in the global method); [hypothesis] is the first of them.
 */
data class RetainedPoll(
    val poll: PublishedPoll,
    val hypothesis: PollHypothesis,
    val hypotheses: List<PollHypothesis> = listOf(hypothesis),
)

/**
 * The line of one candidate in an average: the mean, rounded to the tenth, and beside it what it comes from, so that
 * anyone can redo the calculation. [values] holds one figure per poll kept for this candidate, in the order of
 * [polls]: the published figure, or the mean of the published figures when the poll tested the candidate in several
 * hypotheses (they are all in `RetainedPoll.hypotheses`).
 */
data class AverageLine(
    /** The sheet of the candidate in « Voir », when the polls name one. */
    val candidate: ContentAddress?,
    /** The name as the polls publish it, for a candidate without a sheet. */
    val name: String?,
    val mean: PollShare,
    val values: List<PollShare>,
    /** The polls this line rests on, one per institute, the most recent first; each with the hypotheses that tested the candidate. */
    val polls: List<RetainedPoll> = emptyList(),
) {
    /** How many institutes tested this candidate: one poll per institute, bounded figures included. */
    val instituteCount: Int get() = values.size

    /** How many of them gave a figure, not a bound: the mean rests on these only. */
    val numericCount: Int get() = values.count { it.isNumeric }

    /**
     * True when every figure kept for this candidate is bounded (« <1 », « <0,5 »): there is no mean, and the screen says
     * « moins de 1 % dans N sondages », [mean] being the largest bound and N [instituteCount].
     */
    val boundedOnly: Boolean get() = mean.below

    fun concerns(sheet: ContentAddress): Boolean = candidate == sheet

    fun displayName(nameOf: (ContentAddress) -> String?): String = candidate?.let(nameOf) ?: name ?: candidate?.identifier.orEmpty()
}

/**
 * The average of the published polls for one election and one round. It carries everything its method publishes:
 * the polls kept (one per institute, the most recent first), the period, the day of the calculation, and whether the
 * polls tested different lists of candidates ([candidateListsDiffer]).
 */
data class AverageOfPolls(
    val electionId: String,
    val round: Int,
    /** One line per candidate, in a fixed neutral order; shown by name ([linesByName]), never by figure. */
    val lines: List<AverageLine>,
    /** Every poll kept, one per institute, the most recent first. */
    val polls: List<RetainedPoll>,
    /** The first and the last day of the period: only polls first published between them are kept. */
    val periodFrom: CivilDate,
    val periodTo: CivilDate,
    /** The day of the calculation, Paris time. */
    val computedOn: CivilDate,
    /**
     * True when the polls kept did not all offer the same candidates: the screen then says « Les listes de candidats
     * testées diffèrent d'un sondage à l'autre. » Always false in the strict method.
     */
    val candidateListsDiffer: Boolean = false,
) {
    /** How many institutes the average rests on: one poll per institute. A line may rest on fewer ([AverageLine.instituteCount]). */
    val instituteCount: Int get() = polls.size

    fun lineOf(sheet: ContentAddress): AverageLine? = lines.firstOrNull { it.concerns(sheet) }

    /** The lines in alphabetical order of the names, the same order as everywhere else for candidates. */
    fun linesByName(nameOf: (ContentAddress) -> String?): List<AverageLine> =
        lines.sortedBy { FrenchText.fold(it.displayName(nameOf).removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()) }
}

/** What the calculation gives at a given moment. */
sealed interface AverageOfPollsResult {
    /** The day before or the day of a round: nothing is shown, computed again nor notified, like the polls themselves. */
    data object Hidden : AverageOfPollsResult

    /**
     * « Pas assez de sondages publiés »: no candidate was tested by [required] institutes in the period. [found] is
     * the largest number of institutes that tested one same candidate (0 when there is no poll).
     */
    data class NotEnough(val found: Int, val required: Int) : AverageOfPollsResult

    /**
     * The averages: one in the global method, one per list of candidates in the strict method (the one resting on
     * the most recent polls first). A candidate tested by fewer than three institutes has no line.
     */
    data class Computed(val averages: List<AverageOfPolls>) : AverageOfPollsResult {
        /** The lines of [sheet], one per average that has a line for this candidate. */
        fun of(sheet: ContentAddress): List<Pair<AverageOfPolls, AverageLine>> =
            averages.mapNotNull { average -> average.lineOf(sheet)?.let { average to it } }
    }
}

/**
 * The method, the same for every candidate and published as it is coded (version [VERSION]):
 * 1. only polls a screen may show at that moment ([PollCatalog.visible]: none the day before and the day of a round,
 *    none dated in the future), about the election, with a notice at the Commission des sondages;
 * 2. first published during the last [PERIOD_DAYS] days, the day of the calculation included;
 * 3. only first-round voting intentions: a second-round question, a question without a round and every barometer of
 *    popularity ([PollMeasure.POPULARITY]) are left out;
 * 4. for each institute, its most recent poll only;
 * 5. for each candidate, their figure in each of these polls: the published figure, or the plain mean of the
 *    published figures when the poll tested the candidate in several first-round hypotheses;
 * 6. a candidate tested by fewer than [MIN_POLLS] institutes has no average;
 * 7. the plain mean of these figures, every institute counting the same, rounded to the tenth.
 *
 * The lists of candidates offered often differ from a poll to another: the result says so
 * ([AverageOfPolls.candidateListsDiffer]). The strict method (`sameCandidatesOnly`) only averages polls that offered
 * exactly the same candidates, one average per list: it will fit once the official list is published.
 */
object AverageOfPollsMethod {
    /** The version of the method, to publish with it and to raise at every change. Version 2: per candidate, lists may differ (section 10.5). */
    const val VERSION: Int = 2

    const val PERIOD_DAYS: Int = 30

    /** Below three institutes, a mean would say more about one institute than about the polls. */
    const val MIN_POLLS: Int = 3

    /** Only the first round is averaged. */
    const val ROUND: Int = 1

    fun compute(
        catalog: PollCatalog,
        electionId: String,
        epochSeconds: Long,
        rounds: List<ElectionRound>,
        periodDays: Int = PERIOD_DAYS,
        /** The strict method: only polls that offered exactly the same candidates, one average per list. */
        sameCandidatesOnly: Boolean = false,
    ): AverageOfPollsResult {
        if (PollFreeze.isFrozen(epochSeconds, rounds)) return AverageOfPollsResult.Hidden
        val today = ParisTime.moment(epochSeconds).date
        return averageOn(catalog.visibleOf(electionId, epochSeconds, rounds), electionId, today, periodDays, sameCandidatesOnly)
    }

    /**
     * The curve of the published polls of one election (decision of the owner of 12 November 2026, section 10.6):
     * every first-round voting intention as a raw point (day of the end of the interviews, institute, figure, poll);
     * the average of each candidate as this method gives it at the end of each day a voting-intention poll was first
     * published, only where it can be computed (three institutes); and the barometers of popularity, one series per
     * institute and per question, never merged nor averaged. Nothing at all during the two silent days of a round.
     *
     * [from] limits what is drawn (the raw points by the end of their interviews, the averages by their day); each
     * average still looks back over its own [periodDays]. The value of a day is the one the method gave that day,
     * from the polls published by then: a poll counts from its first publication, never before.
     */
    fun series(
        catalog: PollCatalog,
        electionId: String,
        epochSeconds: Long,
        rounds: List<ElectionRound>,
        from: CivilDate? = null,
        periodDays: Int = PERIOD_DAYS,
    ): PollSeriesResult {
        if (PollFreeze.isFrozen(epochSeconds, rounds)) return PollSeriesResult.Hidden
        val today = ParisTime.moment(epochSeconds).date
        val start = from ?: CivilDate(1, 1, 1)
        val visible = catalog.visibleOf(electionId, epochSeconds, rounds)
        val voting = visible.filter { it.measure == PollMeasure.VOTING_INTENTION }

        val rawPoints = voting.filter { it.fieldworkTo >= start && it.fieldworkTo <= today }
            .flatMap { poll -> poll.hypotheses.filter { it.round == ROUND }.flatMap { hypothesis -> hypothesis.scores.map { PollPoint(poll, hypothesis, it) } } }
            .sortedWith(POINT_ORDER)

        val days = voting.filter { poll -> poll.hypotheses.any { it.round == ROUND } && poll.publishedOn >= start && poll.publishedOn <= today }
            .map { it.publishedOn }.distinct().sorted()
        val pointsByCandidate = LinkedHashMap<String, MutableList<AveragePoint>>()
        val names = HashMap<String, Pair<ContentAddress?, String?>>()
        var listsDiffer = false
        days.forEach { day ->
            val average = (averageOn(voting, electionId, day, periodDays, sameCandidatesOnly = false) as? AverageOfPollsResult.Computed)?.averages?.single() ?: return@forEach
            listsDiffer = listsDiffer || average.candidateListsDiffer
            // A bound is not a value: no point is drawn for it on the line of the average.
            average.lines.filterNot { it.boundedOnly }.forEach { line ->
                val key = line.candidate?.toString() ?: ("nom:" + FrenchText.fold(line.name.orEmpty()))
                pointsByCandidate.getOrPut(key) { mutableListOf() }.add(AveragePoint(day, line.mean, line.numericCount))
                names.getOrPut(key) { line.candidate to line.name }
            }
        }
        val averages = pointsByCandidate.entries.sortedBy { it.key }.map { (key, points) ->
            val (candidate, name) = names.getValue(key)
            CandidateAverageSeries(candidate, name, points)
        }

        val popularity = visible.filter { it.measure == PollMeasure.POPULARITY && it.fieldworkTo >= start && it.fieldworkTo <= today }
            .flatMap { poll -> poll.hypotheses.map { hypothesis -> Triple(FrenchText.fold(poll.institute), FrenchText.fold(hypothesis.label), poll to hypothesis) } }
            .groupBy { (institute, question, _) -> institute to question }
            .entries.sortedBy { it.key.first + "\u0000" + it.key.second }
            .map { (_, asked) ->
                val first = asked.first().third
                PopularitySeries(
                    institute = first.first.institute,
                    question = first.second.label,
                    points = asked.flatMap { (_, _, pair) -> pair.second.scores.map { PollPoint(pair.first, pair.second, it) } }.sortedWith(POINT_ORDER),
                )
            }

        return PollSeriesResult.Computed(
            votingIntentions = VotingIntentionSeries(electionId, start.takeIf { from != null }, today, today, averages, rawPoints, listsDiffer),
            popularity = popularity,
        )
    }

    /**
     * The average as the method gives it at the end of [day], from [polls] already visible to the reader: the
     * voting-intention polls with a notice, first published during the [periodDays] days that end on [day].
     */
    private fun averageOn(polls: List<PublishedPoll>, electionId: String, day: CivilDate, periodDays: Int, sameCandidatesOnly: Boolean): AverageOfPollsResult {
        val periodFrom = CivilDate.fromEpochDays(day.toEpochDays() - (periodDays - 1))
        val kept = polls.filter {
            it.measure == PollMeasure.VOTING_INTENTION && it.noticeUrl.startsWith("https://") && it.publishedOn >= periodFrom && it.publishedOn <= day
        }
        return if (sameCandidatesOnly) strict(kept, electionId, periodFrom, day) else global(kept, electionId, periodFrom, day)
    }

    /** The raw points by the end of their interviews, then by institute, poll, hypothesis and candidate: a fixed order, never a figure. */
    private val POINT_ORDER: Comparator<PollPoint> = compareBy<PollPoint>({ it.day }, { FrenchText.fold(it.institute) }, { it.poll.address?.identifier.orEmpty() }, { it.poll.publishedOn })
        .thenBy { it.hypothesis.id }.thenBy { candidateKey(it.score) }

    /** One average over every institute: each candidate over the institutes whose most recent poll tested them. */
    private fun global(polls: List<PublishedPoll>, electionId: String, periodFrom: CivilDate, today: CivilDate): AverageOfPollsResult {
        // The most recent poll of each institute that asked a first-round question in the period.
        val latest = polls.mapNotNull { poll ->
            val firstRound = poll.hypotheses.filter { it.round == ROUND }
            if (firstRound.isEmpty()) null else RetainedPoll(poll, firstRound.first(), firstRound)
        }.groupBy { FrenchText.fold(it.poll.institute) }.values
            .map { ofInstitute -> ofInstitute.sortedWith(RECENT_FIRST).first() }
            .sortedWith(RECENT_FIRST)

        val keys = latest.flatMap { kept -> kept.hypotheses.flatMap { it.scores.map(::candidateKey) } }.distinct().sorted()
        val tested = keys.associateWith { key ->
            latest.mapNotNull { kept ->
                val testing = kept.hypotheses.filter { hypothesis -> hypothesis.scores.any { candidateKey(it) == key } }
                if (testing.isEmpty()) null else RetainedPoll(kept.poll, testing.first(), testing)
            }
        }
        val lines = keys.mapNotNull { key ->
            val kept = tested.getValue(key)
            if (kept.size < MIN_POLLS) return@mapNotNull null
            // Exact fractions all the way: the figure of a poll is the mean of its figures in its hypotheses, and nothing is
            // rounded before the end. A bounded « <1 » is never a number: a poll where the candidate has only bounds gives
            // no figure, and the mean rests on the polls with a figure only.
            val perPoll = kept.map { retained -> retained.hypotheses.map { hypothesis -> hypothesis.scores.first { candidateKey(it) == key } } }
            val numeric = perPoll.map { scores -> scores.filter { it.share.isNumeric } }.filter { it.isNotEmpty() }
            val mean = when {
                numeric.size >= MIN_POLLS -> {
                    var sum = Fraction(0, 1)
                    numeric.forEach { scores -> sum += Fraction(scores.sumOf { it.share.tenths }.toLong(), scores.size.toLong()) }
                    PollShare((sum / numeric.size.toLong()).roundedHalfUp())
                }
                // Only bounds: « moins de 1 % dans N sondages », never a made-up figure.
                numeric.isEmpty() -> boundOf(perPoll.flatten().map { it.share })
                // A few figures and some bounds: too few figures for a mean, and the bounds are not figures.
                else -> return@mapNotNull null
            }
            AverageLine(
                candidate = perPoll.flatten().firstNotNullOfOrNull { it.candidate },
                name = perPoll.flatten().firstNotNullOfOrNull { it.name },
                mean = mean,
                values = perPoll.map { scores -> meanOf(scores.map { it.share }) },
                polls = kept,
            )
        }
        if (lines.isEmpty()) return AverageOfPollsResult.NotEnough(found = tested.values.maxOfOrNull { it.size } ?: 0, required = MIN_POLLS)
        val lists = latest.flatMap { kept -> kept.hypotheses.map(::questionKey) }.distinct()
        return AverageOfPollsResult.Computed(listOf(AverageOfPolls(electionId, ROUND, lines, latest, periodFrom, today, today, candidateListsDiffer = lists.size > 1)))
    }

    /** One average per list of candidates: only polls that offered exactly the same candidates are put together. */
    private fun strict(polls: List<PublishedPoll>, electionId: String, periodFrom: CivilDate, today: CivilDate): AverageOfPollsResult {
        // Every first-round question asked in the period, with the polls that asked it.
        val byQuestion = polls.flatMap { poll -> poll.hypotheses.filter { it.round == ROUND }.map { RetainedPoll(poll, it) } }
            .groupBy { questionKey(it.hypothesis) }
        // For each question, the most recent poll of each institute.
        val latestByQuestion = byQuestion.mapValues { (_, asked) ->
            asked.groupBy { FrenchText.fold(it.poll.institute) }.values
                .map { ofInstitute -> ofInstitute.sortedWith(RECENT_FIRST).first() }
                .sortedWith(RECENT_FIRST)
        }
        val enough = latestByQuestion.values.filter { it.size >= MIN_POLLS }
        if (enough.isEmpty()) return AverageOfPollsResult.NotEnough(found = latestByQuestion.values.maxOfOrNull { it.size } ?: 0, required = MIN_POLLS)

        val averages = enough.map { retained ->
            val keys = retained.first().hypothesis.scores.map(::candidateKey).sorted()
            val lines = keys.mapNotNull { key ->
                val scores = retained.map { kept -> kept.hypothesis.scores.first { candidateKey(it) == key } }
                val numeric = scores.count { it.share.isNumeric }
                // The mean of the figures, from three of them; only bounds: the bound; otherwise no line.
                if (numeric in 1 until MIN_POLLS) return@mapNotNull null
                AverageLine(
                    candidate = scores.firstNotNullOfOrNull { it.candidate },
                    name = scores.firstNotNullOfOrNull { it.name },
                    mean = meanOf(scores.map { it.share }),
                    values = scores.map { it.share },
                    polls = retained,
                )
            }
            AverageOfPolls(electionId, ROUND, lines, retained, periodFrom, today, today)
        }
        return AverageOfPollsResult.Computed(
            averages.sortedWith(compareByDescending<AverageOfPolls> { it.polls.first().poll.publishedOn }.thenByDescending { it.instituteCount }.thenBy { questionKey(it.polls.first().hypothesis) }),
        )
    }

    /**
     * The plain mean of the figures of [shares], rounded to the tenth of a percent, a half going up. The bounded ones
     * (« <1 ») are left out; when there are only bounded ones, the largest bound, still bounded.
     */
    fun meanOf(shares: List<PollShare>): PollShare {
        require(shares.isNotEmpty()) { "a mean needs at least one figure" }
        val numeric = shares.filter { it.isNumeric }
        if (numeric.isEmpty()) return boundOf(shares)
        return PollShare(Fraction(numeric.sumOf { it.tenths }.toLong(), numeric.size.toLong()).roundedHalfUp())
    }

    /** The largest bound of bounded figures: « <1 » and « <0,5 » give « moins de 1 % ». */
    private fun boundOf(shares: List<PollShare>): PollShare = PollShare(shares.maxOf { it.tenths }, below = true)

    /** The most recently published first, then the most recent interviews, then a fixed order. */
    private val RECENT_FIRST: Comparator<RetainedPoll> =
        compareByDescending<RetainedPoll> { it.poll.publishedOn }.thenByDescending { it.poll.fieldworkTo }.thenBy { it.poll.address?.identifier.orEmpty() }.thenBy { it.hypothesis.id }

    /** One candidate: the sheet in « Voir », else the published name with accents and case ignored. */
    private fun candidateKey(score: PollScore): String = score.candidate?.toString() ?: ("nom:" + FrenchText.fold(score.name.orEmpty()))

    /** A list of candidates offered: two different sets are two different questions. */
    private fun questionKey(hypothesis: PollHypothesis): String = hypothesis.scores.map(::candidateKey).sorted().joinToString("|")

    /** An exact fraction of tenths of a percent, so that a mean of means is rounded once, at the end. */
    private class Fraction(numerator: Long, denominator: Long) {
        val numerator: Long
        val denominator: Long

        init {
            require(denominator > 0) { "a fraction has a positive denominator" }
            val divisor = gcd(if (numerator < 0) -numerator else numerator, denominator)
            this.numerator = numerator / divisor
            this.denominator = denominator / divisor
        }

        operator fun plus(other: Fraction): Fraction = Fraction(numerator * other.denominator + other.numerator * denominator, denominator * other.denominator)

        operator fun div(count: Long): Fraction = Fraction(numerator, denominator * count)

        /** The nearest whole number, a half going up (the values here are never negative). */
        fun roundedHalfUp(): Int = ((2 * numerator + denominator) / (2 * denominator)).toInt()

        private fun gcd(a: Long, b: Long): Long = if (b == 0L) (if (a == 0L) 1L else a) else gcd(b, a % b)
    }
}
