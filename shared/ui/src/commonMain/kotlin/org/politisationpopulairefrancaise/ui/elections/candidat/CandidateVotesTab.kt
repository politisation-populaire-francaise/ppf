package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.CandidateParty
import org.politisationpopulairefrancaise.core.decider.CandidateVotes
import org.politisationpopulairefrancaise.core.decider.PartyBallot
import org.politisationpopulairefrancaise.core.elections.argent.ActivityKind
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.MandateParticipation
import org.politisationpopulairefrancaise.core.elections.candidat.MembershipKind
import org.politisationpopulairefrancaise.core.elections.candidat.OwnVote
import org.politisationpopulairefrancaise.core.elections.candidat.PartyMajority
import org.politisationpopulairefrancaise.core.elections.candidat.PublicVotes
import org.politisationpopulairefrancaise.core.elections.candidat.VoteFilter
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.core.voir.VotePosition
import org.politisationpopulairefrancaise.core.voir.parlement.Chamber
import org.politisationpopulairefrancaise.core.voir.parlement.PartyBasis
import org.politisationpopulairefrancaise.core.voir.parlement.Position
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.decider.PastVotesState
import org.politisationpopulairefrancaise.ui.decider.PastVotesStatus
import org.politisationpopulairefrancaise.ui.decider.megabytes
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.themeLabel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.parlement.causeLabel
import org.politisationpopulairefrancaise.ui.voir.parlement.label
import org.politisationpopulairefrancaise.ui.voir.parlement.text
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/*
 * The tab « Votes publics » (owner's decisions of 12 November 2026): every public vote of the candidate, in two
 * lists. « Votes en tant qu'élu »: the person's own nominal votes, with their participation in the public ballots
 * (the rate, the raw numbers and the definition of « Voir », D-065). « Votes du parti »: one accordion per party,
 * the party of today open first, then the previous ones from the latest to the oldest, each bounded to the period
 * of membership; on each ballot the four numbers of the party's members and, beside them, the most frequent
 * position in a word. Nothing is ranked or sorted by a figure. Nothing is asked of the server about one candidate:
 * the history of the assemblies is downloaded once, for every party, and read on the device (D-066, D-117).
 */
