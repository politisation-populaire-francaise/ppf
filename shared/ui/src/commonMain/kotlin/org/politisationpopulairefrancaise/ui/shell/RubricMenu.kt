package org.politisationpopulairefrancaise.ui.shell

import org.politisationpopulairefrancaise.ui.resources.menu_fewer_lines_description
import org.politisationpopulairefrancaise.ui.resources.menu_fewer_lines
import org.politisationpopulairefrancaise.ui.resources.menu_more_lines_description
import org.politisationpopulairefrancaise.ui.resources.menu_more_lines
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import org.politisationpopulairefrancaise.ui.components.NavRow
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.menu_collapse
import org.politisationpopulairefrancaise.ui.resources.menu_expand
import org.politisationpopulairefrancaise.ui.resources.menu_soon
import org.politisationpopulairefrancaise.ui.resources.menu_state_collapsed
import org.politisationpopulairefrancaise.ui.resources.menu_state_expanded
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** What the shell does with an entry of the menu; provided by [AdaptiveShell], nothing in previews. */
val LocalMenuTargetHandler = staticCompositionLocalOf<(MenuTarget) -> Unit> { {} }

/** Test tag of the head of a rubric in the full menu (the entries of the bars have [ShellTags.rubric]). */
fun rubricTag(rubric: Rubric): String = "nav-menu-rubric-${rubric.id}"

/**
 * The full menu (D-244): the rubrics of D-242, each with its lines as an accordion (touching a
 * rubric unfolds it, a chevron says it can; one rubric open at a time, the rubric of the current
 * screen open at first), and the single lines between them (« Élections », « Carte », « Mon
 * espace »). Used by the menu of phones and tablets and by the side bar of wide windows.
 */
