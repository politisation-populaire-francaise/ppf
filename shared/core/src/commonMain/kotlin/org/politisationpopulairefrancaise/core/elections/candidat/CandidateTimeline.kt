package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Mandate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog

/**
 * The families of the vertical timeline of a candidate, in the order of its filter chips (contract, section 5:
 * mandats, élections, votes, déclarations, justice, parti). [OTHER] has no chip: its entries show under « Tout ».
 */
enum class TimelineCategory(val id: String, val hasFilter: Boolean = true) {
    MANDATE("mandats"),
    ELECTION("elections"),
    VOTE("votes"),
    STATEMENT("declarations"),
    JUSTICE("justice"),
    PARTY("parti"),
    OTHER("autres", hasFilter = false),
    ;

    companion object {
        /** The chips, the same for every candidate, whatever their sheet holds. */
        val filters: List<TimelineCategory> = entries.filter { it.hasFilter }

        /** The family of a sourced fact of « Voir ». */
        fun of(kind: FactKind): TimelineCategory = when (kind) {
            FactKind.VOTE -> VOTE
            FactKind.PROMISE, FactKind.STATEMENT_VS_VOTE, FactKind.CONTRADICTED_STATEMENT, FactKind.OFFICIAL_STATEMENT -> STATEMENT
            FactKind.CASE -> JUSTICE
            else -> OTHER
        }
    }
}

/** What happened at one point of the timeline. */
sealed interface TimelineEvent {
    /** The person took up a mandate or a function. */
    data class MandateBegan(val mandate: Mandate) : TimelineEvent

    /** A mandate or a function ended. */
    data class MandateEnded(val mandate: Mandate) : TimelineEvent

    /** A sourced fact of « Voir » about the person. */
    data class AboutFact(val fact: Fact) : TimelineEvent

    /** The official result of one round of an election. */
    data class RoundResult(val result: CandidateRoundResult) : TimelineEvent
}

/** One dated point of the timeline. [key] is stable, to remember what is unfolded. */
data class TimelineEntry(val key: String, val date: CivilDate, val category: TimelineCategory, val event: TimelineEvent) {
    val year: Int get() = date.year
}

/**
 * The timeline of a candidate: mandates, sourced facts and electoral results merged, the latest first.
 *
 * The published rule of entry, the same for everyone (contract, section 5: « ce qui entre dans les faits marquants
 * suit une règle publiée ») : every mandate of the sheet enters at its start and, when it ended, at its end; every
 * sourced fact of « Voir » that names the person enters at its date, whatever its kind and whatever it says; every
 * official result enters at the date of its round. Nothing is selected, weighted or left out by hand. A mandate
 * without any date cannot be placed: it is listed in [undated], never given a guessed date.
 */
class CandidateTimeline(val entries: List<TimelineEntry>, val undated: List<Mandate>) {

    /** The entries of one family; all of them without a filter. */
    fun filtered(category: TimelineCategory?): List<TimelineEntry> = if (category == null) entries else entries.filter { it.category == category }

    /** The latest entries, for the small timeline of the dashboard. */
    fun latest(count: Int): List<TimelineEntry> = entries.take(count)

    companion object {
        val EMPTY = CandidateTimeline(emptyList(), emptyList())

        fun build(mandates: List<Mandate>, facts: List<Fact>, results: List<CandidateRoundResult>): CandidateTimeline {
            val entries = buildList {
                mandates.forEachIndexed { index, mandate ->
                    mandate.start?.let { add(TimelineEntry("mandat-$index-debut", it, TimelineCategory.MANDATE, TimelineEvent.MandateBegan(mandate))) }
                    mandate.end?.let { add(TimelineEntry("mandat-$index-fin", it, TimelineCategory.MANDATE, TimelineEvent.MandateEnded(mandate))) }
                }
                facts.distinctBy { it.address }.forEach { fact ->
                    add(TimelineEntry("fait-${fact.address.identifier}", fact.date, TimelineCategory.of(fact.kind), TimelineEvent.AboutFact(fact)))
                }
                results.forEach { result ->
                    add(TimelineEntry("resultat-${result.election.id}-${result.round}", result.date, TimelineCategory.ELECTION, TimelineEvent.RoundResult(result)))
                }
            }.sortedWith(ORDER)
            return CandidateTimeline(entries, mandates.filter { it.start == null && it.end == null })
        }

        /** The latest first; the same day, in the order of the families, then by title: never an editorial order. */
        private val ORDER: Comparator<TimelineEntry> = compareByDescending<TimelineEntry> { it.date }
            .thenBy { it.category.ordinal }
            .thenBy { sortTitle(it.event) }
            .thenBy { it.key }

        private fun sortTitle(event: TimelineEvent): String = FrenchText.fold(
            when (event) {
                is TimelineEvent.MandateBegan -> event.mandate.title
                is TimelineEvent.MandateEnded -> event.mandate.title
                is TimelineEvent.AboutFact -> event.fact.title.removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()
                is TimelineEvent.RoundResult -> event.result.election.label
            },
        )
    }
}