internal fun LazyListScope.votesTab(
    profile: CandidateProfile,
    state: CandidateSheetState,
    pastVotes: PastVotesState,
    onOpenParty: (ContentAddress) -> Unit,
    /** Opens « Voir », where the votes of the assemblies are downloaded on a gesture, their size shown first (D-065); null without a shell. */
    onOpenVoir: (() -> Unit)?,
) {
    val sheet = profile.sheet
    val rules = sheet?.themeWords.orEmpty()
    item(key = "votes-views") {
        val views = VotesView.entries
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            PpfTabs(
                labels = listOf(stringResource(Res.string.candidat_votes_as_elected), stringResource(Res.string.candidat_votes_of_party)),
                selected = state.votesView.ordinal,
                onSelect = { state.votesView = views[it] },
                tagFor = { CandidateTags.votesView(views[it].id) },
            )
        }
    }
    // The search and the filters come only above a list: a sheet without votes says why instead.
    val filters: LazyListScope.() -> Unit = {
        item(key = "votes-filters") { VoteFilterBar(state, themes = rules.map { it.theme }, withPosition = state.votesView == VotesView.OWN) }
    }

    if (state.votesView == VotesView.OWN) {
        val status = pastVotes.status
        val ready = status as? PastVotesStatus.Ready
        val memberId = profile.memberId
        val official = if (ready != null && memberId != null) ready.catalog.votesOf(memberId) else emptyList()
        val own = PublicVotes.own(official, profile.facts)
        if (own.isEmpty() && !profile.holdsParliamentaryMandate) {
            item(key = "votes-own-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_no_parliament)) } }
            return
        }
        // Where the nominal votes of the mandate stand on this device, said first: being read, unavailable, not linked
        // to the sheet, or not downloaded. Never a list that looks empty, as if an elected member had never voted.
        // A sheet not linked to them that still lists votes from sourced facts says so under the count instead, never
        // in a card above that would contradict the list.
        val linked = memberId != null
        if (official.isEmpty() && (profile.holdsParliamentaryMandate || linked) && (linked || own.isEmpty())) {
            item(key = "votes-own-status") { OwnVotesStatus(status, linked = linked, onOpenVoir = onOpenVoir) }
        }
        // The participation in the public ballots of the mandate (owner's words: « on affiche tout en détail »): the
        // total, the votes and the non-votes with the definition in sight, the rest one touch away; under the figures,
        // « Activité au Parlement » and « Dans la presse », folded.
        val participation = if (ready != null && memberId != null) ready.catalog.participation(memberId) else null
        if (participation != null) {
            val detail = MandateParticipation.of(participation, official)
            item(key = "votes-participation") { ParticipationCard(detail, state) }
        }
        item(key = "votes-activity-press") { ActivityAndPress(profile, state) }
        // Without any vote on the device, neither a count nor filters: the card above says why.
        if (own.isEmpty()) return
        filters()
        val listed = PublicVotes.filterOwn(own, state.voteFilter, rules, profile.today)
        item(key = "votes-own-head") {
            ListHead(
                count = listed.size,
                filtered = state.voteFilter.count > 0 || state.voteFilter.query.isNotBlank(),
                today = profile.today,
                themeRule = state.voteFilter.theme != null,
                notes = listOf(
                    stringResource(if (official.isNotEmpty()) Res.string.candidat_votes_own_official else Res.string.candidat_votes_own_facts),
                    stringResource(Res.string.candidat_votes_note),
                ),
                state = state,
                notesKey = "lecture-elu",
                linkNote = stringResource(Res.string.candidat_votes_facts_not_linked).takeIf { !linked && profile.holdsParliamentaryMandate },
            )
        }
        val shown = listed.take(state.votesShown(OWN_LIST))
        items(count = shown.size, key = { "votes-own-${shown[it].id}" }) { index -> OwnVoteCard(shown[index], state) }
        if (listed.size > shown.size) item(key = "votes-more") { MoreButton(state, OWN_LIST) }
        return
    }

    // « Votes du parti »
    val parties = PublicVotes.partiesOf(sheet, profile.address)
    if (sheet == null || parties.isEmpty) {
        item(key = "votes-party-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_votes_no_party)) } }
        return
    }
    when (val status = pastVotes.status) {
        PastVotesStatus.Loading -> {
            item(key = "votes-loading") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.decider_votes_loading)) } }
            return
        }
        PastVotesStatus.Unavailable -> {
            item(key = "votes-unavailable") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.decider_votes_unavailable)) } }
            return
        }
        is PastVotesStatus.Ready -> if (status.bytesToDownload > 0) {
            item(key = "votes-download") {
                InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.VOTES_DOWNLOAD)) {
                    Text(stringResource(Res.string.decider_votes_download_text, megabytes(status.bytesToDownload)), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(8.dp))
                    PpfSecondaryButton(
                        onClick = { pastVotes.downloadAll() },
                        text = stringResource(if (pastVotes.downloading) Res.string.decider_votes_downloading else Res.string.decider_votes_download),
                        enabled = !pastVotes.downloading,
                    )
                }
            }
        }
    }
    val votes: CandidateVotes? = pastVotes.cached(sheet, profile.address)
    if (votes == null) {
        item(key = "votes-reading") { Quiet(stringResource(Res.string.decider_votes_loading)) }
        return
    }
    filters()
    val filtered = state.voteFilter.count > 0 || state.voteFilter.query.isNotBlank()
    item(key = "votes-party-notes") {
        Column(Modifier.fillMaxWidth()) {
            // A theme set as a filter: its rule stays in sight. The other notes for reading are one touch away.
            if (state.voteFilter.theme != null) Text(stringResource(Res.string.candidat_votes_theme_rule), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
            ReadingNotes(
                listOf(
                    stringResource(Res.string.candidat_party_votes_intro),
                    stringResource(Res.string.candidat_votes_party_note),
                    stringResource(Res.string.candidat_majority_method),
                ),
                state,
                key = "lecture-parti",
            )
        }
    }
    // One accordion per party: those of today first and open, then the previous ones, the latest first, folded.
    parties.all.forEach { party ->
        val key = "${party.party}-${party.from.toIso()}"
        val current = party.to == null
        val open = state.isPartyOpen(key, byDefault = current)
        val listed = PublicVotes.filterParty(votes.all, listOf(party), state.voteFilter, rules, profile.today)
        // The membership of the sheet tied to this organ of the assemblies, when the sheet names it: its name is shown with it.
        val membership = profile.parties.ofOrgan(party.party)
        item(key = "votes-party-$key") { PartyHeader(party, votes, membership?.name, listed.size, open, onToggle = { state.toggleParty(key, byDefault = current) }, tag = CandidateTags.partyVotes(key)) }
        // The party as a link to its sheet, apart from the header (which opens and folds the accordion).
        if (membership != null) {
            item(key = "votes-party-link-$key") { PartyLink(membership.name, membership.party, onOpenParty, movement = membership.kind == MembershipKind.MOVEMENT) }
        }
        if (open) {
            if (listed.isEmpty()) {
                item(key = "votes-party-none-$key") {
                    Quiet(if (filtered) stringResource(Res.string.candidat_votes_none) else stringResource(Res.string.candidat_votes_party_none_on_device, profile.today.toFrench()))
                }
            }
            val shown = listed.take(state.votesShown(key))
            items(count = shown.size, key = { "votes-party-$key-${shown[it].ballot.id}" }) { index -> PartyBallotCard(shown[index]) }
            if (listed.size > shown.size) item(key = "votes-more-$key") { MoreButton(state, key) }
        }
    }
}

