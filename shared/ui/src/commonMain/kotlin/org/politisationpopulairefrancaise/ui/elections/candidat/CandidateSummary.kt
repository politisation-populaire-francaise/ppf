package org.politisationpopulairefrancaise.ui.elections.candidat

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.elections.actes.ActsCatalog
import org.politisationpopulairefrancaise.core.elections.actes.ConstitutionStatus
import org.politisationpopulairefrancaise.core.elections.actes.ProgrammePoint
import org.politisationpopulairefrancaise.core.elections.actes.constitutionStatus
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateProfile
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateSheetState
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateTab
import org.politisationpopulairefrancaise.core.elections.candidat.CandidateWidget
import org.politisationpopulairefrancaise.core.elections.candidat.Slot
import org.politisationpopulairefrancaise.core.elections.justice.JusticeCount
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfTextLink
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.cand_compare_other
import org.politisationpopulairefrancaise.ui.resources.cand_const_and
import org.politisationpopulairefrancaise.ui.resources.cand_const_contact
import org.politisationpopulairefrancaise.ui.resources.cand_const_no_answer
import org.politisationpopulairefrancaise.ui.resources.cand_const_not_contacted
import org.politisationpopulairefrancaise.ui.resources.cand_const_not_contacted_detail
import org.politisationpopulairefrancaise.ui.resources.cand_const_open
import org.politisationpopulairefrancaise.ui.resources.cand_const_open_describe
import org.politisationpopulairefrancaise.ui.resources.cand_const_partly_detail
import org.politisationpopulairefrancaise.ui.resources.cand_const_received
import org.politisationpopulairefrancaise.ui.resources.cand_const_refused
import org.politisationpopulairefrancaise.ui.resources.cand_const_refused_on
import org.politisationpopulairefrancaise.ui.resources.cand_const_reminder
import org.politisationpopulairefrancaise.ui.resources.cand_const_reminders
import org.politisationpopulairefrancaise.ui.resources.cand_const_signed
import org.politisationpopulairefrancaise.ui.resources.cand_const_signed_on
import org.politisationpopulairefrancaise.ui.resources.cand_const_signed_partly
import org.politisationpopulairefrancaise.ui.resources.cand_const_silent
import org.politisationpopulairefrancaise.ui.resources.cand_contradictions
import org.politisationpopulairefrancaise.ui.resources.cand_contradictions_none
import org.politisationpopulairefrancaise.ui.resources.cand_in_figures
import org.politisationpopulairefrancaise.ui.resources.cand_justice_convictions
import org.politisationpopulairefrancaise.ui.resources.cand_justice_none
import org.politisationpopulairefrancaise.ui.resources.cand_justice_ongoing
import org.politisationpopulairefrancaise.ui.resources.cand_programme_all
import org.politisationpopulairefrancaise.ui.resources.cand_programme_source
import org.politisationpopulairefrancaise.ui.resources.cand_row_history
import org.politisationpopulairefrancaise.ui.resources.cand_row_history_detail
import org.politisationpopulairefrancaise.ui.resources.cand_row_justice
import org.politisationpopulairefrancaise.ui.resources.cand_row_money
import org.politisationpopulairefrancaise.ui.resources.cand_row_money_detail
import org.politisationpopulairefrancaise.ui.resources.cand_row_party
import org.politisationpopulairefrancaise.ui.resources.cand_row_party_none
import org.politisationpopulairefrancaise.ui.resources.cand_row_programme
import org.politisationpopulairefrancaise.ui.resources.cand_row_programme_detail
import org.politisationpopulairefrancaise.ui.resources.cand_row_programme_plain
import org.politisationpopulairefrancaise.ui.resources.cand_row_programme_themes
import org.politisationpopulairefrancaise.ui.resources.cand_row_votes
import org.politisationpopulairefrancaise.ui.resources.cand_row_votes_detail
import org.politisationpopulairefrancaise.ui.resources.cand_row_words
import org.politisationpopulairefrancaise.ui.resources.candidat_compare_description
import org.politisationpopulairefrancaise.ui.resources.candidat_constitution
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import org.politisationpopulairefrancaise.ui.voir.rememberOpenUrl
import org.politisationpopulairefrancaise.ui.voir.withoutExample

/** Test tags of the summary of a candidate's sheet. */
internal object SummaryTags {
    const val CONSTITUTION = "candidate-constitution"
    const val CONSTITUTION_STATUS = "candidate-constitution-status"
    const val CONSTITUTION_DETAIL = "candidate-constitution-detail"
    const val CONSTITUTION_OPEN = "candidate-constitution-open"
    const val POINTS = "candidate-programme-points"
    const val PROGRAMME_ALL = "candidate-programme-all"
    fun row(id: String) = "candidate-row-$id"
    fun point(index: Int) = "candidate-programme-point-$index"
}

