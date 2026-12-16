package org.politisationpopulairefrancaise.ui.elections.scrutin

import org.politisationpopulairefrancaise.ui.components.pageWidth
import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.ComparatorSheet
import org.politisationpopulairefrancaise.core.decider.DeadlineKind
import org.politisationpopulairefrancaise.core.decider.ElectionCalendar
import org.politisationpopulairefrancaise.core.editorial.ContentOrigin
import org.politisationpopulairefrancaise.core.elections.scrutins.Candidacy
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyStatus
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionKind
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResults
import org.politisationpopulairefrancaise.core.elections.scrutins.Scrutin
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinCandidate
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinCandidates
import org.politisationpopulairefrancaise.core.elections.scrutins.VoteStatus
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.Portrait
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.content.MarkdownText
import org.politisationpopulairefrancaise.ui.decider.DeciderRemindersState
import org.politisationpopulairefrancaise.ui.decider.ElectionRemindersSection
import org.politisationpopulairefrancaise.ui.decider.frenchClock
import org.politisationpopulairefrancaise.ui.decider.label
import org.politisationpopulairefrancaise.ui.decider.rememberComparatorPhotosState
import org.politisationpopulairefrancaise.ui.decider.rememberDeciderReminders
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.SourceLine
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/** Test tags of the page of a ballot. */
object ScrutinPageTags {
    fun page(kind: ElectionKind) = "elections-scrutin-${kind.id}"
    const val LOADING = "elections-scrutin-loading"
    const val UNAVAILABLE = "elections-scrutin-unavailable"
    const val OPEN_COMPARATOR = "elections-scrutin-open-comparator"
    const val FAILED = "elections-scrutin-failed"
    const val RETRY = "elections-scrutin-retry"
    const val ESSENTIAL = "elections-scrutin-essential"
    const val STATUS = "elections-scrutin-status"
    const val MORE = "elections-scrutin-more"
    const val DETAIL = "elections-scrutin-detail"
    const val SOURCES_TOGGLE = "elections-scrutin-sources-toggle"
    const val DATES = "elections-scrutin-dates"
    const val NEXT_STEP = "elections-scrutin-next-step"
    const val PAST_DATES = "elections-scrutin-past-dates"
    const val REMIND = "elections-scrutin-remind"
    const val CANDIDATES = "elections-scrutin-candidates"
    const val SEARCH = "elections-scrutin-search"
    const val SEARCH_CLEAR = "elections-scrutin-search-clear"
    const val SEARCH_COUNT = "elections-scrutin-search-count"
    const val COMPARE = "elections-scrutin-compare"
    const val NEED_TWO = "elections-scrutin-need-two"
    const val UNKNOWN = "elections-scrutin-unknown"
    const val RESULTS = "elections-scrutin-results"
    const val RESULTS_TOGGLE = "elections-scrutin-results-toggle"
    const val WITHDRAWN = "elections-scrutin-withdrawn"
    const val DECLARATIONS = "elections-scrutin-declarations"
    const val DECLARATIONS_TOGGLE = "elections-scrutin-declarations-toggle"
    fun candidate(slug: String) = "elections-scrutin-candidate-$slug"
    fun party(slug: String) = "elections-scrutin-party-$slug"
    fun round(number: Int) = "elections-scrutin-results-round-$number"
    fun roundTab(number: Int) = "elections-scrutin-results-tab-$number"
}

/**
 * The page of one kind of ballot (`docs/integration/elections.md`, sections 4, 6 and 10), in three blocks: « L'essentiel »
 * (what is elected, who votes, how, for how long, the next date and its status), « Dates clés » (the calendar of DE-28
 * when the ballot has one, the next step first, and its reminders) and the candidates: every publicly declared
 * candidate until the official list, then the official list, in identical cards in alphabetical order, each with the
 * day of the declaration and the party as a link ([onOpenParty]), with a search and the one main action of the
 * screen, « Comparer les candidats » ([onCompare], with the election of the candidates shown); or, while none is
 * known, why and the last official results. No estimate, no rank, no colour for anyone.
 */
