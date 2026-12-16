package org.politisationpopulairefrancaise.ui.endirect

import org.politisationpopulairefrancaise.ui.components.readingWidth
import org.politisationpopulairefrancaise.ui.components.pageWidth
import androidx.compose.foundation.background
import androidx.compose.runtime.remember
import org.politisationpopulairefrancaise.core.endirect.LiveBlock
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import org.politisationpopulairefrancaise.core.endirect.LiveNow
import org.politisationpopulairefrancaise.core.endirect.LiveNowKind
import org.politisationpopulairefrancaise.ui.components.PpfBackLink
import org.politisationpopulairefrancaise.ui.components.PpfFilterWord
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfMeaningLabel
import org.politisationpopulairefrancaise.ui.components.PpfRichRow
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfTextTab
import org.politisationpopulairefrancaise.ui.components.PpfTextTabs
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.components.color
import org.politisationpopulairefrancaise.ui.components.ink
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.RevendicationStatus
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.core.voir.VoirAlert
import org.politisationpopulairefrancaise.core.voir.VoirAxis
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.content.FeedPost
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.feed.LIVE_TOPIC
import org.politisationpopulairefrancaise.ui.feed.RelativeTime
import org.politisationpopulairefrancaise.ui.feed.label
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.statusLabelResource
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.FactCard
import org.politisationpopulairefrancaise.ui.voir.Grid
import org.politisationpopulairefrancaise.ui.voir.KeyFigureGrid
import org.politisationpopulairefrancaise.ui.voir.SectionHeader
import org.politisationpopulairefrancaise.ui.voir.VoirState

/** Test tags of "En direct". */
object EnDirectTags {
    const val SCREEN = "en-direct-screen"
    const val LIVE = "en-direct-live"
    const val ALERTS = "en-direct-alerts"
    const val FIGURES = "en-direct-figures"
    const val FIGURES_MORE = "en-direct-figures-more"
    const val UPCOMING = "en-direct-upcoming"
    const val HEADLINE = "en-direct-headline"
    const val NEWS = "en-direct-news"
    const val CHRONOLOGY = "en-direct-chronology"
    const val CHRONOLOGY_MORE = "en-direct-chronology-more"

    /** The red frame « En ce moment », its filter word, its sheet and the line shown when the choice hides everything. */
    const val NOW = "en-direct-now"
    const val NOW_FILTER = "en-direct-now-filter"
    const val NOW_SHEET = "en-direct-now-sheet"
    const val NOW_ALL = "en-direct-now-all"
    const val NOW_NEAR = "en-direct-now-near"
    const val NOW_HIDDEN = "en-direct-now-hidden"

    /** The blue frame of the countdown, the block « À la une », its « Tout voir », the board behind it and its way back. */
    const val COUNTDOWN = "en-direct-countdown"
    const val TOP = "en-direct-top"
    const val SEE_ALL = "en-direct-see-all"
    const val IN_FIGURES = "en-direct-in-figures"
    const val BOARD = "en-direct-board"
    const val BACK = "en-direct-back"
    fun alert(index: Int) = "en-direct-alert-$index"
    fun news(id: String) = "en-direct-news-$id"
    fun nowItem(index: Int) = "en-direct-now-item-$index"
    fun nowDot(index: Int) = "en-direct-now-dot-$index"
    fun nowKind(kind: LiveNowKind) = "en-direct-now-kind-${kind.id}"
    fun top(index: Int) = "en-direct-top-$index"
}

/**
 * "En direct", the landing screen of the application (decision of the owner, 15 December 2026,
 * D-245): three blocks and no more. The red frame « En ce moment », a carousel of at most five
 * things happening right now, which disappears when nothing is happening; the blue frame of the
 * countdown to the presidential election; « À la une », three rows. Everything the screen showed
 * before (the views, the blocks one composes, their setting) lives one touch away behind
 * « Tout voir »: nothing disappeared (D-210).
 *
 * [upcoming] is the place of the coming mobilisations, filled by the agenda of "Agir".
 */
