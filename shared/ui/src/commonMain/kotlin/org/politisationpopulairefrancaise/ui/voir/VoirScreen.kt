package org.politisationpopulairefrancaise.ui.voir

import org.politisationpopulairefrancaise.ui.components.readingWidth
import org.politisationpopulairefrancaise.ui.components.pageWidth
import org.politisationpopulairefrancaise.ui.voir.parlement.BillApplication
import org.politisationpopulairefrancaise.ui.voir.parlement.BillOfficialVotes
import org.politisationpopulairefrancaise.ui.voir.parlement.PersonOfficialVotesLink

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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.editorial.ContentLookup
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.NextTarget
import org.politisationpopulairefrancaise.core.voir.VoirAxis
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirItem
import org.politisationpopulairefrancaise.ui.components.InfoBox
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfRichRow
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.core.voir.parlement.ParliamentLinks
import org.politisationpopulairefrancaise.ui.voir.parlement.OfficialParliamentCard
import org.politisationpopulairefrancaise.ui.voir.parlement.ParliamentScreen
import org.politisationpopulairefrancaise.ui.voir.parlement.ParliamentState
import org.politisationpopulairefrancaise.core.decider.reel.DeciderSearch
import org.politisationpopulairefrancaise.ui.elections.reel.RealDeciderSheets
import org.politisationpopulairefrancaise.ui.elections.reel.RealPartySheet
import org.politisationpopulairefrancaise.ui.elections.reel.RealPersonSheet
import org.politisationpopulairefrancaise.ui.elections.reel.RealTags

/**
 * "Voir" (vision, pillar 1): what is happening and what the power does, in figures and sourced
 * facts, on three axes that the reader swipes between like the views of the feed: the movement,
 * the power, freedoms and counter-powers. Every list opens a page; the back button (or the
 * system's) closes it. One column on phones, two on tablets, three on wide windows; long pages put
 * their method and their next steps beside the content on wide windows.
 */
@Composable
fun VoirScreen(
    library: ContentLibrary,
    state: VoirState,
    windowClass: WindowClass,
    modifier: Modifier = Modifier,
    onNavigate: (Space) -> Unit = {},
    requests: VoirRequestSession? = null,
    parliament: ParliamentState? = null,
    /**
     * The real sheets of persons and parties of the server (D-277, D-278), when the device holds them: the lists of
     * parties and persons show them in place of the [EXEMPLE] sheets, which stay one link away (demonstration).
     */
    real: RealDeciderSheets? = null,
) {
    val catalog = library.voir
    val compact = windowClass.width == WindowWidthClass.COMPACT
    var glossary by remember { mutableStateOf(false) }
    val ownScope = rememberCoroutineScope()
    val session = requests ?: remember { VoirRequestSession(messaging = null, remote = null, scope = ownScope) }
    // Anonymous error reports written offline leave as soon as "Voir" is shown again with a server.
    LaunchedEffect(session) { session.retryPending() }
    val callbacks = RequestCallbacks(
        createAccount = { onNavigate(Space.MON_ESPACE) },
        openMessages = {
            session.openTeamConversation()
            onNavigate(Space.MESSAGES)
        },
        back = { state.back() },
    )
    val actions = VoirActions(
        open = state::open,
        next = { target ->
            when (target) {
                is NextTarget.ToSpace -> onNavigate(target.space)
                is NextTarget.ToContent -> when {
                    catalog.item(target.address) != null -> state.open(target.address)
                    else -> library.guides.firstOrNull { it.address == target.address }?.let { guide ->
                        library.open(guide)
                        onNavigate(Space.COMPRENDRE)
                    }
                }
            }
        },
        explain = { glossary = true },
        reply = { address -> state.open(VoirDestination.Reply(address)) },
    )
    // The system's back (Android button or gesture, Escape on a computer) closes the open page first.
    SystemBack(enabled = state.stack.isNotEmpty()) { state.back() }

    BoxWithConstraints(modifier.fillMaxSize().background(PpfTheme.palette.surface0)) {
        // Cards of about 300 dp at least: one column on phones, two on tablets and small computer
        // windows, three on wide ones (the side bar and the rail already took their share).
        val columns = when {
            maxWidth < 600.dp -> 1
            maxWidth < 960.dp -> 2
            else -> 3
        }
        // Long pages put their method and their next steps beside the content when there is room.
        val wide = maxWidth >= 900.dp
        Box(Modifier.fillMaxSize().testTag(VoirTags.SCREEN)) {
            val current = state.current
            if (parliament != null && parliament.isOpen) {
                // The parliamentary open data (D-065), with their own stack of pages.
                ParliamentScreen(parliament, voirSheetFor = { id ->
                    // A member (`an:PA…`) or a legislative file (`an-dossier:…`, from the « Applicomètre »).
                    val address = catalog.persons(null).firstOrNull { ParliamentLinks.memberId(it.article.event) == id }?.address
                        ?: catalog.bills().firstOrNull { ParliamentLinks.dossierId(it.article.event) == id }?.address
                    address?.let {
                        {
                            parliament.close()
                            state.open(it)
                        }
                    }
                })
            } else if (current == null) {
                VoirHome(catalog, library.status, state, actions, compact, columns, parliament, real)
            } else {
                key(current) { VoirDetail(current, catalog, state, actions, compact, wide, columns, session, callbacks, parliament, verify = library::checkLookup, real = real) }
            }
        }
    }
    if (glossary) GlossaryDialog(onDismiss = { glossary = false })
}

