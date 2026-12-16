package org.politisationpopulairefrancaise.ui.elections.comparateur

import org.politisationpopulairefrancaise.ui.components.readingWidth
import org.politisationpopulairefrancaise.ui.voir.withoutExample
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.elections.actes.ActsCandidate
import org.politisationpopulairefrancaise.ui.elections.actes.ActsTags
import org.politisationpopulairefrancaise.ui.elections.actes.MeasuresResult
import org.politisationpopulairefrancaise.ui.elections.actes.rememberActsCatalog
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.CandidateVotes
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.elections.comparateur.CatalogElectionResults
import org.politisationpopulairefrancaise.core.elections.comparateur.CatalogJustice
import org.politisationpopulairefrancaise.core.elections.comparateur.MoneyFormats
import org.politisationpopulairefrancaise.core.elections.comparateur.CatalogPollTrend
import org.politisationpopulairefrancaise.core.elections.comparateur.CatalogPublishedPolls
import org.politisationpopulairefrancaise.core.elections.comparateur.Comparison
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonAssembler
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonScrutins
import org.politisationpopulairefrancaise.core.elections.comparateur.ComparisonSources
import org.politisationpopulairefrancaise.core.elections.comparateur.CriteriaTree
import org.politisationpopulairefrancaise.core.elections.scrutins.PollFreeze
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.decider.ComparatorPhotosState
import org.politisationpopulairefrancaise.ui.decider.rememberComparatorPhotosState
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.acts_by_measure
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_compare
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_compare_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_continue
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_continue_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_failed
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_failed_detail
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_loading
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_missing
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_missing_detail
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_missing_next
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_none_detail
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_pane_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_result_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_retry
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_step
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_tab_candidates
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_tab_criteria
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_to_criteria
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_what_title
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_who_title
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * The comparator of « Élections », the home of the rubric (docs/integration/elections.md, section 3): the person
 * picks two candidates at least, then what to compare, from the widest to the most precise, and reads the result
 * one family at a time. Identical treatment (cahier des charges, 9.2; code électoral, article L. 52-8): the same
 * cards in alphabetical order, nothing ticked in advance, the same criteria for everyone, no score, no ranking.
 *
 * On a phone, three steps of three blocks at most (also on a phone held sideways, the content not too wide); on a
 * tablet, the choice on the left (two tabs: the candidates, the criteria) and the result on the right; on a
 * computer, the result is a table whose header and first column stay in place.
 *
 * The selection lives in [state], in memory only: keep one instance in the caller so that « Reprendre ma
 * comparaison » works after a visit elsewhere. Another page opens the comparator through [state]
 * ([ElectionsComparatorState.startFrom], [ElectionsComparatorState.startWith]); [preselected] is still accepted
 * (ticks candidates on arrival) but the host no longer uses it. Every party named is a link to its sheet
 * ([onOpenParty]). A cell of « Paroles et actes » or of « Justice et probité » opens the sheet of the candidate on
 * its tab ([onOpenCandidateTab], identifiers of [CandidateTabs]).
 */
@Composable
fun ElectionsComparatorPage(
    dependencies: AppDependencies,
    preselected: List<ContentAddress> = emptyList(),
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onOpenCandidateTab: (ContentAddress, String) -> Unit = { candidate, _ -> onOpenCandidate(candidate) },
    modifier: Modifier = Modifier,
    state: ElectionsComparatorState = rememberElectionsComparatorState(),
    /** Opens « tous les actes » of a candidate on a measure (D-246). */
    onOpenActs: (candidate: ContentAddress, name: String, measure: String) -> Unit = { _, _, _ -> },
    /** The acts measure by measure; read from the device when not given. */
    acts: ActsCatalog? = rememberActsCatalog(),
) {
    val loader = rememberElectionsComparatorLoader(dependencies)
    // The photos are asked for every candidate of a ballot at once, never for one alone.
    val photos = rememberComparatorPhotosState(dependencies)
    ElectionsComparatorContent(loader.contents, state, preselected, onOpenCandidate, onOpenParty, modifier, loader = loader, onOpenCandidateTab = onOpenCandidateTab, photos = photos, acts = acts, onOpenActs = onOpenActs)
}

/** The stable identifiers of the tabs of the candidate sheet (contract, section 10.5). */
object CandidateTabs {
    const val DASHBOARD = "tableau-de-bord"
    const val PROGRAMME = "programme"
    const val PUBLIC_VOTES = "votes-publics"
    const val SPEECHES = "discours"
    const val JUDICIAL_CASES = "affaires-judiciaires"
    const val PARTY = "parti"
    const val HISTORY = "historique"
}

