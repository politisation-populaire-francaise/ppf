package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.MembershipKind
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.FinancingKind
import org.politisationpopulairefrancaise.core.voir.PoliticalParty
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.ui.components.InfoCard
import org.politisationpopulairefrancaise.ui.components.WidgetLine
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.SourceLine
import org.politisationpopulairefrancaise.ui.voir.euros
import org.politisationpopulairefrancaise.ui.voir.label
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/*
 * The tab « Parti » (owner's decision of 12 November 2026): « les infos condensées les plus importantes de son
 * parti actuel » and, in a card on the right, « la liste des partis qu'il a rejoints au fil de sa carrière, du plus
 * récent au plus ancien », each one a link to its sheet. On a phone the second card goes under the first. The same
 * lines for every party, in the same order; a member's facts never appear here (no guilt by association).
 */
internal fun LazyListScope.partyTab(profile: CandidateProfile, voir: VoirCatalog, wide: Boolean, state: CandidateSheetState, onOpenParty: (ContentAddress) -> Unit) {
    item(key = "party") {
        if (wide) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                PartyToday(profile, voir, onOpenParty, Modifier.weight(1.4f))
                PartyCareer(profile, state, onOpenParty, Modifier.weight(1f))
            }
        } else {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PartyToday(profile, voir, onOpenParty, Modifier.fillMaxWidth())
                PartyCareer(profile, state, onOpenParty, Modifier.fillMaxWidth())
            }
        }
    }
}

/**
 * The party of today in a few lines: its name as the one link to its sheet, then what it is, its financing, the
 * public aid, its seats and who leads it, each as a label and its value.
 */
@Composable
private fun PartyToday(profile: CandidateProfile, voir: VoirCatalog, onOpenParty: (ContentAddress) -> Unit, modifier: Modifier) {
    val current = profile.parties.current
    InfoCard(modifier.testTag(CandidateTags.PARTY_TODAY)) {
        BlockTitle(stringResource(Res.string.candidat_party_today))
        if (current == null) {
            Quiet(stringResource(Res.string.candidat_party_none))
            return@InfoCard
        }
        // A period the sheet does not give is said once, in « Ses partis au fil de sa carrière », not here as well.
        val known = current.from != null || current.to != null
        PartyLink(current.name, current.party, onOpenParty, supporting = membershipPeriod(current).takeIf { known }, movement = current.kind == MembershipKind.MOVEMENT)
        current.source?.let { SourceLine(it) }
        // The sheet of this party in « Voir », when it has one: the lines below are read from it, not copied.
        val party = current.party?.let(voir::party) ?: return@InfoCard
        Spacer(Modifier.height(6.dp))
        party.article.summary?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.ink) }
        PartyFacts(party, voir)
    }
}

@Composable
private fun PartyFacts(party: PoliticalParty, voir: VoirCatalog) {
    Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
        party.founded?.let { WidgetLine(it.toFrench(), label = stringResource(Res.string.candidat_party_label_founded)) }
        WidgetLine(
            stringResource(
                when (party.financing?.kind) {
                    FinancingKind.ASSOCIATION -> Res.string.voir_party_financing_association
                    FinancingKind.AGENT -> Res.string.voir_party_financing_agent
                    null -> Res.string.voir_party_financing_unknown
                },
            ),
            label = stringResource(Res.string.voir_party_financing),
        )
        val aid = party.publicFunding.firstOrNull()
        WidgetLine(
            if (aid != null) stringResource(Res.string.candidat_party_aid_value, euros(aid.amountCents), aid.year) else stringResource(Res.string.candidat_party_aid_none),
            label = stringResource(Res.string.candidat_party_label_aid),
        )
        val seats = party.chambers.mapNotNull { chamber -> party.referenceSeats(chamber)?.let { stringResource(Res.string.voir_party_seats_line, stringResource(chamber.label), it.count) } }
        WidgetLine(
            if (seats.isEmpty()) stringResource(Res.string.candidat_party_seats_none) else seats.joinToString(" · "),
            label = stringResource(Res.string.candidat_party_label_seats),
            maxLines = 4,
        )
        party.europeanParty?.let { WidgetLine(it, label = stringResource(Res.string.candidat_party_label_european_party)) }
        party.europeanGroup?.let { WidgetLine(it, label = stringResource(Res.string.candidat_party_label_european_group)) }
        val leaders = voir.leadersOf(party).map { it.name.withoutExample() }
        if (leaders.isNotEmpty()) WidgetLine(leaders.joinToString(", "), label = stringResource(Res.string.candidat_party_label_leaders), maxLines = 3)
    }
}

/** Every party of the person, the current one first, then from the latest to the oldest: each a link to its sheet. */
@Composable
private fun PartyCareer(profile: CandidateProfile, state: CandidateSheetState, onOpenParty: (ContentAddress) -> Unit, modifier: Modifier) {
    val memberships = profile.parties.memberships
    InfoCard(modifier.testTag(CandidateTags.PARTY_HISTORY)) {
        val title = stringResource(Res.string.candidat_party_history)
        BlockTitle(title)
        if (memberships.isEmpty()) {
            Quiet(stringResource(Res.string.candidat_party_history_none, profile.today.toFrench()))
            return@InfoCard
        }
        ReadingNotes(
            listOf(stringResource(Res.string.candidat_party_history_note)),
            state,
            key = "lecture-partis",
            showLabel = stringResource(Res.string.candidat_reading_part_show),
            description = stringResource(Res.string.candidat_reading_part_named, title),
        )
        memberships.forEachIndexed { index, membership ->
            if (index > 0) HorizontalDivider(color = PpfTheme.palette.borderStrong, modifier = Modifier.padding(vertical = 4.dp)) else Spacer(Modifier.height(4.dp))
            val period = listOfNotNull(membershipPeriod(membership), stringResource(Res.string.candidat_membership_current).takeIf { membership.current }).joinToString(" · ")
            PartyLink(membership.name, membership.party, onOpenParty, supporting = period, movement = membership.kind == MembershipKind.MOVEMENT)
            membership.source?.let { SourceLine(it) }
        }
    }
}
