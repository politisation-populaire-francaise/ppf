package org.politisationpopulairefrancaise.ui.endirect

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.agenda.Mobilization
import org.politisationpopulairefrancaise.core.agir.agenda.MobilizationType
import org.politisationpopulairefrancaise.core.agir.agenda.OngoingMobilizations
import org.politisationpopulairefrancaise.core.agir.engagement.Engagement
import org.politisationpopulairefrancaise.core.endirect.LiveNowFilter
import org.politisationpopulairefrancaise.core.endirect.LiveNowItem
import org.politisationpopulairefrancaise.core.endirect.LiveNowKind
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.VoirAxis
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.PpfCarouselDots
import org.politisationpopulairefrancaise.ui.components.PpfFilterWord
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfMeaningLabel
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.color
import org.politisationpopulairefrancaise.ui.components.ink
import org.politisationpopulairefrancaise.ui.components.tint
import org.politisationpopulairefrancaise.ui.content.FeedPost
import org.politisationpopulairefrancaise.ui.feed.LIVE_TOPIC
import org.politisationpopulairefrancaise.ui.feed.RelativeTime
import org.politisationpopulairefrancaise.ui.feed.label
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.AdaptivePanel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** One thing happening now and what touching it opens. */
class LiveNowEntry(val item: LiveNowItem, val open: () -> Unit)

/**
 * One row of « À la une »: its [title], a short [detail] above it (what it is, when), the colour of
 * its meaning when it has one, and what touching it opens.
 */
class LiveHeadline(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val detail: String? = null,
    val example: Boolean = false,
    val meaning: PpfMeaning? = null,
    val open: () -> Unit,
)

/** How long a post tagged « en direct » counts as happening now: it has a start (its publication) and an end. */
const val LIVE_POST_SECONDS: Long = 24 * 3_600L

private const val DAY_SECONDS: Long = 86_400L
private const val STRIKE_TOPIC = "greve"

/** The posts tagged « en direct »: a strike when they carry its topic, a mobilisation otherwise. */
internal fun liveNowFromPosts(posts: List<FeedPost>, open: () -> Unit): List<LiveNowEntry> =
    posts.filter { LIVE_TOPIC in it.topics }.map { post ->
        LiveNowEntry(
            LiveNowItem(
                id = "post-" + post.id,
                kind = if (STRIKE_TOPIC in post.topics) LiveNowKind.STRIKE else LiveNowKind.MOBILISATION,
                title = post.text,
                start = post.event.createdAt,
                end = post.event.createdAt + LIVE_POST_SECONDS,
                example = post.example,
            ),
            open,
        )
    }

/** From « Voir »: the votes planned today in Parliament and the court decisions dated today. */
internal fun liveNowFromVoir(
    catalog: VoirCatalog,
    today: CivilDate,
    voteToday: String,
    decisionToday: String,
    open: (ContentAddress, VoirAxis) -> Unit,
): List<LiveNowEntry> {
    val dayStart = today.toEpochDays() * DAY_SECONDS
    val votes = catalog.texts.filter { it.nextVote?.date == today && !it.stage.closed }.map { text ->
        LiveNowEntry(
            LiveNowItem("vote-" + text.address.identifier, LiveNowKind.PARLIAMENT, text.title.withoutExampleMarker(), dayStart, dayStart + DAY_SECONDS, detail = voteToday, example = text.title.isExample()),
        ) { open(text.address, VoirAxis.POUVOIR) }
    }
    val decisions = catalog.facts.filter { it.date == today && (it.kind == FactKind.CASE || it.recourse != null) }.map { fact ->
        LiveNowEntry(
            LiveNowItem("fact-" + fact.address.identifier, LiveNowKind.JUSTICE, fact.title.withoutExampleMarker(), dayStart, dayStart + DAY_SECONDS, place = fact.place, detail = decisionToday, example = fact.title.isExample()),
        ) { open(fact.address, fact.axis) }
    }
    return votes + decisions
}

/**
 * The ongoing mobilisations of the agenda as things happening now (for the shell, which holds the
 * agenda): a strike is a strike, everything else a mobilisation; each one ends when the agenda says.
 */
fun ongoingEntries(mobilizations: List<Mobilization>, now: Long, open: (Mobilization) -> Unit): List<LiveNowEntry> =
    OngoingMobilizations.of(mobilizations, now).all.map { mobilization ->
        LiveNowEntry(
            LiveNowItem(
                id = "agenda-" + mobilization.identifier,
                kind = if (mobilization.type == MobilizationType.GREVE) LiveNowKind.STRIKE else LiveNowKind.MOBILISATION,
                title = mobilization.title.withoutExampleMarker(),
                start = mobilization.start,
                end = mobilization.endsAt,
                place = listOf(mobilization.location, mobilization.territory).filter { it.isNotBlank() }.distinct().joinToString(", ").ifEmpty { null },
                example = mobilization.example,
            ),
        ) { open(mobilization) }
    }