private const val OWN_LIST = "elu"

/** The search in the official titles, then « Filtres »: period, theme, assembly and, for the person's own votes, the four positions. */
@Composable
private fun VoteFilterBar(state: CandidateSheetState, themes: List<String>, withPosition: Boolean) {
    val filter = state.voteFilter
    Column(Modifier.fillMaxWidth()) {
        // The field says what it searches; its name for screen readers is « Rechercher un scrutin ».
        VotesSearchField(filter.query, onChange = { state.filterVotes(filter.copy(query = it.take(80))) })
        FiltersButton(if (withPosition) filter.count else filter.copy(position = null).count, onClick = { state.voteFiltersOpen = !state.voteFiltersOpen })
        AnimatedVisibility(state.voteFiltersOpen) {
            InfoCard(Modifier.fillMaxWidth()) {
                PeriodChoice(filter.period, onSelect = { state.filterVotes(filter.copy(period = it)) })
                if (themes.isNotEmpty()) {
                    ChoiceRow(stringResource(Res.string.candidat_filter_theme), "theme", themes, filter.theme, { themeLabel(it) }, { it }, onSelect = { state.filterVotes(filter.copy(theme = it)) })
                }
                ChoiceRow(
                    stringResource(Res.string.candidat_filter_assembly), "assemblee", Chamber.entries, filter.chamber, { stringResource(it.label) }, { it.name.lowercase() },
                    onSelect = { state.filterVotes(filter.copy(chamber = it)) },
                    anyLabel = stringResource(Res.string.candidat_filter_any_feminine),
                )
                if (withPosition) {
                    // The four positions of a public ballot, always offered together: never « contre » alone.
                    ChoiceRow(stringResource(Res.string.candidat_filter_position), "position", Position.entries, filter.position, { stringResource(it.label) }, { it.name.lowercase() }, onSelect = { state.filterVotes(filter.copy(position = it)) })
                }
                if (filter.count > 0) {
                    PpfTextButton(onClick = { state.filterVotes(VoteFilter(query = filter.query)) }, text = stringResource(Res.string.candidat_filters_reset), modifier = Modifier.testTag(CandidateTags.FILTERS_RESET))
                }
            }
        }
    }
}

/**
 * The search in the official titles of the ballots: a field that stands out from the page (card surface, marked rule,
 * magnifier), as high as a touch target, with a button that empties it. Its name is read by screen readers.
 */
@Composable
private fun VotesSearchField(value: String, onChange: (String) -> Unit) {
    val palette = PpfTheme.palette
    val hint = stringResource(Res.string.candidat_search_votes)
    val name = stringResource(Res.string.candidat_search_votes_label)
    val shape = MaterialTheme.shapes.small
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.ink),
        cursorBrush = SolidColor(palette.brand),
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).testTag(CandidateTags.VOTES_SEARCH).semantics { contentDescription = name },
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = PpfTheme.dimens.touchTarget)
                    .background(palette.surface2, shape)
                    .border(1.dp, palette.borderStrong, shape)
                    .padding(start = 12.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Lucide.Search, contentDescription = null, tint = palette.inkSubtle, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(hint, style = MaterialTheme.typography.bodyLarge, color = palette.inkSubtle, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    inner()
                }
                if (value.isNotEmpty()) {
                    PpfIconButton(Lucide.X, stringResource(Res.string.candidat_search_clear), onClick = { onChange("") }, modifier = Modifier.testTag(CandidateTags.VOTES_SEARCH_CLEAR))
                }
            }
        },
    )
}

