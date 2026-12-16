package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * Building blocks of the decluttered interface (D-245) added for the rubric « Agir », next to
 * PpfClean.kt: a secondary action as an icon with a short label, the quiet line of filters, a
 * check row for the sheets, the initial of an organiser and the line of key figures of a card.
 */

/** A secondary action: an icon and a short label under it, never a filled button (D-245). */
@Composable
fun PpfActionIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    /** Set when the action is on (a reminder programmed): the icon takes the colour of the brand. */
    active: Boolean = false,
) {
    val palette = PpfTheme.palette
    Column(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .alpha(if (enabled) 1f else 0.5f)
            .heightIn(min = 56.dp)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (active) palette.brand else palette.ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.size(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) palette.brand else palette.inkMuted,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The quiet line of the filters of a list (D-245): « Près de Lyon · tous les types ». One word in
 * bold, the rest muted; the whole line opens the sheet of the filters.
 */
@Composable
fun PpfQuietFilterLine(
    strong: String,
    quiet: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val palette = PpfTheme.palette
    Row(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(vertical = 8.dp)
            .then(if (description != null) Modifier.semantics { contentDescription = description } else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Lucide.SlidersHorizontal, contentDescription = null, tint = palette.ink, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = palette.ink)) { append(strong) }
                if (quiet.isNotBlank()) withStyle(SpanStyle(color = palette.inkMuted)) { append(" · $quiet") }
            },
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** One choice among several that may be ticked together, as a row of a sheet (never a chip). */
@Composable
fun PpfCheckRow(label: String, checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val shape = RoundedCornerShape(5.dp)
        Box(
            modifier = Modifier
                .size(20.dp)
                .background(if (checked) palette.brand else Color.Transparent, shape)
                .border(2.dp, if (checked) palette.brand else palette.borderStrong, shape),
            contentAlignment = Alignment.Center,
        ) {
            if (checked) Icon(Lucide.Check, contentDescription = null, tint = palette.onBrand, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
    }
}

/** The initial of an organiser, a collectif or an organisation in a pale disc. */
@Composable
fun PpfInitial(name: String, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val palette = PpfTheme.palette
    val letter = name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?"
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(palette.brandTint).clearAndSetSemantics { },
        contentAlignment = Alignment.Center,
    ) {
        Text(letter, style = MaterialTheme.typography.titleSmall, fontSize = (size.value * 0.4f).sp, color = palette.brand)
    }
}

/** A few initials overlapping, for « Soutenu par 18 collectifs ». */
@Composable
fun PpfInitialStack(names: List<String>, modifier: Modifier = Modifier, max: Int = 5) {
    val shown = names.take(max)
    val palette = PpfTheme.palette
    Box(modifier.width((36 + 26 * (shown.size - 1).coerceAtLeast(0)).dp)) {
        shown.forEachIndexed { index, name ->
            Box(Modifier.offset(x = (26 * index).dp).size(36.dp).clip(CircleShape).background(palette.surface0).padding(2.dp)) {
                PpfInitial(name, size = 32.dp)
            }
        }
    }
}

/** « 3 482 participants · 18 collectifs en soutien »: the figures in bold, what they count after them. */
fun figureLine(figures: List<Pair<String, String>>): AnnotatedString = buildAnnotatedString {
    figures.forEachIndexed { index, (value, label) ->
        if (index > 0) append(" · ")
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(value) }
        append(" ")
        append(label)
    }
}

/** A plain row of information that opens nothing: a bold title, a muted detail, a hairline. */
@Composable
fun PpfInfoRow(
    title: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    icon: ImageVector? = null,
    divider: Boolean = true,
    /** Greyed out and announced as unavailable (a function still in preparation). */
    unavailable: Boolean = false,
) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxWidth().then(if (unavailable) Modifier.semantics(mergeDescendants = true) { disabled() } else Modifier)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = if (unavailable) palette.inkSubtle else palette.brand, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(14.dp))
            }
            Column(Modifier.weight(1f).widthIn(max = 720.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = if (unavailable) palette.inkMuted else palette.ink)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        }
        if (divider) HorizontalDivider(color = palette.border)
    }
}