@Composable
fun ScrutinPage(
    kind: ElectionKind,
    dependencies: AppDependencies,
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onCompare: (electionId: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var attempt by remember { mutableStateOf(0) }
    val contents = rememberScrutinContents(dependencies, attempt)
    // The reminders of the electoral calendar (DE-28), kept on the device: the same store as the pages of « Décider ».
    val reminders = contents?.let { rememberDeciderReminders(dependencies, settings = null, catalog = it.decider) }
    val now = currentEpochSeconds()
    val today = ParisTime.moment(now).date
    // The free photos are asked for every candidate of the election at once, never for one alone (the server must
    // not learn whose card is looked at), with the loader of the sheet of a candidate.
    val photos = rememberComparatorPhotosState(dependencies)
    val sheet = remember(contents, kind, today) { contents?.let { comparatorSheetOf(kind, it, today) } }
    LaunchedEffect(photos, sheet?.article?.event?.id) { if (sheet != null) photos.load(sheet) }
    val images = sheet?.let { photos.photos(it) }
    ScrutinPageContent(
        kind = kind,
        contents = contents,
        reminders = reminders,
        nowSeconds = now,
        onOpenCandidate = onOpenCandidate,
        onOpenParty = onOpenParty,
        onCompare = onCompare,
        modifier = modifier,
        photoOf = { address -> images?.get(address.identifier) },
        onRetry = { attempt += 1 },
    )
}

/** The comparator sheet of the election whose candidates the page of [kind] shows: it carries their photos. */
private fun comparatorSheetOf(kind: ElectionKind, contents: ScrutinContents, today: CivilDate): ComparatorSheet? {
    val scrutin = contents.scrutins.of(kind) ?: return null
    val candidates = ScrutinCandidates.of(kind, scrutin, contents.candidacies, contents.decider, contents.voir, today) ?: return null
    return contents.decider.comparators.firstOrNull { it.election.id == candidates.electionId }
}

internal val ElectionKind.fallbackTitle: StringResource get() = when (this) {
    ElectionKind.PRESIDENTIELLE -> Res.string.elections_scrutin_title_presidentielle
    ElectionKind.LEGISLATIVES -> Res.string.elections_scrutin_title_legislatives
    ElectionKind.EUROPEENNES -> Res.string.elections_scrutin_title_europeennes
    ElectionKind.REGIONALES -> Res.string.elections_scrutin_title_regionales
    ElectionKind.DEPARTEMENTALES -> Res.string.elections_scrutin_title_departementales
    ElectionKind.MUNICIPALES -> Res.string.elections_scrutin_title_municipales
    ElectionKind.OUTRE_MER_ETRANGER -> Res.string.elections_scrutin_title_outre_mer_etranger
    ElectionKind.REFERENDUMS -> Res.string.elections_scrutin_title_referendums
}

/** The ballots where one votes for lists (« Listes et candidats »), at least in part. */
internal val ElectionKind.isListBallot: Boolean
    get() = this == ElectionKind.EUROPEENNES || this == ElectionKind.REGIONALES || this == ElectionKind.MUNICIPALES || this == ElectionKind.OUTRE_MER_ETRANGER

/** The title of the third block: nobody is elected at a referendum; lists are voted for at the list ballots. */
private val ElectionKind.candidatesTitle: StringResource get() = when {
    this == ElectionKind.REFERENDUMS -> Res.string.elections_scrutin_referendum_title
    isListBallot -> Res.string.elections_scrutin_candidates_lists
    else -> Res.string.elections_scrutin_candidates
}

/** Where the candidates come from, said while they are not known: national candidates or lists, or one set per territory. */
private val ElectionKind.unknownDetail: StringResource get() = when (this) {
    ElectionKind.PRESIDENTIELLE, ElectionKind.REFERENDUMS -> Res.string.elections_scrutin_unknown_detail
    ElectionKind.EUROPEENNES -> Res.string.elections_scrutin_unknown_detail_lists
    ElectionKind.LEGISLATIVES -> Res.string.elections_scrutin_unknown_legislatives
    ElectionKind.DEPARTEMENTALES -> Res.string.elections_scrutin_unknown_departementales
    ElectionKind.REGIONALES -> Res.string.elections_scrutin_unknown_regionales
    ElectionKind.MUNICIPALES -> Res.string.elections_scrutin_unknown_municipales
    ElectionKind.OUTRE_MER_ETRANGER -> Res.string.elections_scrutin_unknown_outre_mer
}

/**
 * The page itself, from contents already read ([contents] null while they are being read) at [nowSeconds].
 * [photoOf] gives the free photo of a candidate when it is loaded; [onRetry] reads the contents again after a failure.
 */
@Composable
internal fun ScrutinPageContent(
    kind: ElectionKind,
    contents: ScrutinContents?,
    reminders: DeciderRemindersState?,
    nowSeconds: Long,
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onCompare: (electionId: String?) -> Unit,
    modifier: Modifier = Modifier,
    photoOf: (ContentAddress) -> ImageBitmap? = { null },
    onRetry: (() -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    BoxWithConstraints(modifier.fillMaxSize().background(palette.surface1).testTag(ScrutinPageTags.page(kind))) {
        // The window classes of the application (600 and 840 dp): the margin of phones, two columns on wide windows.
        val width = WindowWidthClass.fromWidthDp(maxWidth.value)
        val padding = if (width == WindowWidthClass.COMPACT) 16.dp else 24.dp
        val scrutin = contents?.scrutins?.of(kind)
        // The scrolling box takes the whole window; the content in it is centred and 1200 dp wide at most.
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.pageWidth().padding(padding)) {
                // No summary under the title: « L'essentiel », just below, already says it.
                PageHeader(scrutin?.title ?: stringResource(kind.fallbackTitle), null)
                when {
                    contents == null -> {
                        Spacer(Modifier.height(16.dp))
                        Text(stringResource(Res.string.elections_scrutin_loading), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, modifier = Modifier.testTag(ScrutinPageTags.LOADING))
                    }
                    scrutin == null && contents.failed -> FailedNotice(onRetry)
                    scrutin == null -> UnavailableNotice(onOpenComparator = { onCompare(null) })
                    else -> {
                        val today = ParisTime.moment(nowSeconds).date
                        val calendar = scrutin.calendarElection?.let { id -> contents.decider.elections.firstOrNull { it.election.id == id } }
                        val candidates = remember(contents, kind, today) { ScrutinCandidates.of(kind, scrutin, contents.candidacies, contents.decider, contents.voir, today) }
                        val results = remember(contents, kind, nowSeconds) { contents.results.latest(kind, nowSeconds) }
                        // The results of the election of the candidates shown, once its polling stations are closed (L. 52-2).
                        val proclaimed = remember(contents, candidates, nowSeconds) {
                            candidates?.let { contents.results.ofElection(it.electionId) }?.takeIf { it.visibleRounds(nowSeconds).isNotEmpty() }
                        }
                        val nameOf: (ContentAddress) -> String? = { contents.voir.person(it)?.name }
                        val remindersOffered = reminders != null && calendar != null && calendar.isUpcoming(today)
                        // A block that would only send back to « L'essentiel » is not shown (three blocks at most, each with one
                        // idea): no « Dates clés » card that would only say that no date is set, as the badge already does.
                        val showDates = calendar != null || scrutin.officialList != null
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(if (scrutin.article.origin == ContentOrigin.AI_ASSISTED) Res.string.elections_scrutin_origin_ai else Res.string.elections_scrutin_origin_human),
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.inkSubtle,
                        )
                        Spacer(Modifier.height(16.dp))
                        if (width == WindowWidthClass.EXPANDED) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    EssentialBlock(scrutin)
                                    if (showDates) DatesBlock(scrutin, calendar, reminders, today)
                                }
                                CandidatesBlock(
                                    kind, scrutin, candidates, results, proclaimed, calendar, remindersOffered, today, nowSeconds,
                                    nameOf = nameOf, photoOf = photoOf, onOpenCandidate = onOpenCandidate, onOpenParty = onOpenParty, onCompare = onCompare,
                                    // Its title on the line of « L'essentiel », whose card has its border and inner margin.
                                    modifier = Modifier.weight(1.3f).padding(top = PpfTheme.dimens.cardPadding + 1.dp),
                                )
                            }
                        } else {
                            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                EssentialBlock(scrutin)
                                if (showDates) DatesBlock(scrutin, calendar, reminders, today)
                                Spacer(Modifier.height(8.dp))
                                CandidatesBlock(
                                    kind, scrutin, candidates, results, proclaimed, calendar, remindersOffered, today, nowSeconds,
                                    nameOf = nameOf, photoOf = photoOf, onOpenCandidate = onOpenCandidate, onOpenParty = onOpenParty, onCompare = onCompare,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The contents could not be read: said as such, with the way to try again. */
@Composable
private fun FailedNotice(onRetry: (() -> Unit)?) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp).testTag(ScrutinPageTags.FAILED)) {
        Text(stringResource(Res.string.elections_scrutin_failed), style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.inkMuted)
        if (onRetry != null) {
            Spacer(Modifier.height(12.dp))
            PpfSecondaryButton(onClick = onRetry, text = stringResource(Res.string.elections_scrutin_retry), icon = Lucide.RefreshCw, modifier = Modifier.testTag(ScrutinPageTags.RETRY))
        }
    }
}

/** The page of this ballot is not on the device yet: why, and somewhere else to go. */
@Composable
private fun UnavailableNotice(onOpenComparator: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 16.dp)) {
        Text(stringResource(Res.string.elections_scrutin_unavailable), style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.inkMuted, modifier = Modifier.testTag(ScrutinPageTags.UNAVAILABLE))
        PpfTextButton(onClick = onOpenComparator, text = stringResource(Res.string.elections_scrutin_open_comparator), modifier = Modifier.testTag(ScrutinPageTags.OPEN_COMPARATOR))
    }
}

