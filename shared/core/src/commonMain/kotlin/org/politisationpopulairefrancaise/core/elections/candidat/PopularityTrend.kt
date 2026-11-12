package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollShare
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * The curve of popularity of a candidate (owner's words of 12 November 2026: « j'aimerais qu'on affiche une courbe
 * d'évolution de popularité grâce à ses données stp, au dessus des card contenant les chiffres »; contract, section
 * 10.6). Two kinds of curves, never merged:
 * - the first-round voting intentions: every published poll is a point, at the last day of its fieldwork, named by
 *   its institute; a line joins the values of the average computed each day by the method of section 10.5, under
 *   the label of the average (never the word « sondage » for it);
 * - the popularity barometers: one series per institute and per question, since the questions differ.
 * Hidden on the eve and the day of a ballot, like the polls.
 *
 * The points of the voting intentions are the published figures, read from the catalog of the polls. The daily line
 * of the average and the barometers belong to the ballots lot (to come): the sheet reads them through
 * [CandidateTrendSource] meanwhile.
 */

/** One value of a series at one day. */
data class TrendValue(val date: CivilDate, val share: PollShare)

/** One series of a barometer: one institute, one question, its published values in the order of the days. */
data class BarometerSeries(val institute: String, val question: String, val values: List<TrendValue>)

/** Where the sheet reads the daily line of the average and the barometers. The same source for every candidate. */
interface CandidateTrendSource {
    /** The average of the first-round voting intentions of [candidate], day by day, in the order of the days. */
    fun averageLineOf(candidate: ContentAddress, epochSeconds: Long, rounds: List<ElectionRound>): List<TrendValue>

    /** The barometers where [candidate] is asked about, one series per institute and per question. */
    fun barometersOf(candidate: ContentAddress, epochSeconds: Long, rounds: List<ElectionRound>): List<BarometerSeries>

    /** Nothing is integrated yet: only the points of the published polls are drawn. */
    object None : CandidateTrendSource {
        override fun averageLineOf(candidate: ContentAddress, epochSeconds: Long, rounds: List<ElectionRound>): List<TrendValue> = emptyList()
        override fun barometersOf(candidate: ContentAddress, epochSeconds: Long, rounds: List<ElectionRound>): List<BarometerSeries> = emptyList()
    }
}

/**
 * What the curve of a candidate draws: the published first-round voting intentions as points (each one keeps its
 * poll, to open its mentions), the daily line of the average, and the barometers apart.
 */
data class PopularityTrend(
    /** The scores of first-round hypotheses, in the order of the last day of their fieldwork. */
    val intentions: List<PollCandidateScore>,
    val average: List<TrendValue>,
    val barometers: List<BarometerSeries>,
) {
    val isEmpty: Boolean get() = intentions.isEmpty() && average.isEmpty() && barometers.all { it.values.isEmpty() }

    companion object {
        val EMPTY = PopularityTrend(emptyList(), emptyList(), emptyList())

        /** [scores] are the visible scores of the candidate (the catalog already hid them on the silent days). */
        fun build(candidate: ContentAddress, scores: List<PollCandidateScore>, source: CandidateTrendSource, epochSeconds: Long, rounds: List<ElectionRound>): PopularityTrend =
            PopularityTrend(
                intentions = scores.filter { it.hypothesis.round == 1 }
                    .sortedWith(compareBy<PollCandidateScore> { it.poll.fieldworkTo }.thenBy { it.poll.institute }.thenBy { it.hypothesis.id }),
                average = source.averageLineOf(candidate, epochSeconds, rounds).sortedBy { it.date },
                barometers = source.barometersOf(candidate, epochSeconds, rounds).map { it.copy(values = it.values.sortedBy { value -> value.date }) },
            )
    }
}
