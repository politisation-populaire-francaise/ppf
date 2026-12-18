package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.media.platformImageCodec
import org.politisationpopulairefrancaise.ui.media.toImageBitmap
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.photo_loading
import org.politisationpopulairefrancaise.ui.resources.video_offline
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Where the photos of the feed come from (the content library, D-280); null in previews and tests without a server. */
val LocalMediaLoader = staticCompositionLocalOf<(suspend (String) -> ByteArray?)?> { null }

/**
 * A photo of the feed, fetched from our server by its SHA-256 when the card is shown, decoded on the
 * device. Until it arrives, a quiet frame says so; without a server, it says the photo will come.
 */
@Composable
fun RemoteImage(sha256: String, description: String, modifier: Modifier = Modifier) {
    val loader = LocalMediaLoader.current
    val codec = remember { platformImageCodec() }
    var bitmap by remember(sha256) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(sha256) { mutableStateOf(false) }
    LaunchedEffect(sha256, loader) {
        if (loader == null || codec == null) {
            failed = true
            return@LaunchedEffect
        }
        val bytes = loader(sha256)
        bitmap = bytes?.let { withContext(Dispatchers.Default) { codec.decode(it, 1600)?.toImageBitmap() } }
        failed = bitmap == null
    }
    val image = bitmap
    if (image != null) {
        Image(
            bitmap = image,
            contentDescription = description,
            contentScale = ContentScale.FillWidth,
            modifier = modifier,
        )
    } else {
        Box(
            modifier.aspectRatio(4f / 3f).fillMaxWidth().background(PpfTheme.palette.surface1).semantics { contentDescription = description },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                stringResource(if (failed) Res.string.video_offline else Res.string.photo_loading),
                style = MaterialTheme.typography.bodySmall,
                color = PpfTheme.palette.inkMuted,
            )
        }
    }
}
