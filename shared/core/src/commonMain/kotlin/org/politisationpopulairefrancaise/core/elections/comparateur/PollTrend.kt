package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsMethod
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.elections.scrutins.PollSeriesResult
import org.politisationpopulairefrancaise.core.elections.scrutins.PollShare
import org.politisationpopulairefrancaise.core.elections.scrutins.PublishedPoll
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * The curve of the polls (owner's words of 12 November 2026: « une courbe d'évolution de popularité grâce à ses
 * données […] au dessus des card contenant les chiffres »; contract, section 10.6), read from the series of the ballots
 * block ([AverageOfPollsMethod.series]): for each candidate chosen, every published first-round figure as a point (last
 * day of its fieldwork), the line of the average day by day, under its own words, never called a poll; and the
 * barometers of popularity, one series per institute and question, never merged. Hidden, like the polls, the day
 * before and the day of every round.
 */

/** One value of a curve. */
data class TrendPoint(val date: CivilDate, val share: PollShare)

/** One published figure on the curve of a candidate. */
data class TrendPoll(val poll: PublishedPoll, val date: CivilDate, val share: PollShare)

/** One barometer of popularity for one candidate: one institute, one question in its exact words. */
data class TrendBarometer(val institute: String, val question: String, val points: List<TrendPoll>)

/** The curve of one candidate: the polls as points, the average as a line (empty when it could never be computed). */
data class CandidateTrend(
    val candidate: ContentAddress,
    val polls: List<TrendPoll>,
    val average: List<TrendPoint>,
    val barometers: List<TrendBarometer> = emptyList(),
) {
    val isEmpty: Boolean get() = polls.isEmpty() && average.isEmpty() && barometers.isEmpty()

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

    /** True when the polls averaged over the period did not all offer the same candidates: the screen then says so. */
    fun candidateListsDiffer(from: CivilDate?): Boolean = false

    companion object {
        val NONE: PollTrendSource = object : PollTrendSource {
            override val masked: Boolean = false
            override fun trendOf(candidate: ContentAddress, from: CivilDate?): CandidateTrend? = null
        }
    }
}

/** The series of the ballots block for the election of the comparator, computed once per period and shared by every candidate. */
class CatalogPollTrend(
    private val catalog: PollCatalog,
    private val electionId: String,
    private val nowSeconds: Long,
    private val rounds: List<ElectionRound>,
) : PollTrendSource {
    override val masked: Boolean get() = PollFreeze.isFrozen(nowSeconds, rounds)

    private val computed = HashMap<CivilDate?, PollSeriesResult>()

    private fun series(from: CivilDate?): PollSeriesResult.Computed? =
        computed.getOrPut(from) { AverageOfPollsMethod.series(catalog, electionId, nowSeconds, rounds, from) } as? PollSeriesResult.Computed

    override fun candidateListsDiffer(from: CivilDate?): Boolean = series(from)?.votingIntentions?.candidateListsDiffer == true

    override fun trendOf(candidate: ContentAddress, from: CivilDate?): CandidateTrend? {
        val result = series(from) ?: return null
        val intentions = result.votingIntentions
        val trend = CandidateTrend(
            candidate = candidate,
            polls = intentions.pointsOf(candidate).map { TrendPoll(it.poll, it.day, it.share) },
            average = intentions.averageOf(candidate)?.points.orEmpty().map { TrendPoint(it.day, it.mean) },
            barometers = result.popularityOf(candidate).map { series -> TrendBarometer(series.institute, series.question, series.points.map { TrendPoll(it.poll, it.day, it.share) }) },
        )
        return trend.takeUnless { it.isEmpty }
    }
}