@Composable
fun RubricMenu(place: ShellPlace, onPicked: () -> Unit = {}) {
    val onTarget = LocalMenuTargetHandler.current
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    // The current line: the one last touched when it still matches the screen, else the one of the screen.
    val chosen = FullMenu.entries.firstOrNull { it.id == current }?.takeIf { it.space == place.space }
    val shown = chosen ?: FullMenu.entryFor(place)
    val rubricOfScreen = shown?.let(FullMenu::groupOf)?.rubric ?: Rubric.of(place)
    var open by rememberSaveable { mutableStateOf(rubricOfScreen?.id) }
    // Another way in (bottom bar, tab, tutorial, a link): the rubric of the new screen unfolds.
    LaunchedEffect(rubricOfScreen) { rubricOfScreen?.let { open = it.id } }
    val pick: (MenuEntry) -> Unit = { entry ->
        current = entry.id
        onTarget(entry.target)
        onPicked()
    }
    Column {
        FullMenu.items.forEach { item ->
            when (item) {
                is MenuItem.Line -> NavRow(
                    item.icon,
                    stringResource(item.entry.label),
                    // « Élections » repeats a line of « Décider »: the line of the rubric is the one marked.
                    selected = item.entry == shown,
                    onClick = { pick(item.entry) },
                    modifier = Modifier.testTag(ShellTags.subItem(item.entry.id)),
                    iconTint = PpfTheme.palette.ink.takeIf { item.entry != shown },
                    labelColor = PpfTheme.palette.ink.takeIf { item.entry != shown },
                )
                is MenuItem.Group -> {
                    val expanded = open == item.rubric.id
                    RubricHead(item.rubric, expanded, holdsCurrent = shown in item.entries) { open = if (expanded) null else item.rubric.id }
                    AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                        Column(Modifier.padding(bottom = 6.dp)) {
                            item.entries.forEach { entry ->
                                SubRubricRow(stringResource(entry.label), entry == shown, entry.target == MenuTarget.Soon, Modifier.testTag(ShellTags.subItem(entry.id))) { pick(entry) }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

@Composable
private fun RubricHead(rubric: Rubric, expanded: Boolean, holdsCurrent: Boolean, onToggle: () -> Unit) {
    val palette = PpfTheme.palette
    val title = stringResource(rubric.title)
    val action = stringResource(if (expanded) Res.string.menu_collapse else Res.string.menu_expand, title)
    val state = stringResource(if (expanded) Res.string.menu_state_expanded else Res.string.menu_state_collapsed)
    val tint = if (holdsCurrent) palette.brand else palette.ink
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.small)
            .background(if (expanded) palette.brandTint else Color.Transparent)
            .clickable(role = Role.Button, onClickLabel = action, onClick = onToggle)
            .semantics { stateDescription = state }
            .heightIn(min = 48.dp)
            .padding(horizontal = 12.dp)
            .testTag(rubricTag(rubric)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(rubric.icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(title, style = MaterialTheme.typography.titleSmall, color = tint, modifier = Modifier.weight(1f), maxLines = 1)
        Icon(
            if (expanded) Lucide.ChevronUp else Lucide.ChevronDown,
            contentDescription = null,
            tint = palette.inkMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun SubRubricRow(label: String, current: Boolean, soon: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    val soonLabel = stringResource(Res.string.menu_soon)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 32.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .then(if (soon) Modifier.semantics { contentDescription = "$label, $soonLabel" } else Modifier.selectable(selected = current, role = Role.Tab, onClick = onClick))
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(3.dp).height(22.dp).background(if (current) palette.brand else Color.Transparent))
        Spacer(Modifier.width(9.dp))
        Text(
            text = label,
            style = if (current) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
            color = when {
                current -> palette.ink
                soon -> palette.inkSubtle
                else -> palette.inkMuted
            },
            modifier = Modifier.weight(1f),
        )
        if (soon) {
            PpfBadge(soonLabel, BadgeStyle.NEUTRAL)
            Spacer(Modifier.width(8.dp))
        }
    }
}

/** How many lines a folded-out rubric of the side bar shows before « N de plus ». */
private const val SIDE_BAR_FIRST_LINES = 6

/**
 * The side bar of computers (owner, 16 December 2026: the desktop was « trop surchargé »): one
 * list instead of the five rubrics followed by the full menu that repeated them. Each rubric is a
 * head that opens its home and unfolds its lines (one rubric unfolded at a time, the current one
 * at first); its chevron folds it without leaving the screen. A long rubric shows its first lines,
 * then « N de plus »: every line stays one or two touches away, as in the full menu (D-210).
 * The single lines (« Élections », « Carte », « Mon espace ») stay where the full menu has them.
 */
@Composable
fun SideBarMenu(place: ShellPlace, currentRubric: Rubric?, onRubric: (Rubric) -> Unit) {
    val onTarget = LocalMenuTargetHandler.current
    var current by rememberSaveable { mutableStateOf<String?>(null) }
    val chosen = FullMenu.entries.firstOrNull { it.id == current }?.takeIf { it.space == place.space }
    val shown = chosen ?: FullMenu.entryFor(place)
    val rubricOfScreen = shown?.let(FullMenu::groupOf)?.rubric ?: Rubric.of(place)
    var open by rememberSaveable { mutableStateOf(rubricOfScreen?.id) }
    var longOpen by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(rubricOfScreen) { rubricOfScreen?.let { open = it.id } }
    val pick: (MenuEntry) -> Unit = { entry ->
        current = entry.id
        onTarget(entry.target)
    }
    Column {
        FullMenu.items.forEach { item ->
            when (item) {
                is MenuItem.Line -> {
                    // « Carte » is also the entry of its rubric: its line carries the tag of the rubric.
                    val rubric = Rubric.entries.firstOrNull { it.views.isEmpty() && item.entry.target == it.home }
                    NavRow(
                        item.icon,
                        stringResource(item.entry.label),
                        selected = item.entry == shown || (rubric != null && rubric == currentRubric),
                        onClick = { if (rubric != null) onRubric(rubric) else pick(item.entry) },
                        modifier = Modifier.testTag(if (rubric != null) ShellTags.rubric(rubric) else ShellTags.subItem(item.entry.id)),
                    )
                }
                is MenuItem.Group -> {
                    val rubric = item.rubric
                    val expanded = open == rubric.id
                    SideRubricHead(
                        rubric = rubric,
                        selected = rubric == currentRubric,
                        expanded = expanded,
                        onOpen = {
                            open = rubric.id
                            onRubric(rubric)
                        },
                        onToggle = { open = if (expanded) null else rubric.id },
                    )
                    AnimatedVisibility(visible = expanded, enter = expandVertically(), exit = shrinkVertically()) {
                        val all = item.entries
                        val long = all.size > SIDE_BAR_FIRST_LINES + 2
                        val showAll = !long || longOpen == rubric.id
                        // Folded, the first lines and the current one when it comes later.
                        val lines = if (showAll) all else all.filterIndexed { index, entry -> index < SIDE_BAR_FIRST_LINES || entry == shown }
                        Column(Modifier.padding(bottom = 6.dp)) {
                            lines.forEach { entry ->
                                SubRubricRow(stringResource(entry.label), entry == shown, entry.target == MenuTarget.Soon, Modifier.testTag(ShellTags.subItem(entry.id))) { pick(entry) }
                            }
                            if (long) MoreLinesRow(rubric, hidden = all.size - lines.size, folded = !showAll) {
                                longOpen = if (showAll) null else rubric.id
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
        }
    }
}

/** A rubric in the side bar: the row opens its home and unfolds it, the chevron only folds or unfolds it. */
@Composable
private fun SideRubricHead(rubric: Rubric, selected: Boolean, expanded: Boolean, onOpen: () -> Unit, onToggle: () -> Unit) {
    val palette = PpfTheme.palette
    val title = stringResource(rubric.title)
    val action = stringResource(if (expanded) Res.string.menu_collapse else Res.string.menu_expand, title)
    val state = stringResource(if (expanded) Res.string.menu_state_expanded else Res.string.menu_state_collapsed)
    NavRow(
        icon = rubric.icon,
        label = title,
        selected = selected,
        onClick = onOpen,
        modifier = Modifier.testTag(ShellTags.rubric(rubric)),
        iconTint = if (selected) palette.brand else palette.ink,
        labelColor = if (selected) palette.brand else palette.ink,
        trailing = {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClickLabel = action, onClick = onToggle)
                    .semantics {
                        contentDescription = action
                        stateDescription = state
                    }
                    .testTag(rubricTag(rubric)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(if (expanded) Lucide.ChevronUp else Lucide.ChevronDown, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
            }
        },
    )
}

/** « N de plus » under the first lines of a long rubric, « Moins » once they are all shown. */
@Composable
private fun MoreLinesRow(rubric: Rubric, hidden: Int, folded: Boolean, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    val title = stringResource(rubric.title)
    val label = if (folded) stringResource(Res.string.menu_more_lines, hidden) else stringResource(Res.string.menu_fewer_lines)
    val description = if (folded) stringResource(Res.string.menu_more_lines_description, hidden, title) else stringResource(Res.string.menu_fewer_lines_description, title)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 32.dp)
            .clip(MaterialTheme.shapes.extraSmall)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
            .heightIn(min = 40.dp)
            .testTag(sideBarMoreTag(rubric)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = palette.brand)
        Spacer(Modifier.width(4.dp))
        Icon(if (folded) Lucide.ChevronDown else Lucide.ChevronUp, contentDescription = null, tint = palette.brand, modifier = Modifier.size(16.dp))
    }
}

/** Test tag of « N de plus » under a rubric of the side bar. */
fun sideBarMoreTag(rubric: Rubric): String = "nav-side-more-${rubric.id}"
