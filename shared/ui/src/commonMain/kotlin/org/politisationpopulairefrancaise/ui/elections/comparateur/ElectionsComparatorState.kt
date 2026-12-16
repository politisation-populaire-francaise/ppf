package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.politisationpopulairefrancaise.core.decider.CandidateVotes
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonSelection
import org.politisationpopulairefrancaise.core.elections.comparateur.CriterionFamily
import org.politisationpopulairefrancaise.core.elections.comparateur.ProgrammeDomain
import org.politisationpopulairefrancaise.core.elections.comparateur.TrendPeriod
import org.politisationpopulairefrancaise.core.elections.argent.MoneyCatalog
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusationCatalog
import org.politisationpopulairefrancaise.core.elections.paroles.StatementCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResultsCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.InMemoryParliamentStorage
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentOpening
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentRepository
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentStore
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.voir.parlement.bundledParliamentFile

/** The three steps of the comparator on a phone. */
enum class ComparatorStep { WHO, WHAT, RESULT }

/** What another page asked the comparator to open, applied by the page once the sheets of the ballots are read. */
internal sealed interface ComparatorRequest {
    /** « Comparer les candidats » of the page of a ballot: that ballot, by the identifier of its election (null: the next one). */
    data class From(val electionId: String?) : ComparatorRequest

    /** « Comparer avec… » of a candidate's sheet: the ballot of this candidate, this candidate alone ticked. */
    data class With(val candidate: ContentAddress) : ComparatorRequest
}

/**
 * What the person is comparing, in the memory of the device only: it never travels, is never written anywhere
 * (political opinions, GDPR article 9). The caller may keep one instance for the whole run so that a visit to a
 * candidate's sheet does not lose the comparison; « Reprendre ma comparaison » brings back the last one made.
 */
@Stable
class ElectionsComparatorState {
    /** The comparator sheet of the ballot chosen; null: the next ballot. */
    var scrutin: ContentAddress? by mutableStateOf(null)
        private set

    var selection: ComparisonSelection by mutableStateOf(ComparisonSelection.EMPTY)
        private set

    var step: ComparatorStep by mutableStateOf(ComparatorStep.WHO)

    /** The one family shown in the result; null: the first of the selection. */
    var family: CriterionFamily? by mutableStateOf(null)

    var onlyDifferences: Boolean by mutableStateOf(false)

    /** The measure on screen in the result « mesure par mesure » (D-246); null: the first one. */
    var measure: String? by mutableStateOf(null)

    /** The result shows the detailed table of every criterion ticked instead of the acts measure by measure. */
    var allCriteria: Boolean by mutableStateOf(false)

    /** Two columns side by side beyond two candidates (it is automatic with two). */
    var faceToFace: Boolean by mutableStateOf(false)
    var faceLeft: Int by mutableStateOf(0)
    var faceRight: Int by mutableStateOf(1)

    var search: String by mutableStateOf("")

    var expanded: Set<CriterionFamily> by mutableStateOf(emptySet())

    /** The one domain of the programme whose themes are unfolded on « Quoi ? »; null: the domains alone. */
    var expandedDomain: ProgrammeDomain? by mutableStateOf(null)

    /** The criteria whose precisions are unfolded. */
    var expandedCriteria: Set<String> by mutableStateOf(emptySet())

    /** The words typed to find a criterion among all of them. */
    var criteriaSearch: String by mutableStateOf("")

    /** The one rubric of the programme shown in the result; null: the first. */
    var domain: ProgrammeDomain? by mutableStateOf(null)

    /** The period of the curve of the voting intentions. */
    var trendPeriod: TrendPeriod by mutableStateOf(TrendPeriod.ALL)

    /** The last comparison made, kept when the person starts another one. */
    var resumable: Pair<ContentAddress?, ComparisonSelection>? by mutableStateOf(null)
        private set

    private var appliedPreselection: List<ContentAddress> = emptyList()

    /** What another page asked ([startFrom], [startWith]), until the page applies it; null: nothing pending. */
    internal var request: ComparatorRequest? by mutableStateOf(null)
        private set

    /**
     * The identifier of the election asked by [startFrom] when no comparator sheet exists for it on the device: the
     * page says so, instead of showing another ballot. Null otherwise.
     */
    var missingElection: String? by mutableStateOf(null)
        private set

    fun update(selection: ComparisonSelection) {
        this.selection = selection
    }

    /** Another ballot has other candidates: those ticked are dropped, the criteria stay. */
    fun chooseScrutin(sheet: ContentAddress) {
        missingElection = null
        if (sheet == scrutin) return
        scrutin = sheet
        selection = selection.copy(candidates = emptySet())
        search = ""
    }

    fun compare() {
        if (!selection.canCompare) return
        resumable = scrutin to selection
        step = ComparatorStep.RESULT
    }

