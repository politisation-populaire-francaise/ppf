package org.politisationpopulairefrancaise.ui.elections.reel

import org.politisationpopulairefrancaise.ui.components.readingWidth
import org.politisationpopulairefrancaise.ui.components.pageWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.reel.CandidacyStatus
import org.politisationpopulairefrancaise.core.decider.reel.ConstitutionStatus
import org.politisationpopulairefrancaise.core.decider.reel.DeciderData
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataStore
import org.politisationpopulairefrancaise.core.decider.reel.DeciderDataSync
import org.politisationpopulairefrancaise.core.decider.reel.DeciderSheets
import org.politisationpopulairefrancaise.core.decider.reel.InMemoryDeciderDataStorage
import org.politisationpopulairefrancaise.core.decider.reel.JusticeCase
import org.politisationpopulairefrancaise.core.decider.reel.PartySheet
import org.politisationpopulairefrancaise.core.decider.reel.PersonSheet
import org.politisationpopulairefrancaise.core.decider.reel.SourceRef
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.PpfBackHeader
import org.politisationpopulairefrancaise.ui.components.PpfCheckRow
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.core.decider.reel.ProgrammeComparator
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.components.PpfTextTab
import org.politisationpopulairefrancaise.ui.components.PpfTextTabs
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.elections.actes.ActsCandidate
import org.politisationpopulairefrancaise.ui.elections.actes.ActsPage
import org.politisationpopulairefrancaise.ui.elections.actes.MeasuresResult
import org.politisationpopulairefrancaise.ui.elections.actes.verdictLabel
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl

/*
 * The real sheets of « Décider » (D-277): the candidates, the parties, the measures and the acts that the server
 * holds outside the public repository, downloaded whole and read on the device. Without a server, or when the
 * server holds none, the space shows its [EXEMPLE] sheets as before: nothing disappears. Every page says that the
 * sheets were written by the AI and are being reviewed; the persons keep the order of the server (alphabetical),
 * nothing is scored nor ranked, every fact leads to its source.
 */

/** Test tags of the real sheets. */
object RealTags {
    const val SCREEN = "reel-screen"
    const val MENTION = "reel-mention"
    const val EXAMPLES = "reel-examples"
    const val BACK_TO_REAL = "reel-back-to-real"
    const val COMPARE_GO = "reel-compare-go"
    const val COMPARE_CHANGE = "reel-compare-change"
    const val PERSON = "reel-person-page"
    const val PARTY = "reel-party-page"

    fun person(slug: String) = "reel-person-$slug"
    fun party(slug: String) = "reel-party-$slug"
    fun choose(slug: String) = "reel-choose-$slug"
    fun measure(id: String) = "reel-measure-$id"
    fun tab(index: Int) = "reel-tab-$index"
}

/** The real sheets on the device, with the acts read by the reader of the screens of the comparator. */
class RealDeciderSheets(val data: DeciderData, val acts: ActsCatalog) {
    companion object {
        fun of(sheets: DeciderSheets): RealDeciderSheets = RealDeciderSheets(sheets.data, ActsCatalog.parse(sheets.actsText) ?: ActsCatalog.EMPTY)
    }
}

/**
 * The real sheets: those of the device first (they show without network once downloaded), then those of the server
 * ([AppDependencies.remote]), asked for the whole package only. Null when there are none: the [EXEMPLE] sheets stay.
 * In the data saver mode, a copy already on the device is not refreshed.
 */
