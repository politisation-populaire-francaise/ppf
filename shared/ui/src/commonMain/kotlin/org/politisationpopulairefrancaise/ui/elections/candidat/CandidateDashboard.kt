package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.argent.AllowanceKind
import org.politisationpopulairefrancaise.core.elections.argent.AmountBasis
import org.politisationpopulairefrancaise.core.elections.candidat.Candidacy
import org.politisationpopulairefrancaise.core.elections.candidat.CandidacyStatus
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateRoundResult
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateWidget
import org.politisationpopulairefrancaise.core.elections.candidat.ElectionRounds
import org.politisationpopulairefrancaise.core.elections.candidat.EmptyReason
import org.politisationpopulairefrancaise.core.elections.candidat.MembershipKind
import org.politisationpopulairefrancaise.core.elections.candidat.PopularitySummary
import org.politisationpopulairefrancaise.core.elections.candidat.ResultFormat
import org.politisationpopulairefrancaise.core.elections.candidat.ResultsSummary
import org.politisationpopulairefrancaise.core.elections.candidat.Slot
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEvent
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCandidateScore
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Portrait
import org.politisationpopulairefrancaise.ui.components.PortraitCredits
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.ResultTile
import org.politisationpopulairefrancaise.ui.components.TimelinePoint
import org.politisationpopulairefrancaise.ui.components.WidgetCard
import org.politisationpopulairefrancaise.ui.components.WidgetGrid
import org.politisationpopulairefrancaise.ui.components.WidgetLine
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.themeLabel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.FollowButton
import org.politisationpopulairefrancaise.ui.voir.OriginLine
import org.politisationpopulairefrancaise.ui.voir.isExample
import org.politisationpopulairefrancaise.ui.voir.label
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/** What the sheet can ask of the page around it. */
internal class CandidateActions(
    val compare: () -> Unit,
    val openParty: (ContentAddress) -> Unit,
    val followed: Boolean,
    val toggleFollow: () -> Unit,
    val reply: () -> Unit,
    val report: () -> Unit,
)

/** The photograph of the person, when PPF holds a free one: the decoded image and its rights. */
internal class CandidatePortrait(val image: ImageBitmap?, val credits: PortraitCredits?)

/**
 * The dashboard of a candidate: the widgets of [CandidateWidget.dashboard], in that order and at the same size
 * for everyone. One column on phones (every card at full width), two on tablets, three on computers with the
 * identity on two. An empty widget stays in its place and says why.
 */
@Composable
internal fun CandidateDashboard(
    profile: CandidateProfile,
    state: CandidateSheetState,
    actions: CandidateActions,
    portrait: CandidatePortrait,
    columns: Int,
    modifier: Modifier = Modifier,
    /** The widgets shown, in this order: the summary of the sheet shows the identity first and the rest after its rows. */
    kinds: List<CandidateWidget> = CandidateWidget.dashboard,
    /** False when the page around carries the one filled button « Comparer » itself. */
    compareInIdentity: Boolean = true,
    footnote: Boolean = true,
) {
    Column(modifier.fillMaxWidth()) {
        WidgetGrid(columns) {
            kinds.forEach { kind ->
                widget(span = if (kind == CandidateWidget.IDENTITY) 2 else 1) { cell ->
                    val tagged = cell.testTag(CandidateTags.widget(kind.id))
                    when (kind) {
                        CandidateWidget.IDENTITY -> IdentityWidget(profile, actions, portrait, tagged, compareInIdentity)
                        CandidateWidget.RESULTS -> ResultsWidget(profile, state, tagged)
                        CandidateWidget.POPULARITY -> PopularityWidget(profile, state, tagged)
                        CandidateWidget.PARTY -> PartyWidget(profile, state, actions, tagged)
                        CandidateWidget.POSITIONS -> PositionsWidget(profile, state, tagged)
                        CandidateWidget.HISTORY -> HistoryWidget(profile, state, actions, tagged)
                        CandidateWidget.PROGRAMME -> ProgrammeWidget(profile, state, tagged)
                        CandidateWidget.JUSTICE -> JusticeWidget(profile, state, tagged)
                        CandidateWidget.MONEY -> MoneyWidget(profile, state, tagged)
                        CandidateWidget.TRANSPARENCY -> TransparencyWidget(profile, state, tagged)
                    }
                }
            }
        }
        if (footnote) {
            Spacer(Modifier.height(16.dp))
            Text(stringResource(Res.string.candidat_same_for_all), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkSubtle)
        }
    }
}

