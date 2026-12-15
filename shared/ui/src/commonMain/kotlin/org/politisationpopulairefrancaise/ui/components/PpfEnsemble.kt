package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The building blocks of « Ensemble », the social network rubric (D-247, 15 December 2026): plain
 * icons instead of labelled buttons, quiet words instead of tags, rows instead of bordered cards.
 * Shared by the feed, the videos, the messages, the collectives and the organisations.
 */

/**
 * An action as a plain icon, with its count next to it when there is one (likes, comments). The
 * touch target is 48 dp; screen readers hear [description], and [state] when the action is not
 * open yet (« Bientôt »).
 */
@Composable
fun PpfIconAction(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    count: String? = null,
    state: String? = null,
    tint: Color = PpfTheme.palette.ink,
    activeTint: Color = PpfTheme.palette.accent,
) {
    val color = if (active) activeTint else tint
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .selectable(selected = active, enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.4f)
            .heightIn(min = 48.dp)
            .widthIn(min = 48.dp)
            .padding(horizontal = 8.dp)
            .semantics {
                contentDescription = if (count != null) "$description, $count" else description
                if (state != null) stateDescription = state
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(24.dp))
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Text(count, style = MaterialTheme.typography.labelLarge, color = color, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
        }
    }
}

/** A quiet word that acts (« Suivre », « plus », « Tout voir »): bold text in the brand colour, 48 dp of touch target. */
@Composable
fun PpfQuietLink(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = PpfTheme.palette.brand,
    icon: ImageVector? = null,
    onClickLabel: String? = null,
) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = color, maxLines = 1)
    }
}

/** The dots under a carousel: one per page, the current one in ink. Decorative: the carousel itself says « 2 sur 4 ». */
@Composable
fun PpfPageDots(count: Int, current: Int, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Row(modifier = modifier.clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            Box(Modifier.size(if (index == current) 7.dp else 6.dp).clip(CircleShape).background(if (index == current) palette.ink else palette.borderStrong))
        }
    }
}

/**
 * A row of a list of people, groups or conversations: [avatar], a bold [title], one line of
 * [detail], and on the right [time] and the unread dot. A hairline separates it from the next row.
 * No border, no card (D-245). [trailing] replaces the time and the dot when given.
 */
@Composable
fun PpfPersonRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    detail: String? = null,
    time: String? = null,
    unread: Boolean = false,
    unreadDescription: String? = null,
    unreadTag: String? = null,
    /** The last message still waits for the server: a small clock before the time. */
    pending: Boolean = false,
    pendingDescription: String? = null,
    selected: Boolean = false,
    onClickLabel: String? = null,
    divider: Boolean = true,
    detailLines: Int = 1,
    titleMark: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    avatar: @Composable () -> Unit,
) {
    val palette = PpfTheme.palette
    // The row itself carries the caller's modifier (its test tag sits on the clickable node); the
    // hairline is drawn at its foot, so nothing wraps it.
    val base = modifier.fillMaxWidth().background(if (selected) palette.brandTint else Color.Transparent)
    val row = if (onClick != null) base.clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick) else base
    val hairline = palette.border
    run {
        Row(
            modifier = row
                .drawBehind {
                    if (divider) {
                        val inset = 20.dp.toPx()
                        drawLine(hairline, Offset(inset, size.height), Offset(size.width - inset, size.height), 1.dp.toPx())
                    }
                }
                .heightIn(min = 72.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.clearAndSetSemantics { }) { avatar() }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (titleMark != null) {
                        Spacer(Modifier.width(4.dp))
                        titleMark()
                    }
                }
                if (detail != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (unread) FontWeight.Bold else null,
                        color = if (unread) palette.ink else palette.inkMuted,
                        maxLines = detailLines,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            } else if (time != null || unread || pending) {
                Spacer(Modifier.width(12.dp))
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (pending) {
                            Icon(Lucide.Clock, contentDescription = pendingDescription, tint = palette.inkMuted, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                        }
                        if (time != null) Text(time, style = MaterialTheme.typography.labelMedium, color = palette.inkMuted, maxLines = 1)
                    }
                    if (unread) {
                        Box(
                            Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(palette.brand)
                                .semantics { if (unreadDescription != null) contentDescription = unreadDescription }
                                .then(if (unreadTag != null) Modifier.testTag(unreadTag) else Modifier),
                        )
                    }
                }
            }
        }
    }
}

/** A quiet line under a list: a small icon and a muted sentence (« Messages privés chiffrés »). */
@Composable
fun PpfQuietNote(text: String, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val palette = PpfTheme.palette
    Row(modifier = modifier, verticalAlignment = Alignment.Top) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.padding(top = 2.dp).size(14.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
    }
}

/**
 * One choice of a filter as a plain word, not as a tag: bold in the brand colour with a check mark
 * when chosen, ink otherwise. Screen readers hear a checkbox and its state.
 */
@Composable
fun PpfChoiceWord(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    val palette = PpfTheme.palette
    val color = if (selected) palette.brand else palette.ink
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() })
            .heightIn(min = 48.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shown = if (selected) Lucide.Check else icon
        if (shown != null) {
            Icon(shown, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = color, maxLines = 1)
    }
}