@Composable
private fun VoirHome(catalog: VoirCatalog, status: LibraryStatus, state: VoirState, actions: VoirActions, compact: Boolean, columns: Int, parliament: ParliamentState?, real: RealDeciderSheets? = null) {
    val axes = VoirAxis.entries
    val pagerState = rememberPagerState(initialPage = state.axis.ordinal) { axes.size }
    // The pillars are the views of the rubric: the shell's text tabs choose one (through the state),
    // a swipe here tells the shell. No second row of tabs on the page (D-245).
    LaunchedEffect(state.axis) { if (pagerState.currentPage != state.axis.ordinal) pagerState.scrollToPage(state.axis.ordinal) }
    LaunchedEffect(pagerState.settledPage) { state.axis = axes[pagerState.settledPage] }
    val padding = if (compact) 16.dp else 24.dp
    Column(Modifier.fillMaxSize()) {
        // The search lines up with the column of the pages below it (PpfPageLayout).
        Column(Modifier.pageWidth().padding(start = padding, end = padding, top = 12.dp)) {
            SearchField(state.query, onChange = { state.query = it }, modifier = Modifier.widthIn(max = PpfTheme.dimens.readingWidth))
            FollowedStrip(catalog, state)
        }
        when {
            state.query.isNotBlank() -> SearchResults(catalog, state, actions, padding, real)
            catalog.isEmpty && status != LibraryStatus.Loading -> Text(
                stringResource(Res.string.voir_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = PpfTheme.palette.inkMuted,
                modifier = Modifier.padding(padding),
            )
            else -> HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), key = { axes[it].tagValue }) { page ->
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = padding, vertical = 12.dp).testTag(VoirTags.page(page))) {
                    Column(Modifier.pageWidth()) {
                        when (axes[page]) {
                            VoirAxis.MOUVEMENT -> MovementAxis(catalog, state, actions, compact, columns)
                            VoirAxis.POUVOIR -> PowerAxis(catalog, state, actions, columns, parliament, real)
                            VoirAxis.LIBERTES -> FreedomsAxis(catalog, state, actions, compact, columns)
                        }
                    }
                }
            }
        }
    }
}

/** Three blocks: the figures, what happened, the movements elsewhere (cover cards); the rest behind rows. */
@Composable
private fun MovementAxis(catalog: VoirCatalog, state: VoirState, actions: VoirActions, compact: Boolean, columns: Int) {
    val figures = catalog.keyFigures(VoirAxis.MOUVEMENT)
    val shown = if (compact) 3 else columns * 2
    SectionHeader(
        stringResource(Res.string.voir_key_figures),
        action = stringResource(Res.string.informer_see_all).takeIf { figures.size > shown },
        actionTag = VoirTags.seeAll("figures"),
        onAction = { state.open(VoirDestination.KeyFigures(VoirAxis.MOUVEMENT)) },
    )
    KeyFigureGrid(figures.take(shown), columns, onOpen = { actions.open(it.address) })
    Spacer(Modifier.height(20.dp))
    val chronology = catalog.chronology()
    SectionHeader(stringResource(Res.string.voir_chronology), action = stringResource(Res.string.informer_see_all), actionTag = VoirTags.seeAll("chronology"), onAction = { state.open(VoirDestination.Chronology) })
    chronology.take(3).forEach { fact -> FactCard(fact, onOpen = { actions.open(fact.address) }) }
    if (catalog.movements.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        SectionHeader(stringResource(Res.string.voir_world), action = stringResource(Res.string.informer_see_all), actionTag = VoirTags.seeAll("world"), onAction = { state.open(VoirDestination.World) })
        Grid(catalog.movements.take(if (compact) 2 else columns), columns) { movement, modifier -> MovementCard(movement, onOpen = { actions.open(movement.address) }, modifier = modifier) }
    }
    Spacer(Modifier.height(20.dp))
    // What the movement obtained (PP-03).
    LinkRow(stringResource(Res.string.victories_open), Lucide.Flag, onClick = { state.open(VoirDestination.Victories) }, modifier = Modifier.testTag(VictoriesTags.OPEN))
    MethodCard(actions)
}