/** The title of a block of the page; the headings inside a block are one level smaller. */
@Composable
private fun BlockTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(8.dp))
}

/**
 * A header that unfolds what follows it: a fixed label, a chevron, a target of 48 dp, and its state (« développé »,
 * « réduit ») for screen readers. The caller shows the content in an [AnimatedVisibility] under it.
 */
@Composable
internal fun FoldHeader(label: String, expanded: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val state = stringResource(if (expanded) Res.string.elections_scrutin_state_expanded else Res.string.elections_scrutin_state_collapsed)
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onToggle)
            .semantics { stateDescription = state }
            .heightIn(min = 48.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = palette.brand, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(8.dp))
        Icon(if (expanded) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp))
    }
}

/** One line of a block: a quiet label over its value, read together by a screen reader. */
@Composable
private fun FactLine(label: String, value: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Column(modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkMuted)
        Text(value, style = MaterialTheme.typography.bodyLarge)
        if (trailing != null) {
            Spacer(Modifier.height(4.dp))
            trailing()
        }
    }
}

// Block 1: « L'essentiel ».

/** One line, then the detail, then the sources: three levels, each one touch away from the previous. */
@Composable
private fun EssentialBlock(scrutin: Scrutin, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable(scrutin.kind) { mutableStateOf(false) }
    var sourcesShown by rememberSaveable(scrutin.kind) { mutableStateOf(false) }
    InfoCard(modifier.fillMaxWidth().testTag(ScrutinPageTags.ESSENTIAL)) {
        BlockTitle(stringResource(Res.string.elections_scrutin_essential))
        FactLine(stringResource(Res.string.elections_scrutin_elects), scrutin.elects)
        FactLine(stringResource(Res.string.elections_scrutin_voters), scrutin.voters)
        FactLine(stringResource(Res.string.elections_scrutin_system), scrutin.votingSystem)
        scrutin.term?.let { FactLine(stringResource(Res.string.elections_scrutin_term), it) }
        scrutin.nextVote?.let { next ->
            FactLine(stringResource(Res.string.elections_scrutin_next), next.label) { StatusBadge(scrutin.status) }
        }
        FoldHeader(
            label = stringResource(Res.string.elections_scrutin_more),
            expanded = expanded,
            onToggle = { expanded = !expanded },
            modifier = Modifier.testTag(ScrutinPageTags.MORE),
        )
        AnimatedVisibility(expanded) {
            // A reading width: about 70 characters a line on a computer.
            Column(Modifier.readingWidth().fillMaxWidth().testTag(ScrutinPageTags.DETAIL)) {
                Spacer(Modifier.height(4.dp))
                // The last vote, first of the detail: it counts most where no vote is announced (the referendums).
                scrutin.lastVote?.let {
                    FactLine(stringResource(Res.string.elections_scrutin_last), it.label)
                    Spacer(Modifier.height(4.dp))
                }
                MarkdownText(scrutin.body)
                if (scrutin.sources.isNotEmpty()) {
                    FoldHeader(
                        label = stringResource(Res.string.elections_scrutin_sources, scrutin.sources.size),
                        expanded = sourcesShown,
                        onToggle = { sourcesShown = !sourcesShown },
                        modifier = Modifier.testTag(ScrutinPageTags.SOURCES_TOGGLE),
                    )
                    AnimatedVisibility(sourcesShown) {
                        // No rule between the lines, as in the rest of the card.
                        Column(Modifier.fillMaxWidth()) {
                            scrutin.sources.forEach { source -> SourceLine(source) }
                        }
                    }
                }
                // Folding again from the end of the text: no need to go back up.
                PpfTextButton(onClick = { expanded = false }, text = stringResource(Res.string.elections_scrutin_less))
            }
        }
    }
}