/** A widget of the dashboard with its title, its pictogram and its « Voir tout », which opens its tab or its page of detail. */
@Composable
private fun DashboardWidget(
    widget: CandidateWidget,
    state: CandidateSheetState,
    modifier: Modifier,
    emptyReason: String? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val title = stringResource(widget.title)
    WidgetCard(
        title = title,
        modifier = modifier,
        icon = widget.icon,
        emptyReason = emptyReason,
        seeAll = stringResource(Res.string.candidat_see_all),
        seeAllDescription = stringResource(Res.string.candidat_see_all_of, title),
        onSeeAll = { state.open(widget) },
        seeAllTag = CandidateTags.seeAll(widget.id),
        content = content,
    )
}

/**
 * The name of a party as a link to its sheet (owner's decision of 12 November 2026: every party named is a
 * clickable link). A party without a sheet in « Voir » is written in plain text and says so.
 */
@Composable
internal fun PartyLink(
    name: String,
    party: ContentAddress?,
    onOpenParty: (ContentAddress) -> Unit,
    modifier: Modifier = Modifier,
    supporting: String? = null,
    /** A movement that files no accounts as a party: named in plain text, with its source, never a link. */
    movement: Boolean = false,
) {
    val palette = PpfTheme.palette
    val shown = name.withoutExample()
    if (party == null) {
        val why = stringResource(if (movement) Res.string.candidat_membership_movement else Res.string.candidat_party_no_sheet)
        Column(modifier.padding(vertical = 3.dp)) {
            Text(name, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
            Text(listOfNotNull(supporting, why).joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        return
    }
    val describe = stringResource(Res.string.candidat_party_open_named, shown)
    Row(
        modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = { onOpenParty(party) })
            .heightIn(min = PpfTheme.dimens.touchTarget)
            .testTag(CandidateTags.partyLink(party.identifier))
            .semantics(mergeDescendants = true) { contentDescription = listOfNotNull(describe, supporting).joinToString(", ") },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.Landmark, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f, fill = false)) {
            if (name.isExample()) ExampleBadge()
            Text(shown, style = MaterialTheme.typography.labelLarge, color = palette.brand, maxLines = 2, overflow = TextOverflow.Ellipsis)
            if (supporting != null) Text(supporting, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        Spacer(Modifier.width(4.dp))
        Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// 1. Identity

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdentityWidget(profile: CandidateProfile, actions: CandidateActions, portrait: CandidatePortrait, modifier: Modifier, compare: Boolean = true) {
    val palette = PpfTheme.palette
    val person = profile.person
    val name = person.name.withoutExample()
    val open = rememberOpenUrl()
    InfoCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // A free photograph hosted by PPF, or the same neutral silhouette for everyone: never coloured initials.
            if (portrait.image == null && portrait.credits != null) {
                // A free photograph exists but is not shown on this device yet: the silhouette never says there is none.
                val notShown = stringResource(Res.string.candidat_photo_not_shown)
                Box(Modifier.clearAndSetSemantics { contentDescription = notShown }) { Portrait(null, name, size = 72.dp) }
            } else {
                Portrait(portrait.image, name, size = 72.dp)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                if (person.name.isExample()) {
                    ExampleBadge()
                    Spacer(Modifier.height(4.dp))
                }
                Text(name, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
                Text(
                    person.function ?: stringResource(Res.string.candidat_function_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                )
            }
        }
        PhotoLine(portrait, open)
        profile.parties.current?.let { PartyLink(it.name, it.party, actions.openParty, movement = it.kind == MembershipKind.MOVEMENT) }
        Spacer(Modifier.height(6.dp))
        val candidacy = profile.candidacy
        if (candidacy != null) Text(candidacy.election.label, style = MaterialTheme.typography.labelLarge, color = palette.ink)
        // The candidacy and its source on one line: a short « Source » whose full name is read by screen readers.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(candidacyLine(candidacy), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.weight(1f))
            candidacy?.url?.let { url ->
                val describe = stringResource(Res.string.candidat_candidacy_source)
                PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_source_short), modifier = Modifier.semantics { contentDescription = describe })
            }
        }
        Spacer(Modifier.height(4.dp))
        // Two discreet actions, both outlined: the sheet has no filled button, nothing here asks to act for or against.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            FollowButton(actions.followed, person.name, onToggle = actions.toggleFollow)
            if (compare) {
                val describe = stringResource(Res.string.candidat_compare_description, name)
                PpfSecondaryButton(
                    onClick = actions.compare,
                    text = stringResource(Res.string.candidat_compare),
                    small = true,
                    icon = Lucide.ArrowUpDown,
                    modifier = Modifier.testTag(CandidateTags.COMPARE).semantics { contentDescription = describe },
                )
            }
        }
    }
}

