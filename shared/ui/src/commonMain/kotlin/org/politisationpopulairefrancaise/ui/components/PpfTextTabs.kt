package org.politisationpopulairefrancaise.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * One tab of [PpfTextTabs].
 *
 * @param tag its test tag, when the tab must be found by tests
 * @param soon the word shown after the label of a view that is announced but not built (« Bientôt »):
 *   the tab is then drawn muted, cannot be chosen and says so to screen readers
 */
data class PpfTextTab(val label: String, val tag: String? = null, val soon: String? = null)

/**
 * The views of a page as plain text tabs (decision of the owner, 15 December 2026, D-245: « les
 * boutons font trop étiquettes », no pill and no chip): the chosen one in the ink colour, bold, with
 * a 2 dp underline; the others muted. The row scrolls sideways when the labels do not fit, each tab
 * is at least 48 dp high, and the tabs are announced as such (one selectable group, reached and
 * chosen from the keyboard).
 *
 * @param selected the index of the chosen tab, or null when the page shown belongs to none of them
 */
@Composable
fun PpfTextTabs(
    tabs: List<PpfTextTab>,
    selected: Int?,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    val spacing = PpfTheme.spacing
    Row(
        modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = spacing.pageMargin - spacing.xs)
            .selectableGroup(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        tabs.forEachIndexed { index, tab ->
            val active = index == selected
            val isSoon = tab.soon != null
            // The chosen tab is brought on screen when the row scrolls (a view opened from the menu or a link).
            val requester = remember { BringIntoViewRequester() }
            LaunchedEffect(active) { if (active) requester.bringIntoView() }
            Box(
                modifier = Modifier
                    .bringIntoViewRequester(requester)
                    .width(IntrinsicSize.Max)
                    .heightIn(min = PpfTheme.dimens.touchTarget)
                    .then(
                        if (isSoon) {
                            Modifier.semantics(mergeDescendants = true) {
                                contentDescription = tab.label + ", " + tab.soon
                                disabled()
                            }
                        } else {
                            Modifier.selectable(selected = active, role = Role.Tab, onClick = { onSelect(index) })
                        },
                    )
                    .then(if (tab.tag != null) Modifier.testTag(tab.tag) else Modifier)
                    .padding(horizontal = spacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            active -> palette.ink
                            isSoon -> palette.inkSubtle
                            else -> palette.inkMuted
                        },
                        maxLines = 1,
                        softWrap = false,
                    )
                    if (tab.soon != null) {
                        Spacer(Modifier.width(spacing.xxs))
                        Text(tab.soon, style = MaterialTheme.typography.labelSmall, color = palette.inkSubtle, maxLines = 1, softWrap = false)
                    }
                }
                if (active) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(2.dp).background(palette.ink))
            }
        }
    }
}
