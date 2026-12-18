package org.politisationpopulairefrancaise.ui.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.video_not_on_ios

/**
 * Not available yet on iOS: the application is not built for it until the Apple Developer account
 * exists. The iOS build will bring PHPickerViewController for choosing and AVPlayerViewController for
 * playing; until then the site plays the videos (`/fil/videos`).
 */
@Composable
actual fun rememberVideoPicker(onResult: (PickResult) -> Unit): VideoPicker = remember {
    object : VideoPicker {
        override val available: Boolean = false
        override fun pick() = Unit
    }
}

@Composable
actual fun VideoPlayer(url: String, description: String, modifier: Modifier) {
    VideoPoster(label = stringResource(Res.string.video_not_on_ios), description = description, onPlay = null, modifier = modifier)
}