@Composable
fun EnDirectScreen(
    library: ContentLibrary,
    voir: VoirState,
    modifier: Modifier = Modifier,
    onNavigate: (Space) -> Unit = {},
    upcoming: (@Composable (Modifier) -> Unit)? = null,
    /** « Cette semaine au Parlement » (VO-31), filled by `ParliamentWeekSlot`; nothing when null. */
    parliamentWeek: (@Composable (Modifier) -> Unit)? = null,
    /** « Décider ensemble » (MVP 1, jalon 3): demands, official petitions, Pacte, filled by `DeciderHighlights`. */
    decider: (@Composable (Modifier) -> Unit)? = null,
    now: () -> Long = ::currentEpochSeconds,
    /** How the person composed the page (views, blocks, what « En ce moment » shows); in memory when null (tests, previews). */
    board: LiveBoardState? = null,
    /** « Appels qui pressent », filled by `UrgentCallsBlock`; the block is not offered when null. */
    calls: (@Composable (Modifier) -> Unit)? = null,
    /** « Mes rappels », filled by `RemindersBlock`; the block is not offered when null. */
    reminders: (@Composable (Modifier) -> Unit)? = null,
    /** « Le cap du mouvement », filled by `LatestCapBlock`; not offered when null. */
    cap: (@Composable (Modifier) -> Unit)? = null,
    /** « Mes élus », filled by `MyElusBlock`; not offered when null. */
    elus: (@Composable (Modifier) -> Unit)? = null,
    /** Asks every source of the page for its news; no button when null. */
    onRefresh: (() -> Unit)? = null,
    /** Whether the data saver mode is on: no automatic refresh then (the button stays). */
    dataSaver: () -> Boolean = { false },
    /** What other rubrics know is happening now (the ongoing mobilisations of the agenda: [ongoingEntries]). */
    happening: List<LiveNowEntry> = emptyList(),
    /** Rows other rubrics put first in « À la une » (the next mobilisation, the call that presses). */
    headlines: List<LiveHeadline> = emptyList(),
    /** The commune or department of the person, for « Près de chez moi seulement »; unknown when null. */
    territory: String? = null,
) {
    val boardState = board ?: remember { LiveBoardState(null) }
    // « En direct » stays alive: its sources are asked again every few minutes while it is on screen.
    onRefresh?.let { LiveAutoRefresh(it, dataSaver) }
    val catalog = library.voir
    val nowSeconds = now()
    val today = CivilDate.fromEpochSeconds(nowSeconds)
    fun openInVoir(address: ContentAddress, axis: VoirAxis) {
        voir.home(axis)
        voir.open(address)
        onNavigate(Space.VOIR)
    }
    val live = library.posts.filter { LIVE_TOPIC in it.topics }.take(3)
    val news = library.posts.filter { it.editorial && LIVE_TOPIC !in it.topics }.take(3)
    val alerts = VoirAlert.of(catalog, today)
    val figures = catalog.keyFigures(VoirAxis.MOUVEMENT).take(4)
    val chronology = catalog.chronology().take(3)
    val headline = headlineOf(library.revendications)
    var showBoard by rememberSaveable { mutableStateOf(false) }
    var choosingNow by remember { mutableStateOf(false) }
    SystemBack(enabled = showBoard) { showBoard = false }

    // What is happening right now: the live posts, the votes and court decisions of the day, and what other rubrics bring.
    val voteToday = stringResource(Res.string.live_alert_vote_today)
    val decisionToday = stringResource(Res.string.informer_now_decision_today)
    val entries = happening +
        liveNowFromPosts(library.posts) { onNavigate(Space.FIL) } +
        liveNowFromVoir(catalog, today, voteToday, decisionToday) { address, axis -> openInVoir(address, axis) }
    val happeningNow = LiveNow.shown(entries.map { it.item }, nowSeconds)
    val shownNow = LiveNow.shown(entries.map { it.item }, nowSeconds, boardState.board.now, territory)
    val openNow: Map<String, () -> Unit> = entries.associate { it.item.id to it.open }

    // « À la une »: what other rubrics put first, then the next alert, the demand of the moment, the latest post of PPF.
    val top: List<LiveHeadline> = buildList {
        addAll(headlines)
        alerts.firstOrNull()?.let { add(headlineOf(it) { address, axis -> openInVoir(address, axis) }) }
        headline?.let { demand ->
            add(
                LiveHeadline("demand-" + demand.address.identifier, Lucide.Megaphone, demand.title, stringResource(Res.string.live_headline_demand)) {
                    library.openRevendication(demand)
                    onNavigate(Space.REVENDICATIONS)
                },
            )
        }
        news.firstOrNull()?.let { post ->
            add(LiveHeadline("post-" + post.id, Lucide.Newspaper, post.text, RelativeTime.between(post.event.createdAt, nowSeconds).label(), post.example) { onNavigate(Space.FIL) })
        }
        alerts.drop(1).forEach { add(headlineOf(it) { address, axis -> openInVoir(address, axis) }) }
    }.distinctBy { it.id }.take(MAX_HEADLINES)

    BoxWithConstraints(modifier.fillMaxSize().background(PpfTheme.palette.surface0)) {
        val compact = maxWidth < 600.dp
        val twoColumns = maxWidth >= 900.dp
        val padding = if (compact) 16.dp else 24.dp

        val alertsBlock: @Composable ColumnScope.() -> Unit = {
            Section(stringResource(Res.string.live_alerts), EnDirectTags.ALERTS) {
                if (alerts.isEmpty()) Text(stringResource(Res.string.live_alerts_none), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkSubtle)
                alerts.forEachIndexed { index, alert ->
                    AlertRow(alert, Modifier.testTag(EnDirectTags.alert(index)), divider = index < alerts.lastIndex) {
                        when (alert) {
                            is VoirAlert.UpcomingVote -> openInVoir(alert.text.address, VoirAxis.POUVOIR)
                            is VoirAlert.ProtestBan -> openInVoir(alert.fact.address, VoirAxis.LIBERTES)
                        }
                    }
                }
            }
        }
        val figuresBlock: @Composable ColumnScope.() -> Unit = {
            if (figures.isEmpty()) EmptyBlock(stringResource(Res.string.live_key_figures), stringResource(Res.string.live_figures_none), EnDirectTags.FIGURES)
            if (figures.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().testTag(EnDirectTags.FIGURES)) {
                    SectionHeader(
                        stringResource(Res.string.live_key_figures),
                        action = stringResource(Res.string.live_see_voir),
                        actionTag = EnDirectTags.FIGURES_MORE,
                        onAction = {
                            voir.home(VoirAxis.MOUVEMENT)
                            onNavigate(Space.VOIR)
                        },
                    )
                    KeyFigureGrid(figures, if (compact) 1 else 2, onOpen = { openInVoir(it.address, VoirAxis.MOUVEMENT) })
                }
            }
        }
        val upcomingBlock: @Composable ColumnScope.() -> Unit = {
            Section(stringResource(Res.string.live_upcoming), EnDirectTags.UPCOMING) {
                if (upcoming != null) {
                    upcoming(Modifier.fillMaxWidth())
                } else {
                    Text(stringResource(Res.string.live_upcoming_soon), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted)
                }
            }
        }
        val headlineBlock: @Composable ColumnScope.() -> Unit = {
            if (headline == null) EmptyBlock(stringResource(Res.string.live_headline), stringResource(Res.string.live_headline_none), EnDirectTags.HEADLINE)
            if (headline != null) {
                Section(stringResource(Res.string.live_headline_demand), EnDirectTags.HEADLINE) {
                    HeadlineRow(headline) {
                        library.openRevendication(headline)
                        onNavigate(Space.REVENDICATIONS)
                    }
                }
            }
        }
        val liveBlock: @Composable ColumnScope.() -> Unit = {
            if (live.isEmpty()) EmptyBlock(stringResource(Res.string.live_block_en_cours), stringResource(Res.string.live_live_none), EnDirectTags.LIVE)
            if (live.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().testTag(EnDirectTags.LIVE)) {
                    PpfMeaningLabel(PpfMeaning.URGENT, stringResource(Res.string.live_block_en_cours), Modifier.heightIn(min = 44.dp))
                    live.forEachIndexed { index, post ->
                        PostRow(post, nowSeconds, live = true, divider = index < live.lastIndex, onOpen = { onNavigate(Space.FIL) })
                    }
                }
            }
        }
        val newsBlock: @Composable ColumnScope.() -> Unit = {
            if (news.isEmpty()) EmptyBlock(stringResource(Res.string.live_news), stringResource(Res.string.live_news_none), EnDirectTags.NEWS)
            if (news.isNotEmpty()) {
                Section(stringResource(Res.string.live_news), EnDirectTags.NEWS) {
                    news.forEachIndexed { index, post ->
                        PostRow(post, nowSeconds, live = false, divider = index < news.lastIndex, onOpen = { onNavigate(Space.FIL) }, modifier = Modifier.testTag(EnDirectTags.news(post.id.take(8))))
                    }
                }
            }
        }
        val chronologyBlock: @Composable ColumnScope.() -> Unit = {
            if (chronology.isEmpty()) EmptyBlock(stringResource(Res.string.live_chronology), stringResource(Res.string.live_chronology_none), EnDirectTags.CHRONOLOGY)
            if (chronology.isNotEmpty()) {
                Column(Modifier.fillMaxWidth().testTag(EnDirectTags.CHRONOLOGY)) {
                    SectionHeader(
                        stringResource(Res.string.live_chronology),
                        action = stringResource(Res.string.live_chronology_open),
                        actionTag = EnDirectTags.CHRONOLOGY_MORE,
                        onAction = {
                            voir.home(VoirAxis.MOUVEMENT)
                            voir.open(org.politisationpopulairefrancaise.ui.voir.VoirDestination.Chronology)
                            onNavigate(Space.VOIR)
                        },
                    )
                    Grid(chronology, 1) { fact, itemModifier -> FactCard(fact, onOpen = { openInVoir(fact.address, VoirAxis.MOUVEMENT) }, modifier = itemModifier) }
                }
            }
        }

        val renderers: Map<LiveBlock, @Composable ColumnScope.() -> Unit> = buildMap {
            put(LiveBlock.LIVE, liveBlock)
            put(LiveBlock.ALERTS, alertsBlock)
            put(LiveBlock.UPCOMING, upcomingBlock)
            calls?.let { slot -> put(LiveBlock.CALLS) { Section(stringResource(Res.string.live_block_appels), LiveBoardTags.block(LiveBlock.CALLS)) { slot(Modifier.fillMaxWidth()) } } }
            decider?.let { slot -> put(LiveBlock.DECIDER) { slot(Modifier.fillMaxWidth()) } }
            put(LiveBlock.HEADLINE, headlineBlock)
            put(LiveBlock.FIGURES, figuresBlock)
            parliamentWeek?.let { slot -> put(LiveBlock.PARLIAMENT) { slot(Modifier.fillMaxWidth()) } }
            reminders?.let { slot -> put(LiveBlock.REMINDERS) { Section(stringResource(Res.string.live_block_rappels), LiveBoardTags.block(LiveBlock.REMINDERS)) { slot(Modifier.fillMaxWidth()) } } }
            cap?.let { slot -> put(LiveBlock.CAP) { Section(stringResource(Res.string.live_block_cap), LiveBoardTags.block(LiveBlock.CAP)) { slot(Modifier.fillMaxWidth()) } } }
            elus?.let { slot -> put(LiveBlock.ELUS) { Section(stringResource(Res.string.live_block_elus), LiveBoardTags.block(LiveBlock.ELUS)) { slot(Modifier.fillMaxWidth()) } } }
            put(LiveBlock.NEWS, newsBlock)
            put(LiveBlock.CHRONOLOGY, chronologyBlock)
        }
        val shown = boardState.board.selected.blocks.filter { it in renderers }

        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).testTag(EnDirectTags.SCREEN)) {
            if (!showBoard) {
                // The landing screen: three blocks and no more.
                Column(Modifier.padding(padding).readingWidth(), verticalArrangement = Arrangement.spacedBy(PpfTheme.spacing.md)) {
                    if (shownNow.isNotEmpty()) {
                        NowFrame(shownNow, nowSeconds, boardState.board.now, onChoose = { choosingNow = true }, onOpen = { openNow[it.id]?.invoke() })
                    } else if (happeningNow.isNotEmpty()) {
                        // Things are happening, but none of the kinds the person kept: one quiet line to change the choice.
                        Row(Modifier.fillMaxWidth().testTag(EnDirectTags.NOW_HIDDEN), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Res.string.informer_now_hidden), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted, modifier = Modifier.weight(1f))
                            PpfFilterWord(stringResource(Res.string.informer_now_change), { choosingNow = true }, Modifier.testTag(EnDirectTags.NOW_FILTER))
                        }
                    }
                    CountdownFrame(today) { onNavigate(Space.DECIDER) }
                    Column(Modifier.fillMaxWidth().testTag(EnDirectTags.TOP)) {
                        PpfSectionHeader(
                            stringResource(Res.string.live_headline),
                            actionLabel = stringResource(Res.string.informer_see_all),
                            onAction = { showBoard = true },
                            modifier = Modifier.testTag(EnDirectTags.SEE_ALL),
                        )
                        if (top.isEmpty()) {
                            val empty = if (catalog.isEmpty && library.posts.isEmpty() && library.status != LibraryStatus.Loading) Res.string.live_empty else Res.string.informer_top_none
                            Text(stringResource(empty), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(vertical = 12.dp))
                        }
                        top.forEachIndexed { index, row ->
                            PpfRichRow(
                                title = row.title,
                                onClick = row.open,
                                icon = row.icon,
                                iconTint = row.meaning?.color() ?: PpfTheme.palette.brand,
                                overline = row.detail,
                                overlineColor = row.meaning?.ink() ?: PpfTheme.palette.inkMuted,
                                example = row.example,
                                modifier = Modifier.testTag(EnDirectTags.top(index)),
                            )
                        }
                        // What the rest of the page holds, one touch away.
                        PpfListRow(
                            title = stringResource(Res.string.informer_in_figures),
                            onClick = {
                                voir.home(VoirAxis.MOUVEMENT)
                                onNavigate(Space.VOIR)
                            },
                            icon = Lucide.Eye,
                            modifier = Modifier.testTag(EnDirectTags.IN_FIGURES),
                        )
                        PpfListRow(
                            title = stringResource(Res.string.informer_board),
                            detail = stringResource(Res.string.informer_board_detail),
                            onClick = { showBoard = true },
                            icon = Lucide.SlidersHorizontal,
                            divider = false,
                            modifier = Modifier.testTag(EnDirectTags.BOARD),
                        )
                    }
                }
                return@Column
            }

            // Behind « Tout voir »: the whole board, its views and its setting, as before.
            Row(Modifier.padding(start = padding, end = padding, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PpfBackLink(stringResource(Res.string.space_en_direct), { showBoard = false }, Modifier.testTag(EnDirectTags.BACK))
                Spacer(Modifier.weight(1f))
                onRefresh?.let { refresh ->
                    PpfIconButton(Lucide.RefreshCw, stringResource(Res.string.live_refresh), refresh, Modifier.testTag(LiveBoardTags.REFRESH))
                }
                PpfIconButton(
                    Lucide.SlidersHorizontal,
                    stringResource(Res.string.live_customize_description),
                    { boardState.editing = !boardState.editing },
                    Modifier.testTag(LiveBoardTags.CUSTOMIZE),
                    selected = boardState.editing,
                )
            }
            // The views: the ready-made ones, then the personal ones; one touch to switch.
            val views = boardState.board.views
            PpfTextTabs(
                tabs = views.map { PpfTextTab(labelOf(it), LiveBoardTags.view(it.id)) },
                selected = views.indexOfFirst { it.id == boardState.board.selected.id }.coerceAtLeast(0),
                onSelect = { boardState.select(views[it].id) },
                modifier = Modifier.testTag(LiveBoardTags.VIEWS),
            )
            HorizontalDivider(color = PpfTheme.palette.border)
            Column(Modifier.padding(padding)) {
                if (boardState.editing) {
                    LiveBoardEditor(boardState, Modifier.widthIn(max = 760.dp), available = renderers.keys)
                    Spacer(Modifier.height(24.dp))
                }
                if (catalog.isEmpty && library.posts.isEmpty() && library.status != LibraryStatus.Loading) {
                    Text(stringResource(Res.string.live_empty), style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.inkMuted)
                    return@Column
                }
                if (shown.isEmpty()) {
                    Text(stringResource(Res.string.live_view_empty), style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.inkMuted)
                    return@Column
                }
                if (twoColumns) {
                    // Wide windows: the figures and the facts on the left, what moves on the right, each in the chosen order.
                    Row(Modifier.pageWidth(), horizontalArrangement = Arrangement.spacedBy(32.dp)) {
                        Column(Modifier.weight(1.4f), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            shown.filter { it in WIDE_BLOCKS }.forEach { block -> renderers.getValue(block)() }
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                            shown.filterNot { it in WIDE_BLOCKS }.forEach { block -> renderers.getValue(block)() }
                        }
                    }
                } else {
                    Column(Modifier.readingWidth(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
                        shown.forEach { block -> renderers.getValue(block)() }
                    }
                }
            }
        }

        if (choosingNow) {
            NowFilterSheet(compact, boardState.board.now, territory != null, onChange = boardState::setNow, onDismiss = { choosingNow = false })
        }
    }
}

