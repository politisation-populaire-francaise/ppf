package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate

/*
 * « Popularité » on the sheet of a candidate (owner's decision of 12 November 2026: « oui on respectera la loi »):
 * the polls already published, listed one by one, each with its legal mentions (loi n° 77-808 du 19 juillet 1977,
 * article 2), never shown on the eve and the day of a ballot (article 11). Nothing is computed from them: no
 * average, no trend, no rank (the average is waiting for a legal check and for the owner's decision).
 *
 * The model of the polls belongs to the ballots (`core/elections/scrutins/Polls.kt`, to come); the sheet reads them
 * through [CandidatePollsSource] meanwhile, like the electoral results.
 */

/** One figure of one published poll about one candidate, with the mentions the law asks for at each publication. */
data class PublishedPoll(
    /** The polling institute. */
    val institute: String,
    /** Who ordered the poll, when it is not the institute itself. */
    val sponsor: String?,
    /** The days the interviews were made. */
    val fieldworkFrom: CivilDate,
    val fieldworkTo: CivilDate,
    /** The number of persons interviewed. */
    val sampleSize: Int?,
    /** What was measured, in the words of the publication (« Intentions de vote au premier tour », « Bonnes opinions »). */
    val measure: String,
    /** The figure published, in percent. */
    val percent: Double,
    /** The margin of error published for this figure, in points. */
    val marginOfError: Double?,
    /** The notice of the poll on the site of the Commission des sondages. */
    val noticeUrl: String?,
    /** The publication the figure was read in. */
    val publicationUrl: String?,
)

/** Where the sheet reads the published polls. The same source for every candidate. */
interface CandidatePollsSource {
    /** Every published figure about [candidate], in any order; empty when none is held. */
    fun pollsOf(candidate: ContentAddress): List<PublishedPoll>

    /** No poll is integrated yet: every sheet then says so, in the same words. */
    object None : CandidatePollsSource {
        override fun pollsOf(candidate: ContentAddress): List<PublishedPoll> = emptyList()
    }
}

/** What the « Popularité » widget shows, the same rule for everyone. */
sealed interface PopularitySummary {
    /** The eve or the day of a ballot: no poll is shown, whatever is held (loi n° 77-808, article 11). */
    data object Frozen : PopularitySummary

    /** No published poll about this person is held on the device. */
    data object NotPublished : PopularitySummary

    /** The published polls, the latest interviews first. Never averaged, never ranked. */
    data class Polls(val all: List<PublishedPoll>) : PopularitySummary {
        /** The latest ones, for the widget of the dashboard. */
        fun latest(count: Int): List<PublishedPoll> = all.take(count)
    }

    companion object {
        /** The polls shown on the widget of the dashboard. */
        const val DASHBOARD_POLLS: Int = 2

        fun of(candidate: ContentAddress, source: CandidatePollsSource, frozen: Boolean): PopularitySummary {
            if (frozen) return Frozen
            val polls = source.pollsOf(candidate)
                .sortedWith(compareByDescending<PublishedPoll> { it.fieldworkTo }.thenByDescending { it.fieldworkFrom }.thenBy { it.institute }.thenBy { it.measure })
            return if (polls.isEmpty()) NotPublished else Polls(polls)
        }
    }
}