/** How the comparator is laid out for the width it has. */
internal enum class ComparatorLayout { PHONE, TABLET, DESKTOP }

/** What the cells need to open their detail. */
internal class ResultActions(
    val sources: ComparisonSources,
    val onOpenCandidate: (ContentAddress) -> Unit,
    val onOpenParty: (ContentAddress) -> Unit,
    val onOpenCandidateTab: (ContentAddress, String) -> Unit,
    /** The votes of the parties are being read from the device: said instead of « not on this device ». */
    val readingHistory: Boolean,
    /** The acts measure by measure of this ballot (D-246); null when the device has none: the criteria alone. */
    val acts: ActsCatalog? = null,
    val onOpenActs: (candidate: ContentAddress, name: String, measure: String) -> Unit = { _, _, _ -> },
)

/** The page itself, from contents already read: what the tests and the previews drive. */
@Composable
internal fun ElectionsComparatorContent(
    contents: ComparatorContents?,
    state: ElectionsComparatorState,
    preselected: List<ContentAddress>,
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    modifier: Modifier = Modifier,
    loader: ElectionsComparatorLoader? = null,
    /** The votes of the parties when no [loader] reads them (tests). */
    partyVotes: Map<ContentAddress, CandidateVotes>? = null,
    now: () -> Long = ::currentEpochSeconds,
    onOpenCandidateTab: (ContentAddress, String) -> Unit = { candidate, _ -> onOpenCandidate(candidate) },
    /** The photos of the candidates, asked for a whole ballot at once; null: the same silhouette for everyone (tests). */
    photos: ComparatorPhotosState? = null,
    /** The acts measure by measure (D-246); null: the result shows the criteria alone, as before. */
    acts: ActsCatalog? = null,
    onOpenActs: (candidate: ContentAddress, name: String, measure: String) -> Unit = { _, _, _ -> },
) {
    val palette = PpfTheme.palette
    LaunchedEffect(preselected) { state.preselect(preselected) }
    DisposableEffect(state) { onDispose { state.leave() } }
    // The page colour; the information cards (InfoCard) are tinted and ruled on it, in light and in dark.
    BoxWithConstraints(modifier.fillMaxSize().background(palette.surface1).testTag(ElectionsComparatorTags.PAGE)) {
        if (contents == null) {
            if (loader != null && loader.failed) {
                Message(
                    title = stringResource(Res.string.elections_cmp_failed),
                    detail = stringResource(Res.string.elections_cmp_failed_detail),
                    modifier = Modifier.testTag(ElectionsComparatorTags.FAILED),
                    action = {
                        PpfSecondaryButton(onClick = { loader.retry() }, text = stringResource(Res.string.elections_cmp_retry), modifier = Modifier.testTag(ElectionsComparatorTags.RETRY))
                    },
                )
            } else {
                Message(stringResource(Res.string.elections_cmp_loading), null, loading = true)
            }
            return@BoxWithConstraints
        }
        val nowSeconds = remember { now() }
        val today = CivilDate.fromEpochSeconds(nowSeconds)
        val sheets = remember(contents) { ComparisonScrutins.ordered(contents.decider.comparators, today) }
        val next = ComparisonScrutins.default(sheets, today)
        // What another page asked (a ballot, a candidate's sheet): applied before the page shows any ballot.
        val request = state.request
        if (request != null) {
            LaunchedEffect(request, sheets) { state.applyRequest(request, sheets, next) }
            Message(stringResource(Res.string.elections_cmp_loading), null, loading = true)
            return@BoxWithConstraints
        }
        // The ballot asked has no comparison yet: said as such, never another ballot in its place.
        if (state.missingElection != null) {
            Message(
                title = stringResource(Res.string.elections_cmp_missing),
                detail = stringResource(Res.string.elections_cmp_missing_detail),
                modifier = Modifier.testTag(ElectionsComparatorTags.MISSING),
                action = {
                    if (next != null) {
                        PpfSecondaryButton(onClick = { state.startFrom(null) }, text = stringResource(Res.string.elections_cmp_missing_next), modifier = Modifier.testTag(ElectionsComparatorTags.MISSING_NEXT))
                    }
                },
            )
            return@BoxWithConstraints
        }
        val sheet = sheets.firstOrNull { it.address == state.scrutin } ?: next
        if (sheet == null) {
            Message(stringResource(Res.string.elections_cmp_none), stringResource(Res.string.elections_cmp_none_detail))
            return@BoxWithConstraints
        }
        // The photos of every candidate of the ballot, asked together; all or none (the same rule for everyone).
        LaunchedEffect(photos, sheet.article.event.id) { photos?.load(sheet) }
        val images = photos?.photos(sheet)
        val selection = state.selection
        val wantsPartyVotes = CriteriaTree.PARTY_VOTES in selection.criteria
        if (loader != null && wantsPartyVotes) {
            LaunchedEffect(sheet.article.event.id, selection.candidates, loader.historyOnDevice) { loader.readPartyVotes(sheet, selection.candidates) }
        }
        val votes = partyVotes ?: loader?.partyVotes(sheet, selection.candidates)
        val results = remember(contents, nowSeconds) { CatalogElectionResults(contents.results, nowSeconds) }
        // Every round known on the device hides the polls, the day before and the day of the vote.
        val rounds = remember(contents) { PollFreeze.roundsOf(contents.decider) }
        val polls = remember(contents, sheet, nowSeconds) { CatalogPublishedPolls(contents.polls, sheet.election.id, nowSeconds, rounds) }
        val trend = remember(contents, sheet, nowSeconds) { CatalogPollTrend(contents.polls, sheet.election.id, nowSeconds, rounds) }
        val sources = remember(contents, sheet, votes, nowSeconds) {
            ComparisonSources(
                sheet, contents.decider, contents.voir, nowSeconds, results, contents.parliament, votes, polls,
                statements = contents.statements,
                justice = CatalogJustice(contents.accusations),
                trend = trend,
                pending = MoneyFormats(contents.money, contents.voir),
            )
        }
        val comparison = remember(sources, selection) { ComparisonAssembler.assemble(sources, selection) }
        val actions = ResultActions(sources, onOpenCandidate, onOpenParty, onOpenCandidateTab, readingHistory = loader != null && wantsPartyVotes && !loader.partyVotesReady(sheet, selection.candidates),
            // The acts of another election are never shown under this one.
            acts = acts?.takeIf { it.measures.isNotEmpty() && (it.election == null || it.election == sheet.election.id) },
            onOpenActs = onOpenActs,)
        val layout = when {
            maxWidth < 600.dp -> ComparatorLayout.PHONE
            // A phone held sideways (about 900 x 400 dp): too low for two panes; the steps of the phone instead.
            maxHeight < LOW_HEIGHT -> ComparatorLayout.PHONE
            maxWidth < 960.dp -> ComparatorLayout.TABLET
            else -> ComparatorLayout.DESKTOP
        }
        if (layout == ComparatorLayout.PHONE) {
            // Never wider than a line can be read, centred on a wide and low screen.
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = PHONE_MAX_WIDTH).fillMaxSize()) {
                    PhoneSteps(sources, sheets, state, comparison, actions, images)
                }
            }
        } else {
            // A small tablet keeps most of its width for the result; a computer has room for its table.
            val left = if (layout == ComparatorLayout.DESKTOP) DESKTOP_CHOICE_WIDTH else (maxWidth * 0.4f).coerceIn(280.dp, 360.dp)
            TwoPanes(sources, sheets, state, comparison, actions, images, table = layout == ComparatorLayout.DESKTOP, choiceWidth = left)
        }
    }
}

