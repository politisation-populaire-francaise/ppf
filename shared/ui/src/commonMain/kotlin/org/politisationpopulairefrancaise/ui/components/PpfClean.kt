package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The building blocks of the decluttered interface (D-245, 15 December 2026): white ground, simple
 * rows instead of one bordered card per item, one object in one card with its cover, three colours of
 * meaning only. Every rubric builds its screens with these, so that the whole application reads as one.
 */

/**
 * The three colours that carry a meaning (D-245). A colour never carries the meaning alone: the
 * caller always writes the word next to it.
 */
enum class PpfMeaning {
    /** Urgent, happening now, mobilisations. */
    URGENT,

    /** Politicisation, institutions, elections. */
    POLITICS,

    /** Support, help, solidarity. */
    SUPPORT,
}

/** The strong colour of a meaning, for a dot, a gauge or a short label. */
@Composable
fun PpfMeaning.color(): Color = when (this) {
    PpfMeaning.URGENT -> PpfTheme.palette.accent
    PpfMeaning.POLITICS -> PpfTheme.palette.brand
    PpfMeaning.SUPPORT -> PpfTheme.palette.success
}

/** The pale ground of a meaning, for a tinted block or the place of a cover. */
@Composable
fun PpfMeaning.tint(): Color = when (this) {
    PpfMeaning.URGENT -> PpfTheme.palette.accentTint
    PpfMeaning.POLITICS -> PpfTheme.palette.brandTint
    PpfMeaning.SUPPORT -> PpfTheme.palette.successTint
}

/** The colour of a text written on the pale ground of a meaning. */
@Composable
fun PpfMeaning.ink(): Color = when (this) {
    PpfMeaning.URGENT -> PpfTheme.palette.accentInk
    PpfMeaning.POLITICS -> PpfTheme.palette.brand
    PpfMeaning.SUPPORT -> PpfTheme.palette.success
}

/** A dot and a short bold label in the colour of a meaning: « Grève · encore 3 jours ». */
@Composable
fun PpfMeaningLabel(meaning: PpfMeaning, text: String, modifier: Modifier = Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(meaning.color()))
        Spacer(Modifier.width(7.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = meaning.ink(),
        )
    }
}

/** The title of a block of a page, with an optional quiet action on the right (« Tout voir »). */
@Composable
fun PpfSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = PpfTheme.palette.ink,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.titleSmall,
                color = PpfTheme.palette.brand,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClick = onAction)
                    .heightIn(min = 48.dp)
                    .padding(start = 12.dp, top = 14.dp, bottom = 14.dp),
            )
        }
    }
}

/**
 * A simple row of a list: optional icon, bold title, optional detail under it, and on the right a
 * chevron or whatever [trailing] draws. A hairline separates it from the next row.
 */
@Composable
fun PpfListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    detail: String? = null,
    divider: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 52.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = palette.brand, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                if (detail != null) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                }
            }
            Spacer(Modifier.width(12.dp))
            if (trailing != null) {
                trailing()
            } else {
                Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.borderStrong, modifier = Modifier.size(20.dp))
            }
        }
        if (divider) HorizontalDivider(color = palette.border)
    }
}

/** A block on a pale ground with large rounded corners, clickable when [onClick] is given. */
@Composable
fun PpfTintBlock(
    modifier: Modifier = Modifier,
    meaning: PpfMeaning? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val ground = meaning?.tint() ?: PpfTheme.palette.surface1
    val shape = RoundedCornerShape(20.dp)
    val base = modifier.fillMaxWidth().clip(shape).background(ground)
    val clickable = if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base
    Column(modifier = clickable.padding(horizontal = 18.dp, vertical = 16.dp), content = content)
}

/**
 * One object in one card (a call, a mobilisation, a publication): its cover on top, edge to edge,
 * then everything else inside the same card (D-245: nothing of the object lives outside its card).
 */
@Composable
fun PpfCoverCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    cover: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = PpfTheme.palette
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = palette.surface0,
        border = BorderStroke(1.dp, palette.border),
    ) {
        Column {
            if (cover != null) cover()
            Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 16.dp), content = content)
        }
    }
}

/** The place of a cover when an object has no image yet: the pale ground of its meaning and its icon. */
@Composable
fun PpfCoverPlaceholder(meaning: PpfMeaning, icon: ImageVector, modifier: Modifier = Modifier, height: Dp = 140.dp) {
    Box(
        modifier = modifier.fillMaxWidth().height(height).background(meaning.tint()),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = meaning.ink(), modifier = Modifier.size(40.dp))
    }
}

/** A key figure: the number in large type, what it counts under it. */
@Composable
fun PpfKeyFigure(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = PpfTheme.palette.ink)
        Text(label, style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
    }
}

/** Up to three key figures side by side, each with the same width. */
@Composable
fun PpfKeyFigures(figures: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    Row(modifier = modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        figures.take(3).forEach { (value, label) -> PpfKeyFigure(value, label, Modifier.weight(1f)) }
    }
}

/** A thin gauge (a kitty against its goal, votes for a demand). The caller writes the numbers next to it. */
@Composable
fun PpfGauge(fraction: Float, modifier: Modifier = Modifier, color: Color = PpfTheme.palette.brand, track: Color = PpfTheme.palette.border) {
    val shape = RoundedCornerShape(4.dp)
    Box(modifier = modifier.fillMaxWidth().height(8.dp).clip(shape).background(track)) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(8.dp).clip(shape).background(color))
    }
}

/**
 * A long text behind its summary (D-246): the [summary] is always shown whole on every device, the
 * [fullText] opens in place when the reader asks for it.
 */
@Composable
fun PpfSummaryThenFull(
    summaryTitle: String,
    summary: String,
    fullText: String,
    readAllLabel: String,
    readLessLabel: String,
    modifier: Modifier = Modifier,
    previewLines: Int = 4,
) {
    val palette = PpfTheme.palette
    var open by rememberSaveable { mutableStateOf(false) }
    Column(modifier = modifier.fillMaxWidth()) {
        Text(summaryTitle, style = MaterialTheme.typography.titleSmall, color = palette.ink, modifier = Modifier.semantics { heading() })
        Spacer(Modifier.height(4.dp))
        Text(summary, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
        if (fullText.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            Text(
                text = fullText,
                style = MaterialTheme.typography.bodyLarge,
                color = if (open) palette.ink else palette.inkMuted,
                maxLines = if (open) Int.MAX_VALUE else previewLines,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (open) readLessLabel else readAllLabel,
                style = MaterialTheme.typography.titleSmall,
                color = palette.brand,
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button) { open = !open }
                    .heightIn(min = 48.dp)
                    .padding(top = 12.dp, bottom = 12.dp, end = 12.dp),
            )
        }
    }
}
