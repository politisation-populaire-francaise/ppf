package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import org.politisationpopulairefrancaise.ui.components.PpfFilterWord
import org.politisationpopulairefrancaise.ui.resources.feed_filter_description
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.Space
import org.politisationpopulairefrancaise.core.social.SocialVideos
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.account.AccountUiState
import org.politisationpopulairefrancaise.core.contact.ContentReports
import org.politisationpopulairefrancaise.ui.components.AuthorDialog
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.LiveBanner
import org.politisationpopulairefrancaise.ui.components.LiveCard
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.media.rememberVideoPicker
import org.politisationpopulairefrancaise.ui.media.rememberImagePicker
import org.politisationpopulairefrancaise.ui.media.platformImageCodec
import org.politisationpopulairefrancaise.ui.resources.photo_add
import org.politisationpopulairefrancaise.ui.resources.photo_description
import org.politisationpopulairefrancaise.ui.crash.rememberTextSharer
import org.politisationpopulairefrancaise.ui.resources.feed_share_title
import org.politisationpopulairefrancaise.ui.resources.feed_share_text
import org.politisationpopulairefrancaise.ui.resources.video_add
import org.politisationpopulairefrancaise.ui.resources.video_description
import org.politisationpopulairefrancaise.ui.resources.video_offline
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.components.avatarLetters
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.content.FeedPost
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.app_name
import org.politisationpopulairefrancaise.ui.resources.content_status_offline
import org.politisationpopulairefrancaise.ui.resources.content_status_synced
import org.politisationpopulairefrancaise.ui.resources.content_status_unreachable
import org.politisationpopulairefrancaise.ui.resources.desc_fil
import org.politisationpopulairefrancaise.ui.resources.feed_badge_you
import org.politisationpopulairefrancaise.ui.resources.feed_compose_hint
import org.politisationpopulairefrancaise.ui.resources.feed_create_account
import org.politisationpopulairefrancaise.ui.resources.feed_empty
import org.politisationpopulairefrancaise.ui.resources.feed_empty_filter
import org.politisationpopulairefrancaise.ui.resources.feed_followed_empty
import org.politisationpopulairefrancaise.ui.resources.feed_followed_no_posts
import org.politisationpopulairefrancaise.ui.resources.feed_followed_private
import org.politisationpopulairefrancaise.ui.resources.feed_need_account
import org.politisationpopulairefrancaise.ui.resources.feed_prototype_notice
import org.politisationpopulairefrancaise.ui.resources.feed_publish
import org.politisationpopulairefrancaise.ui.resources.feed_tab_all
import org.politisationpopulairefrancaise.ui.resources.feed_tab_followed
import org.politisationpopulairefrancaise.ui.resources.feed_tab_mine
import org.politisationpopulairefrancaise.ui.resources.feed_tab_ppf
import org.politisationpopulairefrancaise.ui.resources.feed_tab_revendications
import org.politisationpopulairefrancaise.ui.resources.feed_tab_saved
import org.politisationpopulairefrancaise.ui.resources.saved_empty
import org.politisationpopulairefrancaise.ui.resources.saved_private
import org.politisationpopulairefrancaise.ui.resources.feed_title
import org.politisationpopulairefrancaise.ui.resources.feed_visibility_public
import org.politisationpopulairefrancaise.ui.resources.revendications_intro
import org.politisationpopulairefrancaise.ui.resources.revendications_none
import org.politisationpopulairefrancaise.ui.revendications.RevendicationCard
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfQuietNote
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.resources.ensemble_meta_verified
import org.politisationpopulairefrancaise.ui.resources.ensemble_meta_public
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_live_headline
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_live_detail
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rally_1_headline
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rally_1_detail
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rally_2_headline
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rally_2_detail
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rally_3_headline
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rally_3_detail
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rights_headline
import org.politisationpopulairefrancaise.ui.resources.ensemble_example_rights_detail
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

object FeedTags {
    const val LIST = "feed-list-" // followed by the view id
    const val COMPOSER = "feed-composer"
    const val PUBLISH = "feed-publish"
    const val CREATE_ACCOUNT = "feed-create-account"
    const val LIVE = "feed-live"
    const val TAB = "feed-tab-" // followed by the view id: a choice of the filter menu
    const val FILTER = "feed-filter" // the quiet filter « Tout ⌄ » that opens the views
    const val POST = "post-" // followed by the first 8 characters of the event id
    const val LIKE = "like-" // same suffix
    const val FOLLOW = "follow-" // same suffix: the "Suivre" / "Suivi" button of the card
    const val AUTHOR = "author-" // same suffix: the avatar and name, which open the author box
}