/** « À la une » never shows more than three rows (decision of the owner, 15 December 2026). */
const val MAX_HEADLINES: Int = 3

/** The blocks of the wide column of large windows. */
private val WIDE_BLOCKS: Set<LiveBlock> = setOf(LiveBlock.ALERTS, LiveBlock.FIGURES, LiveBlock.CHRONOLOGY)

/** A block the person chose that has nothing to show yet: its title and one line. */
@Composable
private fun EmptyBlock(title: String, text: String, tag: String) {
    Section(title, tag) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.inkSubtle)
    }
}

/** The demand of the moment: a campaign first, then a demand kept, then a very supported one (MA-05). */
internal fun headlineOf(demands: List<Article>): Article? {
    val order = listOf(RevendicationStatus.CAMPAGNE, RevendicationStatus.RETENUE, RevendicationStatus.TRES_SOUTENUE)
    return order.firstNotNullOfOrNull { status -> demands.firstOrNull { it.status == status } }
}

@Composable
private fun Section(title: String, tag: String, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().testTag(tag)) {
        SectionHeader(title)
        content()
    }
}

/** What an alert says in words: what it is and when, then what it concerns. */
@Composable
private fun alertWords(alert: VoirAlert): Pair<String, String> = when (alert) {
    is VoirAlert.UpcomingVote -> Pair(
        when (alert.daysLeft) {
            0 -> stringResource(Res.string.live_alert_vote_today)
            1 -> stringResource(Res.string.live_alert_vote_tomorrow)
            else -> stringResource(Res.string.live_alert_vote, alert.daysLeft)
        },
        stringResource(Res.string.live_alert_vote_text, alert.vote.label, alert.vote.date.toFrenchShort()),
    )
    is VoirAlert.ProtestBan -> Pair(
        stringResource(Res.string.live_alert_ban),
        stringResource(Res.string.live_alert_ban_text, alert.fact.date.toFrenchShort(), alert.fact.place ?: ""),
    )
}

