package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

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
 * The average of the published polls, computed by the block of the ballots (owner's decision of 12 November 2026:
 * validated with its precautions). Always shown apart, under the list of the polls, with the exact words « Moyenne
 * des sondages publiés, calculée par PPF. Ni un sondage au sens de la loi du 19 juillet 1977, ni une prévision. »,
 * a link to its published method, never called a poll, and hidden during the two silent days like the polls.
 */
data class PollAverage(
    /** The figure as the ballots block words it (« 24,8 % »). */
    val value: String,
    /** How many published polls it is computed from. */
    val polls: Int,
    val from: CivilDate,
    val to: CivilDate,
    /** Where its method is published. */
    val methodUrl: String?,
)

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
        catalog.visibleScoresOf(candidate, nowSeconds, rounds).filter { it.poll.election.id == electionId && PollSlot.of(it.hypothesis.round) == slot }
}
