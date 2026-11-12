package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.candidat.CandidacyStatus
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateRoundResult
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateWidget
import org.politisationpopulairefrancaise.core.elections.candidat.ElectionRounds
import org.politisationpopulairefrancaise.core.elections.candidat.EmptyReason
import org.politisationpopulairefrancaise.core.elections.candidat.ResultFormat
import org.politisationpopulairefrancaise.core.elections.candidat.ResultsSummary
import org.politisationpopulairefrancaise.core.elections.candidat.Slot
import org.politisationpopulairefrancaise.core.elections.candidat.TimelineEvent
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.voir.FrenchNumbers
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.PpfCard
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
import org.politisationpopulairefrancaise.ui.voir.initials
import org.politisationpopulairefrancaise.ui.voir.isExample
import org.politisationpopulairefrancaise.ui.voir.label
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/** What the dashboard can ask of the page around it. */
internal class CandidateActions(
    val compare: () -> Unit,
    val openParty: (ContentAddress) -> Unit,
    val followed: Boolean,
    val toggleFollow: () -> Unit,
    val reply: () -> Unit,
    val report: () -> Unit,
)

/**
 * The dashboard of a candidate: the widgets of [CandidateWidget.dashboard], in that order and at the same size
 * for everyone. One column on phones (every card at full width), two on tablets, three on computers with the
 * identity on two. An empty widget stays in its place and says why.
 */