/**
 * The one line under the portrait, in three states: no free photograph (« Pas de photo libre de droits »), a free
 * photograph not shown on this device yet (being loaded, or not received: never said to be missing), or its author
 * and licence with a short « Source » (its rights one touch away). The rights only come with the photograph shown.
 */
@Composable
private fun PhotoLine(portrait: CandidatePortrait, open: (String) -> Unit) {
    val palette = PpfTheme.palette
    val credits = portrait.credits
    // Without a photograph the portrait beside already says these words, with the name: they are not read twice.
    when {
        credits == null -> Text(stringResource(Res.string.candidat_photo_none), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { })
        portrait.image == null -> Text(stringResource(Res.string.candidat_photo_not_shown), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.padding(top = 4.dp).clearAndSetSemantics { })
        else -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Res.string.candidat_photo_credit, credits.author, credits.licence), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.weight(1f))
            val describe = stringResource(Res.string.candidat_photo_source)
            PpfTextButton(onClick = { open(credits.source) }, text = stringResource(Res.string.candidat_source_short), modifier = Modifier.semantics { contentDescription = describe })
        }
    }
}

/**
 * Where the candidacy stands, with its date: the same sentence shapes for everyone (D-264: every candidate declared
 * in public). A declaration is dated only with who reported it; a candidacy known from a comparator alone, without
 * that source, is said « Candidature déclarée » without any date.
 */
@Composable
internal fun candidacyLine(candidacy: Candidacy?): String {
    val date = candidacy?.date
    val source = candidacy?.source
    return when {
        candidacy == null -> stringResource(Res.string.candidat_candidacy_none)
        date == null -> stringResource(Res.string.candidat_candidacy_declared_undated)
        candidacy.status == CandidacyStatus.OFFICIAL -> stringResource(Res.string.candidat_candidacy_official, date.toFrench())
        candidacy.status == CandidacyStatus.WITHDRAWN && source != null -> stringResource(Res.string.candidat_candidacy_withdrawn, date.toFrench(), source)
        source != null -> stringResource(Res.string.candidat_candidacy_declared_on, date.toFrench(), source)
        else -> stringResource(Res.string.candidat_candidacy_declared_undated)
    }
}

// ---------------------------------------------------------------------------------------------
// 2. Results

