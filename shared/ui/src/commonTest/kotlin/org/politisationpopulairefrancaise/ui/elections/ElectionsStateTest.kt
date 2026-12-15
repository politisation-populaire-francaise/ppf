package org.politisationpopulairefrancaise.ui.elections

import org.politisationpopulairefrancaise.core.signing.ContentAddress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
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
    fun comparingFromACandidateStacksTheComparatorAboveTheSheet() {
        val state = ElectionsState()
        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.PRESIDENTIELLE))
        state.open(ElectionsDestination.Candidate(candidate))
        val comparison = state.comparator
        state.compareWith(candidate)
        assertTrue(state.current is ElectionsDestination.CompareFrom)
        assertSame(comparison, state.comparator, "the same comparison as on the home of the rubric")
        assertEquals(ElectionsScrutins.COMPARATOR, state.menuLine)
        // The back button comes back to the sheet, then to the ballot.
        assertTrue(state.back())
        assertEquals(ElectionsDestination.Candidate(candidate), state.current)
        assertEquals(ElectionsScrutins.PRESIDENTIELLE, state.menuLine, "a sheet takes the line of the page under it")
        assertTrue(state.back())
        assertEquals(ElectionsDestination.Scrutin("presidentielle"), state.current)
    }

    @Test
    fun comparingFromABallotComesBackToItsPage() {
        val state = ElectionsState()
        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.LEGISLATIVES))
        assertEquals(ElectionsScrutins.LEGISLATIVES, state.menuLine)
        state.open(ElectionsDestination.CompareFrom("legislatives-exemple"))
        assertEquals(ElectionsDestination.CompareFrom("legislatives-exemple"), state.current)
        assertEquals(2, state.stack.size)
        assertEquals(ElectionsScrutins.COMPARATOR, state.menuLine)
        assertTrue(state.back())
        assertEquals(ElectionsDestination.Scrutin("legislatives"), state.current)
        // The menu shows the home alone: the comparator, nothing above it.
        state.show(ElectionsDestination.Comparator)
        assertTrue(state.stack.isEmpty())
        assertEquals(ElectionsScrutins.COMPARATOR, state.menuLine)
    }

    @Test
    fun theQuickEraseForgetsThePagesAndTheComparison() {
        val state = ElectionsState()
        state.show(ElectionsDestination.Scrutin(ElectionsScrutins.PRESIDENTIELLE))
        state.open(ElectionsDestination.Candidate(other))
        val comparison = state.comparator
        state.forget()
        assertTrue(state.stack.isEmpty())
        assertNotSame(comparison, state.comparator, "nothing of the comparison is left in memory")
    }

    @Test
    fun theBallotsKeepTheirStableIdentifiersInTheOrderOfTheMenu() {
        assertEquals(
            listOf("presidentielle", "legislatives", "europeennes", "regionales", "departementales", "municipales", "outre-mer-etranger", "referendums"),
            ElectionsScrutins.ids,
        )
    }
}
