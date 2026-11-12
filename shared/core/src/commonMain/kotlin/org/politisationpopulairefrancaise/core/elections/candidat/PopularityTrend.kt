package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsMethod
import org.politisationpopulairefrancaise.core.elections.scrutins.AveragePoint
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollPoint
import org.politisationpopulairefrancaise.core.elections.scrutins.PollSeriesResult
import org.politisationpopulairefrancaise.core.elections.scrutins.PopularitySeries
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/*
 * The curve of popularity of a candidate (owner's words of 12 November 2026: « j'aimerais qu'on affiche une courbe
 * d'évolution de popularité grâce à ses données stp, au dessus des card contenant les chiffres »; contract, section
 * 10.6). It is the series of the ballots lot ([AverageOfPollsMethod.series]), read for one person: the published
 * first-round voting intentions as points (each one keeps its poll, to open its mentions), the line of the average
 * day by day, and the barometers of popularity, one series per institute and per question, never merged. Hidden on
 * the eve and the day of a ballot, like the polls.
 */
data class PopularityTrend(
    /** The published first-round figures of the person, in the order of the last day of their fieldwork. */
    val points: List<PollPoint>,
    /** The average of the person day by day, the oldest first. */
    val average: List<AveragePoint>,
    /** The barometers that asked about the person, each with its points for this person only. */
    val barometers: List<PopularitySeries>,
    /** True when the polls averaged did not all offer the same candidates: the screen says so. */
    val candidateListsDiffer: Boolean,
) {
    val isEmpty: Boolean get() = points.isEmpty() && average.isEmpty() && barometers.all { it.points.isEmpty() }

    companion object {
        val EMPTY = PopularityTrend(emptyList(), emptyList(), emptyList(), candidateListsDiffer = false)

        /** The curve of [candidate] over every election the person is tested for; empty during the silent days. */
        fun build(candidate: ContentAddress, electionIds: List<String>, catalog: PollCatalog, epochSeconds: Long, rounds: List<ElectionRound>): PopularityTrend {
            val computed = electionIds.map { AverageOfPollsMethod.series(catalog, it, epochSeconds, rounds) }.filterIsInstance<PollSeriesResult.Computed>()
            if (computed.isEmpty()) return EMPTY
            return PopularityTrend(
                points = computed.flatMap { it.votingIntentions.pointsOf(candidate) }
                    .sortedWith(compareBy<PollPoint> { it.day }.thenBy { it.institute }.thenBy { it.hypothesis.id }),
                average = computed.flatMap { it.votingIntentions.averageOf(candidate)?.points.orEmpty() }.sortedBy { it.day },
                barometers = computed.flatMap { it.popularityOf(candidate) },
                candidateListsDiffer = computed.any { it.votingIntentions.candidateListsDiffer },
            )
        }
    }
}
