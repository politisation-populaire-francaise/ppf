package org.politisationpopulairefrancaise.ui.agir.harassment

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.ui.agir.manifestation.HelpState
import org.politisationpopulairefrancaise.ui.components.SystemBack

/**
 * Where the kit against harassment (AG-59) is drawn: over the whole window while
 * [HelpState.harassmentOpen], the shell's [content] kept below (its drafts survive) but hidden from
 * the screen reader, as the lock screen hides it (M33). The kit is opened from the AIDE sheet;
 * its way back, and the system's, return to the screen below.
 *
 * With [overlay] false (tablets and computers), the layer draws nothing over the shell: the shell
 * shows [HarassmentKitPane] in place of its content, so the side menu and the top bar stay
 * (owner, 16 December 2026: on the desktop a page opened from the menu must keep them).
 */
@Composable
fun HarassmentKitLayer(help: HelpState, windowClass: WindowClass, overlay: Boolean = true, content: @Composable () -> Unit) {
    val kit = help.harassment
    val open = overlay && kit != null && help.harassmentOpen
    Box(Modifier.fillMaxSize().then(if (open) Modifier.clearAndSetSemantics { } else Modifier)) {
        content()
    }
    if (kit != null && open) {
        SystemBack(enabled = true) { help.closeHarassmentKit() }
        Box(Modifier.fillMaxSize().testTag(HarassmentTags.HOST)) {
            HarassmentKitScreen(
                state = kit,
                windowClass = windowClass,
                onBack = help::closeHarassmentKit,
                modifier = Modifier.fillMaxSize(),
                camera = help.camera,
                guide = help::guide,
            )
        }
    }
}

/** True when the kit is open and the shell should show [HarassmentKitPane] in its content area. */
fun HelpState.harassmentKitShown(): Boolean = harassment != null && harassmentOpen

/**
 * The kit inside the content area of the shell, between its side menu and its top bar: the
 * screen below stays composed (its drafts survive) but hidden from the screen reader.
 */
@Composable
fun HarassmentKitPane(help: HelpState, windowClass: WindowClass, modifier: Modifier, below: @Composable (Modifier) -> Unit) {
    val kit = help.harassment
    Box(modifier) {
        below(Modifier.fillMaxSize().then(if (kit != null) Modifier.clearAndSetSemantics { } else Modifier))
        if (kit != null) {
            SystemBack(enabled = true) { help.closeHarassmentKit() }
            Box(Modifier.fillMaxSize().testTag(HarassmentTags.HOST)) {
                HarassmentKitScreen(
                    state = kit,
                    windowClass = windowClass,
                    onBack = help::closeHarassmentKit,
                    modifier = Modifier.fillMaxSize(),
                    camera = help.camera,
                    guide = help::guide,
                )
            }
        }
    }
}
