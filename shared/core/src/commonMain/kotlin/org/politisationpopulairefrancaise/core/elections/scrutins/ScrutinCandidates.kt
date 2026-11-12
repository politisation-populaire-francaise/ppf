package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.partyAddress

/**
 * One candidate in the grid of the page of a ballot: the address of their sheet in « Voir », their name, their
 * party (a link to its sheet), their current function and their candidacy with its date and its source. The same
 * lines for everyone, nothing else: no figure, no mark, no colour.
 */
data class ScrutinCandidate(
    val sheet: ContentAddress,
    val name: String,
    /** The name of the party of the sheet in « Voir »; null when the sheet names none. */
    val party: String?,
    /** The sheet of that party in « Voir », to open it; null when the sheet names none or the party is not on the device. */
    val partySheet: ContentAddress?,
    val function: String?,
    /** The candidacy, with the day and the source of the declaration; null when the list comes from a comparator sheet only. */
    val candidacy: Candidacy?,
) {
    /** Fictional, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = name.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)
}

/**
 * The candidates of a ballot, all of them, in alphabetical order of their names (cahier des charges, 9.2; code
 * électoral, article L. 52-8: identical treatment, no preselection): every publicly declared candidacy until the
 * official list, then the official list (decision of the owner of 12 November 2026). A list of forty candidates is
 * the expected size before the official list: the page searches and never truncates.
 */
class ScrutinCandidates(
    /** The identifier of the election the candidates stand for. */
    val electionId: String,
    /** In alphabetical order, accents and case ignored, the [EXEMPLE] mark left out. */
    val all: List<ScrutinCandidate>,
    /** The withdrawn candidacies, in the same order: said apart, never silently erased. */
    val withdrawn: List<ScrutinCandidate>,
    /** True once the official list is published: only the candidates it names are listed. */
    val officialList: Boolean,
    /** True for a demonstration: fictional election, fictional candidates. */
    val isExample: Boolean,
) {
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
         * The candidates of [kind] on [today], or null when none is known yet.
         *
         * They are those of the election the page of the ballot names in the electoral calendar
         * ([Scrutin.calendarElection]): its candidacies ([CandidacyCatalog.listed]) and, when no candidacy is
         * published for it, the candidates of its comparator sheet.
         *
         * Until real candidacies are loaded, the only bundled ones are the demonstration ([EXEMPLE], fictional
         * election): they stand for the presidential election, clearly marked, so that the prototype shows a full
         * page. They never stand for another ballot, and never beside real candidacies.
         */
        fun of(kind: ElectionKind, scrutin: Scrutin?, candidacies: CandidacyCatalog, decider: DeciderCatalog, voir: VoirCatalog, today: CivilDate): ScrutinCandidates? {
            scrutin?.calendarElection?.let { id -> ofElection(id, candidacies, decider.comparators.firstOrNull { it.election.id == id }, voir, today)?.let { return it } }
            if (kind != ElectionKind.PRESIDENTIELLE) return null
            val exampleElections = (candidacies.all.filter { it.isExample }.map { it.election.id } + decider.comparators.filter(::isExample).map { it.election.id }).distinct()
            return exampleElections.firstNotNullOfOrNull { id -> ofElection(id, candidacies, decider.comparators.firstOrNull { it.election.id == id && isExample(it) }, voir, today) }
        }

        private fun isExample(sheet: ComparatorSheet): Boolean = sheet.article.title.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

        private fun ofElection(electionId: String, candidacies: CandidacyCatalog, sheet: ComparatorSheet?, voir: VoirCatalog, today: CivilDate): ScrutinCandidates? {
            val known = candidacies.of(electionId)
            fun candidate(address: ContentAddress, candidacy: Candidacy?): ScrutinCandidate {
                val person = voir.person(address)
                val party = person?.let(voir::partyOf)
                return ScrutinCandidate(
                    sheet = address,
                    // A sheet that is not on the device keeps its line, named by its identifier.
                    name = person?.name ?: address.identifier,
                    party = party?.name,
                    partySheet = person?.partyAddress?.takeIf { party != null },
                    function = person?.function,
                    candidacy = candidacy,
                )
            }
            val order = compareBy<ScrutinCandidate>({ sortKey(it.name) }, { it.sheet.toString() })
            val listed = if (known.isNotEmpty()) {
                candidacies.listed(electionId, today).map { candidate(it.candidate, it) }
            } else {
                sheet?.candidates.orEmpty().distinct().map { candidate(it, null) }
            }
            val withdrawn = candidacies.withdrawn(electionId, today).map { candidate(it.candidate, it) }
            if (listed.isEmpty() && withdrawn.isEmpty()) return null
            return ScrutinCandidates(
                electionId = electionId,
                all = listed.sortedWith(order),
                withdrawn = withdrawn.sortedWith(order),
                officialList = candidacies.hasOfficialList(electionId, today),
                isExample = known.firstOrNull()?.isExample ?: (sheet != null && isExample(sheet)),
            )
        }

        private fun sortKey(name: String): String = FrenchText.fold(name.removePrefix(VoirCatalog.EXAMPLE_MARKER).trim())
    }
}
