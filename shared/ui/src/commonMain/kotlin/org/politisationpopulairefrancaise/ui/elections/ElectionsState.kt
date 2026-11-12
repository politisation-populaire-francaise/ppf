package org.politisationpopulairefrancaise.ui.elections

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import org.politisationpopulairefrancaise.core.signing.ContentAddress

/** What « Élections » can show (owner's request of 12 November 2026, `docs/integration/elections.md`). */
sealed interface ElectionsDestination {
    /** The comparator of candidates: the home of the rubric, there is no other. */
    data object Comparator : ElectionsDestination

    /** The page of a ballot, under its stable identifier ([ElectionsScrutins]). */
    data class Scrutin(val id: String) : ElectionsDestination

    /** The sheet of a candidate, named by the address of the person's sheet of "Voir". */
    data class Candidate(val address: ContentAddress) : ElectionsDestination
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
 * The state of « Élections », kept by the shell for the whole run so that a visit elsewhere does not
 * lose the open page: the stack of pages opened above the comparator (the back button pops it).
 *
 * Nothing here leaves the device: which ballot or which candidate a person looks at is never sent
 * to the server (an interest in a candidate can reveal an opinion).
 */
class ElectionsState {
    val stack = mutableStateListOf<ElectionsDestination>()

    /** The page on screen: the top of the stack, the comparator when it is empty. */
    val current: ElectionsDestination get() = stack.lastOrNull() ?: ElectionsDestination.Comparator

    /** The candidates ticked when the comparator opens (« Comparer avec… » on a candidate's sheet). */
    var preselected: List<ContentAddress> by mutableStateOf(emptyList())
        private set

    /** Opens a page above the current one; the comparator is the home, under every other page. */
    fun open(destination: ElectionsDestination) {
        if (destination == ElectionsDestination.Comparator) home() else if (stack.lastOrNull() != destination) stack.add(destination)
    }

    /** From the menu or a shortcut: the page alone above the comparator, whatever was open. */
    fun show(destination: ElectionsDestination) {
        stack.clear()
        preselected = emptyList()
        open(destination)
    }

    /** « Comparer avec… »: back to the comparator, this candidate ticked. */
    fun compareWith(candidate: ContentAddress) {
        preselected = listOf(candidate)
        stack.clear()
    }

    fun back(): Boolean {
        if (stack.isEmpty()) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun home() = stack.clear()
}

@Composable
fun rememberElectionsState(): ElectionsState = remember { ElectionsState() }
