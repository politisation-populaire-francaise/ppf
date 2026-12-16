package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The building blocks the rubric « S'informer » adds to those of PpfClean.kt (D-245): the dots of a
 * carousel, a filter written as one quiet word, the way back of an inner page, a row that carries a
 * line above its title (what kind of thing it is, its status in words) and a line of facts in words.
 */

/**
 * The dots under a carousel: one per page, the current one in [color]. Each dot is a 24 x 48 dp
 * target that jumps to its page, so the carousel is usable without a swipe (mouse, keyboard).
 */
@Composable
fun PpfCarouselDots(
    count: Int,
    selected: Int,
    onSelect: (Int) -> Unit,
    pageDescription: @Composable (Int) -> String,
    modifier: Modifier = Modifier,
    color: Color = PpfTheme.palette.ink,
    tagFor: ((Int) -> String)? = null,
) {
    val rest = PpfTheme.palette.borderStrong
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        repeat(count) { index ->
            val description = pageDescription(index)
            Box(
                modifier = Modifier
                    .size(width = 24.dp, height = PpfTheme.dimens.touchTarget)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Tab) { onSelect(index) }
                    .semantics {
                        contentDescription = description
                        this.selected = index == selected
                    }
                    .then(if (tagFor != null) Modifier.testTag(tagFor(index)) else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(if (index == selected) 8.dp else 6.dp).clip(CircleShape).background(if (index == selected) color else rest))
            }
        }
    }
}

/** A filter as one quiet word followed by a small chevron (« Tout ⌄ »): it opens a sheet, it is not a chip. */
@Composable
fun PpfFilterWord(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = PpfTheme.palette.inkMuted, description: String? = null) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = PpfTheme.dimens.touchTarget)
            .padding(start = 12.dp)
            .then(if (description != null) Modifier.semantics(mergeDescendants = true) { contentDescription = description } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 160.dp))
        Spacer(Modifier.width(2.dp))
        Icon(Lucide.ChevronDown, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
    }
}

/** The way back of an inner page: an arrow and the name of the page one returns to. */
@Composable
fun PpfBackLink(label: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onBack)
            .heightIn(min = PpfTheme.dimens.touchTarget)
            .padding(end = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.ArrowLeft, contentDescription = null, tint = PpfTheme.palette.inkMuted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.titleSmall, color = PpfTheme.palette.inkMuted)
    }
}

/**
 * A row of a list that says more than a title: an optional [overline] above it (the kind of thing,
 * its date, its status in words, in [overlineColor]), the [title] on as many lines as [titleLines],
 * an optional [detail], an optional mark [EXEMPLE]. The whole row is one target; a hairline follows.
 */
@Composable
fun PpfRichRow(
    title: String,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    iconTint: Color = PpfTheme.palette.brand,
    overline: String? = null,
    overlineColor: Color = PpfTheme.palette.inkMuted,
    detail: String? = null,
    detailLines: Int = 2,
    titleLines: Int = 3,
    example: Boolean = false,
    divider: Boolean = true,
    chevron: Boolean = onClick != null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val palette = PpfTheme.palette
    // The caller's modifier (its test tag) and the click sit on the same node, so the row is one target that reads whole.
    Column(modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f)) {
                if (overline != null || example) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (overline != null) {
                            Text(overline, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = overlineColor, modifier = Modifier.weight(1f, fill = false))
                        }
                        if (example) {
                            if (overline != null) Spacer(Modifier.width(8.dp))
                            ExampleBadge()
                        }
                    }
                    Spacer(Modifier.size(2.dp))
                }
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.ink, maxLines = titleLines, overflow = TextOverflow.Ellipsis)
                if (detail != null) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, maxLines = detailLines, overflow = TextOverflow.Ellipsis)
                }
            }
            if (trailing != null) {
                Spacer(Modifier.width(12.dp))
                trailing()
            } else if (chevron) {
                Spacer(Modifier.width(12.dp))
                Icon(Lucide.ChevronRight, contentDescription = null, tint = palette.borderStrong, modifier = Modifier.size(20.dp))
            }
        }
        if (divider) HorizontalDivider(color = palette.border)
    }
}

/** A status written in words after a small dot (« Établi », « Allégué », « En cours ») : never a colour alone, never a pill. */
@Composable
fun PpfStatusWord(text: String, modifier: Modifier = Modifier, color: Color = PpfTheme.palette.inkMuted) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(6.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = color)
    }
}
