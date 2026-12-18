package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import org.politisationpopulairefrancaise.ui.media.VideoPlayer
import org.politisationpopulairefrancaise.ui.media.VideoPoster
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.PpfIconAction
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfPageDots
import org.politisationpopulairefrancaise.ui.components.PpfQuietLink
import org.politisationpopulairefrancaise.ui.components.ReportContentButton
import org.politisationpopulairefrancaise.ui.components.ink
import org.politisationpopulairefrancaise.ui.components.tint
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.badge_example
import org.politisationpopulairefrancaise.ui.resources.ensemble_caption_less
import org.politisationpopulairefrancaise.ui.resources.ensemble_caption_more
import org.politisationpopulairefrancaise.ui.resources.ensemble_post_more
import org.politisationpopulairefrancaise.ui.resources.ensemble_save
import org.politisationpopulairefrancaise.ui.resources.ensemble_slide_next
import org.politisationpopulairefrancaise.ui.resources.ensemble_slide_position
import org.politisationpopulairefrancaise.ui.resources.ensemble_slide_previous
import org.politisationpopulairefrancaise.ui.resources.ensemble_soon
import org.politisationpopulairefrancaise.ui.resources.feed_author_open
import org.politisationpopulairefrancaise.ui.resources.feed_comment
import org.politisationpopulairefrancaise.ui.resources.feed_follow
import org.politisationpopulairefrancaise.ui.resources.feed_following
import org.politisationpopulairefrancaise.ui.resources.feed_like
import org.politisationpopulairefrancaise.ui.resources.feed_not_followed
import org.politisationpopulairefrancaise.ui.resources.feed_pending
import org.politisationpopulairefrancaise.ui.resources.feed_relay
import org.politisationpopulairefrancaise.ui.resources.feed_relay_undo
import org.politisationpopulairefrancaise.ui.resources.feed_relayed_by
import org.politisationpopulairefrancaise.ui.resources.feed_save_undo
import org.politisationpopulairefrancaise.ui.resources.feed_share
import org.politisationpopulairefrancaise.ui.resources.feed_verified
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * One slide of the media of a publication (D-247). Sending images is not coded: their storage and
 * their moderation are not designed yet. Until then only the bundled examples carry slides, drawn
 * as a tinted ground with a short headline, never fetched from anywhere.
 *
 * [meaning] picks the ground among the three colours of meaning (D-245); null is the neutral
 * ground. [strong] paints the full colour with light text, otherwise the pale tint with ink.
 */
data class PostSlide(
    val headline: String,
    val detail: String? = null,
    val meaning: PpfMeaning? = null,
    val strong: Boolean = false,
)

/** What one publication shows, whatever it comes from (the feed, the page of a collective). */
data class PostView(
    /** The suffix of the test tags: the first characters of the identifier. */
    val key: String,
    val authorName: String,
    val authorSeed: String,
    val authorLetters: String,
    /** « il y a 2 h », « Collectif · hier ». */
    val meta: String,
    val text: String,
    val slides: List<PostSlide> = emptyList(),
    val topics: List<String> = emptyList(),
    /** An organisation or a collective: square avatar with rounded corners. */
    val organisation: Boolean = false,
    val verified: Boolean = false,
    val example: Boolean = false,
    val pending: Boolean = false,
    /** The video of the publication (D-280), shown instead of the slides. */
    val video: PostVideo? = null,
    /** The photo of the publication (D-280), shown instead of the slides. */
    val image: PostImage? = null,
)

/** A photo in a publication, fetched from our server by its SHA-256. */
data class PostImage(val sha256: String, val description: String)

/** A video in a publication: [url] is null when no server answers (the frame says it will come). */
data class PostVideo(val url: String?, val description: String, val details: String, val offlineLabel: String)

object PostTags {
    const val MEDIA = "post-media-" // followed by the key of the publication
    const val VIDEO = "post-video-" // the frame of the video of the publication
    const val COMMENTS = "post-comments-" // the comment button
    const val IMAGE = "post-image-" // the photo of the publication
    const val SHARE = "post-share-" // the share button
    const val RELAY = "post-relay-" // the relay button
    const val SAVE = "post-save-" // the save button
    const val RELAYED_BY = "post-relayed-by-" // « Relayé par … » above a relay
    const val TEXT = "post-text-" // the caption, or the text itself when there is no media
    const val MORE = "post-more-" // « plus » / « moins » under a long caption
    const val MENU = "post-menu-" // the « … » of the author row
    const val NEXT = "post-next-"
    const val PREVIOUS = "post-previous-"
}

