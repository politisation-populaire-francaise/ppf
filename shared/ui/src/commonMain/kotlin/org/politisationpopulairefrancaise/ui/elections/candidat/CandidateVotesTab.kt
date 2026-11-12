package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.decider.CandidateParty
import org.politisationpopulairefrancaise.core.decider.CandidateVotes
import org.politisationpopulairefrancaise.core.decider.PartyBallot
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.OwnVote
import org.politisationpopulairefrancaise.core.elections.candidat.PublicVotes
import org.politisationpopulairefrancaise.core.elections.candidat.VoteFilter
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.core.voir.parlement.Chamber
import org.politisationpopulairefrancaise.core.voir.parlement.PartyBasis
import org.politisationpopulairefrancaise.core.voir.parlement.Position
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.Inset
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.decider.PastVotesState
import org.politisationpopulairefrancaise.ui.decider.PastVotesStatus
import org.politisationpopulairefrancaise.ui.decider.megabytes
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.themeLabel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.parlement.causeLabel
import org.politisationpopulairefrancaise.ui.voir.parlement.label
import org.politisationpopulairefrancaise.ui.voir.parlement.text
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/*
 * The tab « Votes publics » (owner's decision of 12 November 2026): every public vote of the candidate, in two
 * lists. « Votes en tant qu'élu »: the person's own nominal votes. « Votes du parti »: how the members of their
 * party voted, in four numbers, for the party of today or for a previous party during the period of membership.
 * Nothing is asked of the server about one candidate: the history of the assemblies is downloaded once, for every
 * party, and read on the device (D-066, D-117).
 */
internal fun LazyListScope.votesTab(profile: CandidateProfile, state: CandidateSheetState, pastVotes: PastVotesState) {
    val sheet = profile.sheet
    val rules = sheet?.themeWords.orEmpty()
    item(key = "votes-views") {
        val views = VotesView.entries
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            PpfTabs(
                labels = listOf(stringResource(Res.string.candidat_votes_as_elected), stringResource(Res.string.candidat_votes_of_party)),
                selected = state.votesView.ordinal,
                onSelect = {
                    state.votesView = views[it]
                    state.votesShown = CandidateSheetState.VOTES_PAGE
                },
                tagFor = { CandidateTags.votesView(views[it].id) },
            )
        }
    }
    // The search and the filters come only above a list: a sheet without votes says why instead.
    val filters: LazyListScope.() -> Unit = {
        item(key = "votes-filters") { VoteFilterBar(state, themes = rules.map { it.theme }, withPosition = state.votesView == VotesView.OWN) }
    }

    if (state.votesView == VotesView.OWN) {
        val ready = pastVotes.status as? PastVotesStatus.Ready
        val memberId = profile.memberId
        val official = if (ready != null && memberId != null) ready.catalog.votesOf(memberId) else emptyList()
        val own = PublicVotes.own(official, profile.facts)
        if (own.isEmpty() && !profile.holdsParliamentaryMandate) {
            item(key = "votes-own-none") { InfoCard(Modifier.fillMaxWidth()) { Quiet(stringResource(Res.string.candidat_no_parliament)) } }
            return
        }
        filters()
        val listed = PublicVotes.filterOwn(own, state.voteFilter, rules, profile.today)
        item(key = "votes-own-head") {
            ListHead(
                count = listed.size,
                notes = listOfNotNull(
                    stringResource(if (official.isNotEmpty()) Res.string.candidat_votes_own_official else Res.string.candidat_votes_own_facts),
                    stringResource(Res.string.candidat_votes_note),
                    stringResource(Res.string.candidat_votes_theme_rule).takeIf { state.voteFilter.theme != null },
                ),
            )
        }
        val shown = listed.take(state.votesShown)
        items(count = shown.size, key = { "votes-own-${shown[it].id}" }) { index -> OwnVoteCard(shown[index], state) }
        if (listed.size > shown.size) item(key = "votes-more") { MoreButton(state) }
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
            item(key = "votes-loading") { Quiet(stringResource(Res.string.decider_votes_loading)) }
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
    val chosen = state.partyChoice
    item(key = "votes-parties") { PartyChoice(parties.previous, chosen, votes, onSelect = { state.partyChoice = it; state.votesShown = CandidateSheetState.VOTES_PAGE }) }
    val listed = PublicVotes.filterParty(votes.all, if (chosen == null) parties.current else listOf(chosen), state.voteFilter, rules, profile.today)
    item(key = "votes-party-head") {
        ListHead(
            count = listed.size,
            notes = listOfNotNull(
                stringResource(Res.string.candidat_votes_party_note),
                stringResource(Res.string.candidat_votes_theme_rule).takeIf { state.voteFilter.theme != null },
            ),
        )
    }
    val shown = listed.take(state.votesShown)
    items(count = shown.size, key = { "votes-party-${shown[it].ballot.id}" }) { index -> PartyBallotCard(shown[index]) }
    if (listed.size > shown.size) item(key = "votes-more") { MoreButton(state) }
}

