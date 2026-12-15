package org.politisationpopulairefrancaise.core.elections.comparateur

import org.politisationpopulairefrancaise.core.signing.ContentAddress

/** How much of a family, or of a domain, is ticked. */
enum class CheckState { NONE, SOME, ALL }

/**
 * What the person chose to compare: who (two candidates at least), what (the criteria ticked) and the period of
 * what is dated. It lives in the memory of the device only and never travels: the server must never learn which
 * candidate or which criterion interests someone (political opinions, GDPR article 9).
 *
 * Nothing is ticked in advance: an empty selection is the only starting point (no preselection, code électoral,
 * article L. 52-8). No ceiling on the number of candidates.
 */
data class ComparisonSelection(
    val candidates: Set<ContentAddress> = emptySet(),
    val criteria: Set<String> = emptySet(),
    val period: ComparisonPeriod = ComparisonPeriod.ALL,
) {
    /** Two candidates at least: comparing one person with nobody would be a portrait, not a comparison. */
    val hasEnoughCandidates: Boolean get() = candidates.size >= MIN_CANDIDATES

    val canCompare: Boolean get() = hasEnoughCandidates && criteria.isNotEmpty()

    fun toggle(candidate: ContentAddress): ComparisonSelection =
        copy(candidates = if (candidate in candidates) candidates - candidate else candidates + candidate)

    /** « Tout sélectionner » : every candidate of the ballot, or none when they are all ticked already. */
    fun toggleAllCandidates(all: Collection<ContentAddress>): ComparisonSelection =
        copy(candidates = if (candidates.containsAll(all)) candidates - all.toSet() else candidates + all)

    fun toggleCriterion(id: String): ComparisonSelection =
        copy(criteria = if (id in criteria) criteria - id else criteria + id)

    fun stateOf(ids: Collection<String>): CheckState {
        val ticked = ids.count { it in criteria }
        return when {
            ids.isEmpty() || ticked == 0 -> CheckState.NONE
            ticked == ids.size -> CheckState.ALL
            else -> CheckState.SOME
        }
    }

    fun stateOf(node: FamilyNode): CheckState = stateOf(node.ids)

    /** Ticking a family ticks every criterion of it; ticking it again when all are ticked clears them. */
    fun toggleCriteria(ids: Collection<String>): ComparisonSelection =
        copy(criteria = if (stateOf(ids) == CheckState.ALL) criteria - ids.toSet() else criteria + ids)

    fun toggleFamily(node: FamilyNode): ComparisonSelection = toggleCriteria(node.ids)

    fun withPeriod(period: ComparisonPeriod): ComparisonSelection = copy(period = period)

    /** The families that have at least one criterion ticked, in the order of [tree]. */
    fun familiesIn(tree: CriteriaTree): List<CriterionFamily> = tree.families.filter { node -> node.all.any { it.id in criteria } }.map { it.family }

    /** The selection without what the ballot no longer has (a candidate withdrawn, a theme removed). */
    fun restrictedTo(candidates: Collection<ContentAddress>, tree: CriteriaTree): ComparisonSelection {
        val known = candidates.toSet()
        return copy(candidates = this.candidates.filterTo(LinkedHashSet()) { it in known }, criteria = criteria.filterTo(LinkedHashSet()) { tree.criterion(it) != null })
    }

    companion object {
        const val MIN_CANDIDATES: Int = 2

        val EMPTY: ComparisonSelection = ComparisonSelection()
    }
}