/** The views of the feed, swiped from one to the next. More will come with circles, collectives and the map. */
enum class FeedFilter(val id: String) { ALL("tout"), FOLLOWED("suivis"), PPF("ppf"), REVENDICATIONS("revendications"), MINE("moi"), SAVED("enregistres") }

/** Topic of the publications that feed the live banner. */
const val LIVE_TOPIC = "en-direct"

/**
 * The feed, default screen of the application (M18): short publications of trusted accounts and
 * of the user, newest first, a composer for people who have an account, the live banner when a
 * publication is tagged "en-direct", and a view of the demands wall. The views sit under a row of
 * tabs and are swiped with a finger (decision of the owner, 2026-11-06). Reactions stay on the
 * device and comments are not open yet: their privacy design is being settled.
 *
 * Following (S-120) works without an account: a small button on each card and a box opened by the
 * author's name. The list of followed accounts stays on the device; the "Suivis" view is assembled
 * from it locally.
 */
@Composable
fun FeedScreen(
    library: ContentLibrary,
    session: AccountSession,
    windowClass: WindowClass,
    onNavigate: (Space) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = PpfTheme.palette
    val scope = rememberCoroutineScope()
    var draft by rememberSaveable { mutableStateOf("") }
    val account = session.state as? AccountUiState.Ready
    val myKey = account?.publicKey?.hex
    val now = currentEpochSeconds()
    val compact = windowClass.width == WindowWidthClass.COMPACT

    val filters = if (account != null) FeedFilter.entries else FeedFilter.entries.filter { it != FeedFilter.MINE }
    val pagerState = rememberPagerState(pageCount = { filters.size })
    val live = library.posts.firstOrNull { LIVE_TOPIC in it.topics }
    // The profile page, the comments and the « compte requis » box: shared by every view (S-123).
    val pages = remember { SocialPages() }
    val actions = rememberFeedActions(library, session, compact, pages)
    // The video of the composer (D-280): cleaned on the device when chosen, sent when published.
    val videoDraft = remember { VideoDraft() }
    val videoPicker = rememberVideoPicker { result -> scope.launch { videoDraft.onPicked(result) } }
    val onAddVideo: (() -> Unit)? = if (videoPicker.available && library.canSendVideos) videoPicker::pick else null
    // A photo follows the same path (D-280): encoded again on the device, then sent and published.
    val imageCodec = remember { platformImageCodec() }
    val imagePicker = rememberImagePicker { result -> scope.launch { videoDraft.onPicked(result, imageCodec, image = true) } }
    val onAddPhoto: (() -> Unit)? = if (imagePicker.available && imageCodec != null && library.canSendVideos) imagePicker::pick else null
    val onPublish: () -> Unit = {
        val signer = session.signer
        val text = draft
        if (signer != null) {
            scope.launch {
                val sent = if (videoDraft.prepared != null) videoDraft.publish(library, signer, text) else library.publishNote(signer, text)
                if (sent) draft = ""
            }
        }
    }

    // The views of the feed are one quiet filter (« Tout ⌄ »), not a second row of tabs under those of
    // « Ensemble » (owner, 16 December 2026: the desktop was « trop surchargé »). Swiping still changes the view.
    val filterLine: @Composable (Modifier) -> Unit = { lineModifier ->
        val current = filters[pagerState.currentPage.coerceIn(0, filters.lastIndex)]
        var open by remember { mutableStateOf(false) }
        val description = stringResource(Res.string.feed_filter_description, stringResource(current.label()))
        Box(lineModifier) {
            PpfFilterWord(
                text = stringResource(current.label()),
                onClick = { open = true },
                color = palette.ink,
                description = description,
                modifier = Modifier.testTag(FeedTags.FILTER),
            )
            DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = palette.surface0) {
                filters.forEachIndexed { index, filter ->
                    val selected = filter == current
                    DropdownMenuItem(
                        text = {
                            Text(
                                stringResource(filter.label()),
                                style = if (selected) MaterialTheme.typography.labelLarge else MaterialTheme.typography.bodyMedium,
                                color = if (selected) palette.brand else palette.ink,
                            )
                        },
                        onClick = {
                            open = false
                            scope.launch { pagerState.animateScrollToPage(index) }
                        },
                        leadingIcon = { Icon(Lucide.Check, contentDescription = null, tint = if (selected) palette.brand else Color.Transparent, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.semantics { this.selected = selected }.testTag(FeedTags.TAB + filter.id),
                    )
                }
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalMediaLoader provides library::fetchMedia) {
    BoxWithConstraints(modifier.fillMaxSize().background(palette.surface0)) {
        val withAside = maxWidth >= 980.dp
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.Center) {
            Column(Modifier.widthIn(max = 600.dp).fillMaxWidth().fillMaxHeight()) {
                // The tab « Fil » of the shell names the page: no title repeated, only the filter.
                filterLine(Modifier.padding(start = if (compact) 4.dp else 12.dp, top = if (compact) 0.dp else 8.dp))
                HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize(), key = { filters[it].id }) { page ->
                    FeedPage(
                        filter = filters[page],
                        library = library,
                        myKey = myKey,
                        live = live?.takeIf { !withAside },
                        draft = draft,
                        onDraftChange = { draft = it },
                        onPublish = onPublish,
                        videoDraft = videoDraft,
                        onAddVideo = onAddVideo,
                        onAddPhoto = onAddPhoto,
                        showInvitation = account == null && !withAside,
                        onNavigate = onNavigate,
                        actions = actions,
                    )
                }
            }
            if (withAside) {
                Spacer(Modifier.width(24.dp))
                Column(
                    modifier = Modifier.width(300.dp).fillMaxHeight().verticalScroll(rememberScrollState()).padding(end = 24.dp, top = 24.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (live != null) LiveCard(live.text, onClick = { onNavigate(Space.EN_DIRECT) }, Modifier.testTag(FeedTags.LIVE))
                    if (account == null) {
                        Invitation(onCreate = { onNavigate(Space.MON_ESPACE) })
                    } else {
                        Text(stringResource(Res.string.desc_fil), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                    }
                }
            }
        }
    }

    }

    androidx.compose.runtime.CompositionLocalProvider(LocalMediaLoader provides library::fetchMedia) {
        SocialPagesHost(pages, actions, session, windowClass, onCreateAccount = { onNavigate(Space.MON_ESPACE) })
    }
}

private fun FeedFilter.label() = when (this) {
    FeedFilter.ALL -> Res.string.feed_tab_all
    FeedFilter.FOLLOWED -> Res.string.feed_tab_followed
    FeedFilter.PPF -> Res.string.feed_tab_ppf
    FeedFilter.REVENDICATIONS -> Res.string.feed_tab_revendications
    FeedFilter.MINE -> Res.string.feed_tab_mine
    FeedFilter.SAVED -> Res.string.feed_tab_saved
}

/** One view of the feed: a scrolling list with the banner, the composer and the publications it shows. */
@Composable
private fun FeedPage(
    filter: FeedFilter,
    library: ContentLibrary,
    myKey: String?,
    live: FeedPost?,
    draft: String,
    onDraftChange: (String) -> Unit,
    onPublish: () -> Unit,
    videoDraft: VideoDraft,
    onAddVideo: (() -> Unit)?,
    onAddPhoto: (() -> Unit)?,
    showInvitation: Boolean,
    onNavigate: (Space) -> Unit,
    actions: FeedActions,
) {
    val palette = PpfTheme.palette
    val posts = when (filter) {
        FeedFilter.ALL -> library.posts
        FeedFilter.FOLLOWED -> library.followedPosts
        FeedFilter.PPF -> library.posts.filter { it.editorial && it.repostedBy == null }
        // The user's own publications and relays.
        FeedFilter.MINE -> library.posts.filter { it.shownBy == myKey }
        FeedFilter.SAVED -> library.savedPosts
        FeedFilter.REVENDICATIONS -> emptyList()
    }
    // Text sits 16 dp from the edges; the media of a publication goes edge to edge.
    val inset = Modifier.padding(horizontal = 16.dp)
    if (filter == FeedFilter.REVENDICATIONS) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(FeedTags.LIST + filter.id),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(stringResource(Res.string.revendications_intro), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted) }
            if (library.revendications.isEmpty() && library.status != LibraryStatus.Loading) {
                item { Text(stringResource(Res.string.revendications_none), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted) }
            }
            items(library.revendications, key = { it.address.toString() }) { revendication ->
                RevendicationCard(
                    revendication = revendication,
                    onOpen = {
                        library.openRevendication(revendication)
                        onNavigate(Space.REVENDICATIONS)
                    },
                    movement = library.movementCarriers(revendication),
                    supporters = library.demandSupporters(revendication),
                    debateCount = library.debateCounts[revendication.address.toString()] ?: 0,
                )
            }
        }
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag(FeedTags.LIST + filter.id),
        contentPadding = PaddingValues(bottom = 24.dp),
    ) {
        if (live != null) {
            item { LiveBanner(live.text, onClick = { onNavigate(Space.EN_DIRECT) }, inset.padding(top = 12.dp).testTag(FeedTags.LIVE)) }
        }
        if (myKey != null) {
            item { Composer(myKey, draft, onDraftChange, onPublish, videoDraft, onAddVideo, onAddPhoto) }
        } else if (showInvitation) {
            item { Invitation(onCreate = { onNavigate(Space.MON_ESPACE) }, inset.padding(top = 12.dp)) }
        }
        if (live != null || myKey != null || showInvitation) {
            item { HorizontalDivider(color = palette.border, modifier = Modifier.padding(top = 12.dp)) }
        }
        if (filter == FeedFilter.FOLLOWED) {
            item { PpfQuietNote(stringResource(Res.string.feed_followed_private), inset.padding(top = 12.dp, bottom = 4.dp), icon = Lucide.Lock) }
        }
        if (filter == FeedFilter.SAVED) {
            item { PpfQuietNote(stringResource(Res.string.saved_private), inset.padding(top = 12.dp, bottom = 4.dp), icon = Lucide.Lock) }
        }
        if (posts.isEmpty() && library.status != LibraryStatus.Loading) {
            item {
                Text(
                    text = stringResource(
                        when {
                            filter == FeedFilter.FOLLOWED && library.followed.isEmpty() -> Res.string.feed_followed_empty
                            filter == FeedFilter.FOLLOWED -> Res.string.feed_followed_no_posts
                            filter == FeedFilter.ALL -> Res.string.feed_empty
                            filter == FeedFilter.SAVED -> Res.string.saved_empty
                            else -> Res.string.feed_empty_filter
                        },
                    ),
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.inkMuted,
                    modifier = inset.padding(vertical = 24.dp),
                )
            }
        }
        items(posts, key = { it.key }) { post -> FeedPostRow(post, actions) }
        if (filter == FeedFilter.ALL) {
            // What this prototype does and the state of the synchronisation: a quiet line at the very end.
            item {
                Column(inset.padding(top = 16.dp)) {
                    Text(stringResource(Res.string.feed_prototype_notice), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    statusText(library.status)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                    }
                }
            }
        }
    }
}

