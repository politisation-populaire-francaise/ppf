package org.politisationpopulairefrancaise.ui.elections

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The navigation inside « Élections »: the comparator is the home, the back pops the pages above it. */
class ElectionsStateTest {

    private val candidate = ContentAddress(30023, "a".repeat(64), "personne-exemple")
    private val other = ContentAddress(30023, "a".repeat(64), "autre-personne-exemple")

    @Test
    fun theHomeIsTheComparatorAndTheBackPopsThePages() {
        val state = ElectionsState()
        assertEquals(ElectionsDestination.Comparator, state.current)
        assertFalse(state.back(), "nothing to close on the comparator: the shell then leaves the space")

        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.PRESIDENTIELLE))
        state.open(ElectionsDestination.Candidate(candidate))
        state.open(ElectionsDestination.Candidate(candidate))
        assertEquals(2, state.stack.size, "the same page is not stacked twice")
        assertEquals(ElectionsDestination.Candidate(candidate), state.current)
        assertTrue(state.back())
        assertEquals(ElectionsDestination.Scrutin("presidentielle"), state.current)
        assertTrue(state.back())
        assertEquals(ElectionsDestination.Comparator, state.current)
    }

    @Test
    fun theMenuShowsAPageAloneAboveTheComparator() {
        val state = ElectionsState()
        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.LEGISLATIVES))
        state.open(ElectionsDestination.Candidate(candidate))
        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.MUNICIPALES))
        assertEquals(listOf<ElectionsDestination>(ElectionsDestination.Scrutin("municipales")), state.stack.toList())
        state.show(ElectionsDestination.Comparator)
        assertTrue(state.stack.isEmpty())
    }

    @Test
    fun comparingFromACandidateOpensTheComparatorWithThatCandidateTicked() {
        val state = ElectionsState()
        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.PRESIDENTIELLE))
        state.open(ElectionsDestination.Candidate(candidate))
        state.compareWith(candidate)
        assertEquals(ElectionsDestination.Comparator, state.current)
        assertEquals(listOf(candidate), state.preselected)
        state.compareWith(other)
        assertEquals(listOf(other), state.preselected)
        // Coming back by the menu starts from no preselection: nothing is ticked in advance.
        state.show(ElectionsDestination.Comparator)
        assertTrue(state.preselected.isEmpty())
    }

    @Test
    fun theBallotsKeepTheirStableIdentifiersInTheOrderOfTheMenu() {
        assertEquals(
            listOf("presidentielle", "legislatives", "europeennes", "regionales", "departementales", "municipales", "outre-mer-etranger", "referendums"),
            ElectionsScrutins.ids,
        )
    }
}