/** The status of the next date, in words; the colour of the badge only repeats them. */
@Composable
private fun StatusBadge(status: VoteStatus) {
    val (text, style) = when (status) {
        VoteStatus.ANNOUNCED -> Res.string.elections_scrutin_status_announced to BadgeStyle.WARNING
        VoteStatus.CONVENED -> Res.string.elections_scrutin_status_convened to BadgeStyle.SUCCESS
        VoteStatus.NOT_SET -> Res.string.elections_scrutin_status_not_set to BadgeStyle.NEUTRAL
    }
    PpfBadge(stringResource(text), style, Modifier.testTag(ScrutinPageTags.STATUS))
}

// Block 2: « Dates clés ».

@Composable
private fun DatesBlock(scrutin: Scrutin, calendar: ElectionCalendar?, reminders: DeciderRemindersState?, today: CivilDate, modifier: Modifier = Modifier) {
    InfoCard(modifier.fillMaxWidth().testTag(ScrutinPageTags.DATES)) {
        BlockTitle(stringResource(Res.string.elections_scrutin_dates))
        if (calendar == null) {
            scrutin.officialList?.let { OfficialListLine(it.date, today) }
        } else {
            // The dates of the electoral calendar of « Décider » (DE-28), reused as they are: the dates to come first,
            // the nearest marked as the next step, then the past ones, folded. Their status is the badge of
            // « L'essentiel », never said a second time here. No rule between the lines, as in « L'essentiel ».
            val lines = buildList<Pair<CivilDate, DateLine>> {
                // The two deadlines of registration (online, at the town hall) on one line, for display only: the
                // calendar and the keys of its reminders keep them apart.
                val online = calendar.deadline(DeadlineKind.REGISTRATION_ONLINE)
                val townHall = calendar.deadline(DeadlineKind.REGISTRATION_TOWN_HALL)
                val registration = if (online != null && townHall != null) DateLine.Registration(online.date, townHall.date) else null
                if (registration != null) add(registration.sortDate(today) to registration)
                calendar.deadlines.forEach { deadline ->
                    val grouped = registration != null &&
                        (deadline.kind == DeadlineKind.REGISTRATION_ONLINE || deadline.kind == DeadlineKind.REGISTRATION_TOWN_HALL)
                    if (!grouped) add(deadline.date to DateLine.Deadline(deadline.kind.label))
                }
                scrutin.officialList?.let { add(it.date to DateLine.OfficialList) }
                calendar.rounds.forEach { round -> add(round.day to DateLine.Round(round.number, round.firstDay.takeIf { it != round.day })) }
            }.sortedBy { it.first }
            val ahead = lines.filter { it.first >= today }
            val past = lines.filter { it.first < today }
            ahead.forEachIndexed { index, (date, line) -> DateRow(date, line, next = index == 0, today = today) }
            if (past.isNotEmpty()) {
                var pastShown by rememberSaveable(scrutin.kind) { mutableStateOf(false) }
                FoldHeader(
                    label = stringResource(Res.string.elections_scrutin_dates_past, past.size),
                    expanded = pastShown,
                    onToggle = { pastShown = !pastShown },
                    modifier = Modifier.testTag(ScrutinPageTags.PAST_DATES),
                )
                AnimatedVisibility(pastShown) {
                    Column(Modifier.fillMaxWidth()) {
                        past.forEach { (date, line) -> DateRow(date, line, next = false, today = today) }
                    }
                }
            }
            if (reminders != null && calendar.isUpcoming(today)) {
                Spacer(Modifier.height(12.dp))
                DateReminders(calendar, reminders)
            }
        }
    }
}