/**
 * Why the person's nominal votes are not listed yet, in one card: being read on the device, the official data
 * unavailable, the sheet not linked to the votes of the assemblies, or the votes of the mandate not downloaded (then a
 * button opens « Voir », where they are downloaded on a gesture, their size shown first; they stay on the device).
 */
@Composable
private fun OwnVotesStatus(status: PastVotesStatus, linked: Boolean, onOpenVoir: (() -> Unit)?) {
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.block("etat-des-votes"))) {
        when {
            !linked -> Quiet(stringResource(Res.string.candidat_votes_not_linked))
            status is PastVotesStatus.Loading -> Quiet(stringResource(Res.string.decider_votes_loading))
            status is PastVotesStatus.Unavailable -> Quiet(stringResource(Res.string.decider_votes_unavailable))
            else -> {
                Text(stringResource(Res.string.candidat_votes_not_on_device), style = MaterialTheme.typography.bodyMedium)
                Quiet(stringResource(Res.string.candidat_votes_download_in_voir), Modifier.padding(top = 4.dp))
                if (onOpenVoir != null) {
                    Spacer(Modifier.height(8.dp))
                    PpfSecondaryButton(onClick = onOpenVoir, text = stringResource(Res.string.candidat_votes_open_voir), icon = Lucide.Landmark, modifier = Modifier.testTag(CandidateTags.VOTES_OPEN_VOIR))
                }
            }
        }
    }
}

/**
 * The participation of the person in the public ballots of one mandate in one assembly (contract, section 10.5). In
 * sight: the total of the public ballots of the mandate held on the device, the number and the share of those where
 * the person voted, the number and the share of those where they did not vote, and the definition of « Voir » beside
 * the figures (D-065). One touch away: the delegations, the recorded non-votes and their official reasons, the
 * ballots without any vote recorded, the sentence that says it never ranks anyone, then the presence.
 */
