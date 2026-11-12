package org.politisationpopulairefrancaise.ui.elections.scrutin

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.ElectionCalendar
import org.politisationpopulairefrancaise.core.decider.ElectionStatus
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
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfCard
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.content.MarkdownText
import org.politisationpopulairefrancaise.ui.decider.DeciderRemindersState
import org.politisationpopulairefrancaise.ui.decider.ElectionRemindersSection
import org.politisationpopulairefrancaise.ui.decider.label
import org.politisationpopulairefrancaise.ui.decider.rememberDeciderReminders
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.SourcesSection
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/** Test tags of the page of a ballot. */
object ScrutinPageTags {
    fun page(kind: ElectionKind) = "elections-scrutin-${kind.id}"
    const val LOADING = "elections-scrutin-loading"
    const val UNAVAILABLE = "elections-scrutin-unavailable"
    const val ESSENTIAL = "elections-scrutin-essential"
    const val STATUS = "elections-scrutin-status"
    const val MORE = "elections-scrutin-more"
    const val DETAIL = "elections-scrutin-detail"
    const val DATES = "elections-scrutin-dates"
    const val CANDIDATES = "elections-scrutin-candidates"
    const val SEARCH = "elections-scrutin-search"
    const val COMPARE = "elections-scrutin-compare"
    const val UNKNOWN = "elections-scrutin-unknown"
    const val NOTIFY = "elections-scrutin-notify"
    const val RESULTS = "elections-scrutin-results"
    const val WITHDRAWN = "elections-scrutin-withdrawn"
    const val DECLARATIONS = "elections-scrutin-declarations"
    const val DECLARATIONS_TOGGLE = "elections-scrutin-declarations-toggle"
    fun candidate(slug: String) = "elections-scrutin-candidate-$slug"
    fun party(slug: String) = "elections-scrutin-party-$slug"
    fun round(number: Int) = "elections-scrutin-results-round-$number"
}

/**
 * The page of one kind of ballot (`docs/integration/elections.md`, sections 4 and 10), in three blocks: « L'essentiel »
 * (what is elected, who votes, how, for how long, the next date and its status), « Dates clés » (the calendar and the
 * reminders of DE-28 when the ballot has one) and « Candidats »: every publicly declared candidate until the official
 * list, then the official list, in identical cards in alphabetical order, each with the day of the declaration and
 * the party as a link ([onOpenParty]), with a search and the one main action of the screen, « Comparer les
 * candidats » ; or, while none is known, the last official results. No estimate, no rank, no colour for anyone.
 */
