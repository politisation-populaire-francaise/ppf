package org.politisationpopulairefrancaise.ui.decider

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.politisationpopulairefrancaise.core.decider.PetitionPlatform
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.ContentFollowStore
import org.politisationpopulairefrancaise.ui.AppDependencies

/** What "Décider" can show above its home. */
sealed interface DeciderDestination {
    data class Petition(val address: ContentAddress) : DeciderDestination
    data class Pacte(val address: ContentAddress) : DeciderDestination
    /** The citizen deliberation on the measures of a pact (DE-25). */
    data class Deliberation(val address: ContentAddress) : DeciderDestination
    /** The comparator of an election (DE-16). */
    data class Comparator(val address: ContentAddress) : DeciderDestination
    /** An election of the personal electoral calendar (DE-28). */
    data class Election(val address: ContentAddress) : DeciderDestination
    /** An official public consultation (DE-27). */
    data class Consultation(val address: ContentAddress) : DeciderDestination
    /** A model letter to one's elected officials (DE-09). */
    data class Letter(val address: ContentAddress) : DeciderDestination
    /** A local petition asking a collectivity for a consultation (DE-26). */
    data class LocalPetition(val address: ContentAddress) : DeciderDestination
    /** Asking for an administrative document, and the requests noted on the device (DE-31). */
    data object Documents : DeciderDestination
    /** The past votes of the party of one candidate of a comparator (DE-16, D-117). */
    data class PastVotes(val sheet: ContentAddress, val candidate: ContentAddress) : DeciderDestination
    /** The rules of the official petitions; [platform] opens one of them first. */
    data class Thresholds(val platform: PetitionPlatform? = null) : DeciderDestination
    data object ClosedPetitions : DeciderDestination
}

/**
 * The sections of the home of "Décider", in the order of the page: what the shell can bring into
 * view from outside (tabs of the rubric, full menu). [id] is the suffix of the section's test tag.
 */
enum class DeciderSection(val id: String, val highlight: DeciderHighlight? = null) {
    PETITIONS("petitions", DeciderHighlight.PETITIONS),
    PACTE("pacte", DeciderHighlight.PACTE),
    DELIBERATION("deliberation"),
    ELECTIONS("elections"),
    COMPARATOR("comparateur"),
    CONSULTATIONS("consultations"),
    LOCAL_PETITIONS("petitions-locales"),
    LETTERS("courriers"),
    DOCUMENTS("documents"),
}

/**
 * The state of "Décider", kept by the shell for the whole run so that a visit elsewhere does not
 * lose the open page: the stack of open pages (the back button pops it) and the contents the user
 * follows.
 *
 * The follows share the device's list of followed contents with "Voir" ([ContentFollowStore]):
 * following a petition can reveal an opinion, so the list never leaves the device. Without a store
 * (tests, previews) it lives in memory only.
 */
class DeciderState(private val follows: ContentFollowStore?, private val scope: CoroutineScope) {
    private val writes = Mutex()

    val stack = mutableStateListOf<DeciderDestination>()

    val current: DeciderDestination? get() = stack.lastOrNull()

    /** Every followed content of the device (petitions, pacts and the contents of "Voir"), most recent first. */
    var followed: List<ContentAddress> by mutableStateOf(emptyList())
        private set

    fun start() {
        val store = follows ?: return
        scope.launch { followed = withContext(Dispatchers.Default) { store.all() } }
    }

    fun open(destination: DeciderDestination) {
        if (stack.lastOrNull() != destination) stack.add(destination)
    }

    /** Closes the open page, then the section shown; false when the home itself is in view. */
    fun back(): Boolean {
        if (stack.isEmpty()) {
            if (anchor == null) return false
            anchor = null
            return true
        }
        stack.removeAt(stack.lastIndex)
        return true
    }

    /** True while the way back has something to close inside "Décider". */
    val canGoBack: Boolean get() = stack.isNotEmpty() || anchor != null

    fun home() {
        stack.clear()
        anchor = null
    }

    /**
     * The section of "Décider" shown in place of the home ("En direct", the tabs of the rubric, the
     * full menu and the rows of the home, D-244 and D-245): the home is three short blocks, each
     * section has its own page of rows. Null on the home; the way back clears it.
     */
    var anchor: DeciderSection? by mutableStateOf(null)

    /** The flagship section asked for, among the three highlights; kept for the callers written before [anchor]. */
    var sectionToShow: DeciderHighlight?
        get() = anchor?.highlight
        set(value) {
            anchor = value?.let { highlight -> DeciderSection.entries.firstOrNull { it.highlight == highlight } }
        }

    /** Opens the home of "Décider" on one of its flagship sections. */
    fun showSection(section: DeciderHighlight) {
        stack.clear()
        sectionToShow = section
    }

    /** Opens the home of "Décider" on one of its sections. */
    fun showSection(section: DeciderSection) {
        stack.clear()
        anchor = section
    }

    fun isFollowed(address: ContentAddress): Boolean = address in followed

    fun toggleFollow(address: ContentAddress) {
        val following = address in followed
        followed = if (following) followed - address else listOf(address) + followed
        val store = follows ?: return
        scope.launch {
            writes.withLock {
                withContext(Dispatchers.Default) { if (following) store.unfollow(address) else store.follow(address) }
            }
        }
    }
}

@Composable
fun rememberDeciderState(dependencies: AppDependencies): DeciderState {
    val scope = rememberCoroutineScope()
    return remember(dependencies) { DeciderState(dependencies.contentFollowStore, scope).also { it.start() } }
}