/**
 * What the feed needs to act on a publication, wherever it is shown (the feed, a profile page, the saved
 * ones): the library, the account of the device and the actions that need the screen (S-123).
 */
@androidx.compose.runtime.Stable
class FeedActions internal constructor(
    val library: ContentLibrary,
    val myKey: String?,
    val now: Long,
    val compact: Boolean,
    val pages: SocialPages,
    val onLike: (FeedPost) -> Unit,
    val onRelay: (FeedPost) -> Unit,
    val onShare: ((String) -> Unit)?,
)

@Composable
fun rememberFeedActions(library: ContentLibrary, session: AccountSession, compact: Boolean, pages: SocialPages): FeedActions {
    val scope = rememberCoroutineScope()
    val sharer = rememberTextSharer(stringResource(Res.string.feed_share_title))
    val myKey = (session.state as? AccountUiState.Ready)?.publicKey?.hex
    return FeedActions(
        library = library,
        myKey = myKey,
        now = currentEpochSeconds(),
        compact = compact,
        pages = pages,
        onLike = { post ->
            val signer = session.signer
            if (signer == null) library.toggleLike(post.id) else scope.launch { library.toggleLike(signer, post.event) }
        },
        // A relay is public and signed (NIP-18): without an account, a box says so instead.
        onRelay = { post ->
            val signer = session.signer
            if (signer == null) pages.askAccount = true else scope.launch { library.toggleRepost(signer, post.event) }
        },
        onShare = sharer,
    )
}

