package org.politisationpopulairefrancaise.ui.elections.comparateur

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.CandidateVotes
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
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_compare
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_compare_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_continue
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_continue_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_loading
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_none
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_none_detail
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_pane_hint
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_step
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_step_result
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_step_what
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_step_who
import org.politisationpopulairefrancaise.ui.resources.elections_cmp_title
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * The comparator of « Élections », the home of the rubric (docs/integration/elections.md, section 3): the person
 * picks two candidates at least, then what to compare, from the widest to the most precise, and reads the result
 * one family at a time. Identical treatment (cahier des charges, 9.2; code électoral, article L. 52-8): the same
 * cards in alphabetical order, nothing ticked in advance, the same criteria for everyone, no score, no ranking.
 *
 * On a phone, three steps of three blocks at most; on a tablet, the choice on the left and the result on the
 * right; on a computer, the result is a table whose header and first column stay in place.
 *
 * The selection lives in [state], in memory only: keep one instance in the caller so that « Reprendre ma
 * comparaison » works after a visit elsewhere. [preselected] ticks candidates on arrival (« Comparer avec… »).
 * Every party named is a link to its sheet ([onOpenParty]). A cell of « Paroles et actes » or of « Justice et
 * probité » opens the sheet of the candidate on its tab ([onOpenCandidateTab], identifiers of [CandidateTabs]).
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
) {
    val loader = rememberElectionsComparatorLoader(dependencies)
    ElectionsComparatorContent(loader.contents, state, preselected, onOpenCandidate, onOpenParty, modifier, loader = loader, onOpenCandidateTab = onOpenCandidateTab)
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
) {
    val palette = PpfTheme.palette
    LaunchedEffect(preselected) { state.preselect(preselected) }
    // The page on the lightest surface, the information cards tinted on it (ComparatorCard): they stand out.
    BoxWithConstraints(modifier.fillMaxSize().background(palette.surface2).testTag(ElectionsComparatorTags.PAGE)) {
        if (contents == null) {
            Message(stringResource(Res.string.elections_cmp_loading), null)
            return@BoxWithConstraints
        }
        val nowSeconds = remember { now() }
        val today = CivilDate.fromEpochSeconds(nowSeconds)
        val sheets = remember(contents) { ComparisonScrutins.ordered(contents.decider.comparators, today) }
        val sheet = sheets.firstOrNull { it.address == state.scrutin } ?: ComparisonScrutins.default(sheets, today)
        if (sheet == null) {
            Message(stringResource(Res.string.elections_cmp_none), stringResource(Res.string.elections_cmp_none_detail))
            return@BoxWithConstraints
        }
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
        val actions = ResultActions(sources, onOpenCandidate, onOpenParty, onOpenCandidateTab, readingHistory = loader != null && wantsPartyVotes && !loader.partyVotesReady(sheet, selection.candidates))
        val layout = when {
            maxWidth < 600.dp -> ComparatorLayout.PHONE
            maxWidth < 960.dp -> ComparatorLayout.TABLET
            else -> ComparatorLayout.DESKTOP
        }
        if (layout == ComparatorLayout.PHONE) {
            PhoneSteps(sources, sheets, state, comparison, actions)
        } else {
            TwoPanes(sources, sheets, state, comparison, actions, table = layout == ComparatorLayout.DESKTOP)
        }
    }
}

@Composable
private fun Message(title: String, detail: String?) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        if (detail != null) {
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
        }
    }
}

/** Phone: one step at a time, its one main action in a bar that stays at the bottom. */
@Composable
private fun PhoneSteps(
    sources: ComparisonSources,
    sheets: List<org.politisationpopulairefrancaise.core.decider.ComparatorSheet>,
    state: ElectionsComparatorState,
    comparison: Comparison?,
    actions: ResultActions,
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
                item("title") {
                    PageHeader(stringResource(Res.string.elections_cmp_title))
                    Spacer(Modifier.height(12.dp))
                    StepLabel(1, stringResource(Res.string.elections_cmp_step_who))
                }
                whoItems(sources, sheets, state, actions.onOpenParty)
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
                item("candidates") {
                    StepLabel(2, stringResource(Res.string.elections_cmp_step_what))
                    Spacer(Modifier.height(8.dp))
                    ChosenCandidates(sources, state, onModify = { state.step = ComparatorStep.WHO })
                    Spacer(Modifier.height(16.dp))
                }
                whatItems(sources, state)
            }
            BottomBar(
                text = stringResource(Res.string.elections_cmp_compare),
                enabled = state.selection.canCompare,
                hint = stringResource(Res.string.elections_cmp_compare_hint),
                tag = ElectionsComparatorTags.COMPARE,
                onClick = { state.compare() },
            )
        }
        ComparatorStep.RESULT -> ComparisonResult(
            comparison = comparison!!,
            state = state,
            actions = actions,
            table = false,
            contentPadding = padding,
            modifier = Modifier.fillMaxSize().testTag(ElectionsComparatorTags.STEP_RESULT),
            header = {
                StepLabel(3, stringResource(Res.string.elections_cmp_step_result))
                Spacer(Modifier.height(8.dp))
                ChosenCandidates(sources, state, onModify = { state.step = ComparatorStep.WHO }, onModifyCriteria = { state.step = ComparatorStep.WHAT })
            },
        )
    }
}

/** Tablet and computer: the choice on the left, the result on the right, kept up to date as boxes are ticked. */
@Composable
private fun TwoPanes(
    sources: ComparisonSources,
    sheets: List<org.politisationpopulairefrancaise.core.decider.ComparatorSheet>,
    state: ElectionsComparatorState,
    comparison: Comparison?,
    actions: ResultActions,
    table: Boolean,
) {
    val palette = PpfTheme.palette
    Row(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.width(if (table) 360.dp else 320.dp).fillMaxHeight().testTag(ElectionsComparatorTags.STEP_WHO), contentPadding = PaddingValues(24.dp)) {
            item("title") {
                PageHeader(stringResource(Res.string.elections_cmp_title))
                Spacer(Modifier.height(16.dp))
                Text(stringResource(Res.string.elections_cmp_step_who), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            }
            whoItems(sources, sheets, state, actions.onOpenParty)
            item("what-gap") { Spacer(Modifier.height(24.dp)) }
            whatItems(sources, state)
        }
        Box(Modifier.width(1.dp).fillMaxHeight().background(palette.border))
        if (comparison == null || comparison.families.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxHeight().padding(24.dp).testTag(ElectionsComparatorTags.PANE_HINT), contentAlignment = Alignment.Center) {
                Text(stringResource(Res.string.elections_cmp_pane_hint), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
            }
        } else {
            ComparisonResult(
                comparison = comparison,
                state = state,
                actions = actions,
                table = table,
                contentPadding = PaddingValues(24.dp),
                modifier = Modifier.weight(1f).fillMaxHeight().testTag(ElectionsComparatorTags.STEP_RESULT),
                header = null,
            )
        }
    }
}

/** « Étape 2 sur 3 » and the name of the step, as the heading of the screen. */
@Composable
internal fun StepLabel(number: Int, name: String) {
    Column {
        Text(stringResource(Res.string.elections_cmp_step, number), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkMuted)
        Text(name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    }
}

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
