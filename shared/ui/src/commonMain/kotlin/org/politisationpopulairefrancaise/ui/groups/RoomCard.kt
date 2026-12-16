package org.politisationpopulairefrancaise.ui.groups

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.groups.Group
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.PpfPersonRow
import org.politisationpopulairefrancaise.ui.components.PpfQuietLink
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.badge_example
import org.politisationpopulairefrancaise.ui.resources.groups_closed_badge
import org.politisationpopulairefrancaise.ui.resources.groups_join
import org.politisationpopulairefrancaise.ui.resources.groups_join_named
import org.politisationpopulairefrancaise.ui.resources.groups_joined
import org.politisationpopulairefrancaise.ui.resources.groups_territory_unknown
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * A room in a list, as a simple row (D-245): its mark and name, where it is, the start of its
 * description, and on the right the quiet word that joins it, or « Rejoint ». No card, no tag.
 */
@Composable
fun RoomCard(
    room: Group,
    joined: Boolean,
    selected: Boolean,
    onOpen: () -> Unit,
    onJoin: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    val meta = listOfNotNull(
        room.territory ?: stringResource(Res.string.groups_territory_unknown),
        stringResource(Res.string.groups_closed_badge).takeIf { !room.open },
        stringResource(Res.string.badge_example).takeIf { room.example },
    ).joinToString(" · ")
    PpfPersonRow(
        title = room.displayName,
        detail = listOfNotNull(meta, room.about).joinToString("\n"),
        detailLines = 2,
        onClick = onOpen,
        selected = selected,
        modifier = modifier.widthIn(max = 720.dp).testTag(GroupsTags.ROOM + room.id),
        trailing = {
            if (joined) {
                Text(
                    text = stringResource(Res.string.groups_joined),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.inkMuted,
                    modifier = Modifier.testTag(GroupsTags.JOINED + room.id),
                )
            } else {
                val label = stringResource(Res.string.groups_join_named, room.displayName)
                PpfQuietLink(
                    text = stringResource(Res.string.groups_join),
                    onClick = onJoin,
                    modifier = Modifier.testTag(GroupsTags.JOIN + room.id).semantics { contentDescription = label },
                )
            }
        },
    ) {
        Avatar(seed = room.id, letters = roomLetters(room.displayName), size = 44.dp, rounded = true)
    }
}
