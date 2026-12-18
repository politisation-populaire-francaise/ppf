package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.media.ImageCodec
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.ui.resources.photo_attached
import org.politisationpopulairefrancaise.ui.resources.photo_not_image
import org.politisationpopulairefrancaise.ui.resources.photo_too_large
import org.politisationpopulairefrancaise.core.social.SocialVideos
import org.politisationpopulairefrancaise.core.social.UploadOutcome
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfQuietLink
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.media.PickResult
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.video_attached
import org.politisationpopulairefrancaise.ui.resources.video_no_server
import org.politisationpopulairefrancaise.ui.resources.video_not_mp4
import org.politisationpopulairefrancaise.ui.resources.video_paused
import org.politisationpopulairefrancaise.ui.resources.video_preparing
import org.politisationpopulairefrancaise.ui.resources.video_refused
import org.politisationpopulairefrancaise.ui.resources.video_remove
import org.politisationpopulairefrancaise.ui.resources.video_resume
import org.politisationpopulairefrancaise.ui.resources.video_storage_full
import org.politisationpopulairefrancaise.ui.resources.video_too_large
import org.politisationpopulairefrancaise.ui.resources.video_too_long
import org.politisationpopulairefrancaise.ui.resources.video_unreadable
import org.politisationpopulairefrancaise.ui.resources.video_uploading
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** What went wrong with a video, said in plain words under the composer. */
enum class VideoProblem { TOO_LARGE, TOO_LONG, NOT_MP4, UNREADABLE, NO_SERVER, STORAGE_FULL, REFUSED, IMAGE_TOO_LARGE, NOT_IMAGE }

/** Where the video of the composer stands. */
sealed interface VideoPhase {
    data object Idle : VideoPhase
    data object Preparing : VideoPhase
    data class Uploading(val sent: Long, val total: Long) : VideoPhase
    data class Paused(val sent: Long, val total: Long) : VideoPhase
}

/**
 * The video of the composer (D-280): chosen, cleaned on the device, then sent piece by piece when the
 * user publishes. It lives as long as the screen: closing the application before the end loses the
 * chosen file, not what the server received (choosing the same video again resumes from there).
 */
class VideoDraft {
    var prepared: SocialVideos.Prepared? by mutableStateOf(null)
        private set
    var phase: VideoPhase by mutableStateOf(VideoPhase.Idle)
        private set
    var problem: VideoProblem? by mutableStateOf(null)
        private set
    var refusalCode: String? by mutableStateOf(null)
        private set

    val busy: Boolean get() = phase is VideoPhase.Preparing || phase is VideoPhase.Uploading

    /**
     * Cleans and checks what the picker returned; the work runs away from the main thread. A photo
     * ([imageCodec] given) is encoded again as JPEG on the device; a video is cleaned in place.
     */
    suspend fun onPicked(result: PickResult, imageCodec: ImageCodec? = null, image: Boolean = false) {
        when (result) {
            PickResult.Cancelled -> return
            PickResult.TooLarge -> return fail(if (image) VideoProblem.IMAGE_TOO_LARGE else VideoProblem.TOO_LARGE)
            PickResult.Failed -> return fail(VideoProblem.UNREADABLE)
            is PickResult.Picked -> {
                problem = null
                phase = VideoPhase.Preparing
                val preparation = withContext(Dispatchers.Default) {
                    if (image) SocialVideos.prepareImage(result.file.bytes, imageCodec) else SocialVideos.prepare(result.file.bytes)
                }
                phase = VideoPhase.Idle
                when (preparation) {
                    is SocialVideos.Preparation.Ready -> prepared = preparation.video
                    is SocialVideos.Preparation.Refused -> fail(
                        when (preparation.reason) {
                            SocialVideos.Refusal.TOO_LARGE -> if (image) VideoProblem.IMAGE_TOO_LARGE else VideoProblem.TOO_LARGE
                            SocialVideos.Refusal.NOT_IMAGE -> VideoProblem.NOT_IMAGE
                            SocialVideos.Refusal.TOO_LONG -> VideoProblem.TOO_LONG
                            SocialVideos.Refusal.NOT_MP4 -> VideoProblem.NOT_MP4
                            SocialVideos.Refusal.EMPTY -> VideoProblem.UNREADABLE
                        },
                    )
                }
            }
        }
    }

    fun remove() {
        prepared = null
        phase = VideoPhase.Idle
        problem = null
    }

