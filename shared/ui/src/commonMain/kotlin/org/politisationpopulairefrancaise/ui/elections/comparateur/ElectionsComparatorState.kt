package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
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

    /** Two columns side by side beyond two candidates (it is automatic with two). */
    var faceToFace: Boolean by mutableStateOf(false)
    var faceLeft: Int by mutableStateOf(0)
    var faceRight: Int by mutableStateOf(1)

    var search: String by mutableStateOf("")

    var expanded: Set<CriterionFamily> by mutableStateOf(emptySet())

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

    fun update(selection: ComparisonSelection) {
        this.selection = selection
    }

    /** Another ballot has other candidates: those ticked are dropped, the criteria stay. */
    fun chooseScrutin(sheet: ContentAddress) {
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
        scrutin = sheet
        selection = last
        step = ComparatorStep.RESULT
    }

    /** A fresh start (the home of the rubric): nothing ticked; the last comparison stays one touch away. */
    fun restart() {
        selection = ComparisonSelection.EMPTY
        step = ComparatorStep.WHO
        family = null
        search = ""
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

    fun start() {
        if (started) return
        started = true
        scope.launch {
            val loaded = withContext(Dispatchers.Default) {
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
