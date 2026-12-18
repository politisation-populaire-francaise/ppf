package org.politisationpopulairefrancaise.ui.media

import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.social.SocialVideos
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.video_failed
import org.politisationpopulairefrancaise.ui.resources.video_play

/**
 * The system picker, videos only (`PickVisualMedia.VideoOnly`): no permission is asked and the
 * application reads the one video chosen. Its size is asked first; a file over the limit is refused
 * without being read.
 */
@Composable
actual fun rememberVideoPicker(onResult: (PickResult) -> Unit): VideoPicker {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val callback by rememberUpdatedState(onResult)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) {
            callback(PickResult.Cancelled)
        } else {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    try {
                        val limit = SocialVideos.MAX_BYTES.toInt()
                        val declared = context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
                        if (declared > limit) {
                            PickResult.TooLarge
                        } else {
                            context.contentResolver.openInputStream(uri)?.use { input ->
                                val bytes = input.readUpTo(limit + 1)
                                if (bytes.size > limit) PickResult.TooLarge else PickResult.Picked(PickedFile(bytes))
                            } ?: PickResult.Failed
                        }
                    } catch (e: OutOfMemoryError) {
                        PickResult.TooLarge
                    } catch (e: Exception) {
                        PickResult.Failed
                    }
                }
                callback(result)
            }
        }
    }
    return remember(launcher) {
        object : VideoPicker {
            override val available: Boolean = true
            override fun pick() {
                launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            }
        }
    }
}

/**
 * The system's own player (`VideoView`, no library added), created only when the user presses play:
 * until then nothing is downloaded. It reads the file by ranges from our server, so a long video
 * starts before it is all there; the system controls (pause, seek) appear on touch.
 */
@Composable
actual fun VideoPlayer(url: String, description: String, modifier: Modifier) {
    var started by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    if (!started) {
        VideoPoster(
            label = stringResource(if (failed) Res.string.video_failed else Res.string.video_play),
            description = description,
            onPlay = {
                failed = false
                started = true
            },
            modifier = modifier,
        )
        return
    }
    Box(modifier.semantics { contentDescription = description }) {
        AndroidView(
            factory = { context ->
                VideoView(context).apply {
                    val controls = MediaController(context)
                    controls.setAnchorView(this)
                    setMediaController(controls)
                    setOnPreparedListener { player -> player.start() }
                    setOnErrorListener { _, _, _ ->
                        failed = true
                        started = false
                        true
                    }
                    setVideoURI(Uri.parse(url))
                }
            },
            onRelease = { view -> view.stopPlayback() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

private fun java.io.InputStream.readUpTo(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(64 * 1024)
    var total = 0
    while (total < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - total))
        if (read < 0) break
        out.write(buffer, 0, read)
        total += read
    }
    return out.toByteArray()
}