@Composable
internal fun CandidateDashboard(profile: CandidateProfile, state: CandidateSheetState, actions: CandidateActions, columns: Int, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        WidgetGrid(columns) {
            CandidateWidget.dashboard.forEach { kind ->
                widget(span = if (kind == CandidateWidget.IDENTITY) 2 else 1) { cell ->
                    val tagged = cell.testTag(CandidateTags.widget(kind.id))
                    when (kind) {
                        CandidateWidget.IDENTITY -> IdentityWidget(profile, actions, tagged)
                        CandidateWidget.RESULTS -> ResultsWidget(profile, state, tagged)
                        CandidateWidget.PARTY -> PartyWidget(profile, actions, tagged)
                        CandidateWidget.POSITIONS -> PositionsWidget(profile, state, tagged)
                        CandidateWidget.HISTORY -> HistoryWidget(profile, state, tagged)
                        CandidateWidget.PROGRAMME -> ProgrammeWidget(profile, state, tagged)
                        CandidateWidget.JUSTICE -> JusticeWidget(profile, state, tagged)
                        CandidateWidget.TRANSPARENCY -> TransparencyWidget(profile, state, tagged)
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(Res.string.candidat_same_for_all), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkSubtle)
    }
}

/** A widget of the dashboard with its title, its pictogram and its « Voir tout », which opens its tab. */
@Composable
private fun DashboardWidget(
    widget: CandidateWidget,
    state: CandidateSheetState,
    modifier: Modifier,
    emptyReason: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit = {},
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

// ---------------------------------------------------------------------------------------------
// 1. Identity

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IdentityWidget(profile: CandidateProfile, actions: CandidateActions, modifier: Modifier) {
    val palette = PpfTheme.palette
    val person = profile.person
    val name = person.name.withoutExample()
    PpfCard(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Initials for everyone: photographs come for all the candidates at once or for none (comparator, Q3).
            Avatar(person.address.identifier, initials(person.name), size = 64.dp)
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
                profile.party.valueOrNull?.let {
                    Text(stringResource(Res.string.candidat_party_line, it.name), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val candidacy = profile.candidacy
        if (candidacy != null) Text(candidacy.election.label, style = MaterialTheme.typography.labelLarge, color = palette.ink)
        Text(
            when {
                candidacy == null -> stringResource(Res.string.candidat_candidacy_none)
                candidacy.status == CandidacyStatus.OFFICIAL && candidacy.date != null -> stringResource(Res.string.candidat_candidacy_official, candidacy.date!!.toFrench())
                candidacy.date != null -> stringResource(Res.string.candidat_candidacy_declared, candidacy.date!!.toFrench())
                else -> stringResource(Res.string.candidat_candidacy_declared_undated)
            },
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
        )
        Spacer(Modifier.height(8.dp))
        // Two discreet actions, both outlined: the sheet has no filled button, nothing here asks to act for or against.
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
            FollowButton(actions.followed, person.name, onToggle = actions.toggleFollow)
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
// 3. Party

@Composable
private fun PartyWidget(profile: CandidateProfile, actions: CandidateActions, modifier: Modifier) {
    val title = stringResource(CandidateWidget.PARTY.title)
    when (val party = profile.party) {
        is Slot.Empty -> WidgetCard(title, modifier, icon = CandidateWidget.PARTY.icon, emptyReason = stringResource(Res.string.candidat_party_none))
        is Slot.Filled -> {
            val value = party.value
            val open = stringResource(Res.string.candidat_party_open)
            WidgetCard(
                title = title,
                modifier = modifier,
                icon = CandidateWidget.PARTY.icon,
                seeAll = open,
                onSeeAll = { actions.openParty(value.address) },
                seeAllTag = CandidateTags.seeAll(CandidateWidget.PARTY.id),
            ) {
                WidgetLine(listOfNotNull(value.name, value.acronym?.let { "($it)" }).joinToString(" "))
                value.founded?.let { WidgetLine(stringResource(Res.string.candidat_party_founded, it.toFrench())) }
                WidgetLine(
                    profile.partySince?.let { stringResource(Res.string.candidat_party_since, it.toFrench()) }
                        ?: stringResource(Res.string.candidat_party_since_unknown),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 4. Positions: the last words quoted, the last vote

@Composable
private fun PositionsWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    DashboardWidget(CandidateWidget.POSITIONS, state, modifier) {
        when (val words = profile.lastWords) {
            is Slot.Filled -> WidgetLine("« ${words.value.text} »", label = stringResource(Res.string.candidat_last_words, words.value.date.toFrenchShort()), maxLines = 3)
            is Slot.Empty -> WidgetLine(nothingOn(profile.today), label = stringResource(Res.string.candidat_last_words_label))
        }
        when (val vote = profile.lastVote) {
            is Slot.Filled -> WidgetLine(
                vote.value.title,
                label = stringResource(Res.string.candidat_last_vote, vote.value.date.toFrenchShort()),
                supporting = vote.value.vote?.let { stringResource(Res.string.voir_vote_position, stringResource(it.label)) },
            )
            is Slot.Empty -> WidgetLine(
                if (vote.reason == EmptyReason.NO_PARLIAMENTARY_MANDATE) stringResource(Res.string.candidat_no_parliament) else nothingOn(profile.today),
                label = stringResource(Res.string.candidat_last_vote_label),
            )
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 5. History: a small vertical timeline of the latest points

@Composable
private fun HistoryWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    val latest = profile.timeline.latest(CandidateProfile.DASHBOARD_TIMELINE)
    DashboardWidget(CandidateWidget.HISTORY, state, modifier, emptyReason = nothingOn(profile.today).takeIf { latest.isEmpty() }) {
        latest.forEachIndexed { index, entry ->
            TimelinePoint(entry.category.icon, kindLabel(entry.event), entry.date.toFrenchShort(), last = index == latest.lastIndex) {
                Text(entryTitle(entry.event), style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** The one line that names a point of the timeline. A fictitious fact keeps its [EXEMPLE] marker in the line. */
@Composable
internal fun entryTitle(event: TimelineEvent): String = when (event) {
    is TimelineEvent.MandateBegan -> mandateLine(event.mandate)
    is TimelineEvent.MandateEnded -> mandateLine(event.mandate)
    is TimelineEvent.AboutFact -> event.fact.title
    is TimelineEvent.RoundResult -> event.result.election.label + " · " + stringResource(
        if (event.result.round == 2) Res.string.candidat_round_result_second else Res.string.candidat_round_result_first,
        ResultFormat.percent(event.result.percentOfCast),
    )
}

// ---------------------------------------------------------------------------------------------
// 6. Programme: the first themes of the comparator, the same for everyone

@Composable
private fun ProgrammeWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    when (val programme = profile.programme) {
        is Slot.Empty -> DashboardWidget(CandidateWidget.PROGRAMME, state, modifier, emptyReason = stringResource(Res.string.candidat_programme_none))
        is Slot.Filled -> DashboardWidget(CandidateWidget.PROGRAMME, state, modifier) {
            programme.value.themes.take(CandidateProfile.DASHBOARD_THEMES).forEach { theme ->
                WidgetLine(
                    theme.position?.summary ?: stringResource(Res.string.candidat_theme_none, profile.today.toFrench()),
                    label = themeLabel(theme.theme),
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// 7. Justice and probity: the stage of each procedure in full words, no count, no alert colour

@Composable
private fun JusticeWidget(profile: CandidateProfile, state: CandidateSheetState, modifier: Modifier) {
    val cases = profile.cases
    DashboardWidget(
        CandidateWidget.JUSTICE, state, modifier,
        emptyReason = stringResource(Res.string.candidat_justice_none, profile.today.toFrench()).takeIf { cases.isEmpty() },
    ) {
        cases.take(2).forEach { case ->
            WidgetLine(case.title, supporting = case.procedure?.let { stringResource(Res.string.candidat_procedure_stage, stringResource(it.label)) })
        }
        Text(stringResource(Res.string.candidat_presumption_short), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkSubtle, modifier = Modifier.padding(top = 4.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// 8. Transparency and commitments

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
