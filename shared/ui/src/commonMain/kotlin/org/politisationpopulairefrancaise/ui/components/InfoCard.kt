package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * The card of the informations of the « Élections » rubric (owner's remark of 12 November 2026: « le fond de
 * couleur des card contenant les info doit être un petit peu plus foncé pour mieux les voir car là ça fait trop
 * "blanc sur blanc" »). A tinted surface and a marked rule, so that the card stands out from the page in light
 * and in dark: the tint is `brandTint`, the rule `borderStrong`, both tokens of the palette; the page stays
 * `surface1`. No shadow: the tint and the rule already separate the card.
 *
 * The ink colours and the brand colour keep a contrast of 4.5:1 at least on this tint (WCAG 2.2, 1.4.3). Inside it,
 * a quieter panel is an [Inset] (page colour), never another tinted box.
 */
@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(PpfTheme.dimens.cardPadding),
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = PpfTheme.palette
    val border = BorderStroke(1.dp, palette.borderStrong)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium, color = palette.brandTint, contentColor = palette.ink, border = border) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    } else {
        Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = palette.brandTint, contentColor = palette.ink, border = border) {
            Column(Modifier.padding(contentPadding), content = content)
        }
    }
}
