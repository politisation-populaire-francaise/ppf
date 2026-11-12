package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * « Popularité » on the sheet of a candidate (owner's decisions of 12 November 2026: « oui on respectera la loi »):
 * the published polls where the candidate was tested, each one apart with all its legal mentions (loi n° 77-808 du
 * 19 juillet 1977, article 2), never shown on the eve and the day of a ballot (article 11). The polls are read only
 * through the catalog of the ballots lot ([PollCatalog.visibleScoresOf]), which applies the two silent days: the
 * sheet has no other way to list them. The sheet itself computes nothing from them: no aggregate, no trend, no rank.
 *
 * The average validated by the owner the same day (« Moyenne des sondages publiés, calculée par PPF ») is computed
 * by the ballots lot, with its published method; its model is to come in `core/elections/scrutins/`. Meanwhile the
 * sheet reads it through [CandidateAverageSource] and shows it apart, under the list, never called a poll.
 */

/** The average of the published polls for one candidate, as the ballots lot computes it: shown as it is given. */
data class PollsAverage(
    /** What is averaged, in words (« Intentions de vote au premier tour »). */
    val measure: String,
    /** The figure, already written the French way by its model (« 24,8 % »). */
    val value: String,
    /** The day it was computed. */
    val computedOn: CivilDate,
    /** How many published polls it was computed from: the raw number beside the figure. */
    val polls: Int,
    /** The page of its published method (polls kept, period, computation); null while it is not written. */
    val methodUrl: String?,
)

/** Where the sheet reads the average. The same source, the same method, for every candidate. */
interface CandidateAverageSource {
    /** The average for [candidate] at [epochSeconds]; null when there is none (and always during the two silent days). */
    fun averageOf(candidate: ContentAddress, epochSeconds: Long, rounds: List<ElectionRound>): PollsAverage?

    /** No average is integrated yet: nothing is shown under the list. */
    object None : CandidateAverageSource {
        override fun averageOf(candidate: ContentAddress, epochSeconds: Long, rounds: List<ElectionRound>): PollsAverage? = null
    }
}

/** What the « Popularité » widget shows, the same rule for everyone. */
sealed interface PopularitySummary {
    /** The eve or the day of a ballot: no poll and no average is shown, whatever is held (loi n° 77-808, article 11). */
    data object Frozen : PopularitySummary

    /** No published poll tested this person, or none is held on the device. */
    data object NotPublished : PopularitySummary

    /**
     * The scores of the candidate, poll by poll and hypothesis by hypothesis, the most recently published poll first
     * (the order of the catalog). [average] is shown apart, under the list.
     */
    data class Polls(val all: List<PollCandidateScore>, val average: PollsAverage?) : PopularitySummary {
        /** The latest ones, for the widget of the dashboard. */
        fun latest(count: Int): List<PollCandidateScore> = all.take(count)
    }

    companion object {
        /** The scores shown on the widget of the dashboard. */
        const val DASHBOARD_POLLS: Int = 2

        fun of(
            candidate: ContentAddress,
            catalog: PollCatalog,
            epochSeconds: Long,
            rounds: List<ElectionRound>,
            averages: CandidateAverageSource = CandidateAverageSource.None,
        ): PopularitySummary {
            if (PollFreeze.isFrozen(epochSeconds, rounds)) return Frozen
            val scores = catalog.visibleScoresOf(candidate, epochSeconds, rounds)
            return if (scores.isEmpty()) NotPublished else Polls(scores, averages.averageOf(candidate, epochSeconds, rounds))
        }
    }
}
