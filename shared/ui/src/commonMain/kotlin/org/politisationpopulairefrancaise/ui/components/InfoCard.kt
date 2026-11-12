package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * True inside an [InfoCard]: the quiet lines drawn by the components (the rail of a timeline, the track of a share,
 * the ring of a point) then take a marked colour, since the page colour of the rules would vanish on the card.
 */
internal val LocalInsideInfoCard = staticCompositionLocalOf { false }

/**
 * The card of the informations of the « Élections » rubric (owner's remark of 12 November 2026: « le fond de
 * couleur des card contenant les info doit être un petit peu plus foncé pour mieux les voir car là ça fait trop
 * "blanc sur blanc" »). Its own surface (`cardSurface`, a little darker than the page in light, a little lighter in
 * dark) and a marked rule (`borderStrong`), both tokens of the palette; the page stays `surface1`. No shadow: the
 * surface and the rule already separate the card. `brandTint` is left to what is chosen (chips, rows), so that a
 * chosen chip never takes the colour of the card around it.
 *
 * The ink colours, the brand and the accent keep a contrast of 4.5:1 at least on this surface (WCAG 2.2, 1.4.3).
 * Inside it, a quieter panel is an [Inset] (page colour), never another tinted box.
 *
 * When the card is forced to a height (a row of a [WidgetGrid]), its column takes the whole of it: a
 * `Spacer(Modifier.weight(1f))` in the content then sends what follows to the bottom.
 *
 * @param selected a card that can be chosen (a candidate to compare): chosen, its rule turns to the brand colour and
 *   2 dp; the caller keeps a check mark in the content (a checkbox), so that the choice is never told by a colour only.
 */
@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(PpfTheme.dimens.cardPadding),
    selected: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = PpfTheme.palette
    val border = if (selected) BorderStroke(2.dp, palette.brand) else BorderStroke(1.dp, palette.borderStrong)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = MaterialTheme.shapes.medium, color = palette.cardSurface, contentColor = palette.ink, border = border) {
            CompositionLocalProvider(LocalInsideInfoCard provides true) {
                Column(Modifier.padding(contentPadding), content = content)
            }
        }
    } else {
        Surface(modifier = modifier, shape = MaterialTheme.shapes.medium, color = palette.cardSurface, contentColor = palette.ink, border = border) {
            CompositionLocalProvider(LocalInsideInfoCard provides true) {
                Column(Modifier.padding(contentPadding), content = content)
            }
        }
    }
}
