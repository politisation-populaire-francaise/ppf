package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * Where the comparator reads the published polls (owner's decision of 12 November 2026, D-252: « oui on respectera
 * la loi »). The model of the polls belongs to the block of the ballots (`core/elections/scrutins/Polls.kt`);
 * until it is delivered the comparator only knows this small port, and an adapter will plug the real model into it.
 *
 * The rules, whatever the model (loi n° 77-808 du 19 juillet 1977, articles 2 and 11): every poll is listed on its
 * own, with its legal mentions; nothing here adds polls up, averages them or draws a trend (the owner's request
 * for an average is under legal review); everything is hidden on the eve and on the day of the vote.
 */

/** What a published poll measured. */
enum class PollKind {
    /** Voting intentions for the first round. */
    VOTING_INTENTION_FIRST_ROUND,

    /** Voting intentions for one hypothesis of second round. */
    VOTING_INTENTION_SECOND_ROUND,

    /** A barometer of popularity or of confidence. */
    POPULARITY,
}

/** One published poll with the mentions the law asks for at each publication or mention of it. */
data class PublishedPoll(
    val id: String,
    val kind: PollKind,
    /** The institute that carried it out. */
    val institute: String,
    /** Who ordered it, and who paid for it when it is someone else. */
    val sponsor: String?,
    val fieldworkFrom: CivilDate,
    val fieldworkTo: CivilDate,
    /** The number of persons questioned. */
    val sampleSize: Int?,
    /** How they were questioned (online, by telephone…), as the notice says it. */
    val method: String?,
    /** The margins of error, as the notice gives them. */
    val marginOfError: String?,
    /** The exact question asked. */
    val question: String?,
    /** The notice of the poll on the site of the Commission des sondages. */
    val noticeUrl: String?,
    val sources: List<Source>,
)

/**
 * What one poll says of one candidate, in the words of its publication (« 18 % », « 17 à 19 % »): kept as a text
 * so that nothing can be computed from it by mistake.
 */
data class PollFigure(val poll: PublishedPoll, val value: String)

interface PublishedPollsSource {
    /** The polls of [kind] that mention [candidate], most recent fieldwork first; empty when none does. */
    fun figuresOf(candidate: ContentAddress, kind: PollKind): List<PollFigure>

    companion object {
        /** No poll on the device. */
        val NONE: PublishedPollsSource = object : PublishedPollsSource {
            override fun figuresOf(candidate: ContentAddress, kind: PollKind): List<PollFigure> = emptyList()
        }
    }
}

/** Polls held in memory: the tests, and the adapter of the real model. */
class InMemoryPublishedPolls(private val figures: Map<ContentAddress, List<PollFigure>>) : PublishedPollsSource {
    override fun figuresOf(candidate: ContentAddress, kind: PollKind): List<PollFigure> =
        figures[candidate].orEmpty().filter { it.poll.kind == kind }.sortedWith(compareByDescending<PollFigure> { it.poll.fieldworkTo }.thenBy { it.poll.id })
}
