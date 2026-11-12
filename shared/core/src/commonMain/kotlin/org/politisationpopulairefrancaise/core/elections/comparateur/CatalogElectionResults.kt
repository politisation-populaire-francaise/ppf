package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.elections.scrutins.CandidateRoundScore
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResultsCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.RoundResults
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/**
 * The official results of the block of the ballots ([ElectionResultsCatalog]) as the comparator reads them:
 * « dernière présidentielle » is the last presidential election with a round whose polling stations are closed at
 * [nowSeconds]; every other election goes to « autres scrutins ». A round still open does not exist here (code
 * électoral, article L. 52-2): nothing is estimated, nothing is shown early.
 */
class CatalogElectionResults(private val catalog: ElectionResultsCatalog, private val nowSeconds: Long) : ElectionResultsSource {
    private val presidential: ElectionResults? = catalog.latest(ElectionKind.PRESIDENTIELLE, nowSeconds)

    private fun round(slot: ResultSlot): RoundResults? = when (slot) {
        ResultSlot.PRESIDENTIAL_FIRST_ROUND -> presidential?.round(1)
        ResultSlot.PRESIDENTIAL_SECOND_ROUND -> presidential?.round(2)
        ResultSlot.OTHER_ELECTIONS -> null
    }?.takeIf { it.isClosed(nowSeconds) }

    private val others: List<ElectionResults> get() = catalog.all.filter { it !== presidential }

    override fun published(slot: ResultSlot): Boolean = when (slot) {
        ResultSlot.OTHER_ELECTIONS -> others.any { it.visibleRounds(nowSeconds).isNotEmpty() }
        else -> round(slot) != null
    }

    override fun resultsOf(candidate: ContentAddress, slot: ResultSlot): List<CandidateResult> {
        if (slot == ResultSlot.OTHER_ELECTIONS) {
            return others.flatMap { results -> results.scoresOf(candidate).filter { it.round.isClosed(nowSeconds) } }.map(::resultOf)
        }
        val election = presidential ?: return emptyList()
        val round = round(slot) ?: return emptyList()
        return listOfNotNull(round.scoreOf(candidate)?.let { resultOf(CandidateRoundScore(election, round, it)) })
    }

    private fun resultOf(score: CandidateRoundScore): CandidateResult = CandidateResult(
        electionId = score.results.election.id,
        electionLabel = score.results.election.label,
        round = score.round.number,
        date = score.round.day,
        votes = score.score.votes,
        shareOfExpressed = score.share?.hundredths,
        sources = score.results.sources,
    )
}
