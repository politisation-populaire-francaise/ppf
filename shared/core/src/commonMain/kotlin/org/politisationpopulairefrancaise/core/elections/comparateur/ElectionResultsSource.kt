package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * Where the comparator reads the official results of the past elections. The model of the results belongs to the
 * block of the ballots (`core/elections/scrutins/ElectionResults.kt`); until it is delivered the comparator only
 * knows this small port, and an adapter will plug the real model into it. Nothing here estimates anything: a
 * result is the official figure of a round that is over (code électoral, article L. 52-2), or it is absent.
 */

/** Which results a criterion reads. */
enum class ResultSlot {
    /** The latest presidential election, first round. */
    PRESIDENTIAL_FIRST_ROUND,

    /** The latest presidential election, second round. */
    PRESIDENTIAL_SECOND_ROUND,

    /** Every other election the results know. */
    OTHER_ELECTIONS,
}

/** The official result of one candidate in one round. */
data class CandidateResult(
    /** The stable identifier of the election (`presidentielle-2022`…). */
    val electionId: String,
    val electionLabel: String,
    val round: Int,
    /** The voting day of the round in mainland France. */
    val date: CivilDate,
    val votes: Long?,
    /** The share of the votes cast, in hundredths of a percent (2 785 = 27,85 %), as the official source gives it. */
    val shareOfExpressed: Int?,
    val sources: List<Source>,
)

interface ElectionResultsSource {
    /** True when the official results of [slot] are on the device at all: an absent candidate then « did not run ». */
    fun published(slot: ResultSlot): Boolean

    /** The results of [candidate] for [slot], most recent first; empty when the person did not run. */
    fun resultsOf(candidate: ContentAddress, slot: ResultSlot): List<CandidateResult>

    companion object {
        /** No result on the device: every cell of the family says « rien de publié ». */
        val NONE: ElectionResultsSource = object : ElectionResultsSource {
            override fun published(slot: ResultSlot): Boolean = false
            override fun resultsOf(candidate: ContentAddress, slot: ResultSlot): List<CandidateResult> = emptyList()
        }
    }
}

/** Results held in memory: the tests, and the adapter of the real model. */
class InMemoryElectionResults(private val results: Map<ResultSlot, Map<ContentAddress, List<CandidateResult>>>) : ElectionResultsSource {
    override fun published(slot: ResultSlot): Boolean = slot in results

    override fun resultsOf(candidate: ContentAddress, slot: ResultSlot): List<CandidateResult> =
        results[slot]?.get(candidate).orEmpty().sortedWith(compareByDescending<CandidateResult> { it.date }.thenBy { it.round })
}
