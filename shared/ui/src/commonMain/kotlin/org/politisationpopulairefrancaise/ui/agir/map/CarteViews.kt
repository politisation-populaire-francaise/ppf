package org.politisationpopulairefrancaise.ui.agir.map

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.agenda.AgendaPeriod
import org.politisationpopulairefrancaise.core.agir.agenda.Mobilization
import org.politisationpopulairefrancaise.core.agir.agenda.MobilizationType
import org.politisationpopulairefrancaise.core.agir.map.MapPoint
import org.politisationpopulairefrancaise.core.agir.map.MapPointState
import org.politisationpopulairefrancaise.ui.agir.agenda.AgendaLibrary
import org.politisationpopulairefrancaise.ui.agir.agenda.territoryLabels
import org.politisationpopulairefrancaise.ui.agir.agenda.typeIcon
import org.politisationpopulairefrancaise.ui.agir.agenda.whenText
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.PpfCoverCard
import org.politisationpopulairefrancaise.ui.components.PpfCoverPlaceholder
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfLinkWord
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfMeaningLabel
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfQuietWord
import org.politisationpopulairefrancaise.ui.components.PpfSheetHandle
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The pieces shared by the map and its list (D-245): the line that says where and how many, the
 * quiet words of the period, and the one card of a mobilization, drawn the same in the sheet of the
 * map and in the list.
 */

/** A white pill: over the map it floats with a light shadow, in the list it has a hairline. */
@Composable
internal fun CartePill(floating: Boolean, modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
    val palette = PpfTheme.palette
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = palette.surface0,
        contentColor = palette.ink,
        shadowElevation = if (floating) 3.dp else 0.dp,
        border = if (floating) null else BorderStroke(1.dp, palette.border),
    ) {
        Row(Modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/**
 * The line of the search: the place looked at (a territory of the filters, the words typed, or the
 * whole of France) and how many mobilizations are shown. Touching it opens the filters, where the
 * place is searched.
 */
@Composable
internal fun CarteSearchLine(agenda: AgendaLibrary, count: Int, onOpenFilters: () -> Unit, floating: Boolean, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    val filters = agenda.filters
    val names = territoryLabels(agenda.mobilizations)
    val territories = filters.territories.map { names[it] ?: it }
    val place = when {
        filters.text.isNotBlank() -> filters.text
        territories.size == 1 -> territories.first()
        territories.size > 1 -> stringResource(Res.string.carte_place_more, territories.first(), territories.size - 1)
        else -> stringResource(Res.string.carte_place_all)
    }
    val active = filters.constraintCount
    val description = if (active > 0) {
        stringResource(Res.string.carte_search_description, place) + ", " + pluralStringResource(Res.plurals.agenda_filters_active, active, active)
    } else {
        stringResource(Res.string.carte_search_description, place)
    }
    CartePill(floating, modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenFilters)
                .semantics { contentDescription = description }
                .heightIn(min = 48.dp)
                .padding(horizontal = 8.dp)
                .testTag(AgendaMapTags.FILTERS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Lucide.Search, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(10.dp))
            Text(place, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag(AgendaMapTags.SEARCH_PLACE))
        }
        // Short on the line, so that the place keeps its room; the whole sentence for a screen reader.
        val countSentence = pluralStringResource(Res.plurals.carte_count, count, count)
        Text(
            pluralStringResource(Res.plurals.carte_count_short, count, count),
            style = MaterialTheme.typography.bodySmall,
            color = palette.inkMuted,
            maxLines = 1,
            modifier = Modifier.padding(start = 4.dp, end = 10.dp).semantics { contentDescription = countSentence }.testTag(AgendaMapTags.COUNT),
        )
    }
}

/**
 * The quiet words under the search: « Aujourd’hui » and « Cette semaine » (a second touch lifts the
 * period), and the word that switches between the map and the list when [switchLabel] is given.
 */
@Composable
internal fun CarteWords(agenda: AgendaLibrary, floating: Boolean, switchLabel: String?, onSwitch: () -> Unit, modifier: Modifier = Modifier) {
    val filters = agenda.filters
    CartePill(floating, modifier) {
        for ((period, label, key) in listOf(
            Triple(AgendaPeriod.Today, stringResource(Res.string.agenda_quick_today), "today"),
            Triple(AgendaPeriod.ThisWeek, stringResource(Res.string.agenda_quick_week), "week"),
        )) {
            val selected = filters.period == period
            PpfQuietWord(
                text = label,
                selected = selected,
                onClick = { agenda.filters = filters.copy(period = if (selected) AgendaPeriod.Anytime else period) },
                modifier = Modifier.testTag(AgendaMapTags.PERIOD + key),
            )
        }
        if (switchLabel != null) {
            PpfLinkWord(switchLabel, onClick = onSwitch, modifier = Modifier.testTag(AgendaMapTags.SWITCH))
        }
    }
}