/** A short message in the middle of the page: what happens, why, and the one thing to do about it. */
@Composable
private fun Message(
    title: String,
    detail: String?,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        if (loading) {
            CircularProgressIndicator(color = palette.brand)
            Spacer(Modifier.height(16.dp))
        }
        Text(title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.semantics { heading() })
        if (detail != null) {
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, textAlign = TextAlign.Center)
        }
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}

/** Phone: one step at a time, its one main action in a bar that stays at the bottom. */
@Composable
private fun PhoneSteps(
    sources: ComparisonSources,
    sheets: List<ComparatorSheet>,
    state: ElectionsComparatorState,
    comparison: Comparison?,
    actions: ResultActions,
    images: Map<String, ImageBitmap>?,
) {
    // A result needs a comparison: a selection that lost a candidate falls back on the first step.
    val step = if (state.step == ComparatorStep.RESULT && (comparison == null || comparison.families.isEmpty())) ComparatorStep.WHO else state.step
    SystemBack(enabled = step != ComparatorStep.WHO) {
        state.step = if (step == ComparatorStep.RESULT) ComparatorStep.WHAT else ComparatorStep.WHO
    }
    val padding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    when (step) {
        ComparatorStep.WHO -> Column(Modifier.fillMaxSize().testTag(ElectionsComparatorTags.STEP_WHO)) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = padding) {
                // The same head as the two other steps; the rule of neutrality right under its question.
                item("title") {
                    StepLabel(1, stringResource(Res.string.elections_cmp_who_title))
                    Spacer(Modifier.height(8.dp))
                }
                whoItems(sources, sheets, state, actions.onOpenParty, images)
            }
            val count = state.selection.candidates.size
            BottomBar(
                text = stringResource(Res.string.elections_cmp_continue, count),
                enabled = state.selection.hasEnoughCandidates,
                hint = stringResource(Res.string.elections_cmp_continue_hint),
                tag = ElectionsComparatorTags.CONTINUE,
                onClick = { state.step = ComparatorStep.WHAT },
            )
        }
        ComparatorStep.WHAT -> Column(Modifier.fillMaxSize().testTag(ElectionsComparatorTags.STEP_WHAT)) {
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = padding) {
                // The question of the step is its only title; the candidates chosen in a compact band under it.
                item("candidates") {
                    StepLabel(2, stringResource(Res.string.elections_cmp_what_title))
                    Spacer(Modifier.height(8.dp))
                    ChosenCandidates(sources, state, onModify = { state.step = ComparatorStep.WHO })
                    Spacer(Modifier.height(8.dp))
                }
                whatItems(sources, state, title = false)
            }
            BottomBar(
                text = stringResource(Res.string.elections_cmp_compare),
                enabled = state.selection.canCompare,
                hint = stringResource(Res.string.elections_cmp_compare_hint),
                tag = ElectionsComparatorTags.COMPARE,
                onClick = { state.compare() },
            )
        }
        ComparatorStep.RESULT -> {
            val head: @Composable () -> Unit = {
                StepLabel(3, stringResource(Res.string.elections_cmp_result_title))
                Spacer(Modifier.height(8.dp))
                ChosenCandidates(sources, state, onModify = { state.step = ComparatorStep.WHO }, onModifyCriteria = { state.step = ComparatorStep.WHAT })
            }
            val acts = actions.acts
            if (acts != null && !state.allCriteria) {
                // The result, one measure at a time: every act of each candidate, their contradictions (D-246).
                MeasuresByCandidate(acts, sources, state, actions, Modifier.fillMaxSize().testTag(ElectionsComparatorTags.STEP_RESULT), head)
            } else {
                ComparisonResult(
                    comparison = comparison!!,
                    state = state,
                    actions = actions,
                    table = false,
                    contentPadding = padding,
                    modifier = Modifier.fillMaxSize().testTag(ElectionsComparatorTags.STEP_RESULT),
                    compact = true,
                    faceFits = true,
                    header = {
                        head()
                        if (acts != null) ByMeasureLink(state)
                    },
                )
            }
        }
    }
}

