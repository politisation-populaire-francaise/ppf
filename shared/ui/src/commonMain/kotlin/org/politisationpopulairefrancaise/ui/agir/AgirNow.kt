package org.politisationpopulairefrancaise.ui.agir

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.AgirHighlights
import org.politisationpopulairefrancaise.core.agir.agenda.Mobilization
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.kits.KitGoal
import org.politisationpopulairefrancaise.ui.agir.calls.countdown
import org.politisationpopulairefrancaise.ui.agir.calls.parisHour
import org.politisationpopulairefrancaise.ui.agir.kits.goalLabel
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfMeaningLabel
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of « En ce moment » and « Je veux… » on the home of « Agir ». */
object AgirNowTags {
    const val CARD = "agir-now"
    const val MOBILIZATION = "agir-now-mobilization-" // followed by the address
    const val CALL = "agir-now-call-" // followed by the address
    const val EMPTY = "agir-now-empty"
    const val PROPOSE = "agir-now-propose"
    const val LAUNCH = "agir-now-launch"
    const val GOAL = "agir-goal-" // followed by the id of the goal
    const val SOON_TOGGLE = "agir-soon-toggle"
    const val TERRITORY = "agir-now-territory"
    const val CHOOSE_TERRITORY = "agir-now-choose-territory"
}

/** What « En ce moment » opens: a mobilization of the agenda, a call, or the forms to propose one. */
class AgirNowActions(
    val openMobilization: (Mobilization) -> Unit,
    val openCall: (Call) -> Unit,
    val proposeEvent: () -> Unit,
    val launchCall: () -> Unit,
)

/**
 * « En ce moment »: the mobilizations under way or of the coming week and the calls due within three days, one tinted
 * card each, one tap away; when nothing is urgent, the two ways to start something. Read from the contents already on
 * the device. Decluttered (D-245): no card around the cards, the commune as a quiet word, the two ways to start
 * something as links of text.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AgirNowCard(
    highlights: AgirHighlights,
    now: Long,
    actions: AgirNowActions,
    modifier: Modifier = Modifier,
    territory: MyTerritory? = null,
    onChooseTerritory: (() -> Unit)? = null,
    isMine: (Mobilization) -> Boolean = { false },
) {
    val palette = PpfTheme.palette
    val nearLabel = stringResource(Res.string.agenda_near_you)
    val mineLabel = stringResource(Res.string.agir_now_my_collective)
    val near: (String) -> String? = { place -> if (territory?.isNear(place) == true) nearLabel else null }
    Column(modifier.fillMaxWidth().testTag(AgirNowTags.CARD)) {
        // Near me first: the commune of « Mes élus », or the way to choose it.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (territory != null) stringResource(Res.string.agir_home_now_near, territory.commune) else stringResource(Res.string.agir_now_title),
                style = MaterialTheme.typography.titleMedium,
                color = palette.ink,
                modifier = Modifier.weight(1f).testTag(AgirNowTags.TERRITORY).semantics { heading() },
            )
            if (territory != null && onChooseTerritory != null) {
                PpfTextButton(onChooseTerritory, stringResource(Res.string.agir_now_change_territory), Modifier.testTag(AgirNowTags.CHOOSE_TERRITORY))
            }
        }
        if (territory == null && onChooseTerritory != null) {
            PpfTextButton(onChooseTerritory, stringResource(Res.string.agir_now_choose_territory), Modifier.testTag(AgirNowTags.CHOOSE_TERRITORY))
        }
        if (highlights.isEmpty) {
            Spacer(Modifier.height(4.dp))
            Text(stringResource(Res.string.agir_now_empty), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.testTag(AgirNowTags.EMPTY))
        }
        highlights.mobilizations.forEach { mobilization ->
            val underWay = AgirHighlights.isUnderWay(mobilization, now)
            Spacer(Modifier.height(10.dp))
            NowBlock(
                meaning = if (underWay) PpfMeaning.URGENT else PpfMeaning.POLITICS,
                label = if (underWay) stringResource(Res.string.agir_now_under_way) else dayWord(mobilization.start, now),
                title = mobilization.displayTitle,
                line = listOfNotNull(parisHour(mobilization.start), mobilization.territory, if (isMine(mobilization)) mineLabel else near(mobilization.territory)).joinToString(" · "),
                onClick = { actions.openMobilization(mobilization) },
                modifier = Modifier.testTag(AgirNowTags.MOBILIZATION + mobilization.address),
            )
        }
        highlights.urgentCalls.forEach { call ->
            Spacer(Modifier.height(10.dp))
            NowBlock(
                meaning = PpfMeaning.URGENT,
                label = stringResource(org.politisationpopulairefrancaise.ui.agir.calls.typeLabelResource(call.type)) + " · " + countdown(requireNotNull(call.deadline), now).replaceFirstChar { it.lowercase() },
                title = call.displayTitle,
                line = listOfNotNull(call.territory, near(call.territory)).joinToString(" · "),
                onClick = { actions.openCall(call) },
                modifier = Modifier.testTag(AgirNowTags.CALL + call.address),
            )
        }
        Spacer(Modifier.height(4.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PpfTextButton(actions.proposeEvent, stringResource(Res.string.agir_now_propose), Modifier.testTag(AgirNowTags.PROPOSE))
            PpfTextButton(actions.launchCall, stringResource(Res.string.agir_now_launch), Modifier.testTag(AgirNowTags.LAUNCH))
        }
    }
}

/** One thing happening now: a tinted block in the colour of its meaning, with its word, its title and where. */
@Composable
private fun NowBlock(meaning: PpfMeaning, label: String, title: String, line: String, onClick: () -> Unit, modifier: Modifier) {
    val palette = PpfTheme.palette
    PpfTintBlock(modifier, meaning = meaning, onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                PpfMeaningLabel(meaning, label)
                Spacer(Modifier.height(4.dp))
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                if (line.isNotBlank()) Text(line, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp))
        }
    }
}

/** « Aujourd'hui », « Demain », or the day of the week and its date, as the days of the agenda. */
@Composable
private fun dayWord(start: Long, now: Long): String =
    org.politisationpopulairefrancaise.ui.agir.agenda.dayHeader(org.politisationpopulairefrancaise.core.agir.agenda.ParisTime.moment(start).epochDay, now)
