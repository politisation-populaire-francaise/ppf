package org.politisationpopulairefrancaise.ui.components

import androidx.compose.material3.HorizontalDivider
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/*
 * The building blocks of « Décider » and « Élections » that PpfClean.kt does not have (D-245): the line « retour
 * et titre » of a detail page (D-244), the initial of a person on the pale ground of politics, a link in words.
 */

/** The line under the top bar of a detail page: the back arrow, the short title, and quiet actions on the right. */
@Composable
fun PpfBackHeader(
    title: String,
    backLabel: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backTag: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(modifier.fillMaxWidth().heightIn(min = PpfTheme.dimens.touchTarget), verticalAlignment = Alignment.CenterVertically) {
        PpfIconButton(Lucide.ArrowLeft, backLabel, onClick = onBack, modifier = if (backTag != null) Modifier.testTag(backTag) else Modifier)
        Spacer(Modifier.width(4.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = PpfTheme.palette.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        actions()
    }
}

/** The initial of a person in a round of the pale ground of politics: the same for everyone, never a party colour. */
@Composable
fun PpfInitial(name: String, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val palette = PpfTheme.palette
    Box(modifier.size(size).clip(CircleShape).background(palette.brandTint), contentAlignment = Alignment.Center) {
        Text(
            name.trim().take(1).uppercase(),
            color = palette.brand,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleSmall.copy(fontSize = (size.value * 0.4f).sp, lineHeight = (size.value * 0.5f).sp),
            maxLines = 1,
        )
    }
}

/** A link in words, with a touch target of 48 dp: the secondary actions of a page (D-245: one filled button only). */
@Composable
fun PpfTextLink(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, describe: String? = null) {
    Box(
        modifier
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = PpfTheme.dimens.touchTarget)
            .padding(end = 8.dp)
            .then(if (describe != null) Modifier.semantics { contentDescription = describe } else Modifier),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = PpfTheme.palette.brand)
    }
}

/**
 * A row that holds free content (D-245): no border and no ground of its own, a thin divider under it, the whole
 * row one target when [onClick] is given. Takes the place of a bordered card in a list; tinted when [selected].
 */
@Composable
fun PpfContentRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    selected: Boolean = false,
    divider: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = PpfTheme.palette
    // The row itself is the target and the node read aloud: its tag and its texts are on the same node, as for a card.
    val base = modifier.fillMaxWidth().then(if (selected) Modifier.background(palette.brandTint) else Modifier)
    val row = if (onClick != null) base.clickable(role = Role.Button, onClick = onClick) else base
    Column(row) {
        Column(Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = if (selected) 8.dp else 0.dp), content = content)
        if (divider) HorizontalDivider(color = palette.border)
    }
}
