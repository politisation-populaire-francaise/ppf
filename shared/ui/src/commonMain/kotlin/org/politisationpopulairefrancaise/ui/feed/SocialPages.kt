package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.contact.ContentReports
import org.politisationpopulairefrancaise.core.identity.PublicKey
import org.politisationpopulairefrancaise.core.signing.EventKinds
import org.politisationpopulairefrancaise.core.social.SocialProfile
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.components.AuthorDialogTags
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfQuietNote
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.components.ReportContentButton
import org.politisationpopulairefrancaise.ui.components.avatarLetters
import org.politisationpopulairefrancaise.ui.content.FeedPost
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.feed_create_account
import org.politisationpopulairefrancaise.ui.resources.feed_follow
import org.politisationpopulairefrancaise.ui.resources.feed_following
import org.politisationpopulairefrancaise.ui.resources.feed_not_followed
import org.politisationpopulairefrancaise.ui.resources.feed_unfollow
import org.politisationpopulairefrancaise.ui.resources.feed_verified
import org.politisationpopulairefrancaise.ui.resources.profile_about_label
import org.politisationpopulairefrancaise.ui.resources.profile_close
import org.politisationpopulairefrancaise.ui.resources.profile_default_note
import org.politisationpopulairefrancaise.ui.resources.profile_edit
import org.politisationpopulairefrancaise.ui.resources.profile_key_label
import org.politisationpopulairefrancaise.ui.resources.profile_loading
import org.politisationpopulairefrancaise.ui.resources.profile_name_label
import org.politisationpopulairefrancaise.ui.resources.profile_never_visible
import org.politisationpopulairefrancaise.ui.resources.profile_never_visible_mine
import org.politisationpopulairefrancaise.ui.resources.profile_no_posts
import org.politisationpopulairefrancaise.ui.resources.profile_posts
import org.politisationpopulairefrancaise.ui.resources.profile_publish
import org.politisationpopulairefrancaise.ui.resources.profile_remove
import org.politisationpopulairefrancaise.ui.resources.profile_removed
import org.politisationpopulairefrancaise.ui.resources.profile_sent
import org.politisationpopulairefrancaise.ui.resources.profile_too_long
import org.politisationpopulairefrancaise.ui.resources.profile_warning_confirm
import org.politisationpopulairefrancaise.ui.resources.profile_warning_text
import org.politisationpopulairefrancaise.ui.resources.profile_warning_title
import org.politisationpopulairefrancaise.ui.resources.relay_need_account
import org.politisationpopulairefrancaise.ui.resources.relay_need_account_title
import org.politisationpopulairefrancaise.ui.resources.saved_empty
import org.politisationpopulairefrancaise.ui.resources.saved_private
import org.politisationpopulairefrancaise.ui.resources.saved_title
import org.politisationpopulairefrancaise.ui.resources.social_cancel
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

object ProfileTags {
    const val SCREEN = "profile-screen"
    const val ABOUT = "profile-about"
    const val NAME_FIELD = "profile-name-field"
    const val ABOUT_FIELD = "profile-about-field"
    const val PUBLISH = "profile-publish"
    const val REMOVE = "profile-remove"
    const val MESSAGE = "profile-message"
    const val WARNING_CONFIRM = "profile-warning-confirm"
    const val WARNING_CANCEL = "profile-warning-cancel"
    const val POSTS = "profile-posts"
}

object SavedTags {
    const val SCREEN = "saved-screen"
    const val CLOSE = "saved-close"
}

object RelayTags {
    const val NEED_ACCOUNT = "relay-need-account"
    const val CREATE = "relay-need-account-create"
    const val CANCEL = "relay-need-account-cancel"
}

/**
 * The pages a publication opens (S-123): the profile of an account, the comments, the saved ones, and the
 * box that explains why relaying needs an account. One holder per screen that shows publications.
 */
@Stable
class SocialPages {
    /** The account whose page is open (public key), or null. */
    var profile: String? by mutableStateOf(null)
    var savedOpen: Boolean by mutableStateOf(false)
    var commented: FeedPost? by mutableStateOf(null)
    var askAccount: Boolean by mutableStateOf(false)
}