/** Red for what is urgent or in the street, blue for the meetings where one decides (D-245). */
internal fun meaningOf(mobilization: Mobilization): PpfMeaning = when (mobilization.type) {
    MobilizationType.MANIFESTATION, MobilizationType.BLOCAGE, MobilizationType.RASSEMBLEMENT, MobilizationType.GREVE -> PpfMeaning.URGENT
    else -> PpfMeaning.POLITICS
}

/**
 * What one card of a mobilization says, in the sheet of the map and in the list alike: the label of
 * its meaning (the type, with « En cours », « Annulé » or « Reporté » in words), its title, its
 * date, its place.
 */
@Composable
internal fun ColumnScope.MapEventContent(mobilization: Mobilization, state: MapPointState) {
    val palette = PpfTheme.palette
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val label = stateText(mobilization, state)
        if (state == MapPointState.CANCELLED) {
            // A cancelled event carries no colour of meaning: its word is enough.
            Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = palette.inkMuted, modifier = Modifier.weight(1f, fill = false))
        } else {
            PpfMeaningLabel(meaningOf(mobilization), label, Modifier.weight(1f, fill = false))
        }
        if (mobilization.example) ExampleBadge()
    }
    Spacer(Modifier.height(4.dp))
    Text(
        mobilization.displayTitle,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = palette.ink,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.semantics { heading() },
    )
    Spacer(Modifier.height(4.dp))
    Text(whenText(mobilization, full = true), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
    Text("${mobilization.location} · ${mobilization.territory}", style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
}

/** The cover of a mobilization: no image is published with one yet, so the pale ground of its meaning and the icon of its type. */
@Composable
internal fun MapEventCover(mobilization: Mobilization, modifier: Modifier = Modifier, compact: Boolean = false) {
    PpfCoverPlaceholder(meaningOf(mobilization), typeIcon(mobilization.type), modifier, height = if (compact) 64.dp else 104.dp)
}

/** The card of a mobilization in the list of the map: the whole card opens the detail. */
@Composable
internal fun MapEventCard(mobilization: Mobilization, state: MapPointState, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    PpfCoverCard(
        onClick = onOpen,
        modifier = modifier.testTag(AgendaMapTags.SELECTED + mobilization.identifier),
        cover = { MapEventCover(mobilization) },
    ) {
        MapEventContent(mobilization, state)
    }
}

/**
 * The sheet lifted from the bottom of the map for the place touched: the same card (cover, label,
 * title, date, place) and the one filled button of the screen. With several mobilizations at one
 * place, « Suivante » turns to the next one.
 */
@Composable
internal fun MapEventSheet(
    point: MapPoint,
    position: Int,
    total: Int,
    onNext: () -> Unit,
    onOpen: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    val m = point.mobilization
    Surface(
        modifier = modifier.fillMaxWidth().testTag(AgendaMapTags.SELECTION),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        color = palette.surface0,
        contentColor = palette.ink,
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.padding(start = 20.dp, end = 20.dp, bottom = 18.dp)) {
            Box(Modifier.fillMaxWidth()) {
                PpfSheetHandle()
                PpfIconButton(Lucide.X, stringResource(Res.string.carte_close), onClose, Modifier.align(Alignment.TopEnd).testTag(AgendaMapTags.SELECTION_CLOSE))
            }
            if (total > 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        stringResource(Res.string.carte_sheet_position, position + 1, total),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                        modifier = Modifier.weight(1f),
                    )
                    PpfLinkWord(stringResource(Res.string.carte_sheet_next), onClick = onNext, modifier = Modifier.testTag(AgendaMapTags.SELECTION_NEXT))
                }
            } else {
                Spacer(Modifier.height(12.dp))
            }
            Column(Modifier.testTag(AgendaMapTags.SELECTED + m.identifier)) {
                MapEventCover(m, Modifier.clip(RoundedCornerShape(16.dp)), compact = true)
                Spacer(Modifier.height(12.dp))
                MapEventContent(m, point.state)
            }
            Spacer(Modifier.height(14.dp))
            PpfPrimaryButton(onClick = onOpen, text = stringResource(Res.string.carte_sheet_open), modifier = Modifier.fillMaxWidth().testTag(AgendaMapTags.OPEN + m.identifier))
        }
    }
}