@Composable
private fun ParticipationCard(detail: MandateParticipation, state: CandidateSheetState) {
    val palette = PpfTheme.palette
    fun n(value: Int) = FrenchNumbers.format(value.toDouble())
    @Composable fun share(value: Int) = stringResource(Res.string.parl_participation_value, detail.percent(value).toString())
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.block("participation"))) {
        Text(stringResource(Res.string.parl_participation_title), style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.semantics { heading() })
        val chamber = detail.chamber
        if (chamber != null) {
            // A missing day is said in words, never a question mark.
            val unknown = stringResource(Res.string.candidat_date_unknown)
            Text(
                stringResource(Res.string.candidat_participation_mandate, stringResource(chamber.label), detail.from?.toFrench() ?: unknown, detail.to?.toFrench() ?: unknown),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(Res.string.candidat_participation_total, n(detail.total)), style = MaterialTheme.typography.titleSmall)
        Text(stringResource(Res.string.candidat_participation_voted, n(detail.voted), share(detail.voted)), style = MaterialTheme.typography.bodyMedium)
        Text(stringResource(Res.string.candidat_participation_not_voted, n(detail.notVoted), share(detail.notVoted)), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(Res.string.parl_participation_definition), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        val key = "participation-detail"
        val unfolded = state.isUnfolded(key)
        UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)), foldedLabel = stringResource(Res.string.candidat_participation_more))
        AnimatedVisibility(unfolded) {
            Column(Modifier.fillMaxWidth()) {
                if (detail.delegated > 0) Text(stringResource(Res.string.candidat_participation_delegated, n(detail.delegated)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                if (detail.recordedNotVoting > 0) {
                    Text(stringResource(Res.string.candidat_participation_recorded, n(detail.recordedNotVoting)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    detail.causes.forEach { (code, count) ->
                        Text(stringResource(Res.string.candidat_participation_cause, causeLabel(code), n(count)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    }
                }
                if (detail.withoutVote > 0) Text(stringResource(Res.string.candidat_participation_without, n(detail.withoutVote)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                Text(stringResource(Res.string.parl_participation_no_ranking), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp))
                // No individual presence is in the data of the device yet (VO-35 counts it by group): said so, never guessed.
                Text(stringResource(Res.string.candidat_presence_none), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

/**
 * « Activité au Parlement » and « Dans la presse » in one card, just under the participation and folded by default:
 * what the card holds in one sentence, then both blocks one touch away.
 */
@Composable
private fun ActivityAndPress(profile: CandidateProfile, state: CandidateSheetState) {
    val key = "activite-presse"
    val unfolded = state.isUnfolded(key)
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.block("activite-presse"))) {
        Text(stringResource(Res.string.candidat_activity_press_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        Quiet(stringResource(Res.string.candidat_activity_press_summary))
        UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)), foldedLabel = stringResource(Res.string.candidat_show_detail))
        AnimatedVisibility(unfolded) {
            Column(Modifier.fillMaxWidth()) {
                ActivityBlock(profile)
                HorizontalDivider(color = PpfTheme.palette.borderStrong, modifier = Modifier.padding(vertical = 10.dp))
                PressBlock(profile)
            }
        }
    }
}

/**
 * « Activité au Parlement » (contract, section 10.7): the bills and amendments tabled (and adopted), the written and
 * oral questions, the interventions, the reports, by assembly and mandate, in raw numbers with their definition.
 * Nobody is ranked by them.
 */
@Composable
private fun ActivityBlock(profile: CandidateProfile) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    fun n(value: Int) = FrenchNumbers.format(value.toDouble())
    Column(Modifier.fillMaxWidth().testTag(CandidateTags.block("activite"))) {
        Text(stringResource(Res.string.candidat_activity_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        Text(stringResource(Res.string.candidat_activity_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        if (profile.activity.isEmpty()) {
            Quiet(stringResource(Res.string.candidat_activity_none, profile.today.toFrench()), Modifier.padding(top = 6.dp))
            return@Column
        }
        profile.activity.forEach { activity ->
            Spacer(Modifier.height(8.dp))
            val mandate = listOfNotNull(stringResource(activity.assembly.label), activity.from.toFrench() + (activity.to?.let { " · " + it.toFrench() } ?: "")).joinToString(", ")
            Text(
                mandate,
                style = MaterialTheme.typography.labelLarge,
                color = palette.inkMuted,
            )
            val tabled = activity.count(ActivityKind.AMENDMENTS_TABLED)
            val adopted = activity.count(ActivityKind.AMENDMENTS_ADOPTED)
            activity.counts.forEach { count ->
                val line = when (count.kind) {
                    ActivityKind.BILLS_TABLED -> stringResource(Res.string.candidat_activity_bills, n(count.count))
                    ActivityKind.AMENDMENTS_TABLED -> if (adopted != null) stringResource(Res.string.candidat_activity_amendments, n(count.count), n(adopted.count)) else stringResource(Res.string.candidat_activity_amendments_plain, n(count.count))
                    // Said with the tabled ones when both are given; alone otherwise.
                    ActivityKind.AMENDMENTS_ADOPTED -> if (tabled != null) null else stringResource(Res.string.candidat_activity_adopted, n(count.count))
                    ActivityKind.WRITTEN_QUESTIONS -> stringResource(Res.string.candidat_activity_written, n(count.count))
                    ActivityKind.ORAL_QUESTIONS -> stringResource(Res.string.candidat_activity_oral, n(count.count))
                    ActivityKind.INTERVENTIONS -> stringResource(Res.string.candidat_activity_interventions, n(count.count))
                    ActivityKind.REPORTS -> stringResource(Res.string.candidat_activity_reports, n(count.count))
                } ?: return@forEach
                Text(line, style = MaterialTheme.typography.bodyMedium)
                Text(stringResource(Res.string.candidat_money_register_read, count.readOn.toFrench()), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            // Short words on screen; screen readers hear which mandate each source belongs to.
            val describe = stringResource(Res.string.candidat_money_source_named, mandate)
            activity.counts.map { it.url }.distinct().forEach { url ->
                PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.candidat_money_source), modifier = Modifier.semantics { contentDescription = describe })
            }
        }
        Text(stringResource(Res.string.candidat_activity_definitions), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 6.dp))
    }
}

/**
 * « Dans la presse » (contract, section 10.5): identified mentions of the press about the participation of the
 * person, each with its medium and its date, a short exact quotation and the link to the article. No adjective and
 * no label of PPF; the same block for everyone, said empty when it is.
 */
@Composable
private fun PressBlock(profile: CandidateProfile) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    Column(Modifier.fillMaxWidth().testTag(CandidateTags.block("presse"))) {
        Text(stringResource(Res.string.candidat_press_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
        Text(stringResource(Res.string.candidat_press_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        if (profile.press.isEmpty()) {
            Quiet(stringResource(Res.string.candidat_press_none, profile.today.toFrench()), Modifier.padding(top = 6.dp))
            return@Column
        }
        profile.press.forEach { mention ->
            Spacer(Modifier.height(8.dp))
            Text(stringResource(Res.string.candidat_press_line, mention.media, mention.date.toFrench()), style = MaterialTheme.typography.labelMedium, color = palette.inkSubtle)
            NeutralQuote(mention.media, mention.quote)
            val describe = stringResource(Res.string.candidat_press_open_named, mention.media, mention.date.toFrench())
            PpfTextButton(onClick = { open(mention.url) }, text = stringResource(Res.string.candidat_press_open), modifier = Modifier.semantics { contentDescription = describe })
        }
    }
}

/**
 * How many ballots the list holds, the rule of the themes when a theme is chosen, then the notes for reading it one
 * touch away. An empty list says why: « ces filtres » only when a filter or a search is set.
 */
@Composable
private fun ListHead(count: Int, filtered: Boolean, today: CivilDate, themeRule: Boolean, notes: List<String>, state: CandidateSheetState, notesKey: String, linkNote: String? = null) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            pluralStringResource(Res.plurals.candidat_ballots_count, count, FrenchNumbers.format(count.toDouble())),
            style = MaterialTheme.typography.titleSmall,
            color = PpfTheme.palette.ink,
            modifier = Modifier.semantics { heading() },
        )
        // Where the votes listed come from, always in sight when the official ones are not linked yet.
        if (linkNote != null) Text(linkNote, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
        if (themeRule) Text(stringResource(Res.string.candidat_votes_theme_rule), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
        ReadingNotes(notes, state, notesKey)
        if (count == 0) {
            Quiet(
                if (filtered) stringResource(Res.string.candidat_votes_none) else stringResource(Res.string.candidat_votes_none_on_device, today.toFrench()),
                Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun MoreButton(state: CandidateSheetState, list: String) {
    PpfTextButton(onClick = { state.showMoreVotes(list) }, text = stringResource(Res.string.candidat_votes_more), modifier = Modifier.testTag(CandidateTags.more(list)))
}

/**
 * The header of the accordion of one party: its name as the assemblies write it, the years of membership, the
 * number of ballots listed, and whether it is open. A button, and a heading for screen readers.
 */
@Composable
private fun PartyHeader(party: CandidateParty, votes: CandidateVotes, membership: String?, count: Int, open: Boolean, onToggle: () -> Unit, tag: String) {
    val palette = PpfTheme.palette
    // The name as the assemblies write it (the identifier when no ballot names it), and the party of the sheet when tied to it.
    val label = votes.all.firstOrNull { it.distribution.party == party.party }?.party?.label?.withoutExample() ?: party.party
    val name = if (membership != null && membership.withoutExample() != label) "${membership.withoutExample()} ($label)" else label
    val until = party.to
    val period = if (until != null) stringResource(Res.string.candidat_party_period, name, party.from.year, until.year) else stringResource(Res.string.candidat_party_period_open, name, party.from.year)
    val state = stringResource(if (open) Res.string.candidat_year_open else Res.string.candidat_year_folded)
    InfoCard(
        modifier = Modifier.fillMaxWidth().testTag(tag).semantics {
            heading()
            stateDescription = state
        },
        onClick = onToggle,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(period, style = MaterialTheme.typography.titleSmall)
                Text(
                    listOfNotNull(
                        stringResource(Res.string.candidat_membership_current).takeIf { until == null },
                        pluralStringResource(Res.plurals.candidat_ballots_count, count, FrenchNumbers.format(count.toDouble())),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                )
            }
            Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.brand, modifier = Modifier.size(20.dp))
        }
    }
}

/** One of the person's own votes: date, assembly, official title, the vote as recorded, and its source. */
@Composable
private fun OwnVoteCard(vote: OwnVote, state: CandidateSheetState) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    val key = "vote-${vote.id}"
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry(key)), contentPadding = PaddingValues(12.dp)) {
        Text(listOfNotNull(vote.date.toFrenchShort(), vote.chamber?.let { stringResource(it.label) }).joinToString(" · "), style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
        Spacer(Modifier.height(2.dp))
        // The official title as the assembly writes it, with a capital at the start of the line (the data stay as they are).
        Text(vote.title.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
        val position = vote.position?.let { stringResource(it.label) }
        val member = vote.member
        if (position == null && vote.fact?.vote != VotePosition.ABSENT) {
            // A fact of « Voir » that does not give the vote: said so, never read as an absence the source does not state.
            Text(stringResource(Res.string.candidat_vote_unspecified), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        } else {
            Text(
                when {
                    // « Absent(e) » only when the source itself says so.
                    position == null -> stringResource(Res.string.candidat_vote_absent)
                    member?.delegated == true -> stringResource(Res.string.decider_votes_own_position_delegated, position)
                    else -> stringResource(Res.string.decider_votes_own_position, position)
                },
                style = MaterialTheme.typography.titleSmall,
            )
        }
        if (member != null) {
            // A correction declared afterwards is shown beside the recorded vote, never instead of it.
            member.correction?.let { correction ->
                Text(stringResource(correction.kind.text, stringResource(correction.intended.label)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            member.notVotingCause?.let { Text(causeLabel(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            member.ballot.url?.let { url ->
                val describe = stringResource(Res.string.candidat_vote_official_named, vote.date.toFrench())
                PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.decider_votes_official), modifier = Modifier.semantics { contentDescription = describe })
            }
        }
        vote.fact?.let { fact ->
            val unfolded = state.isUnfolded(key)
            UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
            AnimatedVisibility(unfolded) { FactDetails(fact) }
        }
    }
}

/**
 * One ballot of the party: date, assembly, official title, result, the four numbers of its members' votes and,
 * beside them, the most frequent position in a word (« partagés » when two positions tie).
 */
@Composable
private fun PartyBallotCard(item: PartyBallot) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    val ballot = item.ballot
    val split = item.distribution
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry("scrutin-${ballot.id}")), contentPadding = PaddingValues(12.dp)) {
        Text("${item.date.toFrenchShort()} · ${stringResource(item.chamber.label)}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
        Spacer(Modifier.height(2.dp))
        Text(ballot.title.withoutExample().replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.bodyMedium)
        ballot.adopted?.let { adopted ->
            Text(stringResource(if (adopted) Res.string.decider_votes_result_adopted else Res.string.decider_votes_result_rejected), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        Spacer(Modifier.height(6.dp))
        val party = item.party
        val partyName = party?.let { p -> listOfNotNull(p.label.withoutExample(), p.basisLabel.takeIf { split.basis == PartyBasis.GROUP }).joinToString(", ") } ?: split.party
        Inset(Modifier.fillMaxWidth()) {
            Text(
                when (val majority = PartyMajority.of(split)) {
                    is PartyMajority.Of -> stringResource(Res.string.candidat_party_majority, stringResource(majority.position.label))
                    PartyMajority.Split -> stringResource(Res.string.candidat_party_split)
                    PartyMajority.NoVote -> stringResource(Res.string.candidat_party_no_vote)
                },
                style = MaterialTheme.typography.titleSmall,
            )
            // The four numbers always stay beside the word: pour, contre, abstention, non-votants; « 1 membre », « 2 membres ».
            Text(
                pluralStringResource(
                    Res.plurals.candidat_party_counts,
                    split.members,
                    partyName,
                    FrenchNumbers.format(split.inFavour.toDouble()),
                    FrenchNumbers.format(split.against.toDouble()),
                    FrenchNumbers.format(split.abstention.toDouble()),
                    FrenchNumbers.format(split.notVoting.toDouble()),
                    FrenchNumbers.format(split.members.toDouble()),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        ballot.url?.let { url ->
            val describe = stringResource(Res.string.candidat_vote_official_named, item.date.toFrench())
            PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.decider_votes_official), modifier = Modifier.semantics { contentDescription = describe })
        }
    }
}