@Composable
fun rememberRealDeciderSheets(dependencies: AppDependencies): RealDeciderSheets? {
    // The sheets already read for these dependencies (another space showed them): shown at once, then refreshed.
    val known = LastRealSheets.of(dependencies)
    val state = produceState(known, dependencies) {
        val storage = dependencies.database?.let(::DeciderDataStore) ?: InMemoryDeciderDataStorage()
        val sync = DeciderDataSync(storage, ::currentEpochSeconds)
        val local = try {
            withContext(Dispatchers.Default) { sync.onDevice() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }
        value = local?.let(RealDeciderSheets::of)
        LastRealSheets.keep(dependencies, value)
        if (local != null && dependencies.dataSaver()) return@produceState
        val fresh = try {
            withContext(Dispatchers.Default) { sync.refresh(dependencies.remote) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            local
        }
        value = fresh?.let(RealDeciderSheets::of)
        LastRealSheets.keep(dependencies, value)
    }
    return state.value
}

/** The last sheets read, for the dependencies they were read with only (a test, a preview never sees another's). */
private object LastRealSheets {
    private var last: Pair<AppDependencies, RealDeciderSheets?>? = null

    fun of(dependencies: AppDependencies): RealDeciderSheets? = last?.takeIf { it.first === dependencies }?.second

    fun keep(dependencies: AppDependencies, sheets: RealDeciderSheets?) {
        last = dependencies to sheets
    }
}

/** A page above the list of the real sheets. */
sealed interface RealPage {
    data class Person(val slug: String) : RealPage
    data class Party(val slug: String) : RealPage
    data class Acts(val person: String, val measure: String) : RealPage
}

/** Where the reader is in the real sheets, kept by the space for the whole run, on the device only. */
@Stable
class RealDeciderState {
    val stack = mutableStateListOf<RealPage>()
    var tab: Int by mutableStateOf(0)

    companion object {
        /** The third tab of the home: « Comparer ». */
        const val COMPARE_TAB: Int = 2
    }

    /** True while the reader looks at the demonstration [EXEMPLE] instead of the real sheets. */
    var showExamples: Boolean by mutableStateOf(false)

    /** The candidates ticked in « Comparer », by slug: never sent anywhere. */
    val chosen = mutableStateListOf<String>()
    var comparing: Boolean by mutableStateOf(false)
    var measure: String? by mutableStateOf(null)

    /** The comparison shows every measure of the programmes (else the positions on the measures compared). */
    var programmes: Boolean by mutableStateOf(false)

    /** The one theme of the programmes shown; null: all of them. */
    var programmeTheme: String? by mutableStateOf(null)

    /** The words searched in the measures of the programmes: never sent anywhere. */
    var programmeQuery: String by mutableStateOf("")

    /** On a phone, the candidate whose programme is shown, by its place in the comparison. */
    var programmeCandidate: Int by mutableStateOf(0)

    fun open(page: RealPage) {
        stack += page
    }

    fun back() {
        if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) else comparing = false
    }

    fun toggle(slug: String) {
        if (slug in chosen) chosen.remove(slug) else chosen += slug
    }
}

/** The real sheets: the list (candidates, parties, comparison) and the pages opened from it. */
@Composable
fun RealDeciderScreen(
    sheets: RealDeciderSheets,
    state: RealDeciderState,
    /** Opens the demonstration [EXEMPLE]; null where there is none (the application bundles no fictional candidate). */
    onOpenExamples: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    SystemBack(enabled = state.stack.isNotEmpty() || state.comparing) { state.back() }
    Box(modifier.fillMaxSize().background(PpfTheme.palette.surface1).testTag(RealTags.SCREEN), contentAlignment = Alignment.TopCenter) {
        val page = Modifier.readingWidth().fillMaxSize()
        // A sheet may use two columns of reading on a wide window (never wider than two of them).
        val sheet = Modifier.pageWidth().fillMaxSize()
        when (val top = state.stack.lastOrNull()) {
            null -> RealHome(sheets, state, onOpenExamples, page)
            // A sheet the package no longer holds (a newer package was downloaded): back to the page under it.
            is RealPage.Person -> sheets.data.person(top.slug)?.let { RealPersonPage(sheets, it, state, sheet) } ?: LaunchedEffect(top) { state.back() }
            is RealPage.Party -> sheets.data.party(top.slug)?.let { RealPartyPage(sheets.data, it, state, sheet) } ?: LaunchedEffect(top) { state.back() }
            is RealPage.Acts -> {
                val person = sheets.data.person(top.person)
                ActsPage(sheets.acts, ActsCandidate(top.person, person?.name ?: top.person), top.measure, onBack = { state.back() }, modifier = page)
            }
        }
    }
}

@Composable
private fun RealHome(sheets: RealDeciderSheets, state: RealDeciderState, onOpenExamples: (() -> Unit)?, modifier: Modifier) {
    val palette = PpfTheme.palette
    val margin = PpfTheme.spacing.pageMargin
    val side = Modifier.padding(horizontal = margin)
    val data = sheets.data
    Column(modifier) {
        Column(side.padding(top = 16.dp, bottom = 8.dp)) {
            Text(stringResource(Res.string.reel_title), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(6.dp))
            RealMention(data)
        }
        val tabs = listOf(Res.string.reel_tab_persons, Res.string.reel_tab_parties, Res.string.reel_tab_compare)
        PpfTextTabs(tabs = tabs.mapIndexed { index, label -> PpfTextTab(stringResource(label), RealTags.tab(index)) }, selected = state.tab, onSelect = { state.tab = it })
        HorizontalDivider(color = palette.border)
        if (state.tab == 2 && state.comparing && state.programmes) {
            ProgrammesResult(data, state, Modifier.weight(1f))
            return@Column
        }
        if (state.tab == 2 && state.comparing) {
            val candidates = data.selection(state.chosen).map { ActsCandidate(it.slug, it.name) }
            MeasuresResult(
                catalog = sheets.acts,
                candidates = candidates,
                measureId = state.measure,
                onMeasure = { state.measure = it },
                onOpenActs = { candidate, measure -> state.open(RealPage.Acts(candidate, measure)) },
                modifier = Modifier.weight(1f),
                header = {
                    PpfTextLink(stringResource(Res.string.reel_compare_change), { state.comparing = false }, Modifier.testTag(RealTags.COMPARE_CHANGE))
                    if (state.chosen.size >= ProgrammeComparator.MIN_CANDIDATES) {
                        PpfTextLink(stringResource(Res.string.prog_to_programmes), { state.programmes = true }, Modifier.testTag(ProgrammeTags.TO_PROGRAMMES))
                    }
                },
            )
            return@Column
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = margin, vertical = 12.dp)) {
            when (state.tab) {
                0 -> itemsIndexed(data.persons, key = { _, it -> "p-" + it.slug }) { index, person ->
                    PpfListRow(
                        title = person.name,
                        detail = listOf(stringResource(statusLabel(person.candidacy.status)), person.party?.name ?: stringResource(Res.string.reel_without_party)).joinToString(" · "),
                        onClick = { state.open(RealPage.Person(person.slug)) },
                        divider = index < data.persons.lastIndex,
                        modifier = Modifier.testTag(RealTags.person(person.slug)),
                    )
                }
                1 -> itemsIndexed(data.parties, key = { _, it -> "y-" + it.slug }) { index, party ->
                    PartyRow(party, divider = index < data.parties.lastIndex) { state.open(RealPage.Party(party.slug)) }
                }
                else -> {
                    item("intro") { Text(stringResource(Res.string.reel_compare_intro), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.padding(bottom = 8.dp)) }
                    items(data.comparable, key = { "c-" + it.slug }) { person ->
                        PpfCheckRow(person.name, person.slug in state.chosen, { state.toggle(person.slug) }, Modifier.testTag(RealTags.choose(person.slug)))
                    }
                    item("go") {
                        Spacer(Modifier.height(12.dp))
                        PpfPrimaryButton(
                            onClick = { state.programmeCandidate = 0; state.programmes = true; state.comparing = true },
                            text = stringResource(Res.string.prog_go),
                            enabled = state.chosen.size >= ProgrammeComparator.MIN_CANDIDATES,
                            modifier = Modifier.fillMaxWidth().testTag(ProgrammeTags.GO),
                        )
                        Spacer(Modifier.height(8.dp))
                        PpfSecondaryButton(
                            onClick = { state.measure = null; state.programmes = false; state.comparing = true },
                            text = stringResource(Res.string.reel_compare_go),
                            enabled = state.chosen.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().testTag(RealTags.COMPARE_GO),
                        )
                        when (state.chosen.size) {
                            0 -> Text(stringResource(Res.string.reel_compare_none), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 6.dp))
                            1 -> Text(stringResource(Res.string.prog_need_two), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            item("foot") {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(Res.string.reel_rule), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                if (onOpenExamples != null) PpfTextLink(stringResource(Res.string.reel_examples), onOpenExamples, Modifier.testTag(RealTags.EXAMPLES))
            }
        }
    }
}

@Composable
private fun PartyRow(party: PartySheet, divider: Boolean, onClick: () -> Unit) {
    val count = party.members.size
    PpfListRow(
        title = party.name,
        detail = when (count) {
            0 -> null
            1 -> stringResource(Res.string.reel_party_member)
            else -> stringResource(Res.string.reel_party_members, count)
        },
        onClick = onClick,
        divider = divider,
        modifier = Modifier.testTag(RealTags.party(party.slug)),
    )
}

/** The sheet of one person, in a scrolling page with the way back. */
@Composable
private fun RealPersonPage(sheets: RealDeciderSheets, person: PersonSheet, state: RealDeciderState, modifier: Modifier) {
    SheetPage(person.name, state, modifier.testTag(RealTags.PERSON)) {
        RealPersonSheet(
            sheets.data, sheets.acts, person,
            RealSheetActions(
                openPerson = { state.open(RealPage.Person(it)) },
                openParty = { state.open(RealPage.Party(it)) },
                openActs = { slug, measure -> state.open(RealPage.Acts(slug, measure)) },
            ),
        )
    }
}

/** The sheet of one party. */
@Composable
private fun RealPartyPage(data: DeciderData, party: PartySheet, state: RealDeciderState, modifier: Modifier) {
    SheetPage(party.name, state, modifier.testTag(RealTags.PARTY)) {
        RealPartySheet(data, party, RealSheetActions(openPerson = { state.open(RealPage.Person(it)) }, openParty = { state.open(RealPage.Party(it)) }))
    }
}

@Composable
private fun SheetPage(title: String, state: RealDeciderState, modifier: Modifier, content: @Composable () -> Unit) {
    val margin = PpfTheme.spacing.pageMargin
    Column(modifier) {
        PpfBackHeader(title, stringResource(Res.string.reel_back), { state.back() }, Modifier.padding(horizontal = margin - 12.dp).padding(top = 4.dp))
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = margin, vertical = 8.dp)) {
            content()
            Spacer(Modifier.height(24.dp))
        }
    }
}
