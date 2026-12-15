package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.app_name
import org.politisationpopulairefrancaise.ui.resources.app_short_name
import org.politisationpopulairefrancaise.ui.resources.app_wordmark
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tag of the wordmark of the top bars. */
object WordmarkTags {
    const val WORDMARK = "wordmark"
}

/**
 * The name of the platform in a top bar (decision of the owner, 15 December 2026, D-244, which
 * revises D-182): the full name on two lines when it fits beside the other controls of the bar,
 * otherwise the short form « PPF », so that the menu, the notifications, the AIDE button and the
 * avatar always keep their place. The drawn text says whether it fits, with the font size chosen by
 * the user and the typeface really drawn; a word is never broken. The symbol of PPF comes before the
 * name (D-185); it is dropped only when even « PPF » does not fit beside it. Screen readers always
 * hear the full name.
 */
@Composable
fun AdaptiveWordmark(modifier: Modifier = Modifier, withSymbol: Boolean = true) {
    val twoLines = stringResource(Res.string.app_wordmark)
    val name = stringResource(Res.string.app_name)
    val short = stringResource(Res.string.app_short_name)
    val dimens = PpfTheme.dimens
    val fontScale = LocalDensity.current.fontScale
    val base = MaterialTheme.typography.labelLarge
    fun style(size: TextUnit) = base.copy(fontSize = size, lineHeight = (size.value * 1.15f).sp)
    // The full name, then « PPF »; each with the symbol first, and « PPF » alone as the last resort.
    val candidates: List<Triple<Boolean, String, TextStyle>> = listOfNotNull(
        Triple(withSymbol, twoLines, style(dimens.wordmarkSize)),
        Triple(withSymbol, short, style(dimens.wordmarkShortSize)),
        if (withSymbol) Triple(false, short, style(dimens.wordmarkShortSize)) else null,
    )
    val brand = PpfTheme.palette.brand
    BoxWithConstraints(modifier, contentAlignment = Alignment.CenterStart) {
        // Starts again from the first way whenever the room or the font setting changes (a phone turned).
        var index by remember(constraints.maxWidth, constraints.maxHeight, fontScale, withSymbol) { mutableIntStateOf(0) }
        val (symbol, text, style) = candidates[index.coerceAtMost(candidates.lastIndex)]
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (symbol) {
                PpfSymbol(dimens.topBarSymbolSize, decorative = true)
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                color = brand,
                style = style,
                softWrap = false,
                // The text itself says when it does not fit, in the typeface really drawn: the identity's is
                // loaded after the first frame, and a layout measured before it would be too narrow.
                onTextLayout = { layout ->
                    if ((layout.didOverflowWidth || layout.didOverflowHeight) && index < candidates.lastIndex) index++
                },
                modifier = Modifier.weight(1f, fill = false).semantics { contentDescription = name }.testTag(WordmarkTags.WORDMARK),
            )
        }
    }
}