/**
 * Tablet and computer: the choice on the left, the result on the right, kept up to date as boxes are ticked. The
 * choice has two tabs, the candidates and the criteria, so that the criteria are found at once, never under the
 * whole list of the candidates.
 */
@Composable
private fun TwoPanes(
    sources: ComparisonSources,
    sheets: List<ComparatorSheet>,
    state: ElectionsComparatorState,
    comparison: Comparison?,
    actions: ResultActions,
    images: Map<String, ImageBitmap>?,
    table: Boolean,
    choiceWidth: Dp,
) {
    val palette = PpfTheme.palette
    var tab by remember { mutableStateOf(0) }
    Row(Modifier.fillMaxSize()) {
        // The title and the two tabs stay above the list: switching to the criteria never needs a scroll back up.
        Column(Modifier.width(choiceWidth).fillMaxHeight()) {
        Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 24.dp)) {
            PageHeader(stringResource(Res.string.elections_cmp_title))
            Spacer(Modifier.height(8.dp))
            PpfTabs(
                labels = listOf(
                    stringResource(Res.string.elections_cmp_tab_candidates, state.selection.candidates.size),
                    stringResource(Res.string.elections_cmp_tab_criteria, state.selection.criteria.size),
                ),
                selected = tab,
                onSelect = { tab = it },
                tagFor = { ElectionsComparatorTags.paneTab(it) },
            )
            HorizontalDivider(color = palette.border)
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f).testTag(ElectionsComparatorTags.STEP_WHO), contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp)) {
            if (tab == 0) {
                whoItems(sources, sheets, state, actions.onOpenParty, images)
                if (state.selection.hasEnoughCandidates) {
                    item("to-criteria") {
                        PpfSecondaryButton(
                            onClick = { tab = 1 },
                            text = stringResource(Res.string.elections_cmp_to_criteria),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(ElectionsComparatorTags.TO_CRITERIA),
                        )
                    }
                }
            } else {
                whatItems(sources, state, title = true)
            }
        }
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(palette.border))
        if (comparison == null || comparison.families.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxHeight().padding(24.dp).testTag(ElectionsComparatorTags.PANE_HINT), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.elections_cmp_pane_hint), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, textAlign = TextAlign.Center)
            }
        } else {
            val acts = actions.acts
            if (acts != null && !state.allCriteria) {
                Box(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
                    MeasuresByCandidate(acts, sources, state, actions, Modifier.readingWidth().fillMaxSize().testTag(ElectionsComparatorTags.STEP_RESULT), header = null)
                }
            } else BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                // Face to face needs two readable columns (about 140 dp each) beside the margins: not in a narrow pane.
                ComparisonResult(
                    comparison = comparison,
                    state = state,
                    actions = actions,
                    table = table,
                    contentPadding = PaddingValues(24.dp),
                    modifier = Modifier.fillMaxSize().testTag(ElectionsComparatorTags.STEP_RESULT),
                    compact = false,
                    faceFits = maxWidth >= FACE_MIN_PANE,
                    header = if (acts != null) { { ByMeasureLink(state) } } else null,
                )
            }
        }
    }
}