/** Shows the page that is open in [pages], above the screen. */
@Composable
fun SocialPagesHost(
    pages: SocialPages,
    actions: FeedActions,
    session: AccountSession,
    windowClass: WindowClass,
    onCreateAccount: () -> Unit,
) {
    val library = actions.library
    if (pages.savedOpen) {
        FullPage(onDismiss = { pages.savedOpen = false }, title = stringResource(Res.string.saved_title), closeTag = SavedTags.CLOSE, tag = SavedTags.SCREEN) {
            item { PpfQuietNote(stringResource(Res.string.saved_private), Modifier.padding(horizontal = 16.dp, vertical = 8.dp), icon = Lucide.Lock) }
            if (library.savedPosts.isEmpty()) {
                item { Text(stringResource(Res.string.saved_empty), style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.inkMuted, modifier = Modifier.padding(16.dp)) }
            }
            items(library.savedPosts, key = { it.key }) { post -> FeedPostRow(post, actions) }
        }
    }
    pages.profile?.let { pubkey -> ProfilePage(pubkey, actions, session, onDismiss = { pages.profile = null }) }
    pages.commented?.let { post ->
        CommentsDialog(post.event, library, session.signer, actions.myKey, onDismiss = { pages.commented = null })
    }
    if (pages.askAccount) {
        val palette = PpfTheme.palette
        AlertDialog(
            onDismissRequest = { pages.askAccount = false },
            containerColor = palette.surface2,
            titleContentColor = palette.ink,
            textContentColor = palette.inkMuted,
            title = { Text(stringResource(Res.string.relay_need_account_title)) },
            text = { Text(stringResource(Res.string.relay_need_account), modifier = Modifier.testTag(RelayTags.NEED_ACCOUNT)) },
            confirmButton = {
                TextButton(onClick = { pages.askAccount = false; onCreateAccount() }, modifier = Modifier.testTag(RelayTags.CREATE)) {
                    Text(stringResource(Res.string.feed_create_account), color = palette.brand)
                }
            },
            dismissButton = {
                TextButton(onClick = { pages.askAccount = false }, modifier = Modifier.testTag(RelayTags.CANCEL)) { Text(stringResource(Res.string.social_cancel), color = palette.inkMuted) }
            },
        )
    }
}

/** A page above the screen: a close button, a title and a list, at reading width. */
@Composable
private fun FullPage(
    onDismiss: () -> Unit,
    title: String,
    closeTag: String,
    tag: String,
    titleTag: String? = null,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit,
) {
    val palette = PpfTheme.palette
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(palette.surface0).testTag(tag), horizontalAlignment = Alignment.CenterHorizontally) {
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().fillMaxSize()) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    PpfIconButton(Lucide.X, stringResource(Res.string.profile_close), onClick = onDismiss, tint = palette.ink, modifier = Modifier.testTag(closeTag))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = palette.ink,
                        maxLines = 1,
                        modifier = Modifier.weight(1f).semantics { heading() }.then(if (titleTag != null) Modifier.testTag(titleTag) else Modifier),
                    )
                }
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp), content = content)
            }
        }
    }
}

/**
 * The page of an account (S-13, S-123): its avatar, its published pseudonym and presentation, its key,
 * « Suivre » and « Signaler », then its publications and relays. Never its followed accounts nor its saved
 * publications: they stay on its devices. One's own page edits the profile; publishing it is a loosening of
 * one's own privacy, so a warning with « Publier » and « Annuler » comes first (principle 10).
 */
@Composable
private fun ProfilePage(pubkey: String, actions: FeedActions, session: AccountSession, onDismiss: () -> Unit) {
    val palette = PpfTheme.palette
    val library = actions.library
    val mine = pubkey == actions.myKey
    val editorial = library.isEditorial(pubkey)
    val profile = library.profiles[pubkey]
    var posts by remember(pubkey) { mutableStateOf<List<FeedPost>?>(null) }
    // Asked again from the server when the page opens, then from the device whenever the feed changes.
    LaunchedEffect(pubkey) { posts = library.accountPosts(pubkey) }
    LaunchedEffect(pubkey, library.posts, library.reposters) { if (posts != null) posts = library.accountPosts(pubkey, refresh = false) }
    val npub = remember(pubkey) { runCatching { PublicKey.fromHex(pubkey).npub }.getOrDefault(pubkey) }
    FullPage(
        onDismiss = onDismiss,
        title = accountName(library, pubkey, actions.myKey).let { if (mine && profile != null && profile.name.isNotBlank()) profile.name else it },
        closeTag = AuthorDialogTags.CLOSE,
        tag = ProfileTags.SCREEN,
        titleTag = AuthorDialogTags.TITLE,
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (editorial) {
                        Avatar(seed = pubkey, letters = "PPF", size = 64.dp, rounded = true, color = palette.brand)
                    } else {
                        Avatar(seed = pubkey, letters = avatarLetters(pubkey), size = 64.dp)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        if (editorial) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Lucide.BadgeCheck, contentDescription = null, tint = palette.brand, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(Res.string.feed_verified), style = MaterialTheme.typography.labelLarge, color = palette.brand)
                            }
                        }
                        if (!mine) {
                            val followed = library.isFollowed(pubkey)
                            val state = stringResource(if (followed) Res.string.feed_following else Res.string.feed_not_followed)
                            val label = stringResource(if (followed) Res.string.feed_unfollow else Res.string.feed_follow)
                            if (followed) {
                                PpfSecondaryButton(onClick = { library.toggleFollow(pubkey) }, text = label, small = true, modifier = Modifier.semantics { stateDescription = state }.testTag(AuthorDialogTags.FOLLOW))
                            } else {
                                PpfPrimaryButton(onClick = { library.toggleFollow(pubkey) }, text = label, small = true, modifier = Modifier.semantics { stateDescription = state }.testTag(AuthorDialogTags.FOLLOW))
                            }
                        }
                    }
                }
                if (profile != null && profile.about.isNotBlank()) {
                    Text(profile.about, style = MaterialTheme.typography.bodyLarge, color = palette.ink, modifier = Modifier.testTag(ProfileTags.ABOUT))
                }
                Column {
                    Text(stringResource(Res.string.profile_key_label), style = MaterialTheme.typography.labelLarge, color = palette.ink)
                    SelectionContainer {
                        Text(npub, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = palette.inkMuted, modifier = Modifier.testTag(AuthorDialogTags.KEY))
                    }
                }
                PpfQuietNote(stringResource(if (mine) Res.string.profile_never_visible_mine else Res.string.profile_never_visible), icon = Lucide.Lock)
                if (!mine && !editorial) {
                    // S-38: the account itself is reported through its profile, or through its latest publication without one.
                    val address = library.profileIds[pubkey]?.let { ContentReports.eventAddress(EventKinds.METADATA, it) }
                        ?: posts?.firstOrNull { it.repostedBy == null }?.let { ContentReports.eventAddress(it.event.kind, it.event.id) }
                    if (address != null) ReportContentButton(address)
                }
                if (mine) ProfileEditor(actions, session, profile ?: SocialProfile.EMPTY)
                Text(
                    stringResource(Res.string.profile_posts),
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.ink,
                    modifier = Modifier.padding(top = 8.dp).semantics { heading() }.testTag(ProfileTags.POSTS),
                )
                when {
                    posts == null -> Text(stringResource(Res.string.profile_loading), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    posts.orEmpty().isEmpty() -> Text(stringResource(Res.string.profile_no_posts), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                }
            }
        }
        items(posts.orEmpty(), key = { it.key }) { post -> FeedPostRow(post, actions) }
    }
}