private fun titleOf(alert: VoirAlert): String = when (alert) {
    is VoirAlert.UpcomingVote -> alert.text.title
    is VoirAlert.ProtestBan -> alert.fact.title
}

/** An alert as a row of « À la une ». */
@Composable
private fun headlineOf(alert: VoirAlert, open: (ContentAddress, VoirAxis) -> Unit): LiveHeadline {
    val (kind, _) = alertWords(alert)
    return when (alert) {
        is VoirAlert.UpcomingVote -> LiveHeadline("alert-" + alert.text.address.identifier, Lucide.Vote, titleOf(alert).withoutExampleMarker(), kind, titleOf(alert).isExample(), PpfMeaning.POLITICS) { open(alert.text.address, VoirAxis.POUVOIR) }
        is VoirAlert.ProtestBan -> LiveHeadline("alert-" + alert.fact.address.identifier, Lucide.Ban, titleOf(alert).withoutExampleMarker(), kind, titleOf(alert).isExample(), PpfMeaning.URGENT) { open(alert.fact.address, VoirAxis.LIBERTES) }
    }
}

/** One alert: what it is and when in red, its title, what it concerns; touching it opens the content. */
@Composable
private fun AlertRow(alert: VoirAlert, modifier: Modifier = Modifier, divider: Boolean = true, onOpen: () -> Unit) {
    val (kind, detail) = alertWords(alert)
    val title = titleOf(alert)
    PpfRichRow(
        title = title.withoutExampleMarker(),
        onClick = onOpen,
        modifier = modifier,
        icon = if (alert is VoirAlert.UpcomingVote) Lucide.Vote else Lucide.Ban,
        iconTint = PpfTheme.palette.accent,
        overline = kind,
        overlineColor = PpfTheme.palette.accentInk,
        detail = detail,
        example = title.isExample(),
        divider = divider,
    )
}

