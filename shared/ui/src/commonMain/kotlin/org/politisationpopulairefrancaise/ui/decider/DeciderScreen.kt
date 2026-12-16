package org.politisationpopulairefrancaise.ui.decider

import org.politisationpopulairefrancaise.ui.components.readingWidth
import org.politisationpopulairefrancaise.ui.resources.decider_thresholds_link
import org.politisationpopulairefrancaise.ui.resources.decider_closed_link
import org.politisationpopulairefrancaise.ui.resources.decider_petitions_none_open
import org.politisationpopulairefrancaise.ui.resources.decider_section_none
import org.politisationpopulairefrancaise.ui.resources.decider_row_documents_detail
import org.politisationpopulairefrancaise.ui.resources.decider_row_count
import org.politisationpopulairefrancaise.ui.resources.decider_row_sheets_detail
import org.politisationpopulairefrancaise.ui.resources.decider_row_sheets
import org.politisationpopulairefrancaise.ui.resources.decider_row_elections_detail
import org.politisationpopulairefrancaise.ui.resources.decider_row_letters_detail
import org.politisationpopulairefrancaise.ui.resources.decider_row_letters
import org.politisationpopulairefrancaise.ui.resources.decider_row_engage_detail
import org.politisationpopulairefrancaise.ui.resources.decider_row_engage
import org.politisationpopulairefrancaise.ui.resources.decider_row_deliberation_detail
import org.politisationpopulairefrancaise.ui.resources.decider_row_petitions_detail
import org.politisationpopulairefrancaise.ui.resources.decider_row_petitions
import org.politisationpopulairefrancaise.ui.resources.decider_tools_section
import org.politisationpopulairefrancaise.ui.resources.decider_now_vote
import org.politisationpopulairefrancaise.ui.resources.decider_now_demand
import org.politisationpopulairefrancaise.ui.resources.decider_now_demands_none
import org.politisationpopulairefrancaise.ui.resources.decider_now_section
import org.politisationpopulairefrancaise.ui.resources.decider_frame_compare
import org.politisationpopulairefrancaise.ui.resources.decider_frame_title
import org.politisationpopulairefrancaise.ui.resources.decider_frame_when
import org.politisationpopulairefrancaise.ui.resources.decider_frame_none
import org.politisationpopulairefrancaise.ui.resources.candidat_constitution
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfBackHeader
import org.politisationpopulairefrancaise.core.decider.PetitionRules
import org.jetbrains.compose.resources.pluralStringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.DocumentRequestStore
import org.politisationpopulairefrancaise.core.decider.LetterNoteStore
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.core.voir.NextTarget
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentLinks
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.InfoBox
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.resources.decider_consultations_section
import org.politisationpopulairefrancaise.ui.resources.decider_letters_section
import org.politisationpopulairefrancaise.ui.resources.decider_local_section
import org.politisationpopulairefrancaise.ui.resources.decider_local_section_intro
import org.politisationpopulairefrancaise.ui.resources.decider_letters_section_intro
import org.politisationpopulairefrancaise.ui.resources.decider_documents_open
import org.politisationpopulairefrancaise.ui.resources.decider_documents_section
import org.politisationpopulairefrancaise.ui.resources.decider_documents_section_intro
import org.politisationpopulairefrancaise.ui.resources.decider_consultations_section_intro
import org.politisationpopulairefrancaise.ui.resources.decider_elections_section
import org.politisationpopulairefrancaise.ui.resources.decider_elections_section_intro
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.LinkRow
import org.politisationpopulairefrancaise.ui.voir.SectionHeader
import org.politisationpopulairefrancaise.ui.voir.VoirRequestSession
import org.politisationpopulairefrancaise.ui.voir.rememberVoirRequestSession
import org.politisationpopulairefrancaise.ui.voir.withoutExample
import org.politisationpopulairefrancaise.ui.resources.deliberation_section

