package org.politisationpopulairefrancaise.ui.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.social.SocialVideos
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.video_downloading
import org.politisationpopulairefrancaise.ui.resources.video_failed
import org.politisationpopulairefrancaise.ui.resources.video_opened
import org.politisationpopulairefrancaise.ui.resources.video_pick_title
import org.politisationpopulairefrancaise.ui.resources.video_play
import java.awt.Desktop
import java.awt.EventQueue
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.net.HttpURLConnection
import java.net.URI
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlin.coroutines.resume

/** The system's file dialog, MP4 and MOV files; one over the limit is refused without being read. */
@Composable
actual fun rememberVideoPicker(onResult: (PickResult) -> Unit): VideoPicker {
    val title = stringResource(Res.string.video_pick_title)
    val scope = rememberCoroutineScope()
    val callback by rememberUpdatedState(onResult)
    return remember(title) {
        object : VideoPicker {
            override val available: Boolean = true
            override fun pick() {
                scope.launch {
                    val file = chooseVideo(title) ?: return@launch callback(PickResult.Cancelled)
                    val result = withContext(Dispatchers.IO) {
                        runCatching {
                            if (file.length() > SocialVideos.MAX_BYTES) PickResult.TooLarge else PickResult.Picked(PickedFile(file.readBytes()))
                        }.getOrDefault(PickResult.Failed)
                    }
                    callback(result)
                }
            }
        }
    }
}

private suspend fun chooseVideo(title: String): File? =
    if (EventQueue.isDispatchThread()) {
        openVideoDialog(title)
    } else {
        suspendCancellableCoroutine { continuation ->
            EventQueue.invokeLater { continuation.resume(runCatching { openVideoDialog(title) }.getOrNull()) }
        }
    }

private fun openVideoDialog(title: String): File? {
    val dialog = FileDialog(null as Frame?, title, FileDialog.LOAD)
    dialog.setFilenameFilter { _, name -> name.substringAfterLast('.', "").lowercase() in setOf("mp4", "m4v", "mov") }
    dialog.isVisible = true
    val directory = dialog.directory ?: return null
    val name = dialog.file ?: return null
    return File(directory, name)
}

private enum class DesktopPlayback { IDLE, DOWNLOADING, OPENED, FAILED }

/**
 * Computers have no video player inside the application (Java has none, and none is added: D-280):
 * pressing play downloads the file from our server into a private temporary folder, then opens it in
 * the computer's own video player. Nothing is downloaded before.
 */
@Composable
actual fun VideoPlayer(url: String, description: String, modifier: Modifier) {
    var state by remember(url) { mutableStateOf(DesktopPlayback.IDLE) }
    val scope = rememberCoroutineScope()
    val label = stringResource(
        when (state) {
            DesktopPlayback.IDLE -> Res.string.video_play
            DesktopPlayback.DOWNLOADING -> Res.string.video_downloading
            DesktopPlayback.OPENED -> Res.string.video_opened
            DesktopPlayback.FAILED -> Res.string.video_failed
        },
    )
    VideoPoster(
        label = label,
        description = description,
        onPlay = if (state == DesktopPlayback.DOWNLOADING) null else {
            {
                state = DesktopPlayback.DOWNLOADING
                scope.launch {
                    val opened = withContext(Dispatchers.IO) { runCatching { openInSystemPlayer(url) }.getOrDefault(false) }
                    state = if (opened) DesktopPlayback.OPENED else DesktopPlayback.FAILED
                }
            }
        },
        modifier = modifier,
    )
}

/** Downloads the video once (named by its hash, kept until the application closes) and opens it. */
private fun openInSystemPlayer(url: String): Boolean {
    if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) return false
    val name = url.substringAfterLast('/').substringBefore('?').filter { it.isLetterOrDigit() }.take(64)
    val folder = File(System.getProperty("java.io.tmpdir"), "ppf-videos").apply { mkdirs() }
    val target = File(folder, "$name.mp4")
    if (!target.exists() || target.length() == 0L) {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        connection.connectTimeout = 15_000
        connection.readTimeout = 30_000
        try {
            if (connection.responseCode !in 200..299) return false
            val partial = File(folder, "$name.part")
            connection.inputStream.use { input ->
                // Never more than the largest video a publication may carry.
                val copied = input.copyLimited(partial, SocialVideos.MAX_BYTES)
                if (copied < 0) {
                    partial.delete()
                    return false
                }
            }
            Files.move(partial.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
            target.deleteOnExit()
        } finally {
            connection.disconnect()
        }
    }
    Desktop.getDesktop().open(target)
    return true
}

/** Copies at most [limit] bytes; -1 when the source is longer. */
private fun java.io.InputStream.copyLimited(target: File, limit: Long): Long {
    var total = 0L
    target.outputStream().use { out ->
        val buffer = ByteArray(64 * 1024)
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            total += read
            if (total > limit) return -1
            out.write(buffer, 0, read)
        }
    }
    return total
}