/** The name shown for an account: PPF for an editorial one, « Vous », its published pseudonym, or the short form of its key. */
@Composable
internal fun accountName(library: ContentLibrary, pubkey: String, myKey: String?): String = when {
    library.isEditorial(pubkey) -> stringResource(Res.string.app_name)
    pubkey == myKey -> stringResource(Res.string.feed_badge_you)
    else -> library.profiles[pubkey]?.name?.takeIf { it.isNotBlank() } ?: shortNpub(pubkey)
}

/** One publication of a list, with every action of the feed, and the hairline under it. */
@Composable
fun FeedPostRow(post: FeedPost, actions: FeedActions) {
    val library = actions.library
    val myKey = actions.myKey
    val mine = myKey == post.event.pubkey
    val suffix = post.key.take(8)
    val view = post.toView(accountName(library, post.event.pubkey, myKey), actions.now, post.video?.let { library.videoUrl(it.sha256) })
    val shareText = stringResource(Res.string.feed_share_text, post.text, view.authorName)
    val relayedBy = post.repostedBy?.let { by -> if (by == myKey) stringResource(Res.string.feed_badge_you).lowercase() else accountName(library, by, myKey) }
    Column(Modifier.testTag(FeedTags.POST + suffix)) {
        PostItem(
            post = view,
            liked = post.id in library.liked,
            onLike = { actions.onLike(post) },
            likeCount = library.likeCount(post.id),
            commentCount = library.comments[post.id]?.size ?: 0,
            onComment = { actions.pages.commented = post },
            onShare = actions.onShare?.let { share -> { share(shareText) } },
            followed = if (mine) null else library.isFollowed(post.event.pubkey),
            onToggleFollow = { library.toggleFollow(post.event.pubkey) },
            onOpenAuthor = { actions.pages.profile = post.event.pubkey },
            // S-38, D-234: someone else's post may be reported to the team; a relay reports the publication it shows.
            reportAddress = if (!mine && !post.editorial) ContentReports.eventAddress(post.event.kind, post.event.id) else null,
            wide = !actions.compact,
            likeTag = FeedTags.LIKE + suffix,
            followTag = FeedTags.FOLLOW + suffix,
            authorTag = FeedTags.AUTHOR + suffix,
            relayedBy = relayedBy,
            relayed = post.id in library.reposted,
            relayCount = library.repostCount(post.id),
            onRelay = { actions.onRelay(post) },
            saved = library.isSaved(post.id),
            onSave = { library.toggleSave(post.id) },
        )
        HorizontalDivider(color = PpfTheme.palette.border)
    }
}

