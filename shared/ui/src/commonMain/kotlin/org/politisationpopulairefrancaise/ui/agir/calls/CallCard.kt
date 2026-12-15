package org.politisationpopulairefrancaise.ui.agir.calls

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.AgirHighlights
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.ui.components.PpfCoverCard
import org.politisationpopulairefrancaise.ui.components.PpfCoverPlaceholder
import org.politisationpopulairefrancaise.ui.components.PpfGauge
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfMeaningLabel
import org.politisationpopulairefrancaise.ui.components.color
import org.politisationpopulairefrancaise.ui.components.figureLine
import org.politisationpopulairefrancaise.ui.content.OwnDemandState
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** A call due within this many seconds is marked urgent on its card (as in « En ce moment »). */
private const val URGENT_SECONDS: Long = AgirHighlights.URGENT_SECONDS

/**
 * One call, one card (D-245): the place of its cover in the colour of its meaning, the type and
 * where it stands in time, its title, who calls and where, its key figures and, when it has one,
 * the gauge of its kitty. Nothing about the call lives outside the card. A call with no figure and
 * no kitty simply shows fewer lines.
 */
@Composable
internal fun CallCard(
    call: Call,
    now: Long,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    own: OwnCall? = null,
    responded: Boolean = false,
    verified: Boolean = false,
) {
    val palette = PpfTheme.palette
    val meaning = callMeaning(call.type)
    val extras = callExtras(call)
    val deadline = call.deadline
    val urgent = call.isOpen && deadline != null && deadline >= now && deadline - now <= URGENT_SECONDS
    val outline = if (selected) Modifier.border(2.dp, palette.brand, RoundedCornerShape(20.dp)) else Modifier
    PpfCoverCard(
        onClick = onOpen,
        modifier = modifier.then(outline).testTag(CallTags.CARD + call.slug),
        cover = { PpfCoverPlaceholder(meaning, typeIcon(call.type), Modifier.testTag(CallTags.CARD_COVER), height = 112.dp) },
    ) {
        PpfMeaningLabel(meaning, meaningText(call, now), Modifier.testTag(if (urgent) CallTags.URGENT else CallTags.CARD_LABEL))
        Spacer(Modifier.height(6.dp))
        Text(shownTitle(call), style = MaterialTheme.typography.titleMedium, color = palette.ink, modifier = Modifier.testTag(CallTags.CARD_TITLE))
        Spacer(Modifier.height(2.dp))
        val organiser = listOfNotNull(
            organiserName(call),
            stringResource(Res.string.appels_verified_org).lowercase().takeIf { verified || extras?.organiserVerified == true },
            call.territory,
        ).joinToString(" · ")
        Text(organiser, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag(CallTags.CARD_ORGANISER))

        val figures = callFigures(call, extras, now).take(2).map { figureWords(it) }
        if (figures.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(figureLine(figures), style = MaterialTheme.typography.bodyMedium, color = palette.ink, modifier = Modifier.testTag(CallTags.CARD_FIGURES))
        }
        extras?.kitty?.let { kitty ->
            Spacer(Modifier.height(12.dp))
            PpfGauge(kitty.fraction, Modifier.testTag(CallTags.CARD_GAUGE), color = PpfMeaning.SUPPORT.color())
            Spacer(Modifier.height(6.dp))
            Text(
                figureLine(listOf(euros(kitty.current) to stringResource(Res.string.appels_kitty_card, euros(kitty.goal), kitty.label))),
                style = MaterialTheme.typography.bodySmall,
                color = palette.inkMuted,
                modifier = Modifier.testTag(CallTags.CARD_KITTY),
            )
        }
        if (own != null && own.state != OwnDemandState.PUBLISHED) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(ownStateLabel(own.state)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.testTag(CallTags.OWN_STATE + own.state.name.lowercase()))
        }
        if (responded) {
            Spacer(Modifier.height(10.dp))
            Row(Modifier.testTag(CallTags.ANSWERED_BADGE), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.CircleCheck, contentDescription = null, tint = palette.success, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.appels_answered_badge), style = MaterialTheme.typography.bodySmall, color = palette.success)
            }
        }
    }
}

/** « 42 300 € ». */
@Composable
internal fun euros(amount: Long): String = stringResource(Res.string.appel_euros, frenchNumber(amount))

/** Where one of the user's own calls stands, in words. */
internal fun ownStateLabel(state: OwnDemandState) = when (state) {
    OwnDemandState.WAITING -> Res.string.appels_own_waiting
    OwnDemandState.IN_REVIEW -> Res.string.appels_own_review
    OwnDemandState.PUBLISHED -> Res.string.appels_own_published
    OwnDemandState.NOT_PUBLISHED -> Res.string.appels_own_rejected
}
