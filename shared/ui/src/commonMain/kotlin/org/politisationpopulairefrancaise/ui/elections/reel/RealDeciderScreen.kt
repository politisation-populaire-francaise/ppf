package org.politisationpopulairefrancaise.ui.elections.reel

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
 * The real sheets of « Décider » (D-276): the candidates, the parties, the measures and the acts that the server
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
    val state = produceState<RealDeciderSheets?>(null, dependencies) {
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
        if (local != null && dependencies.dataSaver()) return@produceState
        val fresh = try {
            withContext(Dispatchers.Default) { sync.refresh(dependencies.remote) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            local
        }
        value = fresh?.let(RealDeciderSheets::of)
    }
    return state.value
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

    /** True while the reader looks at the demonstration [EXEMPLE] instead of the real sheets. */
    var showExamples: Boolean by mutableStateOf(false)

    /** The candidates ticked in « Comparer », by slug: never sent anywhere. */
    val chosen = mutableStateListOf<String>()
    var comparing: Boolean by mutableStateOf(false)
    var measure: String? by mutableStateOf(null)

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
    onOpenExamples: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SystemBack(enabled = state.stack.isNotEmpty() || state.comparing) { state.back() }
    Box(modifier.fillMaxSize().background(PpfTheme.palette.surface1).testTag(RealTags.SCREEN), contentAlignment = Alignment.TopCenter) {
        val page = Modifier.widthIn(max = 760.dp).fillMaxSize()
        when (val top = state.stack.lastOrNull()) {
            null -> RealHome(sheets, state, onOpenExamples, page)
            // A sheet the package no longer holds (a newer package was downloaded): back to the page under it.
            is RealPage.Person -> sheets.data.person(top.slug)?.let { RealPersonPage(sheets, it, state, page) } ?: LaunchedEffect(top) { state.back() }
            is RealPage.Party -> sheets.data.party(top.slug)?.let { RealPartyPage(sheets.data, it, state, page) } ?: LaunchedEffect(top) { state.back() }
            is RealPage.Acts -> {
                val person = sheets.data.person(top.person)
                ActsPage(sheets.acts, ActsCandidate(top.person, person?.name ?: top.person), top.measure, onBack = { state.back() }, modifier = page)
            }
        }
    }
}