/** The status in a few words, the same words for everyone: signed, refused, not signed, not contacted. */
@Composable
internal fun constitutionHeadline(status: ConstitutionStatus): String = when (status) {
    is ConstitutionStatus.Signed -> when {
        status.partly -> stringResource(Res.string.cand_const_signed_partly)
        else -> status.on?.let { stringResource(Res.string.cand_const_signed_on, it.toFrench()) } ?: stringResource(Res.string.cand_const_signed)
    }
    is ConstitutionStatus.Refused -> status.on?.let { stringResource(Res.string.cand_const_refused_on, it.toFrench()) } ?: stringResource(Res.string.cand_const_refused)
    is ConstitutionStatus.NoAnswer -> stringResource(Res.string.cand_const_no_answer)
    ConstitutionStatus.NotContacted -> stringResource(Res.string.cand_const_not_contacted)
}

/** What happened, with its dates: the answer received, or the first contact and every reminder. Null when the headline says it all. */
@Composable
internal fun constitutionDetail(status: ConstitutionStatus): String? = when (status) {
    is ConstitutionStatus.Signed -> if (!status.partly) {
        null
    } else {
        listOfNotNull(
            pluralStringResource(Res.plurals.cand_const_partly_detail, status.signed, status.signed, status.total),
            status.on?.let { stringResource(Res.string.cand_const_received, it.toFrench()) },
        ).joinToString(" ")
    }
    is ConstitutionStatus.Refused -> null
    is ConstitutionStatus.NoAnswer -> listOfNotNull(
        status.contactedOn?.let { stringResource(Res.string.cand_const_contact, it.toFrench()) },
        reminders(status.remindedOn),
        stringResource(Res.string.cand_const_silent),
    ).joinToString(" ")
    ConstitutionStatus.NotContacted -> stringResource(Res.string.cand_const_not_contacted_detail)
}

@Composable
private fun reminders(days: List<CivilDate>): String? = when (days.size) {
    0 -> null
    1 -> stringResource(Res.string.cand_const_reminder, days.first().toFrench())
    else -> stringResource(
        Res.string.cand_const_reminders,
        stringResource(Res.string.cand_const_and, days.dropLast(1).joinToString(", le ") { it.toFrench() }, days.last().toFrench()),
    )
}

/**
 * The block at the very top of a candidate's sheet (D-246): where the Constitution Citoyenne et Démocratique
 * stands for this person, in words, with the dates. The same block for everyone, whatever the answer.
 */
@Composable
internal fun ConstitutionBlock(status: ConstitutionStatus, onOpen: (() -> Unit)?, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    PpfTintBlock(modifier.testTag(SummaryTags.CONSTITUTION), meaning = PpfMeaning.POLITICS) {
        Text(stringResource(Res.string.candidat_constitution), style = MaterialTheme.typography.labelLarge, color = palette.brand)
        Spacer(Modifier.height(4.dp))
        Text(
            constitutionHeadline(status),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = palette.ink,
            modifier = Modifier.testTag(SummaryTags.CONSTITUTION_STATUS).semantics { heading() },
        )
        constitutionDetail(status)?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.ink, modifier = Modifier.testTag(SummaryTags.CONSTITUTION_DETAIL))
        }
        if (onOpen != null) {
            PpfTextLink(
                stringResource(Res.string.cand_const_open),
                onOpen,
                Modifier.testTag(SummaryTags.CONSTITUTION_OPEN),
                describe = stringResource(Res.string.cand_const_open_describe),
            )
        }
    }
}

/**
 * The first tab of a candidate's sheet: the Constitution block, who the person is, then rows that lead to each
 * tab (programme in ten points, votes, words and acts, justice, money, party, history), one filled button, and
 * the numbers below. The same rows in the same order for everyone; an empty row says so and stays in its place.
 */
