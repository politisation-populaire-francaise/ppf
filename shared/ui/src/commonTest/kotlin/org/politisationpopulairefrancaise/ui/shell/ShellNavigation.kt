package org.politisationpopulairefrancaise.ui.shell

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import org.politisationpopulairefrancaise.core.Space

/**
 * Opens [space] the way a person would on the current layout (D-242): the entry of its rubric in
 * the bottom bar, the rail or the side bar, then the tab of the view that is its home. Like the
 * entries of the navigation, it opens the space where it was left when coming from elsewhere, and
 * brings it back to its home when the space is already on screen. « Mon espace » opens from the
 * avatar, the map from its own entry.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openSpace(space: Space) {
    val tag = ShellTags.navItem(space)
    val rubric = Rubric.entries.firstOrNull { rubric -> rubric.views.any { it.space == space } }
    if (rubric == null) {
        touch(tag)
        return
    }
    val tabSelected = { onAllNodesWithTag(tag).fetchSemanticsNodes().any { it.config.getOrNull(SemanticsProperties.Selected) == true } }
    if (tabSelected()) {
        touch(tag)
        return
    }
    // The tab is not on screen: its rubric first, which comes back where it was left.
    if (onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) touch(ShellTags.rubric(rubric))
    if (!tabSelected()) touch(tag)
}

/** Opens a rubric from the bars; touched while it is the current one, it comes back to its first view. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openRubric(rubric: Rubric) = touch(ShellTags.rubric(rubric))

/** Chooses a view of a rubric: the rubric from the bars when its tabs are not on screen, then the tab. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openView(rubric: Rubric, viewId: String) {
    val tag = ShellTags.view(rubric, rubric.view(viewId))
    if (onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) touch(ShellTags.rubric(rubric))
    touch(tag)
}

/**
 * Opens a line of the full menu by its identifier ([FullMenu]): the same action as touching it in
 * the menu of phones or in the side bar, whatever is folded or scrolled away on the current layout.
 */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.openMenuLine(id: String) {
    val entry = FullMenu.entries.first { it.id == id }
    val tag = ShellTags.subItem(id)
    if (onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
        // On phones and tablets the menu is behind its button; then the rubric of the line unfolds.
        if (onAllNodesWithTag(ShellTags.MENU_BUTTON).fetchSemanticsNodes().isNotEmpty() && onAllNodesWithTag(rubricTag(Rubric.INFORMER)).fetchSemanticsNodes().isEmpty()) {
            touch(ShellTags.MENU_BUTTON)
        }
        FullMenu.groupOf(entry)?.let { group ->
            // The side bar of computers shows the first lines of a long rubric, then « N de plus ».
            val more = sideBarMoreTag(group.rubric)
            fun hidden() = onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()
            fun hasMore() = onAllNodesWithTag(more).fetchSemanticsNodes().isNotEmpty()
            if (hidden() && !hasMore()) touch(rubricTag(group.rubric))
            if (hidden() && hasMore()) touch(more)
        }
        // In the side bar the line of the map is the entry of its rubric.
        if (onAllNodesWithTag(tag).fetchSemanticsNodes().isEmpty()) {
            Rubric.entries.firstOrNull { it.views.isEmpty() && it.home == entry.target }?.let { touch(ShellTags.rubric(it)); return }
        }
    }
    touch(tag)
    // Let the menu of phones finish closing: its scrim would swallow the next touch.
    mainClock.advanceTimeBy(1_000)
    waitForIdle()
}

/** Unfolds or folds a rubric of the full menu, wherever its head is in the scrolled menu. */
@OptIn(ExperimentalTestApi::class)
fun ComposeUiTest.toggleMenuRubric(rubric: Rubric) = touch(rubricTag(rubric))

/** The action of the entry itself, so that nothing drawn over it (a menu that closes) takes the touch. */
@OptIn(ExperimentalTestApi::class)
private fun ComposeUiTest.touch(tag: String) {
    onNodeWithTag(tag).performSemanticsAction(SemanticsActions.OnClick)
    waitForIdle()
}