/** The result measure by measure for the candidates chosen, in the alphabetical order of the comparator. */
@Composable
private fun MeasuresByCandidate(
    acts: ActsCatalog,
    sources: ComparisonSources,
    state: ElectionsComparatorState,
    actions: ResultActions,
    modifier: Modifier,
    header: (@Composable () -> Unit)?,
) {
    val chosen = sources.candidates.filter { it.address in state.selection.candidates }
    MeasuresResult(
        catalog = acts,
        candidates = chosen.map { ActsCandidate(it.address.identifier, it.name.withoutExample()) },
        measureId = state.measure,
        onMeasure = { state.measure = it },
        onOpenActs = { candidate, measure -> chosen.firstOrNull { it.address.identifier == candidate }?.let { actions.onOpenActs(it.address, it.name.withoutExample(), measure) } },
        modifier = modifier,
        onAllCriteria = { state.allCriteria = true },
        header = header,
    )
}

/** From the table of every criterion back to the acts measure by measure. */
@Composable
private fun ByMeasureLink(state: ElectionsComparatorState) {
    PpfTextLink(stringResource(Res.string.acts_by_measure), { state.allCriteria = false }, Modifier.testTag(ActsTags.BY_MEASURE))
}

/**
 * The same head on the three steps of the phone: a thin bar of three segments, the steps done and the current one
 * in the brand colour (screen readers hear « Étape n sur 3 »), then the question of the step as the heading of the
 * screen: « Qui voulez-vous comparer ? », « Que voulez-vous comparer ? », « Votre comparaison ».
 */
@Composable
internal fun StepLabel(number: Int, title: String) {
    val palette = PpfTheme.palette
    val progress = stringResource(Res.string.elections_cmp_step, number)
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().semantics { contentDescription = progress },
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            repeat(STEPS) { index ->
                Box(Modifier.weight(1f).height(4.dp).background(if (index < number) palette.brand else palette.borderStrong, CircleShape))
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = palette.ink, modifier = Modifier.semantics { heading() })
    }
}

/** Who, what, the result. */
private const val STEPS: Int = 3

/** The one main action of a step, always within reach of the thumb; why it is off is said in words above it. */
@Composable
private fun BottomBar(text: String, enabled: Boolean, hint: String, tag: String, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    Surface(color = palette.surface2, contentColor = palette.ink, modifier = Modifier.fillMaxWidth()) {
        Column {
            HorizontalDivider(color = palette.border)
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (!enabled) {
                    Text(hint, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    Spacer(Modifier.height(8.dp))
                }
                PpfPrimaryButton(onClick = onClick, text = text, enabled = enabled, modifier = Modifier.fillMaxWidth().testTag(tag))
            }
        }
    }
}

/** Below this height, two panes leave no room to read: a phone held sideways. */
private val LOW_HEIGHT: Dp = 480.dp

/** The widest the steps of the phone are drawn, centred on a wide and low screen. */
private val PHONE_MAX_WIDTH: Dp = 600.dp

/** The column of the choice on a computer: the rest is the table, room for five candidates. */
private val DESKTOP_CHOICE_WIDTH: Dp = 320.dp

/** The narrowest pane of the result where two columns face to face stay readable. */
private val FACE_MIN_PANE: Dp = 380.dp