    /** Sends the video and the publication; true when both left. */
    suspend fun publish(library: ContentLibrary, signer: EventSigner, text: String): Boolean {
        val video = prepared ?: return false
        problem = null
        phase = VideoPhase.Uploading(0, video.attachment.size)
        val outcome = library.publishVideo(signer, text, video) { sent, total -> phase = VideoPhase.Uploading(sent, total) }
        return when (outcome) {
            UploadOutcome.Done -> {
                remove()
                true
            }
            is UploadOutcome.Paused -> {
                phase = VideoPhase.Paused(outcome.sent, outcome.total)
                if (outcome.sent == 0L) problem = VideoProblem.NO_SERVER
                false
            }
            is UploadOutcome.Refused -> {
                phase = VideoPhase.Idle
                refusalCode = outcome.code
                problem = when (outcome.code) {
                    "storage_full" -> VideoProblem.STORAGE_FULL
                    "too_large" -> VideoProblem.TOO_LARGE
                    "too_long" -> VideoProblem.TOO_LONG
                    "unsupported_type" -> VideoProblem.NOT_MP4
                    "no_server", "media_unavailable" -> VideoProblem.NO_SERVER
                    else -> VideoProblem.REFUSED
                }
                false
            }
        }
    }

    private fun fail(reason: VideoProblem) {
        phase = VideoPhase.Idle
        problem = reason
    }

    companion object {
        /** « 0:42 », « 2:05 ». */
        fun duration(seconds: Long?): String = seconds?.let { "${it / 60}:${(it % 60).toString().padStart(2, '0')}" } ?: "–"

        /** Megabytes, rounded up, at least 1. */
        fun megabytes(bytes: Long): String = ((bytes + 999_999) / 1_000_000).coerceAtLeast(1).toString()

        fun percent(sent: Long, total: Long): String = "${if (total <= 0) 0 else (sent * 100 / total)} %"
    }
}

object VideoComposerTags {
    const val ADD = "feed-video-add"
    const val ADD_PHOTO = "feed-photo-add"
    const val ATTACHED = "feed-video-attached"
    const val REMOVE = "feed-video-remove"
    const val PROGRESS = "feed-video-progress"
    const val RESUME = "feed-video-resume"
    const val PROBLEM = "feed-video-problem"
}

/** The state of the video under the composer: attached, sending, paused with « Reprendre », or what went wrong. */
@Composable
fun VideoDraftLines(draft: VideoDraft, onResume: () -> Unit, modifier: Modifier = Modifier) {
    val palette = PpfTheme.palette
    Column(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        when (val phase = draft.phase) {
            VideoPhase.Preparing -> Text(stringResource(Res.string.video_preparing), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            is VideoPhase.Uploading -> {
                Text(
                    stringResource(Res.string.video_uploading, VideoDraft.percent(phase.sent, phase.total)),
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.ink,
                    modifier = Modifier.testTag(VideoComposerTags.PROGRESS),
                )
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { if (phase.total <= 0) 0f else phase.sent.toFloat() / phase.total },
                    color = palette.brand,
                    trackColor = palette.border,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            is VideoPhase.Paused -> {
                if (draft.problem == null) {
                    Text(stringResource(Res.string.video_paused, VideoDraft.percent(phase.sent, phase.total)), style = MaterialTheme.typography.bodySmall, color = palette.ink)
                }
                PpfQuietLink(stringResource(Res.string.video_resume), onClick = onResume, modifier = Modifier.testTag(VideoComposerTags.RESUME))
            }
            VideoPhase.Idle -> Unit
        }
        val video = draft.prepared
        if (video != null && draft.phase !is VideoPhase.Uploading) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag(VideoComposerTags.ATTACHED)) {
                Text(
                    if (video.attachment.isImage) {
                        stringResource(Res.string.photo_attached, VideoDraft.megabytes(video.attachment.size))
                    } else {
                        stringResource(Res.string.video_attached, VideoDraft.duration(video.attachment.durationSeconds), VideoDraft.megabytes(video.attachment.size))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(4.dp))
                PpfIconButton(
                    icon = Lucide.X,
                    contentDescription = stringResource(Res.string.video_remove),
                    onClick = draft::remove,
                    tint = palette.inkMuted,
                    modifier = Modifier.testTag(VideoComposerTags.REMOVE),
                )
            }
        }
        draft.problem?.let { problem ->
            Text(
                text = when (problem) {
                    VideoProblem.TOO_LARGE -> stringResource(Res.string.video_too_large)
                    VideoProblem.TOO_LONG -> stringResource(Res.string.video_too_long)
                    VideoProblem.NOT_MP4 -> stringResource(Res.string.video_not_mp4)
                    VideoProblem.UNREADABLE -> stringResource(Res.string.video_unreadable)
                    VideoProblem.NO_SERVER -> stringResource(Res.string.video_no_server)
                    VideoProblem.STORAGE_FULL -> stringResource(Res.string.video_storage_full)
                    VideoProblem.REFUSED -> stringResource(Res.string.video_refused, draft.refusalCode.orEmpty())
                    VideoProblem.IMAGE_TOO_LARGE -> stringResource(Res.string.photo_too_large)
                    VideoProblem.NOT_IMAGE -> stringResource(Res.string.photo_not_image)
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.accentStrong,
                modifier = Modifier.padding(top = 4.dp).testTag(VideoComposerTags.PROBLEM),
            )
        }
    }
}