@Composable
fun ScrutinPage(
    kind: ElectionKind,
    dependencies: AppDependencies,
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onCompare: (ElectionKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val contents = rememberScrutinContents(dependencies)
    // The reminders of the electoral calendar (DE-28), kept on the device: the same store as the pages of « Décider ».
    val reminders = contents?.let { rememberDeciderReminders(dependencies, settings = null, catalog = it.decider) }
    ScrutinPageContent(kind, contents, reminders, currentEpochSeconds(), onOpenCandidate, onOpenParty, onCompare, modifier)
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

/** The page itself, from contents already read ([contents] null while they are being read) at [nowSeconds]. */
@Composable
internal fun ScrutinPageContent(
    kind: ElectionKind,
    contents: ScrutinContents?,
    reminders: DeciderRemindersState?,
    nowSeconds: Long,
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onCompare: (ElectionKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    BoxWithConstraints(modifier.fillMaxSize().background(palette.surface1).testTag(ScrutinPageTags.page(kind))) {
        val wide = maxWidth >= 900.dp
        val padding = if (maxWidth < 600.dp) 16.dp else 24.dp
        val scrutin = contents?.scrutins?.of(kind)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding).widthIn(max = 1200.dp)) {
            PageHeader(scrutin?.title ?: stringResource(kind.fallbackTitle), scrutin?.article?.summary)
            when {
                contents == null -> {
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(Res.string.elections_scrutin_loading), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, modifier = Modifier.testTag(ScrutinPageTags.LOADING))
                }
                scrutin == null -> {
                    Spacer(Modifier.height(16.dp))
                    Text(stringResource(Res.string.elections_scrutin_unavailable), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, modifier = Modifier.testTag(ScrutinPageTags.UNAVAILABLE))
                }
                else -> {
                    val today = ParisTime.moment(nowSeconds).date
                    val calendar = scrutin.calendarElection?.let { id -> contents.decider.elections.firstOrNull { it.election.id == id } }
                    val candidates = remember(contents, kind, today) { ScrutinCandidates.of(kind, scrutin, contents.candidacies, contents.decider, contents.voir, today) }
                    val results = remember(contents, kind, nowSeconds) { contents.results.latest(kind, nowSeconds) }
                    val nameOf: (ContentAddress) -> String? = { contents.voir.person(it)?.name }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(if (scrutin.article.origin == ContentOrigin.AI_ASSISTED) Res.string.elections_scrutin_origin_ai else Res.string.elections_scrutin_origin_human),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkSubtle,
                    )
                    Spacer(Modifier.height(16.dp))
                    if (wide) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                EssentialBlock(scrutin)
                                DatesBlock(scrutin, calendar, reminders, today)
                            }
                            CandidatesBlock(kind, scrutin, candidates, results, calendar, reminders, today, nowSeconds, nameOf, onOpenCandidate, onOpenParty, onCompare, Modifier.weight(1.3f))
                        }
                    } else {
                        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            EssentialBlock(scrutin)
                            DatesBlock(scrutin, calendar, reminders, today)
                            CandidatesBlock(kind, scrutin, candidates, results, calendar, reminders, today, nowSeconds, nameOf, onOpenCandidate, onOpenParty, onCompare)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The card of one block of the page. The owner found white cards on the pale page « trop blanc sur blanc » (section
 * 10.2): a block is tinted and framed with a stronger rule, in light and in dark, with the tokens of the palette only.
 * The one place to switch to the common information card of the rubric once the lot 4 has fixed it.
 */
@Composable
private fun BlockCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val palette = PpfTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = palette.brandTint,
        contentColor = palette.ink,
        border = BorderStroke(1.dp, palette.borderStrong),
    ) {
        Column(Modifier.padding(PpfTheme.dimens.cardPadding), content = content)
    }
}

@Composable
private fun BlockTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    Spacer(Modifier.height(8.dp))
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

