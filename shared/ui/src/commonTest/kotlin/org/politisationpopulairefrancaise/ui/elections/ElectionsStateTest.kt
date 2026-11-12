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
    fun aLinkToATabOpensTheSheetOnItWithoutStackingTheCandidateTwice() {
        val state = ElectionsState()
        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.PRESIDENTIELLE))
        // From the page of a ballot, straight to a tab of the sheet.
        state.openCandidate(candidate, "votes-publics")
        assertEquals(ElectionsDestination.Candidate(candidate, "votes-publics"), state.current)
        // Another tab of the same sheet replaces the page on screen; the back still leads to the ballot.
        state.openCandidate(candidate, "affaires-judiciaires")
        assertEquals(2, state.stack.size)
        assertEquals("affaires-judiciaires", (state.current as ElectionsDestination.Candidate).tab)
        state.openCandidate(candidate)
        assertEquals(ElectionsDestination.Candidate(candidate), state.current)
        assertEquals(2, state.stack.size)
        // Another candidate is another page.
        state.openCandidate(other, "programme")
        assertEquals(3, state.stack.size)
        assertTrue(state.back())
        assertTrue(state.back())
        assertEquals(ElectionsDestination.Scrutin("presidentielle"), state.current)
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
