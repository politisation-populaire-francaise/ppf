package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * Bricks of the decluttered interface (D-245) added for the map, « Mon espace » and the
 * notifications, next to PpfClean.kt: the state of a page in one icon, one sentence and one action;
 * a quiet word that is chosen or not; an icon in a pale disc; the handle of a sheet.
 */

/**
 * An empty, failed or loading state (D-245): one icon (or the wheel while [loading]), one sentence,
 * one action at most. The action is a text link unless [filled] makes it the button of the screen.
 */
@Composable
fun PpfStateMessage(
    sentence: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    title: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    filled: Boolean = false,
    actionModifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when {
            loading -> CircularProgressIndicator(color = palette.brand, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
            icon != null -> Icon(icon, contentDescription = null, tint = palette.borderStrong, modifier = Modifier.size(44.dp))
        }
        if (title != null) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = palette.ink, textAlign = TextAlign.Center)
        }
        Text(sentence, style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 420.dp))
        if (actionLabel != null && onAction != null) {
            if (filled) {
                Spacer(Modifier.height(4.dp))
                PpfPrimaryButton(onClick = onAction, text = actionLabel, modifier = actionModifier)
            } else {
                PpfTextButton(onClick = onAction, text = actionLabel, modifier = actionModifier)
            }
        }
    }
}

/**
 * A quiet word of a line of choices (« Aujourd’hui », « Cette semaine »): bold and dark when
 * [selected], muted otherwise; never a chip. The touch target is 48 dp high.
 */
@Composable
fun PpfQuietWord(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.Tab,
) {
    val palette = PpfTheme.palette
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .selectable(selected = selected, role = role, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) palette.ink else palette.inkMuted,
            maxLines = 1,
        )
    }
}

/** A word that acts (« Liste », « Tout marquer comme lu »): a text link with a 48 dp target. */
@Composable
fun PpfLinkWord(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, muted: Boolean = false) {
    val palette = PpfTheme.palette
    Box(
        modifier = modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (muted) palette.inkMuted else palette.brand, maxLines = 1)
    }
}

/** An icon in a pale disc: the ground and the ink of its [meaning], or neutral without one. */
@Composable
fun PpfIconDisc(icon: ImageVector, modifier: Modifier = Modifier, meaning: PpfMeaning? = null, size: Dp = 40.dp) {
    val palette = PpfTheme.palette
    Box(
        modifier = modifier.size(size).clip(CircleShape).background(meaning?.tint() ?: palette.surface1),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = meaning?.ink() ?: palette.ink, modifier = Modifier.size(size * 0.5f))
    }
}

/** The small bar on top of a sheet of the bottom. */
@Composable
fun PpfSheetHandle(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.width(40.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(PpfTheme.palette.borderStrong))
    }
}

/**
 * A block of a page without any border: what used to be one bordered card among others now sits
 * flat on the white ground (D-245), inside the row that unfolds it.
 */
@Composable
fun PpfFlatBlock(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), content = content)
}
