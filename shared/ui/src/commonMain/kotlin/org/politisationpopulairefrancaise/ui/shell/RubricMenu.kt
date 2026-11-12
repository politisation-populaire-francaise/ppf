package org.politisationpopulairefrancaise.ui.shell

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.elections.ElectionsDestination
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.menu_collapse
import org.politisationpopulairefrancaise.ui.resources.menu_expand
import org.politisationpopulairefrancaise.ui.resources.menu_expand_elections
import org.politisationpopulairefrancaise.ui.resources.menu_soon
import org.politisationpopulairefrancaise.ui.resources.menu_state_collapsed
import org.politisationpopulairefrancaise.ui.resources.menu_state_expanded
import org.politisationpopulairefrancaise.ui.theme.PpfPalette
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** What the shell does with an entry of the menu; provided by [AdaptiveShell], nothing in previews. */
val LocalMenuTargetHandler = staticCompositionLocalOf<(MenuTarget) -> Unit> { {} }

/**
 * For the space on screen, the identifier of the line of its page, when the shell knows it better than the last
 * line touched (« Élections »: the comparator, the page of a ballot, the page under a candidate's sheet, whatever
 * way led there: the menu, the back button, a shortcut of Mon espace); null for the other spaces. Read by the menu
 * only, so that a change of page redraws the menu alone.
 */
val LocalMenuCurrentLine = staticCompositionLocalOf<(Space) -> String?> { { null } }

/** Test tag of the head of a rubric. */
fun rubricTag(rubric: MenuRubric): String = "nav-rubric-${rubric.id}"

/** The spaces kept out of the bottom bar: their entry in the menu keeps the tag of the space (tests, deep links). */
private val menuOnlySpaces = setOf(Space.VOIR, Space.COMPRENDRE, Space.DECIDER, Space.ELECTIONS, Space.REVENDICATIONS)

/**
 * The entry that carries the tag of a menu-only space: the first one of its own rubric leading to its home
 * (for "Décider": « Interpeller mes élus », since the elections have their own rubric; for « Élections »: the comparator).
 */
internal val spaceTagHolders: Map<Space, String> = menuOnlySpaces.mapNotNull { space ->
    val leadsHome: (MenuEntry) -> Boolean = { entry ->
        when (val target = entry.target) {
            is MenuTarget.OpenSpace -> target.space == space
            is MenuTarget.Decider -> target.highlight == null && space == Space.DECIDER
            is MenuTarget.Elections -> target.destination == ElectionsDestination.Comparator && space == Space.ELECTIONS
            is MenuTarget.Revendications -> target.viewId == "tout" && space == Space.REVENDICATIONS
            else -> false
        }
    }
    val entry = rubricFor(space)?.entries?.firstOrNull(leadsHome) ?: MenuRubric.entries.flatMap { it.entries }.firstOrNull(leadsHome)
    entry?.let { space to it.id }
}.toMap()

/**
 * The rubrics of the menu (D-240), each with its sub-rubrics as an accordion: touching a rubric
 * unfolds it (a chevron says it can), one rubric open at a time, the rubric of the current screen
 * open at first. Used by the menu of phones and by the side bar of wide windows.
 *
 * Two lines stand out whatever the screen ([MenuEmphasis]): the home of a rubric, and « Élections
 * présidentielles » in the red of the application. The line of the screen on view alone says « you are
 * here », as the entries of the side bar do: the tinted background of [PpfPalette.brandTint] and a blue bar
 * over its whole height. A rubric head unfolded keeps no background, so that the tint means nothing else.
 *
 * [spaceTags]: false when a rail beside the menu already carries the tags of the spaces (tablets); every
 * line then keeps its own tag, so that a tag never names two entries.
 */
