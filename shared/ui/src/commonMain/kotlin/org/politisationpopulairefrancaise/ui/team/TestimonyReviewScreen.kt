package org.politisationpopulairefrancaise.ui.team

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.team.TeamTestimonyRemote
import org.politisationpopulairefrancaise.ui.agir.security.HideContentFromSystem
import org.politisationpopulairefrancaise.ui.components.PpfCard
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.media.platformImageCodec
import org.politisationpopulairefrancaise.ui.media.toImageBitmap
import org.politisationpopulairefrancaise.ui.media.BlurEditor
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** The review API of the moderators' application (M5); null without server, in tests and previews. */
val LocalTeamTestimonyRemote = staticCompositionLocalOf<TeamTestimonyRemote?> { null }

object TestimonyReviewTags {
    const val OPEN = "review-open"
    const val SCREEN = "review-screen"
    const val CLOSE = "review-close"
    const val KEY = "review-key"
    const val UNLOCK = "review-unlock"
    const val KEY_PROBLEM = "review-key-problem"
    const val LOCK = "review-lock"
    const val STATUS = "review-status"
    const val REFRESH = "review-refresh"
    const val ITEM = "review-item-"
    const val TEXT = "review-text"
    const val TITLE = "review-title"
    const val KEEP_PHOTOS = "review-keep-photos"
    const val BLUR = "review-blur"
    const val PUBLISH = "review-publish"
    const val REASON = "review-reason"
    const val REJECT = "review-reject"
    const val MESSAGE = "review-message"
    const val BACK = "review-back"
}

/** « Relire les témoignages », under « Équipe PPF » once the access is on: opens the review over the whole window. */
@Composable
fun TestimonyReviewEntry(account: EventSigner?) {
    val remote = LocalTeamTestimonyRemote.current ?: return
    if (account == null) return
    var open by remember { mutableStateOf(false) }
    PpfSecondaryButton(
        onClick = { open = true },
        text = stringResource(Res.string.team_review_open),
        icon = Lucide.ShieldCheck,
        modifier = Modifier.fillMaxWidth().testTag(TestimonyReviewTags.OPEN),
    )
    if (open) {
        val state = remember(remote) { TestimonyReviewState(remote) }
        Dialog(onDismissRequest = { state.lock(); open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize(), color = PpfTheme.palette.surface0) {
                TestimonyReviewScreen(state, account, onClose = { state.lock(); open = false })
            }
        }
    }
}

/**
 * The review screen: the key first (kept in memory for this screen only), then the list, then one testimony read on
 * the device, its public version prepared (title, text without anything that identifies someone, photo kept or not),
 * published or refused with a reason. Screenshots of the window are refused while it is open, where the system allows it.
 */
@Composable
fun TestimonyReviewScreen(state: TestimonyReviewState, account: EventSigner, onClose: () -> Unit, modifier: Modifier = Modifier) {
    HideContentFromSystem(true)
    DisposableEffect(state) { onDispose { state.lock() } }
    val palette = PpfTheme.palette
    val scope = rememberCoroutineScope()
    Box(modifier.fillMaxSize().testTag(TestimonyReviewTags.SCREEN), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 840.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PpfIconButton(Lucide.X, stringResource(Res.string.team_review_close), onClose, Modifier.testTag(TestimonyReviewTags.CLOSE), tint = palette.ink)
                Text(
                    stringResource(Res.string.team_review_title),
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
            }
            when {
                !state.unlocked -> KeyStep(state, onUnlocked = { scope.launch { state.load(account) } })
                state.selected != null -> ItemStep(state, account)
                else -> ListStep(state, account)
            }
        }
    }
}

@Composable
private fun KeyStep(state: TestimonyReviewState, onUnlocked: () -> Unit) {
    val palette = PpfTheme.palette
    var typed by remember { mutableStateOf("") }
    Text(stringResource(Res.string.team_review_key_intro), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
    if (state.isExampleKey) {
        PpfCard(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.team_review_example_key), style = MaterialTheme.typography.bodyMedium, color = palette.accentInk)
        }
    }
    PpfTextField(
        value = typed,
        onValueChange = { typed = it.take(400) },
        placeholder = stringResource(Res.string.team_review_key_placeholder),
        modifier = Modifier.fillMaxWidth().testTag(TestimonyReviewTags.KEY),
        minLines = 2,
        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
    )
    PpfPrimaryButton(
        onClick = {
            if (state.unlock(typed)) {
                typed = ""
                onUnlocked()
            }
        },
        text = stringResource(Res.string.team_review_unlock),
        icon = Lucide.ShieldCheck,
        modifier = Modifier.fillMaxWidth().testTag(TestimonyReviewTags.UNLOCK),
    )
    state.keyProblem?.let { problem ->
        val text = when (problem) {
            KeyProblem.UNREADABLE -> Res.string.team_review_key_unreadable
            KeyProblem.NOT_MODERATION -> Res.string.team_review_key_wrong
        }
        Text(stringResource(text), color = palette.accentInk, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.testTag(TestimonyReviewTags.KEY_PROBLEM))
    }
    Text(stringResource(Res.string.team_review_key_privacy), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
}

