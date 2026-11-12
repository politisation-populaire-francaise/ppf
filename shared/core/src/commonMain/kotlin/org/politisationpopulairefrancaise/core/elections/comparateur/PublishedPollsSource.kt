package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageLine
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPolls
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsMethod
import org.politisationpopulairefrancaise.core.elections.scrutins.AverageOfPollsResult
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.elections.scrutins.PollMeasure
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/*
 * How the comparator reads the published polls of the block of the ballots (`core/elections/scrutins/Polls.kt`;
 * owner's decision of 12 November 2026, D-252: « oui on respectera la loi »).
 *
 * The rules, kept here whatever the screen (loi n° 77-808 du 19 juillet 1977, articles 2 and 11): every poll is
 * listed on its own, with its legal mentions; nothing draws a trend or ranks anyone; the average the owner asked
 * for is computed by the block of the ballots and shown apart ([PollAverage]); everything is hidden the day before
 * and the day of every round. The polls are read through [PollCatalog.visibleScoresOf] only, which applies the two silent days.
 */

/** Which hypotheses of the polls a criterion reads. */
enum class PollSlot {
    /** The hypotheses about the first round. */
    FIRST_ROUND,

    /** The hypotheses about a second round. */
    SECOND_ROUND,

    /** The hypotheses whose publication names no round: listed too, never dropped. */
    OTHER,

    /** The barometers of popularity or of confidence (the measure `popularite`), whatever their round. */
    BAROMETER,
    ;

    companion object {
        fun of(round: Int?): PollSlot = when (round) {
            1 -> FIRST_ROUND
            2 -> SECOND_ROUND
            else -> OTHER
        }
    }
}

/**
 * The average of the published polls as the block of the ballots computes it ([AverageOfPollsMethod]; owner's
 * decision of 12 November 2026: validated with its precautions). Always shown apart, under the list of the polls,
 * under the common words « Moyenne des sondages publiés, calculée par PPF. Ni un sondage au sens de la loi du
 * 19 juillet 1977, ni une prévision. », with its published method, never called a poll, and hidden during the two
 * silent days like the polls. Only the first round is averaged.
 */
sealed interface PollAverage {
    /** The average of one candidate, with the computation it belongs to (polls kept, period, day of the computation). */
    data class Computed(val average: AverageOfPolls, val line: AverageLine) : PollAverage

    /** Too few published polls for an average: said in words, with the number required. */
    data class NotEnough(val found: Int, val required: Int) : PollAverage
}

interface PublishedPollsSource {
    /** True during the two silent days of a round: every cell then says so, for everyone. */
    val masked: Boolean

    /** The scores of [candidate] in the visible polls, one per poll and hypothesis, most recently published first. */
    fun scoresOf(candidate: ContentAddress, slot: PollSlot): List<PollCandidateScore>

    /** The average of the visible polls for [candidate]; null until the ballots block provides its model, and while masked. */
    fun averageOf(candidate: ContentAddress, slot: PollSlot): PollAverage? = null

    companion object {
        /** No poll on the device. */
        val NONE: PublishedPollsSource = object : PublishedPollsSource {
            override val masked: Boolean = false
            override fun scoresOf(candidate: ContentAddress, slot: PollSlot): List<PollCandidateScore> = emptyList()
        }
    }
}

/**
 * The polls of the catalog about the election named [electionId], as visible at [nowSeconds]. [rounds] are every
 * round known on the device ([PollFreeze.roundsOf]): a round of any election hides the polls of all of them.
 */
class CatalogPublishedPolls(
    private val catalog: PollCatalog,
    private val electionId: String,
    private val nowSeconds: Long,
    private val rounds: List<ElectionRound>,
) : PublishedPollsSource {
    override val masked: Boolean get() = PollFreeze.isFrozen(nowSeconds, rounds)

    override fun scoresOf(candidate: ContentAddress, slot: PollSlot): List<PollCandidateScore> =
        catalog.visibleScoresOf(candidate, nowSeconds, rounds).filter { score ->
            score.poll.election.id == electionId &&
                if (score.poll.measure == PollMeasure.POPULARITY) slot == PollSlot.BAROMETER else PollSlot.of(score.hypothesis.round) == slot
        }

    private val computation: AverageOfPollsResult by lazy { AverageOfPollsMethod.compute(catalog, electionId, nowSeconds, rounds) }

    override fun averageOf(candidate: ContentAddress, slot: PollSlot): PollAverage? {
        if (slot != PollSlot.FIRST_ROUND) return null
        return when (val result = computation) {
            AverageOfPollsResult.Hidden -> null
            is AverageOfPollsResult.NotEnough -> PollAverage.NotEnough(result.found, result.required)
            is AverageOfPollsResult.Computed -> result.of(candidate).firstOrNull()?.let { (average, line) -> PollAverage.Computed(average, line) }
        }
    }
}