/**
 * Three blocks (D-245): this week in Parliament, the latest sourced facts with their status in
 * words, then « Explorer », one row per list (parties, public persons, texts and the tools).
 */
@Composable
private fun PowerAxis(catalog: VoirCatalog, state: VoirState, actions: VoirActions, columns: Int, parliament: ParliamentState?, real: RealDeciderSheets? = null) {
    // The real sheets replace the [EXEMPLE] ones in the counts as in the lists.
    val realData = real?.data?.takeIf { !state.showExampleSheets }
    if (parliament != null) {
        OfficialParliamentCard(onOpen = parliament::open)
        Spacer(Modifier.height(20.dp))
    }
    SectionHeader(stringResource(Res.string.voir_latest_power))
    catalog.latestAboutPower(if (columns == 1) 3 else 4).forEach { fact -> FactCard(fact, onOpen = { actions.open(fact.address) }, catalog = catalog) }
    Spacer(Modifier.height(20.dp))
    SectionHeader(stringResource(Res.string.informer_explore))
    val partyCount = realData?.parties?.size ?: catalog.parties.size
    if (partyCount > 0) {
        PpfListRow(
            stringResource(Res.string.voir_parties),
            onClick = { state.open(VoirDestination.Parties) },
            modifier = Modifier.testTag(VoirTags.seeAll("parties")),
            icon = Lucide.Landmark,
            detail = partyCount.toString(),
        )
    }
    PpfListRow(
        stringResource(Res.string.voir_people),
        onClick = { state.open(VoirDestination.People) },
        modifier = Modifier.testTag(VoirTags.seeAll("people")),
        icon = Lucide.UsersRound,
        detail = (realData?.persons?.size ?: catalog.persons(null).size).toString(),
    )
    PpfListRow(
        stringResource(Res.string.voir_bills),
        onClick = { state.open(VoirDestination.Bills) },
        modifier = Modifier.testTag(VoirTags.seeAll("bills")),
        icon = Lucide.ScrollText,
        detail = catalog.bills().size.toString(),
    )
    CorrectionsLink(state)
    VerifyLink(state)
    // The association shows its own accounts beside those it asks of the power (PP-01).
    LinkRow(stringResource(Res.string.transp_open), Lucide.Landmark, onClick = { state.open(VoirDestination.Transparency) }, modifier = Modifier.testTag(TransparencyTags.OPEN))
    LinkRow(stringResource(Res.string.press_open), Lucide.Newspaper, onClick = { state.open(VoirDestination.Press) }, modifier = Modifier.testTag(PressTags.OPEN))
    MethodCard(actions)
}

@Composable
private fun FreedomsAxis(catalog: VoirCatalog, state: VoirState, actions: VoirActions, compact: Boolean, columns: Int) {
    val figures = catalog.keyFigures(VoirAxis.LIBERTES)
    val shown = if (compact) 3 else columns * 2
    SectionHeader(
        stringResource(Res.string.voir_counter_powers),
        action = stringResource(Res.string.informer_see_all).takeIf { figures.size > shown },
        actionTag = VoirTags.seeAll("counter-powers"),
        onAction = { state.open(VoirDestination.KeyFigures(VoirAxis.LIBERTES)) },
    )
    KeyFigureGrid(figures.take(shown), columns, onOpen = { actions.open(it.address) })
    Spacer(Modifier.height(20.dp))
    SectionHeader(stringResource(Res.string.voir_liberties), action = stringResource(Res.string.informer_see_all), actionTag = VoirTags.seeAll("liberties"), onAction = { state.open(VoirDestination.Liberties) })
    catalog.liberties().take(3).forEach { fact -> FactCard(fact, onOpen = { actions.open(fact.address) }) }
    val dossiers = catalog.dossiers.filter { it.axis == VoirAxis.LIBERTES }
    if (dossiers.isNotEmpty()) {
        Spacer(Modifier.height(20.dp))
        SectionHeader(stringResource(Res.string.voir_dossiers))
        dossiers.forEach { dossier -> DossierCard(dossier, onOpen = { actions.open(dossier.address) }) }
    }
    Spacer(Modifier.height(20.dp))
    CorrectionsLink(state)
    VerifyLink(state)
    MethodCard(actions)
}