/** What the feed shows of one publication: who, when, the text and, for the bundled examples, their slides. */
@Composable
private fun FeedPost.toView(author: String, now: Long, videoUrl: String? = null): PostView {
    val time = RelativeTime.between(event.createdAt, now).label()
    return PostView(
        image = SocialVideos.firstImage(event)?.let { attachment ->
            PostImage(attachment.sha256, stringResource(Res.string.photo_description, author))
        },
        video = video?.let { attachment ->
            PostVideo(
                url = videoUrl,
                description = stringResource(Res.string.video_description, author),
                details = VideoDraft.duration(attachment.durationSeconds) + " · " + VideoDraft.megabytes(attachment.size) + " Mo",
                offlineLabel = stringResource(Res.string.video_offline),
            )
        },
        key = key.take(8),
        authorName = author,
        authorSeed = event.pubkey,
        authorLetters = if (editorial) "PPF" else avatarLetters(event.pubkey),
        meta = stringResource(if (editorial) Res.string.ensemble_meta_verified else Res.string.ensemble_meta_public, time),
        text = text,
        slides = exampleSlides(this),
        topics = topics,
        organisation = editorial,
        verified = editorial,
        example = example,
        pending = pending,
    )
}

/**
 * The slides of the bundled example publications (D-247). A publication has no media field yet:
 * sending, storing and moderating images is not designed, so nothing here comes from the network or
 * from a user. A call to gather gets a carousel, the live example and the practical sheet one image,
 * the others none (their text is then written larger).
 */