/** The search in the official titles, then « Filtres »: period, theme, assembly and, for the person's own votes, the four positions. */
@Composable
private fun VoteFilterBar(state: CandidateSheetState, themes: List<String>, withPosition: Boolean) {
    val filter = state.voteFilter
    Column(Modifier.fillMaxWidth()) {
        PpfTextField(
            value = filter.query,
            onValueChange = { state.filterVotes(filter.copy(query = it.take(80))) },
            placeholder = stringResource(Res.string.candidat_search_votes),
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag(CandidateTags.VOTES_SEARCH),
        )
        FiltersButton(if (withPosition) filter.count else filter.copy(position = null).count, onClick = { state.voteFiltersOpen = !state.voteFiltersOpen })
        AnimatedVisibility(state.voteFiltersOpen) {
            InfoCard(Modifier.fillMaxWidth()) {
                PeriodChoice(filter.period, onSelect = { state.filterVotes(filter.copy(period = it)) })
                if (themes.isNotEmpty()) {
                    ChoiceRow(stringResource(Res.string.candidat_filter_theme), "theme", themes, filter.theme, { themeLabel(it) }, { it }, onSelect = { state.filterVotes(filter.copy(theme = it)) })
                }
                ChoiceRow(stringResource(Res.string.candidat_filter_assembly), "assemblee", Chamber.entries, filter.chamber, { stringResource(it.label) }, { it.name.lowercase() }, onSelect = { state.filterVotes(filter.copy(chamber = it)) })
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

/** How many ballots the list holds, then what the reader must know to read it. */
@Composable
private fun ListHead(count: Int, notes: List<String>) {
    Column(Modifier.fillMaxWidth()) {
        Text(
            pluralStringResource(Res.plurals.candidat_ballots_count, count, FrenchNumbers.format(count.toDouble())),
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.semantics { heading() },
        )
        notes.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted) }
        if (count == 0) Quiet(stringResource(Res.string.candidat_votes_none), Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun MoreButton(state: CandidateSheetState) {
    PpfTextButton(onClick = { state.votesShown += CandidateSheetState.VOTES_PAGE }, text = stringResource(Res.string.candidat_votes_more), modifier = Modifier.testTag(CandidateTags.VOTES_MORE))
}

/** The party of today, then each previous party with the years the person belonged to it. */
@Composable
private fun PartyChoice(previous: List<CandidateParty>, chosen: CandidateParty?, votes: CandidateVotes, onSelect: (CandidateParty?) -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PpfSelectableChip(stringResource(Res.string.candidat_membership_current), chosen == null, onClick = { onSelect(null) }, modifier = Modifier.testTag(CandidateTags.choice("parti", null)))
        previous.forEach { party ->
            // The name as the assemblies write it; the identifier of the party when no ballot names it.
            val name = votes.all.firstOrNull { it.distribution.party == party.party }?.party?.label?.withoutExample() ?: party.party
            val until = party.to
            val label = if (until != null) stringResource(Res.string.candidat_party_period, name, party.from.year, until.year) else stringResource(Res.string.candidat_party_period_open, name, party.from.year)
            PpfSelectableChip(label, chosen == party, onClick = { onSelect(if (chosen == party) null else party) }, modifier = Modifier.testTag(CandidateTags.choice("parti", party.party)))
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
        Text(vote.title, style = MaterialTheme.typography.bodyMedium)
        val position = vote.position?.let { stringResource(it.label) }
        val member = vote.member
        Text(
            when {
                position == null -> stringResource(Res.string.candidat_vote_absent)
                member?.delegated == true -> stringResource(Res.string.decider_votes_own_position_delegated, position)
                else -> stringResource(Res.string.decider_votes_own_position, position)
            },
            style = MaterialTheme.typography.titleSmall,
        )
        if (member != null) {
            // A correction declared afterwards is shown beside the recorded vote, never instead of it.
            member.correction?.let { correction ->
                Text(stringResource(correction.kind.text, stringResource(correction.intended.label)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            member.notVotingCause?.let { Text(causeLabel(it), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            member.ballot.url?.let { url -> PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.decider_votes_official)) }
        }
        vote.fact?.let { fact ->
            val unfolded = state.isUnfolded(key)
            UnfoldToggle(unfolded, onToggle = { state.toggle(key) }, modifier = Modifier.testTag(CandidateTags.details(key)))
            AnimatedVisibility(unfolded) { FactDetails(fact) }
        }
    }
}

/** One ballot of the party: date, assembly, official title, result, and the four numbers of its members' votes. */
@Composable
private fun PartyBallotCard(item: PartyBallot) {
    val palette = PpfTheme.palette
    val open = rememberOpenUrl()
    val ballot = item.ballot
    val split = item.distribution
    InfoCard(Modifier.fillMaxWidth().testTag(CandidateTags.entry("scrutin-${ballot.id}")), contentPadding = PaddingValues(12.dp)) {
        Text("${item.date.toFrenchShort()} · ${stringResource(item.chamber.label)}", style = MaterialTheme.typography.labelMedium, color = palette.inkMuted)
        Spacer(Modifier.height(2.dp))
        Text(ballot.title.withoutExample(), style = MaterialTheme.typography.bodyMedium)
        ballot.adopted?.let { adopted ->
            Text(stringResource(if (adopted) Res.string.decider_votes_result_adopted else Res.string.decider_votes_result_rejected), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
        Spacer(Modifier.height(6.dp))
        val party = item.party
        val partyName = party?.let { p -> listOfNotNull(p.label.withoutExample(), p.basisLabel.takeIf { split.basis == PartyBasis.GROUP }).joinToString(", ") } ?: split.party
        // Always the four numbers together (pour, contre, abstention, non-votants): never a position computed for the party.
        Inset(Modifier.fillMaxWidth()) {
            Text(
                stringResource(
                    Res.string.decider_votes_split,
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
        ballot.url?.let { url -> PpfTextButton(onClick = { open(url) }, text = stringResource(Res.string.decider_votes_official)) }
    }
}