/** How to read the labels: always one touch away. */
@Composable
private fun MethodCard(actions: VoirActions) {
    PpfListRow(
        stringResource(Res.string.voir_method_title),
        onClick = actions.explain,
        modifier = Modifier.testTag(VoirTags.GLOSSARY_OPEN),
        icon = Lucide.ShieldCheck,
    )
}

/** « Vérifier un contenu reçu » (S-141), under the log of corrections. */
@Composable
private fun VerifyLink(state: VoirState) {
    LinkRow(stringResource(Res.string.voir_verify_open), Lucide.ShieldCheck, onClick = { state.open(VoirDestination.Verify) }, modifier = Modifier.testTag(VoirTags.VERIFY_OPEN))
}

@Composable
private fun CorrectionsLink(state: VoirState) {
    LinkRow(stringResource(Res.string.voir_corrections), Lucide.Pencil, onClick = { state.open(VoirDestination.Corrections) }, modifier = Modifier.testTag(VoirTags.CORRECTIONS_OPEN))
}

/** The search field of the space: every word must match, accents and case ignored. */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val label = stringResource(Res.string.voir_search_label)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
        cursorBrush = SolidColor(palette.brand),
        modifier = modifier.fillMaxWidth().testTag(VoirTags.SEARCH).semantics { contentDescription = label },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).background(palette.surface2, MaterialTheme.shapes.small).padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Search, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(stringResource(Res.string.voir_search_hint), style = MaterialTheme.typography.bodyLarge, color = palette.inkSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (value.isNotEmpty()) {
                    PpfIconButton(Lucide.X, stringResource(Res.string.voir_search_clear), onClick = { onChange("") }, modifier = Modifier.testTag(VoirTags.SEARCH_CLEAR))
                }
            }
        },
    )
}

@Composable
private fun SearchResults(catalog: VoirCatalog, state: VoirState, actions: VoirActions, padding: androidx.compose.ui.unit.Dp, real: RealDeciderSheets? = null) {
    // With the real sheets, the [EXEMPLE] persons and parties leave the results and the real ones come in.
    val realData = real?.data?.takeIf { !state.showExampleSheets }
    val results = catalog.search(state.query).filter { realData == null || (it !is VoirItem.OfPerson && it !is VoirItem.OfParty) }
    val realParties = realData?.let { DeciderSearch.parties(it, state.query) }.orEmpty()
    val realPersons = realData?.let { DeciderSearch.persons(it, state.query) }.orEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).testTag(VoirTags.SEARCH_RESULTS)) { Column(Modifier.pageWidth()) {
        Text(stringResource(Res.string.voir_search_results, state.query.trim()), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(12.dp))
        if (results.isEmpty() && realParties.isEmpty() && realPersons.isEmpty()) Text(stringResource(Res.string.voir_search_none), style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.inkMuted)
        Column(Modifier.widthIn(max = PpfTheme.dimens.readingWidth)) {
            realParties.forEach { party -> LinkRow(party.name, Lucide.Landmark, onClick = { state.open(VoirDestination.RealParty(party.slug)) }, modifier = Modifier.testTag(RealTags.party(party.slug))) }
            realPersons.forEach { person -> LinkRow(person.name, Lucide.User, onClick = { state.open(VoirDestination.RealPerson(person.slug)) }, modifier = Modifier.testTag(RealTags.person(person.slug))) }
            results.forEach { item -> ItemRow(item, onClick = { actions.open(item.address) }) }
        }
    } }
}

/** One content of "Voir" on one line: its icon, its title and what it is. */
@Composable
private fun ItemRow(item: VoirItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (icon, subtitle) = describe(item)
    PpfRichRow(
        title = item.title.withoutExample(),
        onClick = onClick,
        modifier = modifier.testTag(VoirTags.card(item.address.identifier)),
        icon = icon,
        detail = subtitle,
        detailLines = 1,
        titleLines = 2,
        example = item.title.isExample(),
    )
}