@Composable
private fun RealHome(sheets: RealDeciderSheets, state: RealDeciderState, onOpenExamples: () -> Unit, modifier: Modifier) {
    val palette = PpfTheme.palette
    val margin = PpfTheme.spacing.pageMargin
    val side = Modifier.padding(horizontal = margin)
    val data = sheets.data
    Column(modifier) {
        Column(side.padding(top = 16.dp, bottom = 8.dp)) {
            Text(stringResource(Res.string.reel_title), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
            Spacer(Modifier.height(6.dp))
            Mention(data)
        }
        val tabs = listOf(Res.string.reel_tab_persons, Res.string.reel_tab_parties, Res.string.reel_tab_compare)
        PpfTextTabs(tabs = tabs.mapIndexed { index, label -> PpfTextTab(stringResource(label), RealTags.tab(index)) }, selected = state.tab, onSelect = { state.tab = it })
        HorizontalDivider(color = palette.border)
        if (state.tab == 2 && state.comparing) {
            val candidates = data.selection(state.chosen).map { ActsCandidate(it.slug, it.name) }
            MeasuresResult(
                catalog = sheets.acts,
                candidates = candidates,
                measureId = state.measure,
                onMeasure = { state.measure = it },
                onOpenActs = { candidate, measure -> state.open(RealPage.Acts(candidate, measure)) },
                modifier = Modifier.weight(1f),
                header = { PpfTextLink(stringResource(Res.string.reel_compare_change), { state.comparing = false }, Modifier.testTag(RealTags.COMPARE_CHANGE)) },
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
                            onClick = { state.measure = null; state.comparing = true },
                            text = stringResource(Res.string.reel_compare_go),
                            enabled = state.chosen.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().testTag(RealTags.COMPARE_GO),
                        )
                        if (state.chosen.isEmpty()) {
                            Text(stringResource(Res.string.reel_compare_none), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
            item("foot") {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(Res.string.reel_rule), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                PpfTextLink(stringResource(Res.string.reel_examples), onOpenExamples, Modifier.testTag(RealTags.EXAMPLES))
            }
        }
    }
}

@Composable
private fun Mention(data: DeciderData) {
    val text = data.dataDate?.let { stringResource(Res.string.reel_mention_dated, it.toFrench()) } ?: stringResource(Res.string.reel_mention)
    Text(text, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, modifier = Modifier.testTag(RealTags.MENTION))
}

@Composable
private fun PartyRow(party: PartySheet, divider: Boolean, onClick: () -> Unit) {
    val count = party.members.size
    PpfListRow(
        title = party.name,
        detail = if (count == 1) stringResource(Res.string.reel_party_member) else stringResource(Res.string.reel_party_members, count),
        onClick = onClick,
        divider = divider,
        modifier = Modifier.testTag(RealTags.party(party.slug)),
    )
}

private fun statusLabel(status: CandidacyStatus): StringResource = when (status) {
    CandidacyStatus.DECLARED -> Res.string.reel_status_declared
    CandidacyStatus.MENTIONED -> Res.string.reel_status_mentioned
    CandidacyStatus.WITHDRAWN -> Res.string.reel_status_withdrawn
}

private val JUSTICE_LABELS: Map<String, StringResource> = mapOf(
    "enquete-en-cours" to Res.string.reel_justice_status_enquete_en_cours,
    "mise-en-examen" to Res.string.reel_justice_status_mise_en_examen,
    "temoin-assiste" to Res.string.reel_justice_status_temoin_assiste,
    "renvoi-devant-le-tribunal" to Res.string.reel_justice_status_renvoi,
    "proces-en-cours" to Res.string.reel_justice_status_proces,
    "condamnation-en-premiere-instance" to Res.string.reel_justice_status_condamnation_premiere,
    "appel-en-cours" to Res.string.reel_justice_status_appel,
    "pourvoi-en-cassation-en-cours" to Res.string.reel_justice_status_cassation,
    "immunite-non-levee" to Res.string.reel_justice_status_immunite,
    "relaxe" to Res.string.reel_justice_status_relaxe,
    "non-lieu" to Res.string.reel_justice_status_non_lieu,
    "classement-sans-suite" to Res.string.reel_justice_status_classement,
    "condamnation-definitive" to Res.string.reel_justice_status_condamnation_definitive,
)

/** The words of the procedure: those of the method M17, the identifier of the file when it is not one of them. */
@Composable
private fun justiceStatus(case: JusticeCase): String = JUSTICE_LABELS[case.statusId]?.let { stringResource(it) } ?: case.statusId.replace('-', ' ')

@Composable
private fun constitutionWords(status: ConstitutionStatus): String = when (status) {
    is ConstitutionStatus.Signed -> status.on?.let { stringResource(Res.string.reel_constitution_signed_on, it.toFrench()) } ?: stringResource(Res.string.reel_constitution_signed)
    is ConstitutionStatus.Refused -> status.on?.let { stringResource(Res.string.reel_constitution_refused_on, it.toFrench()) } ?: stringResource(Res.string.reel_constitution_refused)
    is ConstitutionStatus.NoAnswer -> stringResource(Res.string.reel_constitution_no_answer)
    ConstitutionStatus.NotContacted -> stringResource(Res.string.reel_constitution_not_contacted)
}

@Composable
private fun SourceLink(source: SourceRef, open: (String) -> Unit) {
    PpfTextLink(
        text = stringResource(Res.string.reel_source, source.publisher ?: source.title),
        onClick = { open(source.url) },
        describe = stringResource(Res.string.reel_source_named, source.title),
    )
}

@Composable
private fun Body(text: String, modifier: Modifier = Modifier, muted: Boolean = false) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = if (muted) PpfTheme.palette.inkMuted else PpfTheme.palette.ink, modifier = modifier)
}

private fun LazyListScope.section(key: String, title: @Composable () -> String) {
    item(key) {
        Spacer(Modifier.height(20.dp))
        PpfSectionHeader(title())
        Spacer(Modifier.height(4.dp))
    }
}

/** The sheet of one person: candidacy, party, Constitution, programme, acts by measure, contradictions, justice. */
@Composable
private fun RealPersonPage(sheets: RealDeciderSheets, person: PersonSheet, state: RealDeciderState, modifier: Modifier) {
    val palette = PpfTheme.palette
    val margin = PpfTheme.spacing.pageMargin
    val open = rememberOpenUrl()
    val data = sheets.data
    Column(modifier.testTag(RealTags.PERSON)) {
        PpfBackHeader(person.name, stringResource(Res.string.reel_back), { state.back() }, Modifier.padding(horizontal = margin - 12.dp).padding(top = 4.dp))
        LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = margin, vertical = 8.dp)) {
            item("head") {
                Mention(data)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(statusLabel(person.candidacy.status)), style = MaterialTheme.typography.titleMedium, color = palette.ink)
                person.candidacy.declaredOn?.let { Body(stringResource(Res.string.reel_declared_on, it.toFrench()), muted = true) }
                person.candidacy.label?.let { Body(stringResource(Res.string.reel_label, it), muted = true) }
                person.candidacy.sources.forEach { SourceLink(it, open) }
            }
            person.party?.let { party ->
                section("party-title") { stringResource(Res.string.reel_party) }
                item("party") {
                    val sheet = data.party(party.slug)
                    if (sheet != null) {
                        PpfListRow(party.name, onClick = { state.open(RealPage.Party(party.slug)) }, divider = false, modifier = Modifier.testTag(RealTags.party(party.slug)))
                    } else {
                        Body(party.name)
                    }
                }
            }
            section("constitution-title") { stringResource(Res.string.reel_constitution) }
            item("constitution") { Body(constitutionWords(data.constitutionStatus(person))) }

            val points = data.programmePoints(person)
            section("programme-title") { stringResource(Res.string.reel_programme) }
            if (points.isEmpty()) {
                item("programme-none") { Body(person.programme.note ?: stringResource(Res.string.reel_programme_none), muted = true) }
            } else {
                itemsIndexed(points, key = { index, _ -> "point-$index" }) { _, point ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Text(point.title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                        point.detail?.let { Body(it, muted = true) }
                        SourceLink(point.source, open)
                    }
                }
            }

            val measures = sheets.acts.measures.filter { measure -> sheets.acts.record(person.slug, measure).acts.isNotEmpty() }
            section("measures-title") { stringResource(Res.string.reel_measures) }
            if (measures.isEmpty()) {
                item("measures-none") { Body(stringResource(Res.string.reel_measures_none), muted = true) }
            } else {
                itemsIndexed(measures, key = { _, it -> "m-" + it.id }) { index, measure ->
                    PpfListRow(
                        title = measure.title,
                        detail = verdictLabel(sheets.acts.record(person.slug, measure).verdict),
                        onClick = { state.open(RealPage.Acts(person.slug, measure.id)) },
                        divider = index < measures.lastIndex,
                        modifier = Modifier.testTag(RealTags.measure(measure.id)),
                    )
                }
            }

            if (person.contradictedStatements.isNotEmpty()) {
                section("contradicted-title") { stringResource(Res.string.reel_contradicted) }
                itemsIndexed(person.contradictedStatements, key = { index, _ -> "contradicted-$index" }) { _, statement ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        statement.date?.let { Body(it.toFrench(), muted = true) }
                        Body(stringResource(Res.string.reel_statement, statement.quote))
                        Body(stringResource(Res.string.reel_fact, statement.fact))
                        statement.checkedBy?.let { Body(stringResource(Res.string.reel_checked_by, it), muted = true) }
                        SourceLink(statement.source, open)
                    }
                }
            }

            section("justice-title") { stringResource(Res.string.reel_justice) }
            if (person.justice.isEmpty()) {
                item("justice-none") { Body(person.justiceNote ?: stringResource(Res.string.reel_justice_none), muted = true) }
            } else {
                itemsIndexed(person.justice, key = { index, _ -> "justice-$index" }) { _, case ->
                    Column(Modifier.padding(vertical = 6.dp)) {
                        Text(case.title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                        Body(justiceStatus(case) + " · " + stringResource(if (case.final) Res.string.reel_justice_final else Res.string.reel_justice_not_final))
                        case.presumption?.let { Body(stringResource(Res.string.reel_presumption, it), muted = true) }
                        case.steps.forEach { step ->
                            Spacer(Modifier.height(4.dp))
                            Body(listOfNotNull(step.date?.toFrench(), step.court, step.description).joinToString(" · "), muted = true)
                            step.source?.let { SourceLink(it, open) }
                        }
                    }
                }
                person.justiceNote?.let { note -> item("justice-note") { Body(note, muted = true) } }
            }

            if (person.unverified.isNotEmpty()) {
                section("unverified-title") { stringResource(Res.string.reel_unverified) }
                items(person.unverified.size, key = { "unverified-$it" }) { index -> Body(person.unverified[index], Modifier.padding(vertical = 4.dp), muted = true) }
            }
            item("bottom") { Spacer(Modifier.height(24.dp)) }
        }
    }
}