private sealed interface DateLine {
    data class Deadline(val label: StringResource) : DateLine
    data object OfficialList : DateLine
    data class Round(val number: Int, val overseasDay: CivilDate?) : DateLine

    /** The registration on the electoral lists, online and at the town hall, said on one line. */
    data class Registration(val online: CivilDate, val townHall: CivilDate) : DateLine {
        /** Placed at the nearest of its days still to come on [today]; among the past dates once both are passed. */
        fun sortDate(today: CivilDate): CivilDate =
            listOf(online, townHall).filter { it >= today }.minOrNull() ?: maxOf(online, townHall)
    }
}

/** One date of the calendar: what it is, the day, the overseas day of a round, and « Prochaine étape » for the nearest. */
@Composable
private fun DateRow(date: CivilDate, line: DateLine, next: Boolean, today: CivilDate) {
    val palette = PpfTheme.palette
    val label = when (line) {
        is DateLine.Deadline -> stringResource(line.label)
        DateLine.OfficialList -> stringResource(Res.string.elections_scrutin_official_list)
        is DateLine.Round -> roundLabel(line.number)
        is DateLine.Registration -> stringResource(Res.string.elections_scrutin_registration)
    }
    val value = when (line) {
        DateLine.OfficialList -> stringResource(Res.string.elections_scrutin_official_list_date, date.toFrench())
        is DateLine.Registration -> registrationValue(line, today)
        else -> date.toFrench()
    }
    val overseas = (line as? DateLine.Round)?.overseasDay
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
        Text(value, style = MaterialTheme.typography.bodyLarge)
        if (overseas != null) {
            Text(stringResource(Res.string.decider_election_overseas, overseas.toFrench()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        if (next) {
            Spacer(Modifier.height(4.dp))
            PpfBadge(stringResource(Res.string.elections_scrutin_dates_next), BadgeStyle.BRAND, Modifier.testTag(ScrutinPageTags.NEXT_STEP))
        }
    }
}

/**
 * The day of the registration: « 12 mars 2027, en ligne ou en mairie » when both are the same, else « En ligne : … ·
 * En mairie : … », the nearest first, with « (passé) » on the one already passed while the other is still open.
 */
@Composable
private fun registrationValue(line: DateLine.Registration, today: CivilDate): String {
    if (line.online == line.townHall) return stringResource(Res.string.elections_scrutin_registration_same, line.online.toFrench())
    val oneOpen = (line.online < today) != (line.townHall < today)
    val online = stringResource(Res.string.elections_scrutin_registration_online, line.online.toFrench())
        .let { if (oneOpen) dated(it, line.online, today) else it }
    val townHall = stringResource(Res.string.elections_scrutin_registration_town_hall, line.townHall.toFrench())
        .let { if (oneOpen) dated(it, line.townHall, today) else it }
    return if (line.online <= line.townHall) {
        stringResource(Res.string.elections_scrutin_registration_both, online, townHall)
    } else {
        stringResource(Res.string.elections_scrutin_registration_both, townHall, online)
    }
}

/**
 * The reminders of the calendar, quiet while nothing is asked: one short line that says, before the touch, where
 * they arrive (and that the category of notifications is turned on), an outlined button, and the full explanation
 * one touch away. Once asked, the section of « Décider » shows the reminders chosen. The one filled button of the
 * screen stays « Comparer les candidats ».
 */
@Composable
private fun DateReminders(calendar: ElectionCalendar, reminders: DeciderRemindersState) {
    val palette = PpfTheme.palette
    // Read again after each change of the store.
    val version = reminders.version
    val asked = remember(calendar, version) { reminders.kindsOf(calendar) != null }
    if (asked) {
        ElectionRemindersSection(calendar, reminders)
        return
    }
    var how by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth()) {
        Text(
            stringResource(if (reminders.categoryOn) Res.string.elections_scrutin_reminders_line else Res.string.elections_scrutin_reminders_line_category),
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        PpfSecondaryButton(
            onClick = { reminders.ask(calendar) },
            text = stringResource(Res.string.decider_reminders_ask),
            small = true,
            icon = Lucide.Bell,
            modifier = Modifier.testTag(ScrutinPageTags.REMIND),
        )
        FoldHeader(label = stringResource(Res.string.elections_scrutin_reminders_how), expanded = how, onToggle = { how = !how })
        AnimatedVisibility(how) {
            Text(stringResource(Res.string.decider_reminders_offer), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun OfficialListLine(date: CivilDate, today: CivilDate) {
    FactLine(stringResource(Res.string.elections_scrutin_official_list), dated(stringResource(Res.string.elections_scrutin_official_list_date, date.toFrench()), date, today))
}

/** [text], followed by « (passé) » when [date] is before [today]. */
@Composable
private fun dated(text: String, date: CivilDate, today: CivilDate): String =
    if (date < today) stringResource(Res.string.elections_scrutin_date_passed, text) else text

@Composable
internal fun roundLabel(number: Int): String = when (number) {
    1 -> stringResource(Res.string.elections_scrutin_round_first)
    2 -> stringResource(Res.string.elections_scrutin_round_second)
    else -> stringResource(Res.string.elections_scrutin_round_other, number)
}

// Block 3: the candidates.

/**
 * The third block, straight on the page (no card around cards): its title, then the candidates in contrasted cards,
 * or why they are not known yet. Its texts (number, [EXEMPLE] mention, notes, sources, withdrawals) stay outside the
 * cards. [remindersOffered]: « Dates clés » offers the reminders of this vote, so this block only points there.
 */
@Composable
private fun CandidatesBlock(
    kind: ElectionKind,
    scrutin: Scrutin,
    candidates: ScrutinCandidates?,
    results: ElectionResults?,
    proclaimed: ElectionResults?,
    calendar: ElectionCalendar?,
    remindersOffered: Boolean,
    today: CivilDate,
    nowSeconds: Long,
    nameOf: (ContentAddress) -> String?,
    photoOf: (ContentAddress) -> ImageBitmap?,
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onCompare: (electionId: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxWidth().testTag(ScrutinPageTags.CANDIDATES)) {
        BlockTitle(stringResource(kind.candidatesTitle))
        ResultsTimeNotice(calendar, today, nowSeconds)
        if (candidates == null || candidates.all.isEmpty()) {
            Column(Modifier.fillMaxWidth().testTag(ScrutinPageTags.UNKNOWN)) {
                if (kind == ElectionKind.REFERENDUMS) {
                    Text(stringResource(Res.string.elections_scrutin_referendum_text), style = MaterialTheme.typography.bodyLarge)
                } else {
                    Text(stringResource(if (kind.isListBallot) Res.string.elections_scrutin_unknown_lists else Res.string.elections_scrutin_unknown), style = MaterialTheme.typography.bodyLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(stringResource(kind.unknownDetail), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    // The date of the official list once it is known; nothing while it is not (the line above says it).
                    scrutin.officialList?.let { list ->
                        Spacer(Modifier.height(8.dp))
                        OfficialListLine(list.date, today)
                    }
                }
                // One way to be reminded on the screen: the reminders of « Dates clés », never a second button here.
                if (remindersOffered) {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(Res.string.elections_scrutin_reminders_in_dates), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                }
            }
            if (candidates != null) WithdrawnCandidacies(candidates.withdrawn)
            if (results != null) {
                Spacer(Modifier.height(20.dp))
                LastResults(results, nowSeconds, nameOf)
            }
        } else {
            var query by rememberSaveable(kind) { mutableStateOf("") }
            val shown = remember(candidates, query) { candidates.matching(query) }
            // Photos for everyone or for no one (Q3 of comparateur-2027.md): one missing, the same silhouette for all.
            val images = candidates.all.associate { it.sheet to photoOf(it.sheet) }
            val photosShown = images.isNotEmpty() && images.values.all { it != null }
            Text(
                pluralStringResource(
                    if (candidates.officialList) Res.plurals.elections_scrutin_candidates_official else Res.plurals.elections_scrutin_candidates_count,
                    candidates.all.size,
                    candidates.all.size,
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
            if (candidates.isExample) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.Top) {
                    ExampleBadge()
                    Spacer(Modifier.size(8.dp))
                    Text(stringResource(Res.string.elections_scrutin_candidates_example), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(12.dp))
            // The one main action of the screen, before the grid: as wide as its text and aligned to the left on every
            // screen, so that it does not weigh more than the rest of the page (its touch target stays 48 dp).
            if (candidates.all.size >= 2) {
                PpfPrimaryButton(
                    onClick = { onCompare(candidates.electionId) },
                    text = stringResource(Res.string.elections_scrutin_compare),
                    modifier = Modifier.testTag(ScrutinPageTags.COMPARE),
                )
            } else {
                Text(stringResource(Res.string.elections_scrutin_compare_need_two), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.testTag(ScrutinPageTags.NEED_TWO))
            }
            if (proclaimed != null) {
                Spacer(Modifier.height(20.dp))
                LastResults(proclaimed, nowSeconds, nameOf, title = Res.string.elections_scrutin_results_proclaimed)
            }
            Spacer(Modifier.height(16.dp))
            SearchField(query, { query = it })
            if (query.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    pluralStringResource(Res.plurals.elections_scrutin_search_count, shown.size, shown.size, candidates.all.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }.testTag(ScrutinPageTags.SEARCH_COUNT),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (shown.isEmpty()) {
                Text(stringResource(Res.string.elections_scrutin_search_none, query.trim()), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            } else {
                CandidateGrid(shown, imageOf = { if (photosShown) images[it.sheet] else null }, onOpen = onOpenCandidate, onOpenParty = onOpenParty)
            }
            if (!photosShown) {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.elections_scrutin_portraits_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            Spacer(Modifier.height(4.dp))
            DeclarationSources(candidates.all)
            WithdrawnCandidacies(candidates.withdrawn)
        }
    }
}

/**
 * On a voting day, until the last polling stations close: when the results may come, at the hour of closing given
 * by the calendar (code électoral, article L. 52-2: nothing before the closing of the last polling station).
 */
@Composable
private fun ResultsTimeNotice(calendar: ElectionCalendar?, today: CivilDate, nowSeconds: Long) {
    val round = calendar?.rounds?.firstOrNull { it.day == today && nowSeconds < it.freezeEnd } ?: return
    Text(
        stringResource(Res.string.elections_scrutin_results_at, frenchClock(round.closingHour, round.closingMinute)),
        style = MaterialTheme.typography.bodyMedium,
        color = PpfTheme.palette.inkMuted,
        modifier = Modifier.padding(bottom = 12.dp),
    )
}

/**
 * The search by name: a field that stands out from the page (its own surface and a rule of 3:1 at least, WCAG
 * 1.4.11), a magnifier, a cross to clear it, and the « Rechercher » key of the keyboard. Every word must match,
 * accents and case ignored; the order stays alphabetical.
 */
@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val label = stringResource(Res.string.elections_scrutin_search)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
        cursorBrush = SolidColor(palette.brand),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        modifier = modifier.fillMaxWidth().testTag(ScrutinPageTags.SEARCH).semantics { contentDescription = label },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .background(palette.surface2, MaterialTheme.shapes.small)
                    .border(1.dp, palette.borderStrong, MaterialTheme.shapes.small)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Search, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.inkSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (value.isNotEmpty()) {
                    PpfIconButton(Lucide.X, stringResource(Res.string.elections_scrutin_search_clear), onClick = { onChange("") }, modifier = Modifier.testTag(ScrutinPageTags.SEARCH_CLEAR))
                }
            }
        },
    )
}

/**
 * Identical cards, every line of the same height, as many columns as the width allows at the size of the text: two
 * on a phone, one when the text is much enlarged (a name is never cut in the middle of a word, WCAG 1.4.4 and 1.4.10).
 */
@Composable
private fun CandidateGrid(
    candidates: List<ScrutinCandidate>,
    imageOf: (ScrutinCandidate) -> ImageBitmap?,
    onOpen: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // 160 dp: two cards on a phone (up to about 118 % of text), three on a computer, four on a tablet.
        val minCard = 160.dp * fontScale.coerceAtLeast(1f)
        val columns = (maxWidth / minCard).toInt().coerceIn(1, 4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            candidates.chunked(columns).forEach { line ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { candidate ->
                        CandidateCard(candidate, imageOf(candidate), { onOpen(candidate.sheet) }, onOpenParty, Modifier.weight(1f).fillMaxHeight())
                    }
                    repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * The same card for everyone, in the common contrasted card: the portrait (the free photo, or the same silhouette
 * for all), the name, the party as a link to its sheet, and the candidacy with its day. Nothing else: no figure, no
 * mark, no colour. The whole card opens the sheet; the party is its own target of 48 dp.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CandidateCard(candidate: ScrutinCandidate, image: ImageBitmap?, onOpen: () -> Unit, onOpenParty: (ContentAddress) -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    // Read once: a property of another module cannot be smart-cast.
    val party = candidate.party
    val partySheet = candidate.partySheet
    val name = candidate.name.withoutExample()
    val openLabel = stringResource(Res.string.elections_scrutin_open_candidate, name)
    InfoCard(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClickLabel = openLabel, onClick = onOpen)
            .testTag(ScrutinPageTags.candidate(candidate.sheet.identifier)),
        contentPadding = PaddingValues(12.dp),
    ) {
        // The [EXEMPLE] badge goes under the portrait when the card is too narrow: never cut, whatever the width and
        // the size of the text.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Portrait(image = image, name = name, size = 44.dp)
            if (candidate.isExample) ExampleBadge()
        }
        Spacer(Modifier.height(8.dp))
        Text(name, style = MaterialTheme.typography.titleSmall)
        when {
            party == null -> Text(stringResource(Res.string.elections_scrutin_candidate_no_party), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            // Every party named is a link to its sheet (section 10.2), the same look everywhere in the rubric.
            partySheet != null -> ScrutinPartyLink(party.withoutExample(), partySheet, onOpenParty, ScrutinPageTags.party(candidate.sheet.identifier))
            else -> Text(party.withoutExample(), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        candidate.candidacy?.let { Text(candidacyLine(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
}

/**
 * The name of a party as a link to its sheet, in the same ink for every party (never a party colour): underlined,
 * aligned with the name, a target of 48 dp, and « Ouvrir la fiche du parti … » for screen readers. The same form as
 * the party links of the comparator.
 */
@Composable
private fun ScrutinPartyLink(name: String, sheet: ContentAddress, onOpenParty: (ContentAddress) -> Unit, tag: String) {
    val label = stringResource(Res.string.elections_scrutin_open_party, name)
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClickLabel = label) { onOpenParty(sheet) }
            .testTag(tag),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            name,
            style = MaterialTheme.typography.bodySmall,
            color = PpfTheme.palette.brand,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.padding(vertical = 4.dp),
        )
    }
}

/**
 * The short line of a card, which names the candidacy (« déclarée » alone would not say what): « Candidature du
 * 1er octobre 2026 » (or « Candidature en juin 2026 », « en 2026 », exactly as precise as the source), « Candidature
 * connue depuis le … » when the day of the declaration was not found, « Sur la liste officielle depuis le … »,
 * « Candidature retirée le … ». The months in words: an abbreviation reads badly aloud.
 */
@Composable
private fun candidacyLine(candidacy: Candidacy): String = when (candidacy.status) {
    CandidacyStatus.DECLARED -> declarationLine(candidacy)
    CandidacyStatus.OFFICIAL -> stringResource(Res.string.elections_scrutin_candidacy_official, candidacy.currentDay.toFrench())
    CandidacyStatus.WITHDRAWN -> stringResource(Res.string.elections_scrutin_candidacy_withdrawn, candidacy.currentDay.toFrench())
}

@Composable
private fun declarationLine(candidacy: Candidacy): String {
    val date = candidacy.declared.date
    return when {
        date == null -> stringResource(Res.string.elections_scrutin_candidacy_known_since, candidacy.declared.publicSince.toFrench())
        date.exactDay != null -> stringResource(Res.string.elections_scrutin_candidacy_declared, date.toFrench())
        else -> stringResource(Res.string.elections_scrutin_candidacy_declared_in, date.toFrench())
    }
}

/** The source of each declaration, one touch away: who reported it, with its page, one line per candidate. */
@Composable
private fun DeclarationSources(candidates: List<ScrutinCandidate>) {
    val declared = candidates.filter { it.candidacy != null }
    if (declared.isEmpty()) return
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    var expanded by rememberSaveable { mutableStateOf(false) }
    FoldHeader(
        label = stringResource(Res.string.elections_scrutin_declarations, declared.size),
        expanded = expanded,
        onToggle = { expanded = !expanded },
        modifier = Modifier.testTag(ScrutinPageTags.DECLARATIONS_TOGGLE),
    )
    AnimatedVisibility(expanded) {
        Column(Modifier.fillMaxWidth().testTag(ScrutinPageTags.DECLARATIONS)) {
            declared.forEachIndexed { index, candidate ->
                val candidacy = candidate.candidacy ?: return@forEachIndexed
                if (index > 0) HorizontalDivider(color = palette.border)
                DeclarationLine(candidate.name.withoutExample(), candidacy, open)
            }
        }
    }
}

/**
 * One declaration, aligned to the left: the name, then « Candidature du …, source : … » (with « date de la déclaration
 * non trouvée » when only the first source is dated), and the globe that says the page is outside PPF. The warning
 * before leaving PPF is kept ([rememberOpenUrl]).
 */
@Composable
private fun DeclarationLine(name: String, candidacy: Candidacy, open: (String) -> Unit) {
    val palette = PpfTheme.palette
    val declaration = candidacy.declared
    val day = declarationLine(candidacy)
    val dated = if (declaration.date == null) stringResource(Res.string.elections_scrutin_declaration_not_found, day) else day
    val detail = stringResource(Res.string.elections_scrutin_declaration_detail, dated, declaration.source.withoutExample())
    val describe = stringResource(Res.string.elections_scrutin_declaration_open, name, detail)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = { open(declaration.url) })
            .semantics(mergeDescendants = true) { contentDescription = describe }
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        Spacer(Modifier.width(8.dp))
        Icon(Lucide.Globe, contentDescription = null, tint = palette.brand, modifier = Modifier.padding(top = 2.dp).size(18.dp))
    }
}

/** The withdrawn candidacies, said apart in the same words for everyone: never silently erased. */
@Composable
private fun WithdrawnCandidacies(withdrawn: List<ScrutinCandidate>) {
    if (withdrawn.isEmpty()) return
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().padding(top = 12.dp).testTag(ScrutinPageTags.WITHDRAWN)) {
        Text(stringResource(Res.string.elections_scrutin_withdrawn_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        withdrawn.forEach { candidate ->
            val date = candidate.candidacy?.currentDay
            Text(
                if (date != null) stringResource(Res.string.elections_scrutin_withdrawn_line, candidate.name.withoutExample(), date.toFrench()) else candidate.name.withoutExample(),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
        }
    }
}
