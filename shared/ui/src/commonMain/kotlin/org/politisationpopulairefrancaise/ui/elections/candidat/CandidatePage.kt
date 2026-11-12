package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.elections.argent.MoneyCatalog
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateParliamentSource
import org.politisationpopulairefrancaise.core.elections.justice.PublicAccusationCatalog
import org.politisationpopulairefrancaise.core.elections.candidat.CandidatePressSource
import org.politisationpopulairefrancaise.core.elections.paroles.StatementCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyCatalog
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateResultsSource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateTab
import org.politisationpopulairefrancaise.core.elections.candidat.ScrutinResultsSource
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResultsCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirItem
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.PortraitCredits
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.components.rememberTimelineYearsState
import org.politisationpopulairefrancaise.ui.components.widgetColumns
import org.politisationpopulairefrancaise.ui.decider.PastVotesState
import org.politisationpopulairefrancaise.ui.decider.rememberComparatorPhotosState
import org.politisationpopulairefrancaise.ui.decider.rememberPastVotesState
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.ErrorReportPage
import org.politisationpopulairefrancaise.ui.voir.ReplyFormPage
import org.politisationpopulairefrancaise.ui.voir.RequestCallbacks
import org.politisationpopulairefrancaise.ui.voir.VoirRequestSession
import org.politisationpopulairefrancaise.ui.voir.isExample
import org.politisationpopulairefrancaise.ui.voir.rememberVoirRequestSession
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/**
 * The sheet of a candidate (rubric « Élections », contract `docs/integration/elections.md`, sections 5 and 10):
 * eight tabs (dashboard of widgets, programme, public votes, speech, judicial cases, money and interests, party, vertical timeline). It shows the sheet of the
 * person of « Voir » another way: [candidate] is the address of that sheet, and nothing is copied from it.
 *
 * The parameters after [modifier] are optional and let the shell share what it already holds: [onNavigate] for
 * the forms of the right of reply (create an account, open the messages), [requests] for its session of requests
 * to the team; [results], [polls], [statements] and [candidacies] replace what is read from the device (tests,
 * previews), as do [accusations] and [money]; [press] (mentions of the press) and [parliament] (bodies, groups,
 * disciplinary sanctions) are provisional sources, until their types of content exist.
 * [initialTab] opens the sheet on a tab, by its stable identifier (`tableau-de-bord`, `programme`, `votes-publics`,
 * `discours`, `affaires-judiciaires`, `argent-interets`, `parti`, `historique`).
 */
