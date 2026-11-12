package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResultsCatalog
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/**
 * The official results of the ballots (`core/elections/scrutins`), read for the sheet of a candidate. Only the
 * rounds whose polling stations are closed at [epochSeconds] are read (code électoral, article L. 52-2): the
 * catalog already applies the rule, the sheet adds nothing to it.
 */
class ScrutinResultsSource(private val catalog: ElectionResultsCatalog, private val epochSeconds: Long) : CandidateResultsSource {

    override fun lastPresidential(): ResultElection? = catalog.latest(ElectionKind.PRESIDENTIELLE, epochSeconds)?.let(::electionOf)

    override fun resultsOf(candidate: ContentAddress): List<CandidateRoundResult> =
        catalog.scoresOf(candidate, epochSeconds).mapNotNull { line ->
            val share = line.share ?: return@mapNotNull null
            val election = electionOf(line.results) ?: return@mapNotNull null
            CandidateRoundResult(election, line.round.number, line.round.day, share.hundredths / 100.0, line.score.votes, line.results.sources.firstOrNull())
        }

    private fun electionOf(results: ElectionResults): ResultElection? {
        val first = results.firstDay ?: return null
        return ResultElection(results.election.id, results.election.label, results.kind == ElectionKind.PRESIDENTIELLE, first)
    }
}