/**
 * A publication, image first (D-247): the author row, the media edge to edge (one image, or a
 * carousel with its dots), the actions as plain icons, then the caption on two lines with « plus ».
 * Without media the text itself is written larger; nothing coloured stands in for a picture.
 * No card and no border: the caller separates two publications with a hairline.
 *
 * [followed] is null when following is not offered (one's own publication); [reportAddress] is
 * null when the publication cannot be reported (one's own, an editorial account).
 */
@Composable
fun PostItem(
    post: PostView,
    liked: Boolean,
    onLike: () -> Unit,
    followed: Boolean?,
    onToggleFollow: () -> Unit,
    onOpenAuthor: () -> Unit,
    modifier: Modifier = Modifier,
    reportAddress: String? = null,
    wide: Boolean = false,
    likeTag: String? = null,
    followTag: String? = null,
    authorTag: String? = null,
    /** How many accounts like it (public likes, D-132); null shows no count beyond the user's own. */
    likeCount: Int? = null,
    commentCount: Int = 0,
    /** Opens the comments; null keeps the button closed (« Bientôt »). */
    onComment: (() -> Unit)? = null,
    /** Shares the text through the system; null where the platform has no sharing. */
    onShare: (() -> Unit)? = null,
    /** « Relayé par … » above the publication when it is shown as a relay (NIP-18). */
    relayedBy: String? = null,
    /** Whether the user relays it, and how many accounts do. */
    relayed: Boolean = false,
    relayCount: Int = 0,
    /** Relays it, or takes the relay back; without an account the screen explains why it cannot. */
    onRelay: () -> Unit = { },
    /** Whether it is saved on this device (S-07), and the action that saves it or removes it. */
    saved: Boolean = false,
    onSave: () -> Unit = { },
) {
    val palette = PpfTheme.palette
    val soon = stringResource(Res.string.ensemble_soon)
    var open by rememberSaveable(post.key) { mutableStateOf(false) }
    var overflows by remember(post.key) { mutableStateOf(false) }
    val pagerState = rememberPagerState(pageCount = { post.slides.size })
    val hasMedia = post.slides.isNotEmpty() || post.video != null || post.image != null

    Column(modifier.fillMaxWidth()) {
        if (relayedBy != null) {
            Row(Modifier.padding(start = 28.dp, end = 16.dp, top = 8.dp).testTag(PostTags.RELAYED_BY + post.key), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Repeat2, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.feed_relayed_by, relayedBy), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        // Author row: avatar and name open the author box; « Suivre » is a quiet word, the rest sits behind « … ».
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClickLabel = stringResource(Res.string.feed_author_open), onClick = onOpenAuthor)
                    .then(if (authorTag != null) Modifier.testTag(authorTag) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Avatar(
                    seed = post.authorSeed,
                    letters = post.authorLetters,
                    modifier = Modifier.clearAndSetSemantics { },
                    size = 38.dp,
                    rounded = post.organisation,
                    color = if (post.verified) palette.brand else null,
                )
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorName,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (post.verified) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Lucide.BadgeCheck, contentDescription = stringResource(Res.string.feed_verified), tint = palette.brand, modifier = Modifier.size(16.dp))
                        }
                    }
                    Text(
                        text = if (post.example) post.meta + " · " + stringResource(Res.string.badge_example) else post.meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (followed != null) {
                val state = stringResource(if (followed) Res.string.feed_following else Res.string.feed_not_followed)
                PpfQuietLink(
                    text = stringResource(if (followed) Res.string.feed_following else Res.string.feed_follow),
                    onClick = onToggleFollow,
                    color = if (followed) palette.inkMuted else palette.brand,
                    icon = if (followed) Lucide.Check else null,
                    modifier = Modifier.semantics { stateDescription = state }.then(if (followTag != null) Modifier.testTag(followTag) else Modifier),
                )
            }
            if (reportAddress != null) {
                var menu by remember { mutableStateOf(false) }
                Box {
                    PpfIconButton(
                        icon = Lucide.Ellipsis,
                        contentDescription = stringResource(Res.string.ensemble_post_more),
                        onClick = { menu = true },
                        tint = palette.ink,
                        modifier = Modifier.testTag(PostTags.MENU + post.key),
                    )
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = palette.surface0) {
                        // S-38, D-234: someone else's publication may be reported to the team.
                        ReportContentButton(reportAddress, Modifier.padding(horizontal = 8.dp))
                    }
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
        }

        if (post.image != null && post.video == null) {
            Spacer(Modifier.height(6.dp))
            RemoteImage(
                sha256 = post.image.sha256,
                description = post.image.description,
                modifier = Modifier.fillMaxWidth().padding(horizontal = if (wide) 16.dp else 0.dp).clip(RoundedCornerShape(if (wide) 12.dp else 0.dp)).testTag(PostTags.IMAGE + post.key),
            )
        } else if (post.video != null) {
            Spacer(Modifier.height(6.dp))
            // A video goes edge to edge on a phone, in a 4:5 frame (the format of vertical phone videos, cropped by the player's own fit).
            Box(Modifier.fillMaxWidth().padding(horizontal = if (wide) 16.dp else 0.dp).aspectRatio(4f / 5f).clip(RoundedCornerShape(if (wide) 12.dp else 0.dp)).testTag(PostTags.VIDEO + post.key)) {
                val video = post.video
                if (video.url != null) {
                    VideoPlayer(video.url, video.description, Modifier.fillMaxSize())
                } else {
                    VideoPoster(video.offlineLabel, video.description, onPlay = null, modifier = Modifier.fillMaxSize())
                }
            }
        } else if (hasMedia) {
            Spacer(Modifier.height(6.dp))
            PostMedia(post, pagerState.currentPage, wide) { mediaModifier ->
                if (post.slides.size == 1) {
                    Slide(post.slides.single(), mediaModifier, soft = wide)
                } else {
                    HorizontalPager(state = pagerState, modifier = mediaModifier) { page -> Slide(post.slides[page], Modifier.fillMaxSize(), soft = wide) }
                }
            }
            if (post.slides.size > 1 && wide) {
                // With a mouse or a keyboard nothing swipes: two plain arrows turn the pages.
                val scope = rememberCoroutineScope()
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    PpfIconButton(
                        icon = Lucide.ChevronRight,
                        contentDescription = stringResource(Res.string.ensemble_slide_previous),
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                        enabled = pagerState.currentPage > 0,
                        tint = palette.ink,
                        modifier = Modifier.rotate(180f).testTag(PostTags.PREVIOUS + post.key),
                    )
                    Spacer(Modifier.weight(1f))
                    PpfPageDots(post.slides.size, pagerState.currentPage)
                    Spacer(Modifier.weight(1f))
                    PpfIconButton(
                        icon = Lucide.ChevronRight,
                        contentDescription = stringResource(Res.string.ensemble_slide_next),
                        onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                        enabled = pagerState.currentPage < post.slides.lastIndex,
                        tint = palette.ink,
                        modifier = Modifier.testTag(PostTags.NEXT + post.key),
                    )
                }
            }
        } else {
            // No media: the text itself, larger. No coloured filler.
            Text(
                text = post.text,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Normal,
                color = palette.ink,
                maxLines = if (open) Int.MAX_VALUE else 7,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!open) overflows = it.hasVisualOverflow },
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp).testTag(PostTags.TEXT + post.key),
            )
        }

        // Actions: plain icons, a count only when there is something to count.
        Box(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PpfIconAction(
                    icon = Lucide.Heart,
                    description = stringResource(Res.string.feed_like),
                    onClick = onLike,
                    active = liked,
                    count = (likeCount ?: if (liked) 1 else 0).takeIf { it > 0 }?.toString(),
                    modifier = if (likeTag != null) Modifier.testTag(likeTag) else Modifier,
                )
                if (onComment != null) {
                    PpfIconAction(
                        Lucide.MessageCircle,
                        stringResource(Res.string.feed_comment),
                        onClick = onComment,
                        count = commentCount.takeIf { it > 0 }?.toString(),
                        modifier = Modifier.testTag(PostTags.COMMENTS + post.key),
                    )
                } else {
                    PpfIconAction(Lucide.MessageCircle, stringResource(Res.string.feed_comment), onClick = { }, enabled = false, state = soon)
                }
                PpfIconAction(
                    icon = Lucide.Repeat2,
                    description = stringResource(if (relayed) Res.string.feed_relay_undo else Res.string.feed_relay),
                    onClick = onRelay,
                    active = relayed,
                    count = relayCount.takeIf { it > 0 }?.toString(),
                    modifier = Modifier.testTag(PostTags.RELAY + post.key),
                )
                Spacer(Modifier.weight(1f))
                PpfIconAction(
                    icon = Lucide.Bookmark,
                    description = stringResource(if (saved) Res.string.feed_save_undo else Res.string.ensemble_save),
                    onClick = onSave,
                    active = saved,
                    modifier = Modifier.testTag(PostTags.SAVE + post.key),
                )
                if (onShare != null) {
                    PpfIconAction(Lucide.Share2, stringResource(Res.string.feed_share), onClick = onShare, modifier = Modifier.testTag(PostTags.SHARE + post.key))
                } else {
                    PpfIconAction(Lucide.Share2, stringResource(Res.string.feed_share), onClick = { }, enabled = false, state = soon)
                }
            }
            if (post.slides.size > 1 && !wide) PpfPageDots(post.slides.size, pagerState.currentPage, Modifier.align(Alignment.Center))
        }

        if (hasMedia) {
            // Caption: the author in bold, then the text, two lines until « plus ».
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(post.authorName) }
                    append("  ")
                    append(post.text)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.ink,
                maxLines = if (open) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { if (!open) overflows = it.hasVisualOverflow },
                modifier = Modifier.padding(horizontal = 16.dp).testTag(PostTags.TEXT + post.key),
            )
        }
        if (overflows || open) {
            PpfQuietLink(
                text = stringResource(if (open) Res.string.ensemble_caption_less else Res.string.ensemble_caption_more),
                onClick = { open = !open },
                color = palette.inkMuted,
                modifier = Modifier.padding(horizontal = 12.dp).testTag(PostTags.MORE + post.key),
            )
        }
        if (post.topics.isNotEmpty() && (open || !overflows)) {
            Text(
                text = post.topics.joinToString("  ") { "#$it" },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.brand,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp),
            )
        }
        if (post.pending) {
            Row(Modifier.padding(start = 16.dp, end = 16.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Lucide.Clock, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(Res.string.feed_pending), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        }
        Spacer(Modifier.height(14.dp))
    }
}

