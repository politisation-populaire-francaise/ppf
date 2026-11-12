package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageLine
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPolls
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsMethod
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsResult
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/*
 * « Popularité » on the sheet of a candidate (owner's decisions of 12 November 2026: « oui on respectera la loi »):
 * the published polls where the candidate was tested, each one apart with all its legal mentions (loi n° 77-808 du
 * 19 juillet 1977, article 2), never shown on the eve and the day of a ballot (article 11). The polls are read only
 * through the catalog of the ballots lot ([PollCatalog.visibleScoresOf]), which applies the two silent days: the
 * sheet has no other way to list them.
 *
 * Under the list, apart, the average validated by the owner the same day (« Moyenne des sondages publiés, calculée
 * par PPF »): computed by the method of the ballots lot ([AverageOfPollsMethod]), never by the sheet, shown with
 * the published figures it comes from and never called a poll. The sheet computes nothing itself: no trend, no rank.
 */

/** The line of the candidate in one average, with the average it belongs to (its polls, its period, its day). */
data class CandidateAverage(val average: AverageOfPolls, val line: AverageLine)

/** What the « Popularité » widget shows, the same rule for everyone. */
sealed interface PopularitySummary {
    /** The eve or the day of a ballot: no poll and no average is shown, whatever is held (loi n° 77-808, article 11). */
    data object Frozen : PopularitySummary

    /** No published poll tested this person, or none is held on the device. */
    data object NotPublished : PopularitySummary

    /**
     * The scores of the candidate, poll by poll and hypothesis by hypothesis, the most recently published poll first
     * (the order of the catalog). Then, apart: [averages], one per question that offered the candidate; when there
     * is none because too few polls asked the same question, [notEnough] says how many are needed.
     */
    data class Polls(
        val all: List<PollCandidateScore>,
        val averages: List<CandidateAverage>,
        val notEnough: AverageOfPollsResult.NotEnough?,
        /** The curve drawn above the cards of the polls. */
        val trend: PopularityTrend = PopularityTrend.EMPTY,
    ) : PopularitySummary {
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
            trends: CandidateTrendSource = CandidateTrendSource.None,
        ): PopularitySummary {
            if (PollFreeze.isFrozen(epochSeconds, rounds)) return Frozen
            val scores = catalog.visibleScoresOf(candidate, epochSeconds, rounds)
            if (scores.isEmpty()) return NotPublished
            // One calculation per election the candidate is tested for, by the published method of the ballots lot.
            val results = scores.map { it.poll.election.id }.distinct().map { AverageOfPollsMethod.compute(catalog, it, epochSeconds, rounds) }
            val averages = results.filterIsInstance<AverageOfPollsResult.Computed>()
                .flatMap { computed -> computed.of(candidate).map { (average, line) -> CandidateAverage(average, line) } }
            val notEnough = if (averages.isEmpty()) results.filterIsInstance<AverageOfPollsResult.NotEnough>().firstOrNull() else null
            return Polls(scores, averages, notEnough, PopularityTrend.build(candidate, scores, trends, epochSeconds, rounds))
        }
    }
}