/** The demand of the moment, with its status in words. */
@Composable
private fun HeadlineRow(demand: Article, onOpen: () -> Unit) {
    PpfRichRow(
        title = demand.title.withoutExampleMarker(),
        onClick = onOpen,
        icon = Lucide.Megaphone,
        overline = demand.status?.let { stringResource(statusLabelResource(it)) },
        overlineColor = PpfTheme.palette.brand,
        detail = demand.summary,
        detailLines = 3,
        titleLines = 4,
        example = demand.title.isExample(),
        divider = false,
    )
}

/** A short post: how long ago, its text, and the [EXEMPLE] mark when it carries the marker. */
@Composable
private fun PostRow(post: FeedPost, nowSeconds: Long, live: Boolean, divider: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    PpfRichRow(
        title = post.text,
        onClick = onOpen,
        modifier = modifier,
        overline = RelativeTime.between(post.event.createdAt, nowSeconds).label(),
        overlineColor = if (live) PpfTheme.palette.accentInk else PpfTheme.palette.inkMuted,
        titleLines = 4,
        example = post.example,
        divider = divider,
    )
}

private const val EXAMPLE_MARKER = "[EXEMPLE]"

internal fun String.isExample(): Boolean = trimStart().startsWith(EXAMPLE_MARKER)

internal fun String.withoutExampleMarker(): String = trimStart().removePrefix(EXAMPLE_MARKER).trim()