/**
 * The frame of the media: edge to edge, square on a phone and 4:3 on a wide window, with the
 * « 2/4 » counter of a carousel. Screen readers hear the position (« Image 2 sur 4 »).
 */
@Composable
private fun PostMedia(post: PostView, current: Int, wide: Boolean, content: @Composable (Modifier) -> Unit) {
    val palette = PpfTheme.palette
    val several = post.slides.size > 1
    val position = stringResource(Res.string.ensemble_slide_position, current + 1, post.slides.size)
    Box(Modifier.fillMaxWidth().aspectRatio(if (wide) 4f / 3f else 1f)) {
        content(
            Modifier
                .fillMaxSize()
                .testTag(PostTags.MEDIA + post.key)
                .semantics { if (several) stateDescription = position },
        )
        if (several) {
            Text(
                text = "${current + 1}/${post.slides.size}",
                style = MaterialTheme.typography.labelMedium,
                color = palette.surface0,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(palette.ink)
                    .padding(horizontal = 9.dp, vertical = 3.dp)
                    .clearAndSetSemantics { },
            )
        }
    }
}

/**
 * One slide: its ground, the headline in very large type at the bottom, an optional line under it.
 * [soft] (wide windows): a strong slide takes the light tint of its meaning instead of a full block of
 * colour, which fills half a computer screen (owner, 16 December 2026: the desktop was « trop surchargé »).
 */