internal fun kindLabel(kind: LiveNowKind): StringResource = when (kind) {
    LiveNowKind.MOBILISATION -> Res.string.informer_now_kind_mobilisation
    LiveNowKind.STRIKE -> Res.string.informer_now_kind_strike
    LiveNowKind.PARLIAMENT -> Res.string.informer_now_kind_parliament
    LiveNowKind.JUSTICE -> Res.string.informer_now_kind_justice
}

internal fun kindChoice(kind: LiveNowKind): StringResource = when (kind) {
    LiveNowKind.MOBILISATION -> Res.string.informer_now_choice_mobilisation
    LiveNowKind.STRIKE -> Res.string.informer_now_choice_strike
    LiveNowKind.PARLIAMENT -> Res.string.informer_now_choice_parliament
    LiveNowKind.JUSTICE -> Res.string.informer_now_choice_justice
}

/**
 * The red frame « En ce moment »: one thing per page, swiped sideways, with the dots of its pages
 * and the quiet word that opens the choice of what it shows. Never drawn with no item.
 */
@Composable
internal fun NowFrame(items: List<LiveNowItem>, nowSeconds: Long, filter: LiveNowFilter, onChoose: () -> Unit, onOpen: (LiveNowItem) -> Unit, modifier: Modifier = Modifier) {
    if (items.isEmpty()) return
    val meaning = PpfMeaning.URGENT
    val pager = rememberPagerState(pageCount = { items.size })
    val scope = rememberCoroutineScope()
    val filterWord = stringResource(if (filter.isAll) Res.string.informer_now_all else Res.string.informer_now_some)
    val filterDescription = stringResource(Res.string.informer_now_filter_description, filterWord)
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(meaning.tint()).testTag(EnDirectTags.NOW)) {
        Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            PpfMeaningLabel(meaning, stringResource(Res.string.informer_now_title), Modifier.weight(1f).semantics { heading() })
            PpfFilterWord(filterWord, onChoose, Modifier.testTag(EnDirectTags.NOW_FILTER), color = meaning.ink(), description = filterDescription)
        }
        HorizontalPager(state = pager, verticalAlignment = Alignment.Top, key = { items[it].id }) { page ->
            val item = items[page]
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.Button) { onOpen(item) }
                    .heightIn(min = 64.dp)
                    .padding(start = 18.dp, end = 18.dp, bottom = 8.dp)
                    .testTag(EnDirectTags.nowItem(page)),
            ) {
                if (item.example) {
                    ExampleBadge()
                    Spacer(Modifier.height(4.dp))
                }
                Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = PpfTheme.palette.ink, maxLines = 3, minLines = if (items.size > 1) 2 else 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(4.dp))
                val words = listOfNotNull(
                    stringResource(kindLabel(item.kind)),
                    item.place,
                    item.detail ?: RelativeTime.between(item.start, nowSeconds).label(),
                )
                Text(words.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
        if (items.size > 1) {
            PpfCarouselDots(
                count = items.size,
                selected = pager.currentPage,
                onSelect = { scope.launch { pager.animateScrollToPage(it) } },
                pageDescription = { stringResource(Res.string.informer_now_page, it + 1, items.size) },
                modifier = Modifier.align(Alignment.CenterHorizontally),
                color = meaning.color(),
                tagFor = EnDirectTags::nowDot,
            )
        } else {
            Spacer(Modifier.height(8.dp))
        }
    }
}

/**
 * The blue frame of the countdown: how many days to the first round of the presidential election
 * (then to the second), the date as announced, and the way to the comparison of candidates.
 * Nothing once the second round is past.
 */
@Composable
internal fun CountdownFrame(today: CivilDate, modifier: Modifier = Modifier, onOpen: () -> Unit) {
    val first = Engagement.PRESIDENTIAL_FIRST_ROUND
    val second = Engagement.PRESIDENTIAL_SECOND_ROUND
    val milestone = when {
        today <= first.date -> first
        today <= second.date -> second
        else -> return
    }
    val days = (milestone.date.toEpochDays() - today.toEpochDays()).toInt()
    val meaning = PpfMeaning.POLITICS
    val round = stringResource(if (milestone === first) Res.string.informer_countdown_first else Res.string.informer_countdown_second, milestone.date.toFrench())
    val date = if (milestone.confirmed) round else stringResource(Res.string.informer_countdown_announced, round)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(meaning.tint())
            .clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 18.dp, vertical = 16.dp)
            .testTag(EnDirectTags.COUNTDOWN),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            if (days == 0) stringResource(Res.string.informer_countdown_today) else stringResource(Res.string.informer_countdown_days, days),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = meaning.ink(),
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(Res.string.informer_countdown_title), style = MaterialTheme.typography.titleSmall, color = PpfTheme.palette.ink)
            Text(date, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
            Text(stringResource(Res.string.informer_countdown_compare), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = meaning.ink())
        }
        Icon(Lucide.ChevronRight, contentDescription = null, tint = meaning.ink(), modifier = Modifier.size(20.dp))
    }
}

