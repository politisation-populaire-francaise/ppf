package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog

/*
 * The average of the published polls (decision of the owner of 12 November 2026, « je valide tes précautions »,
 * `docs/integration/elections.md`, section 10.4; method in plain French: `docs/integration/
 * elections-moyenne-sondages.md`).
 *
 * An average is not a poll: it questions nobody. In the code and on the screens it is never called a poll; the
 * screens show it apart from the list of the polls, under the sentence « Moyenne des sondages publiés, calculée par
 * PPF. Ni un sondage au sens de la loi du 19 juillet 1977, ni une prévision. », with its method and the published
 * figures it comes from. No trend, no rank, nobody « ahead »: one figure per candidate, shown in alphabetical order.
 */

/** One poll kept for an average, with the hypothesis read in it. */
data class RetainedPoll(val poll: PublishedPoll, val hypothesis: PollHypothesis)

/**
 * The line of one candidate in an average: the mean of the published figures, rounded to the tenth, and beside it the
 * figures themselves ([values], in the order of [AverageOfPolls.polls]), so that anyone can redo the calculation.
 */
data class AverageLine(
    /** The sheet of the candidate in « Voir », when the polls name one. */
    val candidate: ContentAddress?,
    /** The name as the polls publish it, for a candidate without a sheet. */
    val name: String?,
    val mean: PollShare,
    val values: List<PollShare>,
) {
    fun concerns(sheet: ContentAddress): Boolean = candidate == sheet

    fun displayName(nameOf: (ContentAddress) -> String?): String = candidate?.let(nameOf) ?: name ?: candidate?.identifier.orEmpty()
}

/**
 * The average of the published polls for one election, one round and one same question: the first-round voting
 * intentions of the polls that offered exactly the same candidates. It carries everything its method publishes: the
 * polls kept (one per institute, the most recent first), the period, the day of the calculation.
 */
data class AverageOfPolls(
    val electionId: String,
    val round: Int,
    /** One line per candidate offered, in a fixed neutral order; shown by name ([linesByName]), never by figure. */
    val lines: List<AverageLine>,
    val polls: List<RetainedPoll>,
    /** The first and the last day of the period: only polls first published between them are kept. */
    val periodFrom: CivilDate,
    val periodTo: CivilDate,
    /** The day of the calculation, Paris time. */
    val computedOn: CivilDate,
) {
    /** How many institutes the average rests on: one poll per institute. */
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
     * « Pas assez de sondages publiés »: fewer than [required] institutes published, in the period, a poll asking
     * the same question. [found] is the largest number of institutes that share one question (0 when there is none).
     */
    data class NotEnough(val found: Int, val required: Int) : AverageOfPollsResult

    /**
     * One average per question, that is per set of candidates offered: the one resting on the most recent polls
     * first. Two different questions are never merged, so a candidate may have a line in several of them.
     */
    data class Computed(val averages: List<AverageOfPolls>) : AverageOfPollsResult {
        /** The lines of [sheet], one per average that offered this candidate. */
        fun of(sheet: ContentAddress): List<Pair<AverageOfPolls, AverageLine>> =
            averages.mapNotNull { average -> average.lineOf(sheet)?.let { average to it } }
    }
}

/**
 * The method, the same for every candidate and published as it is coded:
 * 1. only polls a screen may show at that moment ([PollCatalog.visible]: none the day before and the day of a round,
 *    none dated in the future), about the election, with a notice at the Commission des sondages;
 * 2. first published during the last [PERIOD_DAYS] days, the day of the calculation included;
 * 3. only first-round voting intentions, and only between polls that offered exactly the same candidates: a
 *    second-round question, a question without a round or another list of candidates is another question;
 * 4. for each institute, its most recent poll only;
 * 5. at least [MIN_POLLS] polls, otherwise nothing is computed;
 * 6. for each candidate, the plain mean of the published percentages, every poll counting the same, rounded to the
 *    tenth.
 */
object AverageOfPollsMethod {
    /** The version of the method, to publish with it and to raise at every change. */
    const val VERSION: Int = 1

    const val PERIOD_DAYS: Int = 30

    /** Below three polls, a mean would say more about one institute than about the polls. */
    const val MIN_POLLS: Int = 3

    /** Only the first round is averaged. */
    const val ROUND: Int = 1

    fun compute(
        catalog: PollCatalog,
        electionId: String,
        epochSeconds: Long,
        rounds: List<ElectionRound>,
        periodDays: Int = PERIOD_DAYS,
    ): AverageOfPollsResult {
        if (PollFreeze.isFrozen(epochSeconds, rounds)) return AverageOfPollsResult.Hidden
        val today = ParisTime.moment(epochSeconds).date
        val periodFrom = CivilDate.fromEpochDays(today.toEpochDays() - (periodDays - 1))
        val polls = catalog.visibleOf(electionId, epochSeconds, rounds)
            .filter { it.noticeUrl.startsWith("https://") && it.publishedOn >= periodFrom && it.publishedOn <= today }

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
            val lines = keys.map { key ->
                val scores = retained.map { kept -> kept.hypothesis.scores.first { candidateKey(it) == key } }
                AverageLine(
                    candidate = scores.firstNotNullOfOrNull { it.candidate },
                    name = scores.firstNotNullOfOrNull { it.name },
                    mean = meanOf(scores.map { it.share }),
                    values = scores.map { it.share },
                )
            }
            AverageOfPolls(electionId, ROUND, lines, retained, periodFrom, today, today)
        }
        return AverageOfPollsResult.Computed(
            averages.sortedWith(compareByDescending<AverageOfPolls> { it.polls.first().poll.publishedOn }.thenByDescending { it.instituteCount }.thenBy { questionKey(it.polls.first().hypothesis) }),
        )
    }

    /** The plain mean of [shares], rounded to the tenth of a percent, a half going up. */
    fun meanOf(shares: List<PollShare>): PollShare {
        require(shares.isNotEmpty()) { "a mean needs at least one figure" }
        val sum = shares.sumOf { it.tenths }
        return PollShare((2 * sum + shares.size) / (2 * shares.size))
    }

    /** The most recently published first, then the most recent interviews, then a fixed order. */
    private val RECENT_FIRST: Comparator<RetainedPoll> =
        compareByDescending<RetainedPoll> { it.poll.publishedOn }.thenByDescending { it.poll.fieldworkTo }.thenBy { it.poll.address?.identifier.orEmpty() }.thenBy { it.hypothesis.id }

    /** One candidate of a question: the sheet in « Voir », else the published name with accents and case ignored. */
    private fun candidateKey(score: PollScore): String = score.candidate?.toString() ?: ("nom:" + FrenchText.fold(score.name.orEmpty()))

    /** A question is the exact set of candidates offered: two different sets are two different questions. */
    private fun questionKey(hypothesis: PollHypothesis): String = hypothesis.scores.map(::candidateKey).sorted().joinToString("|")
}