    fun resume() {
        val (sheet, last) = resumable ?: return
        missingElection = null
        scrutin = sheet
        selection = last
        step = ComparatorStep.RESULT
    }

    /** A fresh start (the home of the rubric): nothing ticked; the last comparison stays one touch away. */
    fun restart() {
        missingElection = null
        selection = ComparisonSelection.EMPTY
        step = ComparatorStep.WHO
        family = null
        search = ""
    }

    /**
     * « Comparer les candidats » from the page of a ballot: the comparator sheet whose election has the identifier
     * [electionId] (null: the next ballot), back on « Qui ? ». The selection stays when it is the ballot already
     * shown, and is emptied otherwise. When no sheet exists for that election, the page says so ([missingElection])
     * instead of showing another ballot. Applied by the page as soon as the sheets are read.
     */
    fun startFrom(electionId: String?) {
        request = ComparatorRequest.From(electionId)
    }

    /**
     * « Comparer avec… » from a candidate's sheet: the comparator sheet that holds [candidate] (the next ballot when it
     * holds it), only this candidate ticked, back on « Qui ? ». Every call applies, whatever was asked before.
     */
    fun startWith(candidate: ContentAddress) {
        request = ComparatorRequest.With(candidate)
    }

    /** Leaving the page: the words about a missing ballot belong to the visit that asked for it. */
    internal fun leave() {
        missingElection = null
    }

    /**
     * Applies [pending] (the [request] the page read) against the sheets offered, [next] being the sheet of the next
     * ballot. A newer request asked meanwhile is left for the next pass.
     */
    internal fun applyRequest(pending: ComparatorRequest, sheets: List<ComparatorSheet>, next: ComparatorSheet?) {
        if (request != pending) return
        request = null
        search = ""
        step = ComparatorStep.WHO
        when (pending) {
            is ComparatorRequest.From -> {
                val sheet = if (pending.electionId == null) next else sheets.firstOrNull { it.election.id == pending.electionId }
                if (sheet == null) {
                    missingElection = pending.electionId
                    return
                }
                missingElection = null
                val current = sheets.firstOrNull { it.address == scrutin } ?: next
                if (sheet.address != current?.address) {
                    selection = ComparisonSelection.EMPTY
                    family = null
                    domain = null
                }
                scrutin = sheet.address
            }
            is ComparatorRequest.With -> {
                missingElection = null
                val sheet = next?.takeIf { pending.candidate in it.candidates } ?: sheets.firstOrNull { pending.candidate in it.candidates }
                if (sheet != null) scrutin = sheet.address
                val ticked: Set<ContentAddress> = if (sheet != null) linkedSetOf(pending.candidate) else emptySet()
                selection = selection.copy(candidates = ticked)
                family = null
            }
        }
    }

    /**
     * « Comparer avec… » from a candidate's sheet: these candidates ticked on the first step, the criteria kept.
     * Applied once for a given list, so that coming back to the page does not undo what the person changed since.
     */
    fun preselect(candidates: List<ContentAddress>) {
        if (candidates.isEmpty() || candidates == appliedPreselection) return
        appliedPreselection = candidates
        if (selection.candidates.containsAll(candidates)) return
        selection = selection.copy(candidates = candidates.toCollection(LinkedHashSet()))
        step = ComparatorStep.WHO
    }
}

@Composable
fun rememberElectionsComparatorState(): ElectionsComparatorState = remember { ElectionsComparatorState() }

/** What the comparator reads, already on the device. */
class ComparatorContents(
    val decider: DeciderCatalog,
    val voir: VoirCatalog,
    /** The nominal votes of the mandates in course; null when the device holds no parliamentary data. */
    val parliament: ParliamentCatalog? = null,
    /** The official results of the past elections (block of the ballots), read with the other contents. */
    val results: ElectionResultsCatalog = ElectionResultsCatalog.EMPTY,
    /** The published polls (block of the ballots): read only through what the catalog lets a screen see. */
    val polls: PollCatalog = PollCatalog.EMPTY,
    /** The plain statements and the changes of position (block of the ballots). */
    val statements: StatementCatalog = StatementCatalog.EMPTY,
    /** The public accusations (block of the ballots, `core/elections/justice/`). */
    val accusations: PublicAccusationCatalog = PublicAccusationCatalog.EMPTY,
    /** Money and interests, activity in Parliament (block of the ballots, `core/elections/argent/`). */
    val money: MoneyCatalog = MoneyCatalog.EMPTY,
)

/**
 * Reads the contents of the comparator from the copy of the device (everything was downloaded in bulk, for every
 * candidate at once: nothing is ever asked to the server about one candidate or one criterion).
 */