@Composable
fun CandidatePage(
    candidate: ContentAddress,
    dependencies: AppDependencies,
    onCompareWith: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: String? = null,
    onNavigate: (Space) -> Unit = {},
    requests: VoirRequestSession? = null,
    results: CandidateResultsSource? = null,
    polls: PollCatalog? = null,
    statements: StatementCatalog? = null,
    candidacies: CandidacyCatalog? = null,
    press: CandidatePressSource = CandidatePressSource.None,
    accusations: PublicAccusationCatalog? = null,
    money: MoneyCatalog? = null,
    parliament: CandidateParliamentSource = CandidateParliamentSource.None,
) {
    val catalogs = rememberCandidateCatalogs(dependencies, candidate)
    val session = requests ?: rememberVoirRequestSession(dependencies, messaging = null)
    val follow = rememberCandidateFollow(dependencies, candidate)
    val photos = rememberComparatorPhotosState(dependencies)
    val pastVotes = rememberPastVotesState(dependencies)
    Box(modifier.fillMaxSize().background(PpfTheme.palette.surface1).testTag(CandidateTags.PAGE)) {
        if (catalogs == null) {
            Notice(stringResource(Res.string.candidat_loading), onBack)
            return@Box
        }
        val now = remember { currentEpochSeconds() }
        val today = remember(now) { CivilDate.fromEpochSeconds(now) }
        // The official results of the ballots, only the rounds whose polling stations are closed.
        val source = remember(catalogs, results, now) { results ?: ScrutinResultsSource(catalogs.results, now) }
        // The published polls of the device; their catalog hides them all on the eve and the day of a ballot.
        val profile = remember(catalogs, candidate, source, polls, statements, candidacies, press, accusations, money, parliament, today) {
            CandidateProfile.build(
                candidate, catalogs.voir, catalogs.decider, source, today, polls ?: catalogs.polls, now,
                statements ?: catalogs.statements, candidacies ?: catalogs.candidacies, press,
                accusations ?: catalogs.accusations, money ?: catalogs.money, parliament,
            )
        }
        if (profile == null) {
            Notice(stringResource(Res.string.candidat_missing), onBack, Modifier.testTag(CandidateTags.MISSING))
            return@Box
        }
        // The photographs of the comparator are asked for every candidate at once, never for this one alone.
        val sheet = profile.sheet
        LaunchedEffect(photos, sheet?.article?.event?.id) { if (sheet != null) photos.load(sheet) }
        val image = sheet?.let { photos.photos(it)?.get(candidate.identifier) }
        val credits = profile.photo?.let { PortraitCredits(it.author, it.licence, it.source) }
        CandidateSheet(
            profile = profile,
            voir = catalogs.voir,
            portrait = CandidatePortrait(image, credits),
            pastVotes = pastVotes,
            followed = follow.followed,
            onToggleFollow = follow.toggle,
            onCompareWith = onCompareWith,
            onOpenParty = onOpenParty,
            onBack = onBack,
            onNavigate = onNavigate,
            requests = session,
            // A link may open the sheet on one of its tabs; a new link moves an open sheet to the tab it names.
            state = remember(profile.address, initialTab) { CandidateSheetState(tabOf(initialTab)) },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Reading the device

/** The catalogs the sheet is assembled from, read from the copy of the device. */
internal class CandidateCatalogs(
    val voir: VoirCatalog,
    val decider: DeciderCatalog,
    val results: ElectionResultsCatalog,
    val polls: PollCatalog,
    val statements: StatementCatalog,
    val candidacies: CandidacyCatalog,
    val accusations: PublicAccusationCatalog,
    val money: MoneyCatalog,
)

/**
 * Reads « Voir », « Décider », the results, the polls, the statements and the candidacies from the local copy, trusted editorial authors
 * only, as the content library of the shell does. Nothing is asked of the server: which candidate is read never
 * leaves the device (contract, section 1). Null while reading. When the sheet is not there yet (the bundled
 * contents are imported at the first launch), the reading is tried again for a few seconds.
 */
@Composable
internal fun rememberCandidateCatalogs(dependencies: AppDependencies, candidate: ContentAddress): CandidateCatalogs? {
    val state = produceState<CandidateCatalogs?>(null, dependencies, candidate) {
        var catalogs = withContext(Dispatchers.Default) { readCatalogs(dependencies) }
        var tries = 0
        while (catalogs.voir.person(candidate) == null && tries < IMPORT_TRIES) {
            delay(IMPORT_WAIT_MILLIS)
            catalogs = withContext(Dispatchers.Default) { readCatalogs(dependencies) }
            tries++
        }
        value = catalogs
    }
    return state.value
}

private const val IMPORT_TRIES = 10
private const val IMPORT_WAIT_MILLIS = 500L

/** At most this many blocks of each type are read (the limit of the content library). */
private const val BLOCK_LIMIT = 1_000

private fun readCatalogs(dependencies: AppDependencies): CandidateCatalogs {
    val store = dependencies.contentStore
        ?: return CandidateCatalogs(
            VoirCatalog.EMPTY, DeciderCatalog.EMPTY, ElectionResultsCatalog.EMPTY, PollCatalog.EMPTY,
            StatementCatalog.EMPTY, CandidacyCatalog.EMPTY, PublicAccusationCatalog.EMPTY, MoneyCatalog.EMPTY,
        )
    val trust = dependencies.editorialTrust
    fun blocks(types: List<ArticleType>): List<Article> =
        types.flatMap { type -> store.byTag(listOf(Article.KIND), Article.TAG_TYPE, type.tagValue, limit = BLOCK_LIMIT) }
            .filter { trust.isTrusted(it.pubkey) }
            .mapNotNull(Article::from)
    return CandidateCatalogs(
        voir = VoirCatalog.from(blocks(VoirCatalog.TYPES)),
        decider = DeciderCatalog.from(blocks(DeciderCatalog.TYPES)),
        results = ElectionResultsCatalog.from(blocks(ElectionResultsCatalog.TYPES)),
        polls = PollCatalog.from(blocks(PollCatalog.TYPES)),
        statements = StatementCatalog.from(blocks(StatementCatalog.TYPES)),
        candidacies = CandidacyCatalog.from(blocks(CandidacyCatalog.TYPES)),
        accusations = PublicAccusationCatalog.from(blocks(PublicAccusationCatalog.TYPES)),
        money = MoneyCatalog.from(blocks(MoneyCatalog.TYPES)),
    )
}

/** « Suivre »: kept on the device only, in the same list as the follows of « Voir ». */
internal class CandidateFollow(val followed: Boolean, val toggle: () -> Unit)

@Composable
internal fun rememberCandidateFollow(dependencies: AppDependencies, candidate: ContentAddress): CandidateFollow {
    val store = dependencies.contentFollowStore
    val scope = rememberCoroutineScope()
    var followed by remember(candidate) { mutableStateOf(false) }
    val loaded = produceState(false, store, candidate) {
        if (store != null) followed = withContext(Dispatchers.Default) { candidate in store.all() }
        value = true
    }
    return CandidateFollow(followed) {
        if (!loaded.value) return@CandidateFollow
        val now = !followed
        followed = now
        if (store != null) scope.launch { withContext(Dispatchers.Default) { if (now) store.follow(candidate) else store.unfollow(candidate) } }
    }
}

// ---------------------------------------------------------------------------------------------
// The sheet

/** What is open above the sheet: one of the existing forms of « Voir ». */
private enum class CandidateRequest { REPLY, REPORT }

/**
 * The sheet itself, from an assembled [profile]: the name and the tabs stay in sight, the content of the tab (or
 * of the page of detail opened from a widget) scrolls under them. The forms of the right of reply and of the
 * report of an error are the existing screens of « Voir », opened above the sheet; the way back closes a form,
 * then a page of detail, before leaving the sheet.
 */
@Composable
internal fun CandidateSheet(
    profile: CandidateProfile,
    voir: VoirCatalog,
    portrait: CandidatePortrait,
    pastVotes: PastVotesState,
    followed: Boolean,
    onToggleFollow: () -> Unit,
    onCompareWith: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onBack: () -> Unit,
    onNavigate: (Space) -> Unit,
    requests: VoirRequestSession,
    modifier: Modifier = Modifier,
    state: CandidateSheetState = remember(profile.address) { CandidateSheetState() },
) {
    var request by remember(profile.address) { mutableStateOf<CandidateRequest?>(null) }
    val item = VoirItem.OfPerson(profile.person)
    val actions = CandidateActions(
        compare = { onCompareWith(profile.address) },
        openParty = onOpenParty,
        followed = followed,
        toggleFollow = onToggleFollow,
        // The forms open their own draft (the existing screens of « Voir »).
        reply = { request = CandidateRequest.REPLY },
        report = { request = CandidateRequest.REPORT },
    )
    val back: () -> Unit = {
        when {
            request != null -> request = null
            state.detail != null -> state.closeDetail()
            else -> onBack()
        }
    }
    // The system's back (Android button or gesture, Escape) closes an open form or page of detail before leaving the sheet.
    SystemBack(enabled = request != null || state.detail != null, onBack = back)

    // The history of the assemblies is opened when the votes are looked at: the index first, then the candidate's party.
    if (state.tab == CandidateTab.PUBLIC_VOTES) {
        val sheet = profile.sheet
        LaunchedEffect(pastVotes) { pastVotes.start() }
        LaunchedEffect(pastVotes.status, sheet?.article?.event?.id, profile.address) { if (sheet != null) pastVotes.read(sheet, profile.address) }
    }

    BoxWithConstraints(modifier.fillMaxSize()) {
        val width = WindowWidthClass.fromWidthDp(maxWidth.value)
        val padding = if (width == WindowWidthClass.COMPACT) 16.dp else 24.dp
        Column(Modifier.fillMaxSize()) {
            SheetHeader(profile, padding, back)
            val open = request
            if (open != null) {
                val callbacks = RequestCallbacks(
                    createAccount = { onNavigate(Space.MON_ESPACE) },
                    openMessages = {
                        requests.openTeamConversation()
                        onNavigate(Space.MESSAGES)
                    },
                    back = { request = null },
                )
                HorizontalDivider(color = PpfTheme.palette.border)
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding)) {
                    Column(Modifier.widthIn(max = READABLE)) {
                        when (open) {
                            CandidateRequest.REPLY -> ReplyFormPage(item, voir, requests, callbacks)
                            CandidateRequest.REPORT -> ErrorReportPage(item, requests, callbacks)
                        }
                    }
                }
                return@Column
            }
            val tabs = CandidateTab.entries
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = padding)) {
                PpfTabs(
                    labels = tabs.map { stringResource(it.label) },
                    selected = state.tab.ordinal,
                    onSelect = { state.show(tabs[it]) },
                    tagFor = CandidateTags::tab,
                )
            }
            HorizontalDivider(color = PpfTheme.palette.border)
            // Each choice of filters of the timeline remembers its own open years.
            val years = rememberTimelineYearsState(profile.address, state.selection)
            val wide = width != WindowWidthClass.COMPACT
            Crossfade(state.tab to state.detail, Modifier.fillMaxSize()) { (tab, detail) ->
                // The dashboard and the two cards of « Parti » take the room of their columns; the tabs made of
                // text keep a comfortable width.
                val roomy = detail == null && (tab == CandidateTab.DASHBOARD || (tab == CandidateTab.PARTY && wide))
                val listMax = (if (roomy) DASHBOARD_MAX else READABLE) + padding * 2
                LazyColumn(
                    modifier = Modifier.fillMaxHeight().widthIn(max = listMax).fillMaxWidth().testTag(CandidateTags.LIST),
                    contentPadding = PaddingValues(padding),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    when {
                        detail != null -> detailPage(detail, profile, state)
                        tab == CandidateTab.DASHBOARD -> item(key = "dashboard") {
                            CandidateDashboard(profile, state, actions, portrait, widgetColumns(width))
                        }
                        tab == CandidateTab.PROGRAMME -> programmeTab(profile, state)
                        tab == CandidateTab.PUBLIC_VOTES -> votesTab(profile, state, pastVotes)
                        tab == CandidateTab.SPEECH -> speechTab(profile, state, wide)
                        tab == CandidateTab.JUSTICE -> justiceTab(profile, state)
                        tab == CandidateTab.MONEY -> moneyTab(profile)
                        tab == CandidateTab.PARTY -> partyTab(profile, voir, wide, onOpenParty)
                        else -> historyTab(profile, state, years, onOpenParty)
                    }
                    item(key = "foot") { SheetFoot(profile, actions) }
                }
            }
        }
    }
}

private val READABLE: Dp = 760.dp
private val DASHBOARD_MAX: Dp = 1100.dp

/** The way back and the name, in sight on every tab. */
@Composable
private fun SheetHeader(profile: CandidateProfile, padding: Dp, onBack: () -> Unit) {
    val palette = PpfTheme.palette
    Row(Modifier.fillMaxWidth().padding(horizontal = padding - 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.candidat_back), onClick = onBack, modifier = Modifier.testTag(CandidateTags.BACK), tint = palette.ink)
        Spacer(Modifier.width(4.dp))
        Text(profile.name.withoutExample(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
        if (profile.name.isExample()) {
            Spacer(Modifier.width(8.dp))
            ExampleBadge()
        }
    }
}

/** The page before the sheet is there, or when it cannot be: the way back and one sentence. */
@Composable
private fun Notice(text: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxSize().padding(8.dp)) {
        PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.candidat_back), onClick = onBack, modifier = Modifier.testTag(CandidateTags.BACK), tint = palette.ink)
        Text(text, style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, modifier = Modifier.padding(8.dp))
    }
}