@Composable
private fun ListStep(state: TestimonyReviewState, account: EventSigner) {
    val palette = PpfTheme.palette
    val scope = rememberCoroutineScope()
    state.message?.let { Message(it) }
    val status: StringResource? = when (state.status) {
        ReviewStatus.LOADING -> Res.string.team_review_loading
        ReviewStatus.NO_SESSION -> Res.string.team_review_no_session
        ReviewStatus.UNREACHABLE -> Res.string.team_review_unreachable
        ReviewStatus.READY -> if (state.items.isEmpty()) Res.string.team_review_empty else null
        ReviewStatus.IDLE -> null
    }
    status?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted, modifier = Modifier.testTag(TestimonyReviewTags.STATUS)) }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        PpfSecondaryButton(onClick = { scope.launch { state.load(account) } }, text = stringResource(Res.string.team_review_refresh), icon = Lucide.RefreshCw, modifier = Modifier.testTag(TestimonyReviewTags.REFRESH))
        PpfTextButton(onClick = state::lock, text = stringResource(Res.string.team_review_lock), modifier = Modifier.testTag(TestimonyReviewTags.LOCK), color = palette.inkMuted)
    }
    if (state.items.isNotEmpty()) {
        Text(stringResource(Res.string.team_review_count, state.items.size), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    }
    for (item in state.items) {
        PpfCard(Modifier.fillMaxWidth().testTag(TestimonyReviewTags.ITEM + item.id), onClick = { scope.launch { state.open(account, item) } }) {
            val opened = item.opened
            if (opened == null) {
                Text(stringResource(Res.string.team_review_unopenable), style = MaterialTheme.typography.bodyMedium, color = palette.accentInk)
            } else {
                Text(opened.text.take(160), style = MaterialTheme.typography.bodyLarge, maxLines = 3)
                Spacer(Modifier.height(4.dp))
                val facts = listOfNotNull(opened.factDate, opened.factTime, opened.place).joinToString(" · ")
                if (facts.isNotEmpty()) Text(facts, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                val extras = listOfNotNull(
                    stringResource(Res.string.team_review_photos, opened.media.size).takeIf { opened.media.isNotEmpty() },
                    stringResource(Res.string.team_review_answers_call).takeIf { opened.callAddress != null },
                    stringResource(Res.string.team_review_original_given).takeIf { item.pending.originalGiven },
                ).joinToString(" · ")
                if (extras.isNotEmpty()) Text(extras, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        }
    }
}

@Composable
private fun ItemStep(state: TestimonyReviewState, account: EventSigner) {
    val palette = PpfTheme.palette
    val scope = rememberCoroutineScope()
    val item = state.selected ?: return
    PpfTextButton(onClick = state::close, text = stringResource(Res.string.team_review_back), modifier = Modifier.testTag(TestimonyReviewTags.BACK))
    val opened = item.opened
    if (opened == null) {
        Text(stringResource(Res.string.team_review_unopenable), style = MaterialTheme.typography.bodyMedium, color = palette.accentInk)
    } else {
        PpfCard(Modifier.fillMaxWidth()) {
            Text(stringResource(Res.string.team_review_witness_text), style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.height(4.dp))
            Text(opened.text, style = MaterialTheme.typography.bodyLarge)
            val facts = listOfNotNull(opened.factDate, opened.factTime, opened.place).joinToString(" · ")
            if (facts.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(facts, style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
            if (opened.callAddress != null) Text(stringResource(Res.string.team_review_answers_call), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        }
        val photos = state.photos
        when {
            photos == null && opened.media.isNotEmpty() -> Text(stringResource(Res.string.team_review_photos_loading), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            photos != null && photos.isNotEmpty() -> {
                val codec = remember { platformImageCodec() }
                for ((index, bytes) in photos.withIndex()) {
                    val preview = state.previews.getOrNull(index)
                    val previewBitmap = remember(preview) { preview?.let { runCatching { it.toImageBitmap() }.getOrNull() } }
                    if (preview != null && previewBitmap != null) {
                        // The witness's own tool: zones drawn here are blurred in the pixels of the published copy only.
                        BlurEditor(
                            preview = previewBitmap,
                            aspectRatio = preview.width.toFloat() / preview.height,
                            zones = state.zonesOf(index),
                            onTap = { x, y -> state.addZoneAt(index, x, y) },
                            onAddInCentre = { state.addZoneAt(index, 0.5f, 0.5f) },
                            onMove = { dx, dy -> state.moveLastZone(index, dx, dy) },
                            onResize = { scale -> state.resizeLastZone(index, scale) },
                            onRemoveLast = { state.removeLastZone(index) },
                            step = TestimonyReviewState.MOVE_STEP,
                            modifier = Modifier.testTag("${TestimonyReviewTags.BLUR}-$index"),
                        )
                        Text(stringResource(Res.string.team_review_blur_note), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    } else {
                        val bitmap = remember(bytes) { codec?.decode(bytes, 1200)?.toImageBitmap() }
                        if (bitmap != null) {
                            Image(bitmap, contentDescription = stringResource(Res.string.team_review_photo_description), modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp))
                        }
                        Text(stringResource(Res.string.team_review_blur_unavailable), style = MaterialTheme.typography.bodySmall, color = palette.accentInk)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(state.keepPhotos, role = Role.Checkbox) { state.keepPhotos = it }
                        .testTag(TestimonyReviewTags.KEEP_PHOTOS),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = state.keepPhotos, onCheckedChange = null)
                    Text(stringResource(Res.string.team_review_keep_photos), style = MaterialTheme.typography.bodyMedium)
                }
                Text(stringResource(Res.string.team_review_photo_check), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
            }
        }
        Text(stringResource(Res.string.team_review_public_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(stringResource(Res.string.team_review_public_help), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        PpfTextField(state.title, { state.title = it.take(140) }, stringResource(Res.string.team_review_field_title), Modifier.fillMaxWidth().testTag(TestimonyReviewTags.TITLE), singleLine = true)
        PpfTextField(state.text, { state.text = it.take(8000) }, stringResource(Res.string.team_review_field_text), Modifier.fillMaxWidth().testTag(TestimonyReviewTags.TEXT), minLines = 6)
        PpfPrimaryButton(
            onClick = { scope.launch { state.publish(account) } },
            text = stringResource(Res.string.team_review_publish),
            enabled = !state.busy,
            modifier = Modifier.fillMaxWidth().testTag(TestimonyReviewTags.PUBLISH),
        )
    }
    Text(stringResource(Res.string.team_review_reject_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
    PpfTextField(state.reason, { state.reason = it.take(1000) }, stringResource(Res.string.team_review_field_reason), Modifier.fillMaxWidth().testTag(TestimonyReviewTags.REASON), minLines = 2)
    PpfSecondaryButton(
        onClick = { scope.launch { state.reject(account) } },
        text = stringResource(Res.string.team_review_reject),
        enabled = !state.busy,
        modifier = Modifier.fillMaxWidth().testTag(TestimonyReviewTags.REJECT),
    )
    state.message?.let { Message(it) }
}

@Composable
private fun Message(message: DecisionMessage) {
    val palette = PpfTheme.palette
    val (text, good) = when (message) {
        DecisionMessage.PUBLISHED -> Res.string.team_review_published to true
        DecisionMessage.REJECTED -> Res.string.team_review_rejected to true
        DecisionMessage.NO_SESSION -> Res.string.team_review_no_session to false
        DecisionMessage.UNREACHABLE -> Res.string.team_review_unreachable to false
        DecisionMessage.REFUSED -> Res.string.team_review_refused to false
        DecisionMessage.ALREADY_DECIDED -> Res.string.team_review_already_decided to false
        DecisionMessage.TITLE_NEEDED -> Res.string.team_review_title_needed to false
        DecisionMessage.TEXT_NEEDED -> Res.string.team_review_text_needed to false
        DecisionMessage.REASON_NEEDED -> Res.string.team_review_reason_needed to false
        DecisionMessage.BLUR_FAILED -> Res.string.team_review_blur_failed to false
    }
    Text(
        stringResource(text),
        style = MaterialTheme.typography.bodyMedium,
        color = if (good) palette.success else palette.accentInk,
        modifier = Modifier.testTag(TestimonyReviewTags.MESSAGE),
    )
}
