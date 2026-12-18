package org.politisationpopulairefrancaise.ui.media

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.theme.DarkPalette

/** Opens the system's chooser for a video; [available] is false where the platform has none yet (iOS). */
interface VideoPicker {
    val available: Boolean
    fun pick()
}

/**
 * The video chooser of the platform: the system photo and video picker on Android (no permission,
 * the application reads the one video chosen), the system's file dialog on computers. A file larger
 * than [org.politisationpopulairefrancaise.core.social.SocialVideos.MAX_BYTES] is refused without
 * being read entirely ([PickResult.TooLarge]). [onResult] is called on the main thread.
 */
@Composable
expect fun rememberVideoPicker(onResult: (PickResult) -> Unit): VideoPicker

/**
 * A video of the feed, read from our server at [url]. Nothing is downloaded before the user presses
 * play (weak connections, data saving): Android plays it in the system's player inside the card, a
 * computer opens it in its own video player, iOS says it is not there yet. [description] names the
 * video for screen readers.
 */
@Composable
expect fun VideoPlayer(url: String, description: String, modifier: Modifier = Modifier)

/**
 * What stands in for a video before it plays: a dark frame, a large play button and a short [label]
 * (« Lire la vidéo · 0:42 · 12 Mo »). The whole frame is the button.
 */
@Composable
fun VideoPoster(label: String, description: String, onPlay: (() -> Unit)?, modifier: Modifier = Modifier) {
    val dark = DarkPalette
    Box(
        modifier
            .background(dark.surface0)
            .then(
                if (onPlay != null) {
                    Modifier.clickable(onClick = onPlay).semantics {
                        role = Role.Button
                        contentDescription = "$description. $label"
                    }
                } else {
                    Modifier.semantics { contentDescription = "$description. $label" }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center, modifier = Modifier.padding(16.dp)) {
            if (onPlay != null) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(dark.ink), contentAlignment = Alignment.Center) {
                    Icon(Lucide.Play, contentDescription = null, tint = dark.surface0, modifier = Modifier.size(30.dp))
                }
                Spacer(Modifier.height(12.dp))
            }
            Text(label, style = MaterialTheme.typography.bodyMedium, color = dark.ink, textAlign = TextAlign.Center)
        }
    }
}