/** One's own pseudonym and presentation: published after a warning (principle 10), taken back at once. */
@Composable
private fun ProfileEditor(actions: FeedActions, session: AccountSession, current: SocialProfile) {
    val palette = PpfTheme.palette
    val scope = rememberCoroutineScope()
    var name by rememberSaveable(current) { mutableStateOf(current.name) }
    var about by rememberSaveable(current) { mutableStateOf(current.about) }
    var warning by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<org.jetbrains.compose.resources.StringResource?>(null) }
    val fits = SocialProfile.fits(name, about)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.profile_edit), style = MaterialTheme.typography.titleMedium, color = palette.ink, modifier = Modifier.semantics { heading() })
        if (current.isEmpty) Text(stringResource(Res.string.profile_default_note), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
        Text(stringResource(Res.string.profile_name_label), style = MaterialTheme.typography.labelLarge, color = palette.ink)
        PpfTextField(value = name, onValueChange = { name = it }, placeholder = stringResource(Res.string.profile_name_label), singleLine = true, modifier = Modifier.fillMaxWidth().testTag(ProfileTags.NAME_FIELD))
        Text(stringResource(Res.string.profile_about_label), style = MaterialTheme.typography.labelLarge, color = palette.ink)
        PpfTextField(value = about, onValueChange = { about = it }, placeholder = stringResource(Res.string.profile_about_label), minLines = 3, modifier = Modifier.fillMaxWidth().testTag(ProfileTags.ABOUT_FIELD))
        if (!fits) Text(stringResource(Res.string.profile_too_long), style = MaterialTheme.typography.bodySmall, color = palette.accent)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            PpfPrimaryButton(
                onClick = { warning = true },
                text = stringResource(Res.string.profile_publish),
                enabled = fits && (name.isNotBlank() || about.isNotBlank()) && (name.trim() != current.name || about.trim() != current.about),
                small = true,
                modifier = Modifier.testTag(ProfileTags.PUBLISH),
            )
            if (!current.isEmpty) {
                // Taking the profile back protects more: no warning.
                PpfSecondaryButton(
                    onClick = {
                        val signer = session.signer ?: return@PpfSecondaryButton
                        scope.launch { if (actions.library.publishProfile(signer, "", "")) message = Res.string.profile_removed }
                    },
                    text = stringResource(Res.string.profile_remove),
                    small = true,
                    modifier = Modifier.testTag(ProfileTags.REMOVE),
                )
            }
        }
        message?.let { Text(stringResource(it), style = MaterialTheme.typography.bodyMedium, color = palette.ink, modifier = Modifier.testTag(ProfileTags.MESSAGE)) }
    }
    if (warning) {
        AlertDialog(
            onDismissRequest = { warning = false },
            containerColor = palette.surface2,
            titleContentColor = palette.ink,
            textContentColor = palette.inkMuted,
            title = { Text(stringResource(Res.string.profile_warning_title)) },
            text = { Text(stringResource(Res.string.profile_warning_text)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        warning = false
                        val signer = session.signer ?: return@TextButton
                        scope.launch { if (actions.library.publishProfile(signer, name, about)) message = Res.string.profile_sent }
                    },
                    modifier = Modifier.testTag(ProfileTags.WARNING_CONFIRM),
                ) { Text(stringResource(Res.string.profile_warning_confirm), color = palette.brand) }
            },
            dismissButton = {
                TextButton(onClick = { warning = false }, modifier = Modifier.testTag(ProfileTags.WARNING_CANCEL)) {
                    Text(stringResource(Res.string.social_cancel), color = palette.inkMuted)
                }
            },
        )
    }
}