@Composable
internal fun exampleSlides(post: FeedPost): List<PostSlide> {
    if (!post.example || !post.editorial) return emptyList()
    return when {
        LIVE_TOPIC in post.topics -> listOf(
            PostSlide(stringResource(Res.string.ensemble_example_live_headline), stringResource(Res.string.ensemble_example_live_detail), PpfMeaning.URGENT, strong = true),
        )
        "mobilisation" in post.topics -> listOf(
            PostSlide(stringResource(Res.string.ensemble_example_rally_1_headline), stringResource(Res.string.ensemble_example_rally_1_detail), PpfMeaning.URGENT),
            PostSlide(stringResource(Res.string.ensemble_example_rally_2_headline), stringResource(Res.string.ensemble_example_rally_2_detail), PpfMeaning.SUPPORT),
            PostSlide(stringResource(Res.string.ensemble_example_rally_3_headline), stringResource(Res.string.ensemble_example_rally_3_detail), PpfMeaning.POLITICS, strong = true),
        )
        "droits" in post.topics -> listOf(
            PostSlide(stringResource(Res.string.ensemble_example_rights_headline), stringResource(Res.string.ensemble_example_rights_detail), PpfMeaning.POLITICS),
        )
        else -> emptyList()
    }
}

@Composable
private fun statusText(status: LibraryStatus): String? = when (status) {
    LibraryStatus.Offline -> stringResource(Res.string.content_status_offline)
    is LibraryStatus.Synced -> stringResource(Res.string.content_status_synced, status.pulled)
    LibraryStatus.Unreachable -> stringResource(Res.string.content_status_unreachable)
    LibraryStatus.Loading, LibraryStatus.Unavailable -> null
}

/** The invitation shown instead of the composer when there is no account on the device. */
@Composable
private fun Invitation(onCreate: () -> Unit, modifier: Modifier = Modifier) {
    PpfTintBlock(modifier) {
        Text(stringResource(Res.string.feed_need_account), style = MaterialTheme.typography.bodyMedium, color = PpfTheme.palette.ink)
        Spacer(Modifier.height(12.dp))
        PpfPrimaryButton(onClick = onCreate, text = stringResource(Res.string.feed_create_account), modifier = Modifier.testTag(FeedTags.CREATE_ACCOUNT))
    }
}

/** Writing a publication: the avatar, the field and « Publier », the one filled button of the screen. No card. */
@Composable
private fun Composer(
    myKey: String,
    draft: String,
    onDraftChange: (String) -> Unit,
    onPublish: () -> Unit,
    videoDraft: VideoDraft,
    onAddVideo: (() -> Unit)?,
    onAddPhoto: (() -> Unit)?,
) {
    val palette = PpfTheme.palette
    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Avatar(seed = myKey, letters = avatarLetters(myKey), modifier = Modifier.padding(top = 2.dp), size = 38.dp)
            Spacer(Modifier.width(10.dp))
            PpfTextField(
                value = draft,
                onValueChange = onDraftChange,
                placeholder = stringResource(Res.string.feed_compose_hint),
                modifier = Modifier.weight(1f).testTag(FeedTags.COMPOSER),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Lucide.Globe, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(Res.string.feed_visibility_public), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.weight(1f))
            if (onAddPhoto != null && videoDraft.prepared == null) {
                PpfIconButton(
                    icon = Lucide.Camera,
                    contentDescription = stringResource(Res.string.photo_add),
                    onClick = onAddPhoto,
                    enabled = !videoDraft.busy,
                    tint = palette.brand,
                    modifier = Modifier.testTag(VideoComposerTags.ADD_PHOTO),
                )
            }
            if (onAddVideo != null && videoDraft.prepared == null) {
                PpfIconButton(
                    icon = Lucide.Video,
                    contentDescription = stringResource(Res.string.video_add),
                    onClick = onAddVideo,
                    enabled = !videoDraft.busy,
                    tint = palette.brand,
                    modifier = Modifier.testTag(VideoComposerTags.ADD),
                )
                Spacer(Modifier.width(4.dp))
            }
            PpfPrimaryButton(
                onClick = onPublish,
                text = stringResource(Res.string.feed_publish),
                enabled = (draft.isNotBlank() || videoDraft.prepared != null) && !videoDraft.busy,
                small = true,
                modifier = Modifier.testTag(FeedTags.PUBLISH),
            )
        }
        VideoDraftLines(videoDraft, onResume = onPublish, modifier = Modifier.padding(start = 48.dp, top = 4.dp))
    }
}