@Composable
fun RubricMenu(selected: Space, onPicked: () -> Unit = {}, spaceTags: Boolean = true) {
    val onTarget = LocalMenuTargetHandler.current
    val located = LocalMenuCurrentLine.current.invoke(selected)
    var open by rememberSaveable { mutableStateOf(rubricFor(selected)?.id) }
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    val all = remember { MenuRubric.entries.flatMap { it.entries } }
    // Another way in (bottom bar, tutorial, a link): the rubric of the new space unfolds, unless the open one already leads there.
    LaunchedEffect(selected) {
        val openRubric = MenuRubric.entries.firstOrNull { it.id == open }
        if (openRubric?.entries?.any { it.space == selected } != true) rubricFor(selected)?.let { open = it.id }
    }
    // The current entry: the page on screen when the shell knows it, else the one last touched when it still
    // matches the screen, else the first leading to the space.
    val known = located?.let { id -> all.firstOrNull { it.id == id } }?.takeIf { it.space == selected }
    val chosen = all.firstOrNull { it.id == current }?.takeIf { it.space == selected }
    val shown = known ?: chosen ?: all.firstOrNull { it.space == selected }
    Column {
        MenuRubric.entries.forEach { rubric ->
            val expanded = open == rubric.id
            val holdsCurrent = rubric.entries.any { it.space == selected }
            RubricHead(rubric, expanded, holdsCurrent) {
                open = if (expanded) null else rubric.id
                // « Élections »: its title opens its home, the comparator, while its lines unfold (the menu stays open).
                if (!expanded) rubric.opensWhenUnfolded?.let { home ->
                    current = home.id
                    onTarget(home.target)
                }
            }
            AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                Column(Modifier.padding(bottom = 6.dp)) {
                    rubric.entries.forEach { entry ->
                        val soon = entry.target == MenuTarget.Soon
                        val isCurrent = entry == shown
                        val spaceTag = if (spaceTags) spaceTagHolders.entries.firstOrNull { it.value == entry.id }?.key?.let(ShellTags::navItem) else null
                        val tag = spaceTag ?: ShellTags.subItem(entry.id)
                        SubRubricRow(stringResource(entry.label), isCurrent, soon, entry.emphasis, Modifier.testTag(tag)) {
                            current = entry.id
                            onTarget(entry.target)
                            onPicked()
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun RubricHead(rubric: MenuRubric, expanded: Boolean, holdsCurrent: Boolean, onToggle: () -> Unit) {
    val palette = PpfTheme.palette
    val title = stringResource(rubric.title)
    // « Élections » also opens its home, the comparator, when it unfolds: it says so to screen readers.
    val action = when {
        expanded -> stringResource(Res.string.menu_collapse, title)
        rubric == MenuRubric.ELECTIONS && rubric.opensWhenUnfolded != null -> stringResource(Res.string.menu_expand_elections)
        else -> stringResource(Res.string.menu_expand, title)
    }
    val state = stringResource(if (expanded) Res.string.menu_state_expanded else Res.string.menu_state_collapsed)
    // The brand colour when the rubric holds the screen on view; no background, which stays for the current line.
    val tint = if (holdsCurrent) palette.brand else palette.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .clickable(role = Role.Button, onClickLabel = action, onClick = onToggle)
            .semantics { stateDescription = state }
            .heightIn(min = PpfTheme.dimens.touchTarget)
            .padding(horizontal = 12.dp)
            .testTag(rubricTag(rubric)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(rubric.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        // No limit of lines: with a large font a long title goes on two lines rather than being cut.
        Text(title, style = MaterialTheme.typography.titleSmall, color = tint, modifier = Modifier.weight(1f).padding(vertical = 4.dp))
        Icon(
            if (expanded) Lucide.ChevronUp else Lucide.ChevronDown,
            contentDescription = null,
            tint = palette.inkMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

/** The colour of the label of a sub-rubric: red for [MenuEmphasis.ACCENT] in every state, else the ink of its state. */
internal fun subRubricColor(palette: PpfPalette, current: Boolean, soon: Boolean, emphasis: MenuEmphasis): Color = when {
    emphasis == MenuEmphasis.ACCENT -> palette.accent
    current || emphasis == MenuEmphasis.HOME -> palette.ink
    soon -> palette.inkSubtle
    else -> palette.inkMuted
}

/** The background of a sub-rubric: the tint of « you are here » for the line of the screen on view, none for the others. */
internal fun subRubricBackground(palette: PpfPalette, current: Boolean): Color = if (current) palette.brandTint else Color.Transparent

@Composable
private fun SubRubricRow(label: String, current: Boolean, soon: Boolean, emphasis: MenuEmphasis, modifier: Modifier, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    // Bold for the current line and for the lines that always stand out; only the tint and the bar say « you are here ».
    val bold = current || emphasis != MenuEmphasis.NONE
    val soonLabel = stringResource(Res.string.menu_soon)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 32.dp)
            .clip(MaterialTheme.shapes.small)
            .background(subRubricBackground(palette, current))
            .then(if (soon) Modifier.semantics { contentDescription = "$label, $soonLabel" } else Modifier.selectable(selected = current, role = Role.Tab, onClick = onClick))
            // As high as its text (a long label on two lines with a large font), for the bar; a whole touch target
            // at least, the lines being stacked without a gap.
            .height(IntrinsicSize.Min)
            .heightIn(min = PpfTheme.dimens.touchTarget),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(4.dp).fillMaxHeight().background(if (current) palette.brand else Color.Transparent))
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
            color = subRubricColor(palette, current, soon, emphasis),
            modifier = Modifier.weight(1f),
        )
        if (soon) {
            PpfBadge(soonLabel, BadgeStyle.NEUTRAL)
            Spacer(Modifier.width(8.dp))
        }
    }
}
