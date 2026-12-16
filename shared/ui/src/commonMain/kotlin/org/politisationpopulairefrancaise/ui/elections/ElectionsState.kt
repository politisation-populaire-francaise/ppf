package org.politisationpopulairefrancaise.ui.elections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.ui.elections.comparateur.ElectionsComparatorState

/** What « Élections » can show (owner's request of 12 November 2026, `docs/integration/elections.md`). */
sealed interface ElectionsDestination {
    /** The comparator of candidates: the home of the rubric, there is no other. */
    data object Comparator : ElectionsDestination

    /**
     * The same comparator, with the same comparison, opened above the page it was asked from (« Comparer les
     * candidats » on the page of a ballot, « Comparer avec… » on a candidate's sheet): the back button comes back
     * to that page. [electionId] is the election it was asked to start from; null for the next ballot, or when it
     * was opened from a candidate (the comparator then finds the ballot of that candidate itself).
     */
    data class CompareFrom(val electionId: String?) : ElectionsDestination

    /** The page of a ballot, under its stable identifier ([ElectionsScrutins]). */
    data class Scrutin(val id: String) : ElectionsDestination

    /**
     * The sheet of a candidate, named by the address of the person's sheet of "Voir". [tab] opens it on
     * one of its tabs, by its stable identifier (`tableau-de-bord`, `programme`, `votes-publics`,
     * `discours`, `affaires-judiciaires`, `parti`, `historique`); null opens the first one.
     */
    data class Candidate(val address: ContentAddress, val tab: String? = null) : ElectionsDestination

    /** « Tous les actes » of a candidate on one measure of the comparator (D-246), above the page it was asked from. */
    data class Acts(val candidate: ContentAddress, val name: String, val measure: String) : ElectionsDestination
}

/**
 * The stable identifiers of the lines of « Élections »: entries of the menu, pages of the site
 * (`/elections/<id>`) and `id` of the kinds of ballots. They never change, even if a label does.
 */
object ElectionsScrutins {
    /** The line of the comparator in the menu (not a ballot). */
    const val COMPARATOR: String = "comparateur"

    const val PRESIDENTIELLE: String = "presidentielle"
    const val LEGISLATIVES: String = "legislatives"
    const val EUROPEENNES: String = "europeennes"
    const val REGIONALES: String = "regionales"
    const val DEPARTEMENTALES: String = "departementales"
    const val MUNICIPALES: String = "municipales"
    const val OUTRE_MER_ETRANGER: String = "outre-mer-etranger"
    const val REFERENDUMS: String = "referendums"

    /** The ballots, in the order of the menu (the owner's: from the most to the least important). */
    val ids: List<String> = listOf(PRESIDENTIELLE, LEGISLATIVES, EUROPEENNES, REGIONALES, DEPARTEMENTALES, MUNICIPALES, OUTRE_MER_ETRANGER, REFERENDUMS)
}

/**
 * The state of « Élections », kept by the shell for the whole run so that a visit elsewhere (a party opened in
 * "Voir", the messages, the bell) loses neither the open page nor the comparison: the stack of pages opened above
 * the comparator (the back button pops it) and the [comparator] itself (ticked candidates, criteria, step,
 * « Reprendre ma comparaison »).
 *
 * Nothing here leaves the device nor is written anywhere: which ballot or which candidate a person looks at is
 * never sent to the server (an interest in a candidate can reveal an opinion), and the quick erase forgets it
 * ([forget]).
 */
class ElectionsState {
    val stack = mutableStateListOf<ElectionsDestination>()

    /** Where the reader is in the real sheets of the server (D-276), when the device holds them. */
    val real: org.politisationpopulairefrancaise.ui.elections.reel.RealDeciderState = org.politisationpopulairefrancaise.ui.elections.reel.RealDeciderState()

    /** The comparison in progress, the same on the home and above a page ([ElectionsDestination.CompareFrom]). */
    var comparator: ElectionsComparatorState by mutableStateOf(ElectionsComparatorState())
        private set

    /** The page on screen: the top of the stack, the comparator when it is empty. */
    val current: ElectionsDestination get() = stack.lastOrNull() ?: ElectionsDestination.Comparator

    /**
     * The line of the menu of the page on screen (« you are here »): the comparator, the ballot of its page, and
     * for a candidate's sheet the page it was opened from, under it in the stack.
     */
    val menuLine: String
        get() = stack.asReversed().firstNotNullOfOrNull { destination ->
            when (destination) {
                ElectionsDestination.Comparator, is ElectionsDestination.CompareFrom -> ElectionsScrutins.COMPARATOR
                is ElectionsDestination.Scrutin -> destination.id
                is ElectionsDestination.Candidate, is ElectionsDestination.Acts -> null
            }
        } ?: ElectionsScrutins.COMPARATOR

    /**
     * Opens a page above the current one; the comparator is the home, under every other page. The
     * sheet of the candidate already on screen is not stacked again: it only changes tab. The comparator
     * asked from a page ([ElectionsDestination.CompareFrom]) starts from the election it names.
     */
    fun open(destination: ElectionsDestination) {
        val top = stack.lastOrNull()
        when {
            destination == ElectionsDestination.Comparator -> home()
            destination is ElectionsDestination.CompareFrom -> {
                comparator.startFrom(destination.electionId)
                if (top != destination) stack.add(destination)
            }
            top == destination -> Unit
            destination is ElectionsDestination.Candidate && top is ElectionsDestination.Candidate && top.address == destination.address ->
                stack[stack.lastIndex] = destination
            else -> stack.add(destination)
        }
    }

    /** Opens the sheet of a candidate, on one of its tabs when [tab] names it. */
    fun openCandidate(address: ContentAddress, tab: String? = null) = open(ElectionsDestination.Candidate(address, tab))

    /** From the menu or a shortcut: the page alone above the comparator, whatever was open. */
    fun show(destination: ElectionsDestination) {
        stack.clear()
        open(destination)
    }

    /**
     * « Comparer avec… »: the comparator above the sheet, on the ballot of this candidate, this candidate alone
     * ticked; the back button comes back to the sheet.
     */
    fun compareWith(candidate: ContentAddress) {
        comparator.startWith(candidate)
        if (stack.lastOrNull() !is ElectionsDestination.CompareFrom) stack.add(ElectionsDestination.CompareFrom(null))
    }

    fun back(): Boolean {
        if (stack.isEmpty()) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun home() = stack.clear()

    /** The quick erase (S-44): the open pages and the whole comparison, the one to resume included. */
    fun forget() {
        stack.clear()
        comparator = ElectionsComparatorState()
    }

    companion object {
        /** Its entry in the quick erase. */
        const val ERASABLE_ID: String = "elections-comparaison"
    }
}

@Composable
fun rememberElectionsState(): ElectionsState = remember { ElectionsState() }