@Composable
private fun ResultsWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    val palette = PpfTheme.palette
    when (val results = profile.results) {
        ResultsSummary.NotPublished -> DashboardWidget(CandidateWidget.RESULTS, state, modifier, emptyReason = stringResource(Res.string.candidat_results_none))
        is ResultsSummary.LastPresidential -> DashboardWidget(CandidateWidget.RESULTS, state, modifier) {
            Text(results.rounds.election.label, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            Spacer(Modifier.height(6.dp))
            RoundTiles(results.rounds)
        }
        is ResultsSummary.NotACandidate -> DashboardWidget(CandidateWidget.RESULTS, state, modifier) {
            Text(stringResource(Res.string.candidat_results_not_candidate, results.presidential.label), style = MaterialTheme.typography.bodyMedium, color = palette.ink)
            results.lastOwn?.let { own ->
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.candidat_results_last_own, own.election.label), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                Spacer(Modifier.height(6.dp))
                RoundTiles(own)
            }
        }
    }
}

/** The two tiles of an election, side by side and at the same height: « 1er tour », « 2e tour ». */
@Composable
internal fun RoundTiles(rounds: ElectionRounds, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        RoundTile(stringResource(Res.string.candidat_round_first), rounds.first, stringResource(Res.string.candidat_round_unknown), Modifier.weight(1f).fillMaxHeight())
        RoundTile(stringResource(Res.string.candidat_round_second), rounds.second, stringResource(Res.string.candidat_round_absent), Modifier.weight(1f).fillMaxHeight())
    }
}

@Composable
private fun RoundTile(label: String, result: CandidateRoundResult?, absent: String, modifier: Modifier) {
    if (result == null) {
        ResultTile(label, value = null, percent = null, modifier = modifier, detail = absent)
    } else {
        ResultTile(label, ResultFormat.percent(result.percentOfCast), result.percentOfCast, modifier, detail = votesText(result))
    }
}

@Composable
internal fun votesText(result: CandidateRoundResult): String? =
    result.votes?.let { stringResource(Res.string.candidat_votes_count, FrenchNumbers.format(it.toDouble())) }

// ---------------------------------------------------------------------------------------------
// 3. Popularity: the latest published polls, one by one; never an average, nothing on the eve and the day of a vote

@Composable
private fun PopularityWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    when (val popularity = profile.popularity) {
        PopularitySummary.Frozen -> DashboardWidget(CandidateWidget.POPULARITY, state, modifier, emptyReason = stringResource(Res.string.candidat_polls_frozen))
        PopularitySummary.NotPublished -> DashboardWidget(CandidateWidget.POPULARITY, state, modifier, emptyReason = stringResource(Res.string.candidat_polls_none))
        is PopularitySummary.Polls -> DashboardWidget(CandidateWidget.POPULARITY, state, modifier) {
            // The curve above the figures (owner's words: « au dessus des card contenant les chiffres »), its table one touch away.
            // In the widget the curve keeps its periods, its table and its barometers; its notes stay on the page of detail.
            PopularityCharts(popularity.trend, profile.today, tableShown = false, inWidget = true)
            // Each score apart, with its poll named: nothing is combined on the widget.
            popularity.latest(PopularitySummary.DASHBOARD_POLLS).forEach { line ->
                WidgetLine(pollValue(line), supporting = stringResource(Res.string.candidat_poll_line, line.poll.institute, line.poll.publishedOn.toFrenchShort()))
            }
            // Apart from the polls and under them: the average, under its exact label, never called a poll.
            popularity.averages.firstOrNull()?.let { mine ->
                WidgetLine(averageValue(mine), label = stringResource(Res.string.elections_polls_average_label), maxLines = 1)
            }
        }
    }
}

/** « Premier tour, cinq candidats testés : 24,5 % »: the hypothesis in the words of the publication, then the figure as published. */
@Composable
internal fun pollValue(line: PollCandidateScore): String =
    stringResource(Res.string.candidat_poll_value, line.hypothesis.label, line.score.share.toFrench())

// ---------------------------------------------------------------------------------------------
// 4. Party