@Stable
class ElectionsComparatorLoader(
    private val store: LocalEventStore?,
    private val trust: EditorialTrust,
    private val repository: ParliamentRepository,
    private val scope: CoroutineScope,
) {
    private val lock = Mutex()
    private var historyNames: List<String>? = null
    private val votes = mutableStateMapOf<String, CandidateVotes>()

    /** Null while reading. */
    var contents: ComparatorContents? by mutableStateOf(null)
        private set

    /** True once the history of the ballots is whole on the device: the votes of the parties can then be read. */
    var historyOnDevice: Boolean by mutableStateOf(false)
        private set

    private var started = false

    /** True when the contents could not be read from the device: the page says so and offers to try again ([retry]). */
    var failed: Boolean by mutableStateOf(false)
        private set

    /** « Réessayer » : reads the contents again after a failure. */
    fun retry() {
        if (!failed) return
        failed = false
        started = false
        start()
    }

    fun start() {
        if (started) return
        started = true
        scope.launch {
            val loaded = try {
                withContext(Dispatchers.Default) {
                    fun read(types: List<org.politisationpopulairefrancaise.core.editorial.ArticleType>): List<Article> =
                        types.flatMap { type -> store?.byTag(listOf(Article.KIND), Article.TAG_TYPE, type.tagValue, limit = BLOCKS_LIMIT).orEmpty() }
                            .filter { trust.isTrusted(it.pubkey) }
                            .mapNotNull(Article::from)
                    ComparatorContents(
                        decider = DeciderCatalog.from(read(DeciderCatalog.TYPES)),
                        voir = VoirCatalog.from(read(VoirCatalog.TYPES)),
                        results = ElectionResultsCatalog.from(read(ElectionResultsCatalog.TYPES)),
                        polls = PollCatalog.from(read(PollCatalog.TYPES)),
                        statements = StatementCatalog.from(read(StatementCatalog.TYPES)),
                        accusations = PublicAccusationCatalog.from(read(PublicAccusationCatalog.TYPES)),
                        money = MoneyCatalog.from(read(MoneyCatalog.TYPES)),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                // A copy of the device that cannot be read: said on the page, never a page that waits forever.
                null
            }
            if (loaded == null) {
                failed = true
                return@launch
            }
            // The contents first: the candidates can be chosen while the parliamentary data open.
            contents = loaded
            val opening = lock.withLock { withContext(Dispatchers.Default) { runCatching { repository.open() }.getOrNull() } }
            if (opening is ParliamentOpening.Ready) {
                val snapshot = opening.snapshot
                val names = snapshot.history.map { it.name }
                if (names.isNotEmpty() && snapshot.historyBytesToDownload == 0L) {
                    historyNames = names
                    historyOnDevice = true
                }
                contents = ComparatorContents(loaded.decider, loaded.voir, snapshot.catalog, loaded.results, loaded.polls, loaded.statements, loaded.accusations, loaded.money)
            }
        }
    }

    private fun key(sheet: ComparatorSheet, candidate: ContentAddress) = "${sheet.article.event.id}|$candidate"

    /** The votes of the parties of [candidates] already read; null while the history is not on the device. */
    fun partyVotes(sheet: ComparatorSheet, candidates: Collection<ContentAddress>): Map<ContentAddress, CandidateVotes>? {
        if (!historyOnDevice) return null
        return candidates.mapNotNull { c -> votes[key(sheet, c)]?.let { c to it } }.toMap()
    }

    /** True when every candidate of [candidates] was read. */
    fun partyVotesReady(sheet: ComparatorSheet, candidates: Collection<ContentAddress>): Boolean =
        !historyOnDevice || candidates.all { key(sheet, it) in votes }

    /** Reads the ballots of the parties of [candidates], one package at a time (a legislature weighs a few megabytes). */
    suspend fun readPartyVotes(sheet: ComparatorSheet, candidates: Collection<ContentAddress>) {
        val names = historyNames ?: return
        for (candidate in candidates) {
            val key = key(sheet, candidate)
            if (key in votes) continue
            val result = lock.withLock { withContext(Dispatchers.Default) { CandidateVotes.collect(sheet, candidate, names, repository::history) } }
            votes[key] = result
        }
    }

    private companion object {
        const val BLOCKS_LIMIT: Int = 1_000
    }
}

@Composable
fun rememberElectionsComparatorLoader(dependencies: AppDependencies): ElectionsComparatorLoader {
    val scope = rememberCoroutineScope()
    return remember(dependencies) {
        val storage = dependencies.database?.let(::ParliamentStore) ?: InMemoryParliamentStorage()
        val repository = ParliamentRepository(dependencies.remote, storage, trust = dependencies.openDataTrust, bundled = ::bundledParliamentFile)
        ElectionsComparatorLoader(dependencies.contentStore, dependencies.editorialTrust, repository, scope).also { it.start() }
    }
}