/**
 * « En ce moment, afficher »: the kinds the frame shows, each a row one ticks, « Tout » to tick
 * them all, and « Près de chez moi seulement ». Every change is kept on the device at once.
 */
@Composable
internal fun NowFilterSheet(compact: Boolean, filter: LiveNowFilter, territoryKnown: Boolean, onChange: (LiveNowFilter) -> Unit, onDismiss: () -> Unit) {
    AdaptivePanel(compact, onDismiss, Modifier.testTag(EnDirectTags.NOW_SHEET)) { close ->
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 12.dp).selectableGroup()) {
            Text(stringResource(Res.string.informer_now_sheet_title), style = MaterialTheme.typography.titleMedium, color = PpfTheme.palette.ink, modifier = Modifier.padding(vertical = 12.dp).semantics { heading() })
            TickRow(stringResource(Res.string.informer_now_all), filter.kinds.size == LiveNowKind.entries.size, Modifier.testTag(EnDirectTags.NOW_ALL)) {
                onChange(filter.copy(kinds = if (filter.kinds.size == LiveNowKind.entries.size) emptySet() else LiveNowKind.entries.toSet()))
            }
            LiveNowKind.entries.forEach { kind ->
                TickRow(stringResource(kindChoice(kind)), kind in filter.kinds, Modifier.testTag(EnDirectTags.nowKind(kind))) { onChange(filter.toggle(kind)) }
            }
            TickRow(
                stringResource(Res.string.informer_now_near),
                filter.nearOnly,
                Modifier.testTag(EnDirectTags.NOW_NEAR),
                detail = if (territoryKnown) null else stringResource(Res.string.informer_now_near_unknown),
                divider = false,
            ) { onChange(filter.copy(nearOnly = !filter.nearOnly)) }
            PpfTextButton(close, stringResource(Res.string.informer_done), Modifier.align(Alignment.End))
        }
    }
}

/** A row one ticks: its label, a check on the right when it is chosen. */
@Composable
private fun TickRow(label: String, checked: Boolean, modifier: Modifier = Modifier, detail: String? = null, divider: Boolean = true, onToggle: () -> Unit) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxWidth().toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = if (checked) FontWeight.Bold else FontWeight.Normal, color = palette.ink)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            if (checked) Icon(Lucide.Check, contentDescription = null, tint = palette.brand, modifier = Modifier.size(22.dp))
        }
        if (divider) HorizontalDivider(color = palette.border)
    }
}

/**
 * What the shell puts first in « À la une » from the other rubrics: the next mobilisation of the
 * agenda and the open call whose deadline comes first.
 */
@Composable
fun agirHeadlines(
    mobilizations: List<Mobilization>,
    calls: List<org.politisationpopulairefrancaise.core.agir.calls.Call>,
    now: Long,
    openMobilization: (Mobilization) -> Unit,
    openCall: (org.politisationpopulairefrancaise.core.agir.calls.Call) -> Unit,
): List<LiveHeadline> = buildList {
    mobilizations.filter { it.start > now }.minByOrNull { it.start }?.let { next ->
        add(
            LiveHeadline(
                id = "agenda-" + next.identifier,
                icon = Lucide.Megaphone,
                title = next.displayTitle,
                detail = stringResource(Res.string.informer_top_mobilisation, CivilDate.fromEpochSeconds(next.start).toFrenchShort()),
                example = next.example,
                open = { openMobilization(next) },
            ),
        )
    }
    // No fictional call among the real headlines: it stays in its own rubric, « Appels ».
    calls.filter { !it.isExample && it.isOpen && (it.deadline == null || it.deadline!! >= now) }.minByOrNull { it.dueAt ?: Long.MAX_VALUE }?.let { call ->
        add(
            LiveHeadline(
                id = "call-" + call.title,
                icon = Lucide.HandHelping,
                title = call.displayTitle,
                detail = call.dueAt?.let { stringResource(Res.string.informer_top_call_due, CivilDate.fromEpochSeconds(it).toFrenchShort()) } ?: stringResource(Res.string.informer_top_call),
                example = call.title.isExample(),
                open = { openCall(call) },
            ),
        )
    }
}