@Composable
private fun Slide(slide: PostSlide, modifier: Modifier = Modifier, soft: Boolean = false) {
    val palette = PpfTheme.palette
    val ground: Color
    val ink: Color
    when {
        soft && slide.meaning == null -> { ground = palette.surface1; ink = palette.ink }
        soft -> { ground = slide.meaning!!.tint(); ink = slide.meaning.ink() }
        slide.meaning == null && slide.strong -> { ground = palette.ink; ink = palette.surface0 }
        slide.meaning == null -> { ground = palette.surface1; ink = palette.ink }
        slide.strong && slide.meaning == PpfMeaning.URGENT -> { ground = palette.accent; ink = palette.onAccent }
        slide.strong && slide.meaning == PpfMeaning.POLITICS -> { ground = palette.brand; ink = palette.onBrand }
        else -> { ground = slide.meaning.tint(); ink = slide.meaning.ink() }
    }
    Box(
        modifier = modifier.background(ground).padding(20.dp).semantics(mergeDescendants = true) { },
        contentAlignment = Alignment.BottomStart,
    ) {
        Column {
            Text(slide.headline, style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = ink)
            if (slide.detail != null) {
                Spacer(Modifier.height(6.dp))
                Text(slide.detail, style = MaterialTheme.typography.bodyMedium, color = ink)
            }
        }
    }
}
