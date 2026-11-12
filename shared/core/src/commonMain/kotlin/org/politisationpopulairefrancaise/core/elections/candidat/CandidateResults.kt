package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source
import kotlin.math.abs
import kotlin.math.roundToLong

/*
 * What the sheet of a candidate needs of the electoral results. The model of the results themselves belongs to the
 * ballots (`core/elections/scrutins/ElectionResults.kt`); the sheet only reads them through [CandidateResultsSource],
 * so that it can be built and tested before the official results are integrated. Nothing here is ever estimated:
 * a result is an official figure with its source, or it is absent and said absent.
 */

/** The election a result belongs to. */
data class ResultElection(
    /** The stable identifier of the election (« presidentielle-2022 »). */
    val id: String,
    /** Its name as shown (« Élection présidentielle de 2022 »). */
    val label: String,
    /** True for a presidential election: the dashboard shows the last one first. */
    val presidential: Boolean,
    /** The day of its first round, to tell which election is the last one. */
    val firstRound: CivilDate,
)

/** What one candidate obtained at one round of one election: an official figure, with its source. */
data class CandidateRoundResult(
    val election: ResultElection,
    /** 1 or 2. */
    val round: Int,
    val date: CivilDate,
    /** The share of the votes cast (« suffrages exprimés »), from 0 to 100. */
    val percentOfCast: Double,
    /** The number of votes, when the source gives it. */
    val votes: Long?,
    val source: Source?,
)

/** Where the sheet reads the results. The same source for every candidate. */
interface CandidateResultsSource {
    /** The last presidential election whose official results are held, null when none is. */
    fun lastPresidential(): ResultElection?

    /** Every round of every election the candidate stood in, in any order; empty when none is held. */
    fun resultsOf(candidate: ContentAddress): List<CandidateRoundResult>

    /** No official result is integrated yet: every sheet then says so, in the same words. */
    object None : CandidateResultsSource {
        override fun lastPresidential(): ResultElection? = null
        override fun resultsOf(candidate: ContentAddress): List<CandidateRoundResult> = emptyList()
    }
}

/** The two rounds of one election for one candidate; [second] is null when they did not reach it (or there was none). */
data class ElectionRounds(val election: ResultElection, val first: CandidateRoundResult?, val second: CandidateRoundResult?)

/**
 * What the « Résultats » widget shows, the same rule for everyone (contract, section 5): the two rounds of the
 * last presidential election; when the person did not stand in it, the widget says so and shows their own last
 * election instead; when no official result is held at all, it says so.
 */
sealed interface ResultsSummary {
    /** No official result is held on the device. */
    data object NotPublished : ResultsSummary

    /** The person stood in the last presidential election. */
    data class LastPresidential(val rounds: ElectionRounds) : ResultsSummary

    /** The person did not stand in the last presidential election; [lastOwn] is their own last election, if any is held. */
    data class NotACandidate(val presidential: ResultElection, val lastOwn: ElectionRounds?) : ResultsSummary

    companion object {
        fun of(candidate: ContentAddress, source: CandidateResultsSource): ResultsSummary {
            val results = source.resultsOf(candidate)
            val presidential = source.lastPresidential()
            if (presidential == null) {
                // Without the reference election, the person's own last election is all that can be shown.
                val own = lastOwn(results) ?: return NotPublished
                return if (own.election.presidential) LastPresidential(own) else NotPublished
            }
            val there = results.filter { it.election.id == presidential.id }
            if (there.isNotEmpty()) return LastPresidential(rounds(presidential, there))
            return NotACandidate(presidential, lastOwn(results))
        }

        /** Every election of the person, the latest first, each with its rounds. */
        fun elections(results: List<CandidateRoundResult>): List<ElectionRounds> =
            results.groupBy { it.election.id }.values
                .map { rounds(it.first().election, it) }
                .sortedWith(compareByDescending<ElectionRounds> { it.election.firstRound }.thenBy { it.election.id })

        private fun lastOwn(results: List<CandidateRoundResult>): ElectionRounds? = elections(results).firstOrNull()

        private fun rounds(election: ResultElection, results: List<CandidateRoundResult>): ElectionRounds =
            ElectionRounds(election, results.firstOrNull { it.round == 1 }, results.firstOrNull { it.round == 2 })
    }
}

/** French typography of an official share of the votes: always two decimals, a comma, a no-break space before « % ». */
object ResultFormat {
    private const val NO_BREAK_SPACE: Char = ' '

    fun percent(value: Double): String {
        val hundredths = (abs(value) * 100).roundToLong()
        val whole = hundredths / 100
        val cents = (hundredths % 100).toString().padStart(2, '0')
        val sign = if (value < 0) "-" else ""
        return "$sign$whole,$cents$NO_BREAK_SPACE%"
    }
}
