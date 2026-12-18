package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.contact.ContentReports
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.social.FeedInteractions
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.components.ReportContentButton
import org.politisationpopulairefrancaise.ui.components.avatarLetters
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.comments_close
import org.politisationpopulairefrancaise.ui.resources.comments_empty
import org.politisationpopulairefrancaise.ui.resources.comments_hint
import org.politisationpopulairefrancaise.ui.resources.comments_need_account
import org.politisationpopulairefrancaise.ui.resources.comments_public
import org.politisationpopulairefrancaise.ui.resources.comments_send
import org.politisationpopulairefrancaise.ui.resources.comments_title
import org.politisationpopulairefrancaise.ui.resources.feed_badge_you
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

object CommentsTags {
    const val LIST = "comments-list"
    const val FIELD = "comments-field"
    const val SEND = "comments-send"
    const val COMMENT = "comment-" // followed by the first 8 characters of its id
}

/**
 * The comments of a publication (S-39: simple comments in the feed; public, signed and moderated,
 * D-132): oldest first, each with its author and a « Signaler » for the others' (S-38), and a field
 * for those who have an account.
 */
@Composable
fun CommentsDialog(
    post: SignedEvent,
    library: ContentLibrary,
    signer: EventSigner?,
    myKey: String?,
    onDismiss: () -> Unit,
) {
    val palette = PpfTheme.palette
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable(post.id) { mutableStateOf("") }
    val comments = library.comments[post.id].orEmpty()
    val now = currentEpochSeconds()
    val you = stringResource(Res.string.feed_badge_you)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.surface2,
        titleContentColor = palette.ink,
        textContentColor = palette.ink,
        shape = MaterialTheme.shapes.medium,
        title = { Text(stringResource(Res.string.comments_title), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column {
                if (comments.isEmpty()) {
                    Text(stringResource(Res.string.comments_empty), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                }
                LazyColumn(Modifier.heightIn(max = 360.dp).testTag(CommentsTags.LIST)) {
                    items(comments, key = { it.id }) { comment ->
                        val mine = comment.pubkey == myKey
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag(CommentsTags.COMMENT + comment.id.take(8)), verticalAlignment = Alignment.Top) {
                            Avatar(seed = comment.pubkey, letters = avatarLetters(comment.pubkey), size = 28.dp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    (if (mine) you else shortNpub(comment.pubkey)) + " · " + RelativeTime.between(comment.createdAt, now).label(),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.inkMuted,
                                )
                                Text(comment.content, style = MaterialTheme.typography.bodyMedium, color = palette.ink)
                                if (!mine) ReportContentButton(ContentReports.eventAddress(comment.kind, comment.id))
                            }
                        }
                    }
                }
                Spacer(Modifier.width(1.dp))
                if (signer != null) {
                    PpfTextField(
                        value = draft,
                        onValueChange = { if (it.length <= FeedInteractions.MAX_COMMENT_LENGTH) draft = it },
                        placeholder = stringResource(Res.string.comments_hint),
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag(CommentsTags.FIELD),
                    )
                    Text(stringResource(Res.string.comments_public), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 4.dp))
                } else {
                    Text(stringResource(Res.string.comments_need_account), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.padding(top = 8.dp))
                }
            }
        },
        confirmButton = {
            if (signer != null) {
                PpfPrimaryButton(
                    onClick = {
                        val text = draft
                        scope.launch { if (library.comment(signer, post, text)) draft = "" }
                    },
                    text = stringResource(Res.string.comments_send),
                    enabled = draft.isNotBlank(),
                    small = true,
                    modifier = Modifier.testTag(CommentsTags.SEND),
                )
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.comments_close), color = palette.brand) } },
    )
}