@Composable
private fun PartyWidget(profile: CandidateProfile, state: CandidateSheetState, actions: CandidateActions, modifier: Modifier) {
    val current = profile.parties.current
    DashboardWidget(CandidateWidget.PARTY, state, modifier, emptyReason = stringResource(Res.string.candidat_party_none).takeIf { current == null }) {
        if (current != null) {
            val acronym = profile.party.valueOrNull?.takeIf { it.address == current.party }?.acronym
            PartyLink(listOfNotNull(current.name, acronym?.let { "($it)" }).joinToString(" "), current.party, actions.openParty, movement = current.kind == MembershipKind.MOVEMENT)
            // « Membre depuis 2017 », « depuis juin 2017 », « depuis le 3 juin 2017 »: as precise as the source.
            WidgetLine(
                profile.partySince?.let { stringResource(Res.string.candidat_party_member, sinceWords(it)) }
                    ?: stringResource(Res.string.candidat_party_since_unknown),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 5. Positions: the last words quoted, the last vote

@Composable
private fun PositionsWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    DashboardWidget(CandidateWidget.POSITIONS, state, modifier) {
        when (val words = profile.lastWords) {
            is Slot.Filled -> WidgetLine("« ${words.value.text} »", label = stringResource(Res.string.candidat_last_words, words.value.date.toFrenchShort()), maxLines = 3)
            is Slot.Empty -> WidgetLine(nothingOn(profile.today), label = stringResource(Res.string.candidat_last_words_label))
        }
        // The last vote is not in « Discours » (where « Voir tout » leads): the line itself opens the person's own votes
        // in « Votes publics », aligned with the other lines, a chevron at its right. « Voir tout » stays the only way to « Discours ».
        if (profile.lastVote is Slot.Filled || profile.holdsParliamentaryMandate) {
            val describe = stringResource(Res.string.candidat_own_votes_description)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClickLabel = describe) { state.openOwnVotes() }
                    .heightIn(min = PpfTheme.dimens.touchTarget)
                    .testTag(CandidateTags.OWN_VOTES),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LastVoteLine(profile, Modifier.weight(1f))
                Spacer(Modifier.width(4.dp))
                Icon(Lucide.ChevronRight, contentDescription = null, tint = PpfTheme.palette.brand, modifier = Modifier.size(18.dp))
            }
        } else {
            LastVoteLine(profile, Modifier)
        }
    }
}

/** « Dernier vote, 12 mars 2026 », the official title and the vote; or why there is none. */
@Composable
private fun LastVoteLine(profile: CandidateProfile, modifier: Modifier) {
    when (val vote = profile.lastVote) {
        is Slot.Filled -> WidgetLine(
            vote.value.title,
            modifier = modifier,
            label = stringResource(Res.string.candidat_last_vote, vote.value.date.toFrenchShort()),
            supporting = vote.value.vote?.let { stringResource(Res.string.voir_vote_position, stringResource(it.label)) },
        )
        is Slot.Empty -> WidgetLine(
            if (vote.reason == EmptyReason.NO_PARLIAMENTARY_MANDATE) stringResource(Res.string.candidat_no_parliament) else nothingOn(profile.today),
            modifier = modifier,
            label = stringResource(Res.string.candidat_last_vote_label),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 6. History: a small vertical timeline of the latest points

@Composable
private fun HistoryWidget(profile: CandidateProfile, state: CandidateSheetState, actions: CandidateActions, modifier: Modifier) {
    val latest = profile.timeline.latest(CandidateProfile.DASHBOARD_TIMELINE)
    DashboardWidget(CandidateWidget.HISTORY, state, modifier, emptyReason = nothingOn(profile.today).takeIf { latest.isEmpty() }) {
        latest.forEachIndexed { index, entry ->
            TimelinePoint(entry.category.icon, kindLabel(entry.event), entryDate(entry, short = true), last = index == latest.lastIndex) {
                // A party joined or left is named as a link to its sheet, as everywhere a party is named.
                when (val event = entry.event) {
                    is TimelineEvent.PartyJoined -> PartyLink(event.membership.name, event.membership.party, actions.openParty, movement = event.membership.kind == MembershipKind.MOVEMENT)
                    is TimelineEvent.PartyLeft -> PartyLink(event.membership.name, event.membership.party, actions.openParty, movement = event.membership.kind == MembershipKind.MOVEMENT)
                    else -> Text(entryTitle(event), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** The one line that names a point of the timeline. A fictitious fact keeps its [EXEMPLE] marker in the line. */
@Composable
internal fun entryTitle(event: TimelineEvent): String = when (event) {
    is TimelineEvent.MandateBegan -> mandateLine(event.mandate)
    is TimelineEvent.MandateEnded -> mandateLine(event.mandate)
    is TimelineEvent.FunctionBegan -> functionLine(event.function)
    is TimelineEvent.FunctionEnded -> functionLine(event.function)
    is TimelineEvent.BodyJoined -> event.body.name
    is TimelineEvent.BodyLeft -> event.body.name
    is TimelineEvent.SanctionPronounced -> event.sanction.sanction
    is TimelineEvent.AboutFact -> event.fact.title
    is TimelineEvent.RoundResult -> event.result.election.label + " · " + stringResource(
        if (event.result.round == 2) Res.string.candidat_round_result_second else Res.string.candidat_round_result_first,
        ResultFormat.percent(event.result.percentOfCast),
    )
    is TimelineEvent.CandidacyDeclared -> event.candidacy.election.label
    is TimelineEvent.PartyJoined -> event.membership.name
    is TimelineEvent.PartyLeft -> event.membership.name
    is TimelineEvent.ConstitutionAnswered -> stringResource(Res.string.candidat_constitution)
    is TimelineEvent.PositionChanged -> event.change.subject
}

// ---------------------------------------------------------------------------------------------
// 7. Programme: the first themes of the comparator, the same for everyone

@Composable
private fun ProgrammeWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    when (val programme = profile.programme) {
        is Slot.Empty -> DashboardWidget(CandidateWidget.PROGRAMME, state, modifier, emptyReason = stringResource(Res.string.candidat_programme_none))
        is Slot.Filled -> DashboardWidget(CandidateWidget.PROGRAMME, state, modifier) {
            programme.value.themes.take(CandidateProfile.DASHBOARD_THEMES).forEach { theme ->
                WidgetLine(
                    theme.position?.summary ?: nothingOn(profile.today),
                    label = themeLabel(theme.theme),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 8. Justice and probity: the statuses in full words, no alert colour

@Composable
private fun JusticeWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    val board = profile.justice
    DashboardWidget(
        CandidateWidget.JUSTICE, state, modifier,
        emptyReason = stringResource(Res.string.candidat_justice_none, profile.today.toFrenchShort()).takeIf { board.isEmpty },
    ) {
        // One line per section, the violences first, in the same order and the same words for everyone: what is
        // published in a full sentence (« 1 procédure en cours »), an empty section said empty. The four numbers in
        // full stay in the tab; « Voir tout » opens it.
        board.sections.forEach { content ->
            WidgetLine(
                countsInWords(content.counts) ?: nothingOn(profile.today),
                label = stringResource(content.section.title),
                maxLines = 3,
            )
        }
        Text(stringResource(Res.string.candidat_presumption_short), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkSubtle, modifier = Modifier.padding(top = 4.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Money and interests: the current allowance, the latest incomes declared, the number of participations declared

@Composable
private fun MoneyWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    val money = profile.money
    DashboardWidget(CandidateWidget.MONEY, state, modifier, emptyReason = nothingOn(profile.today).takeIf { money.isEmpty }) {
        // The allowance of the current mandate, as the official scale gives it (net when the scale gives it).
        val allowance = money.scale?.items?.let { items ->
            items.firstOrNull { it.kind == AllowanceKind.ALLOWANCE && it.basis == AmountBasis.NET } ?: items.firstOrNull { it.kind == AllowanceKind.ALLOWANCE }
        }
        if (allowance != null) {
            WidgetLine(allowanceValue(allowance), label = stringResource(Res.string.candidat_money_current_allowance), supporting = stringResource(Res.string.candidat_state_official))
        }
        val interests = money.interests
        val year = money.latestIncomeYear
        if (interests != null && year != null) {
            val lines = interests.incomes.filter { it.year == year }
            val first = lines.firstOrNull()
            WidgetLine(
                first?.let { "${it.activity} : ${it.netBeforeTax?.toFrench() ?: stringResource(Res.string.candidat_money_none_word)}" } ?: stringResource(Res.string.candidat_state_nothing),
                label = stringResource(Res.string.candidat_money_latest_income, year),
                supporting = stringResource(Res.string.candidat_money_more_activities, lines.size - 1).takeIf { lines.size > 1 },
            )
        }
        val holdings = interests?.holdings?.size ?: 0
        WidgetLine(
            if (holdings == 0) stringResource(Res.string.candidat_money_no_holding) else pluralStringResource(Res.plurals.candidat_money_holdings_count, holdings, holdings),
            label = stringResource(Res.string.candidat_money_holdings),
        )
    }
}

// ---------------------------------------------------------------------------------------------
// 9. Transparency and commitments

@Composable
private fun TransparencyWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    val open = rememberOpenUrl()
    DashboardWidget(CandidateWidget.TRANSPARENCY, state, modifier) {
        WidgetLine(constitutionLine(profile), label = stringResource(Res.string.candidat_constitution), maxLines = 3)
        val declaration = profile.interestsDeclaration?.url
        if (declaration == null) {
            WidgetLine(stringResource(Res.string.candidat_interests_none), label = stringResource(Res.string.candidat_interests))
        } else {
            Text(stringResource(Res.string.candidat_interests), style = MaterialTheme.typography.labelMedium, color = PpfTheme.palette.inkSubtle, modifier = Modifier.padding(top = 3.dp))
            PpfTextButton(onClick = { open(declaration) }, text = stringResource(Res.string.candidat_interests_open))
        }
    }
}

/** Where the answer of the candidate to the Constitution Citoyenne et Démocratique stands, in one sentence. */
@Composable
internal fun constitutionLine(profile: CandidateProfile): String = when (val slot = profile.constitution) {
    is Slot.Empty -> stringResource(Res.string.candidat_constitution_not_sent)
    is Slot.Filled -> {
        val answer = slot.value
        val engagement = answer.row.engagement
        val deadline = answer.pacte.deadline
        when {
            engagement != null -> stringResource(Res.string.candidat_constitution_answered, engagement.receivedOn.toFrench(), answer.row.signed, answer.row.refused, answer.row.unanswered)
            answer.deadlinePassed -> stringResource(Res.string.candidat_constitution_no_answer)
            deadline != null -> stringResource(Res.string.candidat_constitution_awaiting, deadline.toFrench())
            else -> stringResource(Res.string.candidat_constitution_awaiting_undated)
        }
    }
}

/** The origin of the sheet (« Rédigé par l'IA », date of update), the right of reply and the report of an error: the foot of every tab. */
@Composable
internal fun SheetFoot(profile: CandidateProfile, actions: CandidateActions, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = 8.dp)) {
        OriginLine(profile.person.article)
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            PpfTextButton(onClick = actions.reply, text = stringResource(Res.string.voir_reply_button), modifier = Modifier.testTag(CandidateTags.REPLY))
            PpfTextButton(onClick = actions.report, text = stringResource(Res.string.voir_req_report_link), color = PpfTheme.palette.inkMuted, modifier = Modifier.testTag(CandidateTags.REPORT))
        }
    }
}
