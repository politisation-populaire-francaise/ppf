package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog

/*
 * The curve of the published polls (decision of the owner of 12 November 2026, section 10.6: « une courbe
 * d'évolution de popularité […] au dessus des card contenant les chiffres »), computed by
 * [AverageOfPollsMethod.series]. The screens draw it above the cards of the polls, always with the table of its values
 * just under it; each raw point is recognisable by its institute and opens the mentions of its poll; each line of an
 * average is named at its end, never by its colour only. The average is never called a poll.
 */

/** One published figure: one candidate in one hypothesis of one poll, placed on the day the interviews ended. */
data class PollPoint(val poll: PublishedPoll, val hypothesis: PollHypothesis, val score: PollScore) {
    /** The last day of the interviews: where the point is drawn. */
    val day: CivilDate get() = poll.fieldworkTo
    val institute: String get() = poll.institute
    val share: PollShare get() = score.share

    fun concerns(sheet: ContentAddress): Boolean = score.concerns(sheet)
}

/** The average of one candidate as the method gave it at the end of [day], resting on [instituteCount] institutes. */
data class AveragePoint(val day: CivilDate, val mean: PollShare, val instituteCount: Int)

/** The line of the average of one candidate: one point per day the average could be computed for them. */
data class CandidateAverageSeries(
    val candidate: ContentAddress?,
    val name: String?,
    /** The oldest first. */
    val points: List<AveragePoint>,
) {
    fun concerns(sheet: ContentAddress): Boolean = candidate == sheet

    fun displayName(nameOf: (ContentAddress) -> String?): String = candidate?.let(nameOf) ?: name ?: candidate?.identifier.orEmpty()
}

/** The first-round voting intentions of one election over time: the lines of the averages and every raw point. */
data class VotingIntentionSeries(
    val electionId: String,
    /** The first day drawn; null when the whole history is drawn. */
    val periodFrom: CivilDate?,
    val periodTo: CivilDate,
    /** The day of the calculation, Paris time. */
    val computedOn: CivilDate,
    /** One line per candidate who had an average at least once, in a fixed neutral order; shown by name ([averagesByName]). */
    val averages: List<CandidateAverageSeries>,
    /** Every published first-round figure, by the end of its interviews. */
    val points: List<PollPoint>,
    /** True when, on a day of the period, the polls averaged did not all offer the same candidates: the screen then says so. */
    val candidateListsDiffer: Boolean,
) {
    fun averageOf(sheet: ContentAddress): CandidateAverageSeries? = averages.firstOrNull { it.concerns(sheet) }

    fun pointsOf(sheet: ContentAddress): List<PollPoint> = points.filter { it.concerns(sheet) }

    /** The lines in alphabetical order of the names, the same order as everywhere else for candidates. */
    fun averagesByName(nameOf: (ContentAddress) -> String?): List<CandidateAverageSeries> =
        averages.sortedBy { FrenchText.fold(it.displayName(nameOf).removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()) }

    val isEmpty: Boolean get() = averages.isEmpty() && points.isEmpty()
}

/**
 * One barometer of popularity: one institute and one question, in its exact words. Two institutes or two questions
 * are two series, never merged, never averaged.
 */
data class PopularitySeries(
    val institute: String,
    val question: String,
    /** By the end of their interviews, the oldest first. */
    val points: List<PollPoint>,
) {
    fun pointsOf(sheet: ContentAddress): List<PollPoint> = points.filter { it.concerns(sheet) }
}

/** What the curve gives at a given moment. */
sealed interface PollSeriesResult {
    /** The day before or the day of a round: nothing is drawn, like the polls themselves. */
    data object Hidden : PollSeriesResult

    data class Computed(
        val votingIntentions: VotingIntentionSeries,
        /** In alphabetical order of the institutes, then of the questions. */
        val popularity: List<PopularitySeries>,
    ) : PollSeriesResult {
        /** The barometers that asked about [sheet], each with its points for this person only. */
        fun popularityOf(sheet: ContentAddress): List<PopularitySeries> =
            popularity.mapNotNull { series -> series.pointsOf(sheet).takeIf { it.isNotEmpty() }?.let { series.copy(points = it) } }
    }
}
