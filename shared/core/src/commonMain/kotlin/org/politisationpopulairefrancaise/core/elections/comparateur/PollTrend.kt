package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsMethod
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsResult
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.elections.scrutins.PollShare
import org.politisationpopulairefrancaise.core.elections.scrutins.PublishedPoll
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * The curve of the voting intentions (owner's words of 12 November 2026: « une courbe d'évolution de popularité grâce
 * à ses données […] au dessus des card contenant les chiffres »; contract, section 10.6): for each candidate chosen,
 * every published poll as a point (last day of its fieldwork), and a line through the average computed day by day by
 * the method of the ballots block (section 10.5), under its own words, never called a poll. Hidden, like the polls,
 * the day before and the day of every round. The series belongs to the block of the ballots; until it is delivered,
 * [CatalogPollTrend] computes it from the same catalog and the same method, behind this small port.
 *
 * The barometers of popularity are not in the model of the polls yet: their series (one per institute and question,
 * never merged) will come with them.
 */

/** One value of a curve. */
data class TrendPoint(val date: CivilDate, val share: PollShare)

/** One published poll on the curve of a candidate: in one poll, the mean of the hypotheses where the candidate is tested. */
data class TrendPoll(val poll: PublishedPoll, val date: CivilDate, val share: PollShare)

/** The curve of one candidate: the polls as points, the average as a line (empty when it could never be computed). */
data class CandidateTrend(val candidate: ContentAddress, val polls: List<TrendPoll>, val average: List<TrendPoint>) {
    val isEmpty: Boolean get() = polls.isEmpty() && average.isEmpty()

    /** The value of the average on [date], when it was computed that day. */
    fun averageOn(date: CivilDate): PollShare? = average.firstOrNull { it.date == date }?.share
}

/** The periods of the curve, the same for every candidate. */
enum class TrendPeriod(val id: String, val months: Int?) {
    THREE_MONTHS("3-mois", 3),
    SIX_MONTHS("6-mois", 6),
    ONE_YEAR("1-an", 12),
    ALL("tout", null),
    ;

    /** The first day shown on [today]; null for everything. */
    fun since(today: CivilDate): CivilDate? {
        val months = this.months ?: return null
        val total = today.year * 12 + (today.month - 1) - months
        val year = total.floorDiv(12)
        val month = total.mod(12) + 1
        return CivilDate.parseIso(CivilDate(year, month, today.day).toIso()) ?: CivilDate(year, month, 28)
    }
}

interface PollTrendSource {
    /** The two silent days of a round: no curve at all, for anyone. */
    val masked: Boolean

    /** The curve of [candidate] from [from] (null: from the first poll); null when no poll ever tested the person. */
    fun trendOf(candidate: ContentAddress, from: CivilDate?): CandidateTrend?

    companion object {
        val NONE: PollTrendSource = object : PollTrendSource {
            override val masked: Boolean = false
            override fun trendOf(candidate: ContentAddress, from: CivilDate?): CandidateTrend? = null
        }
    }
}

/**
 * The curve computed from the catalog of the polls with the method of the ballots block, as it would have been
 * computed on each day (only the polls published by then, the same thirty days, the same threshold). Provisional:
 * the ballots block will provide the series itself.
 */
class CatalogPollTrend(
    private val catalog: PollCatalog,
    private val electionId: String,
    private val nowSeconds: Long,
    private val rounds: List<ElectionRound>,
) : PollTrendSource {
    override val masked: Boolean get() = PollFreeze.isFrozen(nowSeconds, rounds)

    private val today: CivilDate get() = ParisTime.moment(nowSeconds).date

    /** The computation of each day, done once for every candidate. */
    private val daily: Map<CivilDate, AverageOfPollsResult.Computed> by lazy {
        val polls = catalog.visibleOf(electionId, nowSeconds, rounds)
        val first = polls.minOfOrNull { it.publishedOn } ?: return@lazy emptyMap()
        val start = maxOf(first.toEpochDays(), today.toEpochDays() - MAX_DAYS)
        (start..today.toEpochDays()).mapNotNull { day ->
            val date = CivilDate.fromEpochDays(day)
            (AverageOfPollsMethod.compute(catalog, electionId, ParisTime.toEpochSeconds(date, 12, 0), rounds) as? AverageOfPollsResult.Computed)?.let { date to it }
        }.toMap()
    }

    override fun trendOf(candidate: ContentAddress, from: CivilDate?): CandidateTrend? {
        if (masked) return null
        val polls = catalog.visibleScoresOf(candidate, nowSeconds, rounds)
            .filter { it.poll.election.id == electionId && it.hypothesis.round == AverageOfPollsMethod.ROUND }
            .groupBy { it.poll }
            .map { (poll, scores) -> TrendPoll(poll, poll.fieldworkTo, AverageOfPollsMethod.meanOf(scores.map { it.score.share })) }
            .filter { from == null || it.date >= from }
            .sortedBy { it.date }
        val average = daily.entries
            .filter { from == null || it.key >= from }
            .mapNotNull { (date, computed) -> computed.of(candidate).firstOrNull()?.second?.mean?.let { TrendPoint(date, it) } }
            .sortedBy { it.date }
        val trend = CandidateTrend(candidate, polls, average)
        return trend.takeUnless { it.isEmpty }
    }

    private companion object {
        /** About three years of days at most: enough for the curve, light enough for the device. */
        const val MAX_DAYS: Long = 1_100
    }
}