/**
 * "Décider" (vision, pillar 4: reprendre le pouvoir). This first version gathers what the law
 * already offers and what the platform builds to make it count: the official petitions with
 * their real thresholds (M10, DE-07) and the democratic pact sent to every candidate (M13.5,
 * DE-08), then the ways to the demands wall and to « Qui décide de ça ? ». The citizens' votes
 * wait for the method « une personne, une voix » (M13.6), which is said plainly.
 *
 * One column on phones, two on tablets, three on wide windows; the table of the pact becomes a
 * real table on wide windows. The back button (or the system's) closes the open page.
 */
@Composable
fun DeciderScreen(
    library: ContentLibrary,
    state: DeciderState,
    windowClass: WindowClass,
    modifier: Modifier = Modifier,
    onNavigate: (Space) -> Unit = {},
    /** Opens a content of "Voir" (a candidate's sheet, a bill, a fact) in its space. */
    onOpenVoir: (ContentAddress) -> Unit = {},
    now: () -> Long = ::currentEpochSeconds,
    /** For the past votes of the comparator (history packages of "Voir") and their reports; null in previews. */
    dependencies: AppDependencies? = null,
    /** The reminders of the elections (DE-28), kept on the device; null where there is none (previews). */
    reminders: DeciderRemindersState? = null,
    /** The account's signer, to propose and amend in a deliberation; null without an account. */
    signer: org.politisationpopulairefrancaise.core.signing.EventSigner? = null,
    /** Opens « S'engager en politique » (rubric Agir); without it the row opens the home of « Agir ». */
    onEngage: (() -> Unit)? = null,
) {
    val deliberationComposer = remember(dependencies) { dependencies?.let { DeliberationComposer(it.contentStore, it.remote) } }
    val pastVotes = dependencies?.let { rememberPastVotesState(it) }
    val reports = dependencies?.let { rememberVoirRequestSession(it, messaging = null) }
    val photos = dependencies?.let { rememberComparatorPhotosState(it) }
    val catalog = library.decider
    val voir = library.voir
    val today = CivilDate.fromEpochSeconds(now())
    val compact = windowClass.width == WindowWidthClass.COMPACT
    val actions = DeciderActions(
        openPerson = onOpenVoir,
        openFact = onOpenVoir,
        next = { target ->
            when (target) {
                is NextTarget.ToSpace -> onNavigate(target.space)
                is NextTarget.ToContent -> when {
                    catalog.petition(target.address) != null -> state.open(DeciderDestination.Petition(target.address))
                    catalog.pacte(target.address) != null -> state.open(DeciderDestination.Pacte(target.address))
                    voir.item(target.address) != null -> onOpenVoir(target.address)
                    else -> library.guides.firstOrNull { it.address == target.address }?.let { guide ->
                        library.open(guide)
                        onNavigate(Space.COMPRENDRE)
                    }
                }
            }
        },
    )
    SystemBack(enabled = state.canGoBack) { state.back() }

    BoxWithConstraints(modifier.fillMaxSize().background(PpfTheme.palette.surface0)) {
        val columns = when {
            maxWidth < 600.dp -> 1
            maxWidth < 960.dp -> 2
            else -> 3
        }
        val wide = maxWidth >= 900.dp
        Box(Modifier.fillMaxSize().testTag(DeciderTags.SCREEN)) {
            val current = state.current
            if (current == null) {
                DeciderHome(catalog, voir, library.status, state, today, compact, columns, onNavigate, territories = rememberDeviceTerritories(dependencies), demands = library.revendications.map { it.title }, deliberations = library.deliberations, nowSeconds = now(), onEngage = onEngage ?: { onNavigate(Space.AGIR) })
            } else {
                key(current) { DeciderDetail(current, catalog, voir, state, actions, today, compact, wide, columns, onOpenVoir, nowSeconds = now(), pastVotes = pastVotes, reports = reports, photos = photos, reminders = reminders, dependencies = dependencies, deliberations = library.deliberations, deliberationComposer = deliberationComposer, signer = signer) }
            }
        }
    }
}

/**
 * The home of "Décider" (D-245): three short blocks on a white ground. The frame of the next election with the one
 * filled button, what can be decided now, then one row per tool. Each row opens its section on its own page
 * ([DeciderState.anchor]); nothing left the rubric, every section is one touch away.
 */