@Composable
private fun describe(item: VoirItem): Pair<ImageVector, String> = when (item) {
    is VoirItem.OfIndicator -> Lucide.ListChecks to stringResource(Res.string.voir_key_figures)
    is VoirItem.OfFact -> Lucide.Flag to "${stringResource(item.fact.kind.label)} · ${item.fact.dateTextShort}"
    is VoirItem.OfPerson -> Lucide.User to (item.person.function ?: stringResource(Res.string.voir_people))
    is VoirItem.OfParty -> Lucide.Landmark to listOfNotNull(item.party.acronym, stringResource(Res.string.voir_party_kind)).joinToString(" · ")
    is VoirItem.OfText -> Lucide.ScrollText to stringResource(item.text.stage.label)
    is VoirItem.OfMovement -> Lucide.Globe to item.movement.country
    is VoirItem.OfDossier -> Lucide.BookOpen to stringResource(Res.string.voir_dossiers)
}

/** What the user follows, one touch away, above the tabs; the list never leaves the device. */
@Composable
private fun FollowedStrip(catalog: VoirCatalog, state: VoirState) {
    val items = state.followed.mapNotNull(catalog::item)
    if (items.isEmpty()) return
    val palette = PpfTheme.palette
    Spacer(Modifier.height(12.dp))
    Text(stringResource(Res.string.voir_followed), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag(VoirTags.section("followed")), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            val (icon, _) = describe(item)
            Surface(
                onClick = { state.open(item.address) },
                modifier = Modifier.heightIn(min = 44.dp).widthIn(max = 260.dp),
                shape = MaterialTheme.shapes.small,
                color = palette.brandTint,
                contentColor = palette.ink,
            ) {
                Row(Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(item.title.withoutExample(), style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    Text(stringResource(Res.string.voir_followed_private), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun VoirDetail(
    current: VoirDestination,
    catalog: VoirCatalog,
    state: VoirState,
    actions: VoirActions,
    compact: Boolean,
    wide: Boolean,
    columns: Int,
    session: VoirRequestSession,
    callbacks: RequestCallbacks,
    parliament: ParliamentState? = null,
    /** The trusted keys and the local copy of the device, for « Vérifier un contenu » (S-141). */
    verify: () -> ContentLookup? = { null },
    real: RealDeciderSheets? = null,
) {
    val palette = PpfTheme.palette
    val padding = if (compact) 16.dp else 24.dp
    Column(Modifier.fillMaxSize()) {
        // The way back stays in sight however long the page: the back button, then a breadcrumb to the
        // home of the space and its axis.
        Row(Modifier.fillMaxWidth().background(palette.surface0).padding(horizontal = padding - 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.content_back), onClick = { state.back() }, modifier = Modifier.testTag(VoirTags.BACK), tint = palette.ink)
            Spacer(Modifier.width(4.dp))
            PpfTextButton(onClick = { state.home() }, text = stringResource(axisOf(current, catalog, state).label), color = palette.inkMuted)
        }
        HorizontalDivider(color = palette.border)
        Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(padding)) {
        Column(if (wide) Modifier.pageWidth() else Modifier.readingWidth()) {
            when (current) {
                is VoirDestination.Item -> {
                    val item = catalog.item(current.address)
                    when (item) {
                        is VoirItem.OfIndicator -> IndicatorPage(item.indicator, state, wide, actions.next, actions.explain)
                        is VoirItem.OfFact -> {
                            FactPage(item.fact, catalog, state, actions)
                            // A promise that goes through a law: where its measures of application stand (VO-36).
                            if (item.fact.kind == FactKind.PROMISE) {
                                parliament?.let { p -> catalog.textsOf(item.fact).forEach { BillApplication(it, p, Modifier.padding(top = 16.dp), showTitle = true) } }
                            }
                        }
                        is VoirItem.OfPerson -> {
                            // Their votes in the parliamentary open data, when the sheet carries an official identifier (D-065).
                            parliament?.let { PersonOfficialVotesLink(item.person, it, Modifier.padding(bottom = 12.dp)) }
                            PersonPage(item.person, catalog, state, actions, wide)
                        }
                        is VoirItem.OfParty -> PartyPage(item.party, catalog, state, actions, wide, columns)
                        is VoirItem.OfText -> {
                            BillPage(item.text, catalog, state, actions, wide)
                            // Its public ballots, when the bill carries the identifier of its legislative file (D-065).
                            parliament?.let { BillOfficialVotes(item.text, it, Modifier.padding(top = 16.dp)) }
                            // Its measures of application, once promulgated (VO-36).
                            parliament?.let { BillApplication(item.text, it, Modifier.padding(top = 16.dp)) }
                        }
                        is VoirItem.OfMovement -> MovementPage(item.movement)
                        is VoirItem.OfDossier -> DossierPage(item.dossier)
                        null -> Text(stringResource(Res.string.voir_empty), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
                    }
                    // Every content ends with a discreet way to report an error (VO-22).
                    if (item != null) ReportErrorLink(onClick = { state.open(VoirDestination.Report(item.address)) })
                }
                is VoirDestination.Reply -> when (val item = catalog.item(current.address)) {
                    null -> Text(stringResource(Res.string.voir_empty), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
                    else -> ReplyFormPage(item, catalog, session, callbacks)
                }
                is VoirDestination.Report -> when (val item = catalog.item(current.address)) {
                    null -> Text(stringResource(Res.string.voir_empty), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
                    else -> ErrorReportPage(item, session, callbacks)
                }
                VoirDestination.Chronology -> ChronologyPage(catalog, state, actions)
                VoirDestination.Liberties -> LibertiesPage(catalog, state, actions)
                // The real sheets of the server; the [EXEMPLE] ones only where examples are read (the application
                // bundles none); without either, said plainly rather than an empty list.
                VoirDestination.People -> when {
                    real != null && !state.showExampleSheets -> RealPeoplePage(real, state, examples = catalog.persons.isNotEmpty())
                    catalog.persons.isEmpty() -> ServerOnlySheets(stringResource(Res.string.voir_people))
                    else -> {
                        ExamplesHeader(real, state)
                        PeoplePage(catalog, state, actions, columns)
                    }
                }
                VoirDestination.Parties -> when {
                    real != null && !state.showExampleSheets -> RealPartiesPage(real, state, examples = catalog.parties.isNotEmpty())
                    catalog.parties.isEmpty() -> ServerOnlySheets(stringResource(Res.string.voir_parties))
                    else -> {
                        ExamplesHeader(real, state)
                        PartiesPage(catalog, actions, columns)
                    }
                }
                is VoirDestination.RealPerson -> {
                    val person = real?.data?.person(current.slug)
                    if (real != null && person != null) RealPersonSheet(real.data, real.acts, person, realActions(state))
                    else Text(stringResource(Res.string.voir_empty), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
                }
                is VoirDestination.RealParty -> {
                    val party = real?.data?.party(current.slug)
                    if (real != null && party != null) RealPartySheet(real.data, party, realActions(state))
                    else Text(stringResource(Res.string.voir_empty), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
                }
                VoirDestination.Bills -> BillsPage(catalog, actions, columns)
                VoirDestination.World -> WorldPage(catalog, actions, columns)
                VoirDestination.Corrections -> CorrectionsPage(catalog, actions)
                is VoirDestination.KeyFigures -> KeyFiguresPage(catalog, current.axis, actions, columns)
                VoirDestination.Verify -> VerifyPage(verify, catalog, onOpen = { state.open(it) })
                VoirDestination.Transparency -> TransparencyPage(catalog.transparency)
                VoirDestination.Victories -> VictoriesPage(catalog, onOpen = { actions.open(it) }, onNext = actions.next)
                VoirDestination.Press -> PressPage(catalog, onTransparency = { state.open(VoirDestination.Transparency) }, onVictories = { state.open(VoirDestination.Victories) })
            }
        }
        }
    }
}

private fun axisOf(destination: VoirDestination, catalog: VoirCatalog, state: VoirState): VoirAxis = when (destination) {
    is VoirDestination.Item -> catalog.item(destination.address)?.axis ?: state.axis
    VoirDestination.Chronology, VoirDestination.World -> VoirAxis.MOUVEMENT
    VoirDestination.People, VoirDestination.Parties, VoirDestination.Bills -> VoirAxis.POUVOIR
    is VoirDestination.RealPerson, is VoirDestination.RealParty -> VoirAxis.POUVOIR
    VoirDestination.Liberties -> VoirAxis.LIBERTES
    VoirDestination.Corrections -> state.axis
    is VoirDestination.KeyFigures -> destination.axis
    is VoirDestination.Reply -> catalog.item(destination.address)?.axis ?: state.axis
    is VoirDestination.Report -> catalog.item(destination.address)?.axis ?: state.axis
    VoirDestination.Verify -> state.axis
    VoirDestination.Transparency -> VoirAxis.POUVOIR
    VoirDestination.Victories -> VoirAxis.MOUVEMENT
    VoirDestination.Press -> VoirAxis.POUVOIR
}