@Composable
private fun EssentialBlock(scrutin: Scrutin, modifier: Modifier = Modifier) {
    var expanded by rememberSaveable(scrutin.kind) { mutableStateOf(false) }
    BlockCard(modifier.testTag(ScrutinPageTags.ESSENTIAL)) {
        BlockTitle(stringResource(Res.string.elections_scrutin_essential))
        FactLine(stringResource(Res.string.elections_scrutin_elects), scrutin.elects)
        FactLine(stringResource(Res.string.elections_scrutin_voters), scrutin.voters)
        FactLine(stringResource(Res.string.elections_scrutin_system), scrutin.votingSystem)
        scrutin.term?.let { FactLine(stringResource(Res.string.elections_scrutin_term), it) }
        scrutin.nextVote?.let { next ->
            FactLine(stringResource(Res.string.elections_scrutin_next), next.label) { StatusBadge(scrutin.status) }
        }
        scrutin.lastVote?.let { FactLine(stringResource(Res.string.elections_scrutin_last), it.label) }
        // The details, the particular cases and every source: one touch away, never on the first view.
        PpfTextButton(
            onClick = { expanded = !expanded },
            text = stringResource(if (expanded) Res.string.elections_scrutin_less else Res.string.elections_scrutin_more),
            modifier = Modifier.testTag(ScrutinPageTags.MORE),
        )
        if (expanded) {
            Column(Modifier.fillMaxWidth().testTag(ScrutinPageTags.DETAIL)) {
                MarkdownText(scrutin.body)
                Spacer(Modifier.height(8.dp))
                SourcesSection(scrutin.sources)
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
    val palette = PpfTheme.palette
    BlockCard(modifier.testTag(ScrutinPageTags.DATES)) {
        BlockTitle(stringResource(Res.string.elections_scrutin_dates))
        if (calendar == null) {
            scrutin.officialList?.let { OfficialListLine(it.date, today) }
            Text(
                stringResource(if (scrutin.status == VoteStatus.NOT_SET) Res.string.elections_scrutin_dates_none else Res.string.elections_scrutin_dates_see_essential),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
            )
        } else {
            // The dates of the electoral calendar of « Décider » (DE-28), reused as they are: one line per date, the nearest first.
            val lines = buildList<Pair<CivilDate, DateLine>> {
                calendar.deadlines.forEach { deadline -> add(deadline.date to DateLine.Deadline(deadline.kind.label)) }
                scrutin.officialList?.let { add(it.date to DateLine.OfficialList) }
                calendar.rounds.forEach { round -> add(round.day to DateLine.Round(round.number, round.firstDay.takeIf { it != round.day })) }
            }.sortedBy { it.first }
            lines.forEachIndexed { index, (date, line) ->
                if (index > 0) HorizontalDivider(color = palette.border)
                when (line) {
                    is DateLine.Deadline -> FactLine(stringResource(line.label), dated(date.toFrench(), date, today))
                    DateLine.OfficialList -> OfficialListLine(date, today)
                    is DateLine.Round -> FactLine(roundLabel(line.number), dated(date.toFrench(), date, today)) {
                        if (line.overseasDay != null) {
                            Text(stringResource(Res.string.decider_election_overseas, line.overseasDay.toFrench()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(if (calendar.status == ElectionStatus.CONVENED) Res.string.elections_scrutin_dates_convened else Res.string.elections_scrutin_dates_announced),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
            if (reminders != null && calendar.isUpcoming(today)) {
                Spacer(Modifier.height(12.dp))
                ElectionRemindersSection(calendar, reminders)
            }
        }
    }
}

private sealed interface DateLine {
    data class Deadline(val label: StringResource) : DateLine
    data object OfficialList : DateLine
    data class Round(val number: Int, val overseasDay: CivilDate?) : DateLine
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

// Block 3: « Candidats ».

@Composable
private fun CandidatesBlock(
    kind: ElectionKind,
    scrutin: Scrutin,
    candidates: ScrutinCandidates?,
    results: ElectionResults?,
    calendar: ElectionCalendar?,
    reminders: DeciderRemindersState?,
    today: CivilDate,
    nowSeconds: Long,
    nameOf: (ContentAddress) -> String?,
    onOpenCandidate: (ContentAddress) -> Unit,
    onOpenParty: (ContentAddress) -> Unit,
    onCompare: (ElectionKind) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    BlockCard(modifier.testTag(ScrutinPageTags.CANDIDATES)) {
        BlockTitle(stringResource(Res.string.elections_scrutin_candidates))
        if (candidates == null || candidates.all.isEmpty()) {
            Column(Modifier.fillMaxWidth().testTag(ScrutinPageTags.UNKNOWN)) {
                Text(stringResource(Res.string.elections_scrutin_unknown), style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(4.dp))
                Text(stringResource(Res.string.elections_scrutin_unknown_detail), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                scrutin.officialList?.let { OfficialListLine(it.date, today) }
                // « Me prévenir »: the reminders of the electoral calendar, on the device only, when the vote has its dates.
                if (calendar != null && reminders != null && calendar.isUpcoming(today)) {
                    val version = reminders.version
                    val asked = remember(calendar, version) { reminders.kindsOf(calendar) != null }
                    Spacer(Modifier.height(8.dp))
                    if (asked) {
                        Text(stringResource(Res.string.elections_scrutin_notify_done), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    } else {
                        PpfSecondaryButton(onClick = { reminders.ask(calendar) }, text = stringResource(Res.string.elections_scrutin_notify), icon = Lucide.Bell, modifier = Modifier.testTag(ScrutinPageTags.NOTIFY))
                    }
                }
            }
            if (candidates != null) WithdrawnCandidacies(candidates.withdrawn)
            if (results != null) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = palette.borderStrong)
                Spacer(Modifier.height(12.dp))
                LastResults(results, nowSeconds, nameOf)
            }
        } else {
            var query by rememberSaveable(kind) { mutableStateOf("") }
            val shown = remember(candidates, query) { candidates.matching(query) }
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
            PpfTextField(query, { query = it }, stringResource(Res.string.elections_scrutin_search), Modifier.fillMaxWidth().testTag(ScrutinPageTags.SEARCH), singleLine = true)
            Spacer(Modifier.height(12.dp))
            if (shown.isEmpty()) {
                Text(stringResource(Res.string.elections_scrutin_search_none, query.trim()), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            } else {
                CandidateGrid(shown, onOpenCandidate, onOpenParty)
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.elections_scrutin_portraits_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            DeclarationSources(candidates.all)
            WithdrawnCandidacies(candidates.withdrawn)
            Spacer(Modifier.height(12.dp))
            // The one main action of the screen.
            PpfPrimaryButton(onClick = { onCompare(kind) }, text = stringResource(Res.string.elections_scrutin_compare), modifier = Modifier.fillMaxWidth().testTag(ScrutinPageTags.COMPARE))
        }
    }
}

/** Identical cards, as many columns as the width allows (two on a phone), every line of the same height. */
@Composable
private fun CandidateGrid(candidates: List<ScrutinCandidate>, onOpen: (ContentAddress) -> Unit, onOpenParty: (ContentAddress) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val columns = (maxWidth / 140.dp).toInt().coerceIn(1, 4)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            candidates.chunked(columns).forEach { line ->
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    line.forEach { candidate -> CandidateCard(candidate, { onOpen(candidate.sheet) }, onOpenParty, Modifier.weight(1f).fillMaxHeight()) }
                    repeat(columns - line.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/**
 * The same card for everyone: the portrait, the name, the party as a link to its sheet, and the candidacy with its
 * day. Nothing else: no figure, no mark, no colour.
 */
@Composable
private fun CandidateCard(candidate: ScrutinCandidate, onOpen: () -> Unit, onOpenParty: (ContentAddress) -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    // Read once: a property of another module cannot be smart-cast.
    val party = candidate.party
    val partySheet = candidate.partySheet
    PpfCard(modifier.testTag(ScrutinPageTags.candidate(candidate.sheet.identifier)), onClick = onOpen, contentPadding = PaddingValues(12.dp)) {
        CandidatePortraitSlot(candidate)
        Spacer(Modifier.height(8.dp))
        Text(candidate.name.withoutExample(), style = MaterialTheme.typography.titleSmall)
        when {
            party == null -> Text(stringResource(Res.string.elections_scrutin_candidate_no_party), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            // Every party named is a link to its sheet (section 10.2).
            partySheet != null -> PpfTextButton(onClick = { onOpenParty(partySheet) }, text = party.withoutExample(), modifier = Modifier.testTag(ScrutinPageTags.party(candidate.sheet.identifier)))
            else -> Text(party.withoutExample(), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        candidate.candidacy?.let { Text(candidacyLine(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
    }
}

/**
 * « Candidature déclarée le 1er octobre 2026 » (or « en juin 2026 », « en 2026 », exactly as precise as the source),
 * « Candidature connue depuis le … » when the day of the declaration was not found, « Candidature officielle depuis
 * le … », « Candidature retirée le … ».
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

/**
 * Where the photo of the candidate goes (section 10.2: a public photo under a free licence for each candidate, in
 * place of the coloured initials). The common portrait component comes from the lot 4; until it is plugged in here,
 * every candidate has the same neutral silhouette, never initials for some only.
 */
@Composable
private fun CandidatePortraitSlot(candidate: ScrutinCandidate, size: Dp = 40.dp) {
    val palette = PpfTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(size).clip(CircleShape).background(palette.surface1), contentAlignment = Alignment.Center) {
            Icon(Lucide.User, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(size * 0.6f))
        }
        if (candidate.isExample) {
            Spacer(Modifier.size(8.dp))
            ExampleBadge()
        }
    }
}

/** The source of each declaration, one touch away: who reported it, with its page. */
@Composable
private fun DeclarationSources(candidates: List<ScrutinCandidate>) {
    val declared = candidates.filter { it.candidacy != null }
    if (declared.isEmpty()) return
    val open = rememberOpenUrl()
    var expanded by rememberSaveable { mutableStateOf(false) }
    PpfTextButton(
        onClick = { expanded = !expanded },
        text = stringResource(if (expanded) Res.string.elections_scrutin_declarations_hide else Res.string.elections_scrutin_declarations_show),
        modifier = Modifier.testTag(ScrutinPageTags.DECLARATIONS_TOGGLE),
    )
    if (expanded) {
        Column(Modifier.fillMaxWidth().testTag(ScrutinPageTags.DECLARATIONS)) {
            declared.forEach { candidate ->
                val candidacy = candidate.candidacy ?: return@forEach
                val declaration = candidacy.declared
                PpfTextButton(
                    onClick = { open(declaration.url) },
                    text = stringResource(Res.string.elections_scrutin_declaration_source, candidate.name.withoutExample(), declarationLine(candidacy), declaration.source.withoutExample()),
                )
            }
        }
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