@Composable
internal fun CandidateSummary(
    profile: CandidateProfile,
    state: CandidateSheetState,
    actions: CandidateActions,
    portrait: CandidatePortrait,
    columns: Int,
    acts: ActsCatalog?,
    modifier: Modifier = Modifier,
) {
    val id = profile.address.identifier
    val name = profile.person.name.withoutExample()
    val answer = (profile.constitution as? Slot.Filled)?.value
    Column(modifier.fillMaxWidth()) {
        ConstitutionBlock(constitutionStatus(answer, acts?.outreach?.get(id)), onOpen = { state.openFromSummary(CandidateTab.PROGRAMME) })
        Spacer(Modifier.height(12.dp))
        CandidateDashboard(profile, state, actions, portrait, columns, kinds = listOf(CandidateWidget.IDENTITY), compareInIdentity = false, footnote = false)
        Spacer(Modifier.height(8.dp))
        Column(Modifier.widthIn(max = 720.dp)) {
            ProgrammeRow(profile, state, acts?.programmes?.get(id).orEmpty())
            PpfListRow(
                stringResource(Res.string.cand_row_votes),
                { state.openFromSummary(CandidateTab.PUBLIC_VOTES) },
                Modifier.testTag(SummaryTags.row("votes")),
                detail = stringResource(Res.string.cand_row_votes_detail),
            )
            val contradictions = (acts?.contradictionsOf(id) ?: 0) + profile.speech.contradicted.size
            PpfListRow(
                stringResource(Res.string.cand_row_words),
                { state.openFromSummary(CandidateTab.SPEECH) },
                Modifier.testTag(SummaryTags.row("paroles")),
                detail = if (contradictions > 0) pluralStringResource(Res.plurals.cand_contradictions, contradictions, contradictions) else stringResource(Res.string.cand_contradictions_none),
            )
            PpfListRow(
                stringResource(Res.string.cand_row_justice),
                { state.openFromSummary(CandidateTab.JUSTICE) },
                Modifier.testTag(SummaryTags.row("justice")),
                detail = justiceLine(profile.justice.summary.bySection.values.fold(JusticeCount()) { sum, count -> sum + count }),
            )
            PpfListRow(
                stringResource(Res.string.cand_row_money),
                { state.openFromSummary(CandidateTab.MONEY) },
                Modifier.testTag(SummaryTags.row("argent")),
                detail = stringResource(Res.string.cand_row_money_detail),
            )
            PpfListRow(
                stringResource(Res.string.cand_row_party),
                { state.openFromSummary(CandidateTab.PARTY) },
                Modifier.testTag(SummaryTags.row("parti")),
                detail = profile.parties.current?.name?.withoutExample() ?: stringResource(Res.string.cand_row_party_none),
            )
            PpfListRow(
                stringResource(Res.string.cand_row_history),
                { state.openFromSummary(CandidateTab.HISTORY) },
                Modifier.testTag(SummaryTags.row("parcours")),
                detail = stringResource(Res.string.cand_row_history_detail),
                divider = false,
            )
            Spacer(Modifier.height(12.dp))
            val describe = stringResource(Res.string.candidat_compare_description, name)
            PpfPrimaryButton(
                onClick = actions.compare,
                text = stringResource(Res.string.cand_compare_other),
                modifier = Modifier.fillMaxWidth().testTag(CandidateTags.COMPARE).semantics { contentDescription = describe },
            )
        }
        Spacer(Modifier.height(24.dp))
        PpfSectionHeader(stringResource(Res.string.cand_in_figures))
        Spacer(Modifier.height(8.dp))
        CandidateDashboard(profile, state, actions, portrait, columns, kinds = CandidateWidget.dashboard - CandidateWidget.IDENTITY)
    }
}

/** Justice in one line: what is under way first, always with the presumption of innocence; then the final convictions. */
@Composable
internal fun justiceLine(count: JusticeCount): String {
    val parts = listOfNotNull(
        count.ongoingProcedures.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.cand_justice_ongoing, it, it) },
        count.finalConvictions.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.cand_justice_convictions, it, it) },
    )
    return if (parts.isEmpty()) stringResource(Res.string.cand_justice_none) else parts.joinToString(" · ")
}

/** « Son programme en dix points »: the row opens the numbered points in place, each with its source. */
@Composable
private fun ProgrammeRow(profile: CandidateProfile, state: CandidateSheetState, points: List<ProgrammePoint>) {
    val palette = PpfTheme.palette
    if (points.isEmpty()) {
        PpfListRow(
            stringResource(Res.string.cand_row_programme_plain),
            { state.openFromSummary(CandidateTab.PROGRAMME) },
            Modifier.testTag(SummaryTags.row("programme")),
            detail = stringResource(Res.string.cand_row_programme_themes),
        )
        return
    }
    var open by rememberSaveable(profile.address.identifier) { mutableStateOf(false) }
    val openUrl = rememberOpenUrl()
    PpfListRow(
        pluralStringResource(Res.plurals.cand_row_programme, points.size, points.size),
        { open = !open },
        Modifier.testTag(SummaryTags.row("programme")),
        detail = stringResource(Res.string.cand_row_programme_detail),
        divider = !open,
        trailing = { Icon(if (open) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp)) },
    )
    if (!open) return
    Column(Modifier.fillMaxWidth().testTag(SummaryTags.POINTS).padding(bottom = 8.dp)) {
        points.forEachIndexed { index, point ->
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag(SummaryTags.point(index)).semantics(mergeDescendants = true) {}) {
                Text("${index + 1}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = palette.brand, modifier = Modifier.width(32.dp))
                Column(Modifier.weight(1f)) {
                    Text(point.title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                    point.detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted) }
                }
            }
        }
        val source = points.first().source
        PpfTextLink(stringResource(Res.string.cand_programme_source, source.title), { openUrl(source.url) })
        PpfTextLink(stringResource(Res.string.cand_programme_all), { state.openFromSummary(CandidateTab.PROGRAMME) }, Modifier.testTag(SummaryTags.PROGRAMME_ALL))
    }
}