@Composable
private fun DeciderHome(
    catalog: DeciderCatalog,
    voir: VoirCatalog,
    status: LibraryStatus,
    state: DeciderState,
    today: CivilDate,
    compact: Boolean,
    columns: Int,
    onNavigate: (Space) -> Unit,
    /** The commune chosen on the device and its department: the local elections, consultations and petitions. */
    territories: Set<String> = emptySet(),
    /** The demands of the wall, the latest first: the first one is « la revendication du moment ». */
    demands: List<String> = emptyList(),
    /** The citizen deliberations (DE-25), shown with the pact they prepare. */
    deliberations: List<org.politisationpopulairefrancaise.core.decider.DeliberationBoard> = emptyList(),
    nowSeconds: Long = 0,
    onEngage: () -> Unit = {},
) {
    val palette = PpfTheme.palette
    val padding = if (compact) 16.dp else 24.dp
    val section = state.anchor
    if (section != null) {
        DeciderSectionPage(section, catalog, voir, state, today, columns, padding, territories, deliberations, nowSeconds)
        return
    }
    val pacteToOpen = catalog.currentPacte() ?: catalog.pactes.firstOrNull()
    val open = catalog.openPetitions(today)
    val elections = catalog.upcomingElections(today, territories)
    val consultations = catalog.currentConsultations(today, territories)
    val localPetitions = catalog.localPetitionsFor(territories)
    Column(Modifier.fillMaxSize().background(palette.surface0).verticalScroll(rememberScrollState()).padding(padding)) {
        Column(Modifier.readingWidth()) {
            PageHeader(stringResource(Res.string.space_decider))
            Spacer(Modifier.height(12.dp))
            // Block 1: the frame of the next election, and the one filled button of the page.
            val next = elections.firstOrNull()
            PpfTintBlock(Modifier.testTag(DeciderTags.FRAME), meaning = PpfMeaning.POLITICS) {
                val day = next?.firstDay?.toFrench()
                Text(
                    when {
                        next == null -> stringResource(Res.string.decider_frame_none)
                        day == null -> next.election.label
                        else -> stringResource(Res.string.decider_frame_when, next.election.label, day)
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.brand,
                )
                Spacer(Modifier.height(4.dp))
                Text(stringResource(Res.string.decider_frame_title), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
                Spacer(Modifier.height(12.dp))
                PpfPrimaryButton(onClick = { onNavigate(Space.ELECTIONS) }, text = stringResource(Res.string.decider_frame_compare), modifier = Modifier.testTag(DeciderTags.COMPARE))
            }
            FollowedStrip(catalog, state)
            if (catalog.isEmpty && status != LibraryStatus.Loading) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(Res.string.decider_empty), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
            }
            // Block 2: what can be decided now: the demand of the moment, the petition nearest to a legal threshold, the deliberation.
            Spacer(Modifier.height(24.dp))
            Column(Modifier.testTag(DeciderTags.section("maintenant"))) {
                PpfSectionHeader(stringResource(Res.string.decider_now_section))
                PpfListRow(
                    demands.firstOrNull() ?: stringResource(Res.string.decider_more_demands),
                    { onNavigate(Space.REVENDICATIONS) },
                    Modifier.testTag(DeciderTags.link("revendications")),
                    detail = if (demands.isEmpty()) stringResource(Res.string.decider_now_demands_none) else pluralStringResource(Res.plurals.decider_now_demand, demands.size, demands.size),
                    trailing = { Text(stringResource(Res.string.decider_now_vote), style = MaterialTheme.typography.labelLarge, color = palette.brand) },
                )
                // The petition nearest to a legal threshold still to reach; when every threshold is reached, the most signed one.
                (open.filter { PetitionRules.progress(it).next != null }.ifEmpty { open }).maxByOrNull { PetitionRules.progress(it).count?.count ?: 0L }?.let { petition ->
                    PetitionRow(petition, today, onOpen = { state.open(DeciderDestination.Petition(petition.address)) })
                }
                deliberations.firstOrNull()?.let { board ->
                    DeliberationRow(board, nowSeconds, onOpen = { state.open(DeciderDestination.Deliberation(board.address)) }, divider = false)
                }
            }
            // Block 3: one row per tool; each opens its own page.
            Spacer(Modifier.height(24.dp))
            Column(Modifier.testTag(DeciderTags.section("outils"))) {
                PpfSectionHeader(stringResource(Res.string.decider_tools_section))
                if (pacteToOpen != null) {
                    PacteRow(catalog.board(pacteToOpen, voir, today), onOpen = { state.open(DeciderDestination.Pacte(pacteToOpen.address)) }, title = stringResource(Res.string.candidat_constitution))
                } else {
                    // None sent yet (the application bundles no fictional one, D-279): the entry stays, and says what will come.
                    SectionRow(DeciderSection.PACTE, state, stringResource(Res.string.candidat_constitution), stringResource(Res.string.decider_pacte_row_none))
                }
                SectionRow(DeciderSection.PETITIONS, state, stringResource(Res.string.decider_row_petitions), pluralStringResource(Res.plurals.decider_row_petitions_detail, open.size, open.size))
                if (deliberations.isNotEmpty()) SectionRow(DeciderSection.DELIBERATION, state, stringResource(Res.string.deliberation_section), stringResource(Res.string.decider_row_deliberation_detail))
                PpfListRow(stringResource(Res.string.decider_row_engage), onEngage, Modifier.testTag(DeciderTags.link("s-engager")), detail = stringResource(Res.string.decider_row_engage_detail))
                if (catalog.letters.isNotEmpty()) SectionRow(DeciderSection.LETTERS, state, stringResource(Res.string.decider_row_letters), stringResource(Res.string.decider_row_letters_detail))
                if (elections.isNotEmpty()) SectionRow(DeciderSection.ELECTIONS, state, stringResource(Res.string.decider_elections_section), stringResource(Res.string.decider_row_elections_detail))
                if (catalog.currentComparator() != null) SectionRow(DeciderSection.COMPARATOR, state, stringResource(Res.string.decider_row_sheets), stringResource(Res.string.decider_row_sheets_detail))
                if (consultations.isNotEmpty()) SectionRow(DeciderSection.CONSULTATIONS, state, stringResource(Res.string.decider_consultations_section), pluralStringResource(Res.plurals.decider_row_count, consultations.size, consultations.size))
                if (localPetitions.isNotEmpty()) SectionRow(DeciderSection.LOCAL_PETITIONS, state, stringResource(Res.string.decider_local_section), pluralStringResource(Res.plurals.decider_row_count, localPetitions.size, localPetitions.size))
                PpfListRow(stringResource(Res.string.decider_documents_section), { state.open(DeciderDestination.Documents) }, Modifier.testTag(DeciderTags.link("documents")), detail = stringResource(Res.string.decider_row_documents_detail))
                PpfListRow(stringResource(Res.string.decider_more_who_decides), { onNavigate(Space.COMPRENDRE) }, Modifier.testTag(DeciderTags.link("comprendre")), divider = false)
            }
            Spacer(Modifier.height(16.dp))
            Column(Modifier.testTag(DeciderTags.section("votations"))) {
                Text(stringResource(Res.string.decider_votes_soon_title), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted)
                Text(stringResource(Res.string.decider_votes_soon_text), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        }
    }
}

/** A row of the home that opens a section on its own page. */
@Composable
private fun SectionRow(section: DeciderSection, state: DeciderState, title: String, detail: String?) {
    PpfListRow(title, { state.anchor = section }, Modifier.testTag(DeciderTags.open(section.id)), detail = detail)
}

@Composable
private fun sectionTitle(section: DeciderSection): String = stringResource(
    when (section) {
        DeciderSection.PETITIONS -> Res.string.decider_row_petitions
        DeciderSection.PACTE -> Res.string.candidat_constitution
        DeciderSection.DELIBERATION -> Res.string.deliberation_section
        DeciderSection.ELECTIONS -> Res.string.decider_elections_section
        DeciderSection.COMPARATOR -> Res.string.decider_row_sheets
        DeciderSection.CONSULTATIONS -> Res.string.decider_consultations_section
        DeciderSection.LOCAL_PETITIONS -> Res.string.decider_local_section
        DeciderSection.LETTERS -> Res.string.decider_row_letters
        DeciderSection.DOCUMENTS -> Res.string.decider_documents_section
    },
)

/**
 * One section of "Décider" on its own page: a short title, one sentence, then rows. The way back returns to the
 * home. A section with nothing to show says so instead of staying blank.
 */
@Composable
private fun DeciderSectionPage(
    section: DeciderSection,
    catalog: DeciderCatalog,
    voir: VoirCatalog,
    state: DeciderState,
    today: CivilDate,
    columns: Int,
    padding: androidx.compose.ui.unit.Dp,
    territories: Set<String>,
    deliberations: List<org.politisationpopulairefrancaise.core.decider.DeliberationBoard>,
    nowSeconds: Long,
) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxSize().background(palette.surface0).verticalScroll(rememberScrollState()).padding(padding)) {
        Column(Modifier.readingWidth().testTag(DeciderTags.section(section.id))) {
            // « Pétitions » is a tab of « Décider »: the tab row names it and « À la une » is the tab beside it.
            if (section != DeciderSection.PETITIONS) {
                PpfBackHeader(sectionTitle(section), stringResource(Res.string.content_back), onBack = { state.back() }, backTag = DeciderTags.BACK)
                Spacer(Modifier.height(8.dp))
            }
            val intro: @Composable (String) -> Unit = {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                Spacer(Modifier.height(8.dp))
            }
            val none: @Composable () -> Unit = { Text(stringResource(Res.string.decider_section_none), style = MaterialTheme.typography.bodyMedium, color = palette.inkSubtle) }
            when (section) {
                DeciderSection.PETITIONS -> {
                    val open = catalog.openPetitions(today)
                    val closed = catalog.closedPetitions(today)
                    intro(stringResource(Res.string.decider_petitions_section_intro))
                    PpfTextLink(stringResource(Res.string.decider_thresholds_link), { state.open(DeciderDestination.Thresholds()) }, Modifier.testTag(DeciderTags.THRESHOLDS_OPEN))
                    if (open.isEmpty()) Text(stringResource(Res.string.decider_petitions_none_open), style = MaterialTheme.typography.bodyMedium, color = palette.inkSubtle)
                    open.forEachIndexed { index, petition ->
                        PetitionRow(petition, today, onOpen = { state.open(DeciderDestination.Petition(petition.address)) }, divider = index < open.lastIndex)
                    }
                    if (closed.isNotEmpty()) {
                        PpfTextLink(stringResource(Res.string.decider_closed_link, closed.size), { state.open(DeciderDestination.ClosedPetitions) }, Modifier.testTag(DeciderTags.CLOSED_OPEN))
                    }
                }
                DeciderSection.PACTE -> {
                    intro(stringResource(Res.string.decider_pacte_section_intro))
                    if (catalog.pactes.isEmpty()) Text(stringResource(Res.string.decider_pacte_none), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    val current = catalog.currentPacte()
                    (listOfNotNull(current) + catalog.pactes.filter { it != current }).forEach { pacte ->
                        PacteRow(catalog.board(pacte, voir, today), onOpen = { state.open(DeciderDestination.Pacte(pacte.address)) })
                    }
                }
                DeciderSection.DELIBERATION -> {
                    if (deliberations.isEmpty()) none()
                    deliberations.forEach { board -> DeliberationRow(board, nowSeconds, onOpen = { state.open(DeciderDestination.Deliberation(board.address)) }) }
                }
                DeciderSection.ELECTIONS -> {
                    val elections = catalog.upcomingElections(today, territories)
                    intro(stringResource(Res.string.decider_elections_section_intro))
                    if (elections.isEmpty()) none()
                    elections.forEach { election ->
                        ElectionCard(election, today, onOpen = { state.open(DeciderDestination.Election(election.address)) })
                        Spacer(Modifier.height(12.dp))
                    }
                }
                DeciderSection.COMPARATOR -> {
                    intro(stringResource(Res.string.decider_comparator_section_intro))
                    val sheet = catalog.currentComparator()
                    if (sheet == null) none() else ComparatorCard(catalog.grid(sheet, voir), onOpen = { state.open(DeciderDestination.Comparator(sheet.address)) })
                }
                DeciderSection.CONSULTATIONS -> {
                    val consultations = catalog.currentConsultations(today, territories)
                    intro(stringResource(Res.string.decider_consultations_section_intro))
                    if (consultations.isEmpty()) none()
                    consultations.forEach { consultation ->
                        ConsultationCard(consultation, today, onOpen = { state.open(DeciderDestination.Consultation(consultation.address)) })
                        Spacer(Modifier.height(12.dp))
                    }
                }
                DeciderSection.LOCAL_PETITIONS -> {
                    val localPetitions = catalog.localPetitionsFor(territories)
                    intro(stringResource(Res.string.decider_local_section_intro))
                    if (localPetitions.isEmpty()) none()
                    localPetitions.forEach { petition ->
                        LocalPetitionCard(petition, onOpen = { state.open(DeciderDestination.LocalPetition(petition.address)) })
                        Spacer(Modifier.height(12.dp))
                    }
                }
                DeciderSection.LETTERS -> {
                    intro(stringResource(Res.string.decider_letters_section_intro))
                    if (catalog.letters.isEmpty()) none()
                    catalog.letters.forEachIndexed { index, letter ->
                        LetterRow(letter, onOpen = { state.open(DeciderDestination.Letter(letter.address)) }, divider = index < catalog.letters.lastIndex)
                    }
                }
                DeciderSection.DOCUMENTS -> {
                    intro(stringResource(Res.string.decider_documents_section_intro))
                    PpfListRow(stringResource(Res.string.decider_documents_open), { state.open(DeciderDestination.Documents) }, Modifier.testTag(DeciderTags.link("documents")), divider = false)
                }
            }
        }
    }
}

/** The petitions and pacts the user follows, one touch away; the list never leaves the device. */
@Composable
private fun FollowedStrip(catalog: DeciderCatalog, state: DeciderState) {
    val items = state.followed.mapNotNull { address ->
        catalog.petition(address)?.let { Triple(address, it.title, DeciderDestination.Petition(address) as DeciderDestination) }
            ?: catalog.pacte(address)?.let { Triple(address, it.title, DeciderDestination.Pacte(address) as DeciderDestination) }
    }
    if (items.isEmpty()) return
    val palette = PpfTheme.palette
    Spacer(Modifier.height(12.dp))
    Text(stringResource(Res.string.decider_followed), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag(DeciderTags.section("followed")), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (_, title, destination) ->
            Surface(
                onClick = { state.open(destination) },
                modifier = Modifier.heightIn(min = 44.dp).widthIn(max = 260.dp),
                shape = MaterialTheme.shapes.small,
                color = palette.brandTint,
                contentColor = palette.ink,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (destination is DeciderDestination.Pacte) Lucide.BadgeCheck else Lucide.ScrollText, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(title.withoutExample(), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    Text(stringResource(Res.string.decider_followed_private), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun DeciderDetail(
    current: DeciderDestination,
    catalog: DeciderCatalog,
    voir: VoirCatalog,
    state: DeciderState,
    actions: DeciderActions,
    today: CivilDate,
    compact: Boolean,
    wide: Boolean,
    columns: Int,
    onOpenVoir: (ContentAddress) -> Unit,
    nowSeconds: Long,
    pastVotes: PastVotesState?,
    reports: VoirRequestSession?,
    photos: ComparatorPhotosState?,
    reminders: DeciderRemindersState?,
    dependencies: AppDependencies?,
    deliberations: List<org.politisationpopulairefrancaise.core.decider.DeliberationBoard> = emptyList(),
    deliberationComposer: DeliberationComposer? = null,
    signer: org.politisationpopulairefrancaise.core.signing.EventSigner? = null,
) {
    val palette = PpfTheme.palette
    val padding = if (compact) 16.dp else 24.dp
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(palette.surface1).padding(horizontal = padding - 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.content_back), onClick = { state.back() }, modifier = Modifier.testTag(DeciderTags.BACK), tint = palette.ink)
            Spacer(Modifier.width(4.dp))
            PpfTextButton(onClick = { state.home() }, text = stringResource(Res.string.space_decider), color = palette.inkMuted)
        }
        HorizontalDivider(color = palette.border)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(padding)) {
            Column(Modifier.widthIn(max = if (wide) 1100.dp else 760.dp)) {
                when (current) {
                    is DeciderDestination.Petition -> catalog.petition(current.address)?.let { petition ->
                        PetitionPage(
                            petition = petition,
                            bills = petition.texts.mapNotNull(voir::text),
                            today = today,
                            state = state,
                            actions = actions,
                            onOpenBill = { onOpenVoir(it.address) },
                            wide = wide,
                            reminders = reminders,
                        )
                    } ?: Missing()
                    is DeciderDestination.Deliberation -> deliberations.firstOrNull { it.address == current.address }?.let { board ->
                        DeliberationPage(board, nowSeconds, deliberationComposer, signer)
                    } ?: Missing()
                    is DeciderDestination.Pacte -> catalog.pacte(current.address)?.let { pacte ->
                        PactePage(catalog.board(pacte, voir, today), state, actions, wide)
                    } ?: Missing()
                    is DeciderDestination.Comparator -> catalog.comparators.firstOrNull { it.address == current.address }?.let { sheet ->
                        ComparatorPage(
                            catalog.grid(sheet, voir),
                            wide,
                            nowSeconds = nowSeconds,
                            onOpenSheet = onOpenVoir,
                            onOpenVotes = pastVotes?.let { { candidate -> state.open(DeciderDestination.PastVotes(sheet.address, candidate)) } },
                            photos = photos,
                        )
                    } ?: Missing()
                    is DeciderDestination.Election -> catalog.elections.firstOrNull { it.address == current.address }?.let { election ->
                        ElectionPage(election, today, reminders)
                    } ?: Missing()
                    is DeciderDestination.Consultation -> catalog.consultation(current.address)?.let { consultation ->
                        ConsultationPage(consultation, today, actions, reminders)
                    } ?: Missing()
                    is DeciderDestination.LocalPetition -> catalog.localPetition(current.address)?.let { petition ->
                        LocalPetitionPage(petition, actions)
                    } ?: Missing()
                    is DeciderDestination.Letter -> catalog.letter(current.address)?.let { letter ->
                        LetterPage(letter, rememberDeviceElus(dependencies), today, actions, notes = dependencies?.database?.let { remember(it) { LetterNoteStore(it) } })
                    } ?: Missing()
                    DeciderDestination.Documents -> DocumentRequestPage(
                        store = dependencies?.database?.let { remember(it) { DocumentRequestStore(it) } },
                        reminders = reminders,
                        today = today,
                    )
                    is DeciderDestination.PastVotes -> {
                        val sheet = catalog.comparators.firstOrNull { it.address == current.sheet }
                        if (sheet == null || pastVotes == null) {
                            Missing()
                        } else {
                            val name = catalog.grid(sheet, voir).rows.firstOrNull { it.candidate == current.candidate }?.name ?: current.candidate.identifier
                            val memberId = voir.person(current.candidate)?.article?.event?.let(ParliamentLinks::memberId)
                            PastVotesPage(sheet, current.candidate, name, pastVotes, reports, memberId)
                        }
                    }
                    is DeciderDestination.Thresholds -> ThresholdsPage(current.platform, columns)
                    DeciderDestination.ClosedPetitions -> ClosedPetitionsPage(catalog.closedPetitions(today), today, columns) {
                        state.open(DeciderDestination.Petition(it.address))
                    }
                }
            }
        }
    }
}

@Composable
private fun Missing() {
    Text(stringResource(Res.string.decider_empty), style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.inkMuted)
}