/** The sheet of one party: the persons attached to it and its sources. */
@Composable
private fun RealPartyPage(data: DeciderData, party: PartySheet, state: RealDeciderState, modifier: Modifier) {
    val margin = PpfTheme.spacing.pageMargin
    val open = rememberOpenUrl()
    Column(modifier.testTag(RealTags.PARTY)) {
        PpfBackHeader(party.name, stringResource(Res.string.reel_back), { state.back() }, Modifier.padding(horizontal = margin - 12.dp).padding(top = 4.dp))
        LazyColumn(Modifier.fillMaxWidth().weight(1f), contentPadding = PaddingValues(horizontal = margin, vertical = 8.dp)) {
            section("members-title") { stringResource(Res.string.reel_members) }
            itemsIndexed(party.members, key = { _, it -> "member-" + it.slug }) { index, member ->
                // Only a person who has a sheet in the package is a link.
                if (data.person(member.slug) == null) {
                    Body(listOfNotNull(member.name, member.status?.let { stringResource(statusLabel(it)) }).joinToString(" · "), Modifier.padding(vertical = 12.dp))
                    return@itemsIndexed
                }
                PpfListRow(
                    title = member.name,
                    detail = member.status?.let { stringResource(statusLabel(it)) },
                    onClick = { state.open(RealPage.Person(member.slug)) },
                    divider = index < party.members.lastIndex,
                    modifier = Modifier.testTag(RealTags.person(member.slug)),
                )
            }
            if (party.sources.isNotEmpty()) {
                section("sources-title") { stringResource(Res.string.reel_sources) }
                items(party.sources.size, key = { "source-$it" }) { index -> SourceLink(party.sources[index], open) }
            }
        }
    }
}
