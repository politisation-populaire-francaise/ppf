package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.decider.ElectionRound
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/*
 * How the comparator reads the published polls of the block of the ballots (`core/elections/scrutins/Polls.kt`;
 * owner's decision of 12 November 2026, D-252: « oui on respectera la loi »).
 *
 * The rules, kept here whatever the screen (loi n° 77-808 du 19 juillet 1977, articles 2 and 11): every poll is
 * listed on its own, with its legal mentions; nothing adds polls up, averages them, draws a trend or ranks anyone
 * (the owner's request for an average is under legal review); everything is hidden the day before and the day of
 * every round. The polls are read through [PollCatalog.visibleScoresOf] only, which applies the two silent days.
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

interface PublishedPollsSource {
    /** True during the two silent days of a round: every cell then says so, for everyone. */
    val masked: Boolean

    /** The scores of [candidate] in the visible polls, one per poll and hypothesis, most recently published first. */
    fun scoresOf(candidate: ContentAddress, slot: PollSlot): List<PollCandidateScore>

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
