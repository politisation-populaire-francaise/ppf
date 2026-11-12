package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.voir.VoirCatalog

/**
 * One candidate in the grid of the page of a ballot: the address of their sheet in « Voir », their name, their
 * party and their current function. The same lines for everyone, nothing else: no figure, no mark, no colour.
 */
data class ScrutinCandidate(
    val sheet: ContentAddress,
    val name: String,
    /** The name of the party of the sheet in « Voir »; null when the sheet names none. */
    val party: String?,
    val function: String?,
) {
    /** Fictional, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = name.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)
}

/**
 * The candidates of a ballot, all of them, in alphabetical order of their names (cahier des charges, 9.2; code
 * électoral, article L. 52-8: identical treatment, no preselection). They come from the comparator sheet of the
 * election ([sheet]), so that the page of the ballot, the comparator and the sheets always list the same persons.
 */
class ScrutinCandidates(
    val sheet: ComparatorSheet,
    /** In alphabetical order, accents and case ignored, the [EXEMPLE] mark left out. */
    val all: List<ScrutinCandidate>,
) {
    /** True when the sheet is a demonstration: fictional election, fictional candidates. */
    val isExample: Boolean get() = sheet.article.title.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    /**
     * The candidates whose name, party or function contains every word of [query] (accents and case ignored),
     * still in alphabetical order; all of them for an empty query. A search never reorders nor hides by itself.
     */
    fun matching(query: String): List<ScrutinCandidate> =
        if (FrenchText.words(query).isEmpty()) all
        else all.filter { candidate ->
            // The [EXEMPLE] mark is not part of a name: « ex » must not find every fictional candidate.
            val text = listOfNotNull(candidate.name, candidate.party, candidate.function).joinToString(" ") { it.replace(VoirCatalog.EXAMPLE_MARKER, " ") }
            FrenchText.matchesAllWords(text, query)
        }

    companion object {
        /**
         * The comparator sheet that lists the candidates of [kind]: the one of the election the page of the ballot
         * names in the electoral calendar ([Scrutin.calendarElection]).
         *
         * Until the official list of the candidates of 2027, the only bundled sheet is the demonstration one
         * ([EXEMPLE], fictional election): it stands for the presidential election, clearly marked, so that the
         * prototype shows a full page. It never stands for another ballot.
         */
        fun sheetFor(kind: ElectionKind, scrutin: Scrutin?, decider: DeciderCatalog): ComparatorSheet? {
            val calendar = scrutin?.calendarElection
            decider.comparators.firstOrNull { calendar != null && it.election.id == calendar }?.let { return it }
            if (kind != ElectionKind.PRESIDENTIELLE) return null
            return decider.comparators.firstOrNull { it.article.title.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER) }
        }

        /** The candidates of [kind], or null when none is known yet. A candidate whose sheet is not on the device is named by the identifier of the sheet. */
        fun of(kind: ElectionKind, scrutin: Scrutin?, decider: DeciderCatalog, voir: VoirCatalog): ScrutinCandidates? {
            val sheet = sheetFor(kind, scrutin, decider) ?: return null
            if (sheet.candidates.isEmpty()) return null
            val candidates = sheet.candidates.distinct().map { address ->
                val person = voir.person(address)
                ScrutinCandidate(
                    sheet = address,
                    name = person?.name ?: address.identifier,
                    party = person?.let(voir::partyOf)?.name,
                    function = person?.function,
                )
            }.sortedWith(compareBy<ScrutinCandidate>({ sortKey(it.name) }, { it.sheet.toString() }))
            return ScrutinCandidates(sheet, candidates)
        }

        private fun sortKey(name: String): String = FrenchText.fold(name.removePrefix(VoirCatalog.EXAMPLE_MARKER).trim())
    }
}
