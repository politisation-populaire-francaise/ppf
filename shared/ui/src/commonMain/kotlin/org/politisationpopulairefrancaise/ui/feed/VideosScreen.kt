package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.shape.RoundedCornerShape
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.ui.components.Avatar
import org.politisationpopulairefrancaise.ui.components.PpfIconAction
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.Res
import org.politisationpopulairefrancaise.ui.resources.badge_example
import org.politisationpopulairefrancaise.ui.resources.videos_examples
import org.politisationpopulairefrancaise.ui.resources.videos_none_yet
import org.politisationpopulairefrancaise.ui.resources.video_description
import org.politisationpopulairefrancaise.ui.resources.video_offline
import org.politisationpopulairefrancaise.ui.resources.app_name
import org.politisationpopulairefrancaise.ui.content.ContentLibrary
import org.politisationpopulairefrancaise.ui.content.FeedPost
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.components.avatarLetters
import org.politisationpopulairefrancaise.ui.media.VideoPlayer
import org.politisationpopulairefrancaise.ui.media.VideoPoster
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_1_author
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_1_caption
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_1_title
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_2_author
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_2_caption
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_2_title
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_3_author
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_3_caption
import org.politisationpopulairefrancaise.ui.resources.ensemble_video_3_title
import org.politisationpopulairefrancaise.ui.resources.ensemble_videos_end
import org.politisationpopulairefrancaise.ui.resources.ensemble_videos_keep
import org.politisationpopulairefrancaise.ui.resources.ensemble_videos_next
import org.politisationpopulairefrancaise.ui.resources.ensemble_videos_position
import org.politisationpopulairefrancaise.ui.resources.ensemble_videos_previous
import org.politisationpopulairefrancaise.ui.resources.ensemble_videos_subtitles
import org.politisationpopulairefrancaise.ui.resources.ensemble_videos_title
import org.politisationpopulairefrancaise.ui.resources.feed_comment
import org.politisationpopulairefrancaise.ui.resources.feed_like
import org.politisationpopulairefrancaise.ui.resources.feed_relay
import org.politisationpopulairefrancaise.ui.theme.DarkPalette
import org.politisationpopulairefrancaise.ui.theme.LightPalette

object VideosTags {
    const val PAGER = "videos-pager"
    const val SOON = "videos-soon"
    const val POSITION = "videos-position-" // followed by the index of the video, from 0
    const val NEXT = "videos-next"
    const val PREVIOUS = "videos-previous"
}

/** One example of the series: who publishes, the title painted on the poster, the caption. */
private class ExampleVideo(val author: String, val title: String, val caption: String)

/**
 * « Vidéos » (D-247): one video per screen, vertical, subtitles on, in a finite series (« vidéo 2
 * sur 3 », S-145: nothing starts by itself after the last one). Playback is not built: storing and
 * moderating media is not designed yet, so this view is fed with [EXEMPLE] posters, says « Bientôt »
 * and has no video library behind it. The page is dark whatever the theme, as a video screen is.
 */
@Composable
fun VideosScreen(windowClass: WindowClass, modifier: Modifier = Modifier, library: ContentLibrary? = null) {
    // The published videos (D-280), newest first; the example posters stay while none is published.
    val published = library?.posts.orEmpty().filter { it.video != null }
    if (library != null && published.isNotEmpty()) {
        PublishedVideos(published, library, windowClass, modifier)
        return
    }
    val dark = DarkPalette
    val scope = rememberCoroutineScope()
    val videos = listOf(
        ExampleVideo(stringResource(Res.string.ensemble_video_1_author), stringResource(Res.string.ensemble_video_1_title), stringResource(Res.string.ensemble_video_1_caption)),
        ExampleVideo(stringResource(Res.string.ensemble_video_2_author), stringResource(Res.string.ensemble_video_2_title), stringResource(Res.string.ensemble_video_2_caption)),
        ExampleVideo(stringResource(Res.string.ensemble_video_3_author), stringResource(Res.string.ensemble_video_3_title), stringResource(Res.string.ensemble_video_3_caption)),
    )
    val pagerState = rememberPagerState(pageCount = { videos.size })
    val compact = windowClass.width == WindowWidthClass.COMPACT
    // The posters are examples: what the view looks like until the first video is published.
    val soon = stringResource(Res.string.videos_examples)

    if (!compact) {
        // Tablets and computers (owner, 16 December 2026: the preview was « peu soigné »): the page keeps the colours of
        // the theme, « Bientôt » is a quiet line above the player, and the player is a rounded phone-shaped frame.
        val palette = PpfTheme.palette
        Column(
            modifier.fillMaxSize().background(palette.surface0).padding(horizontal = PpfTheme.spacing.pageMargin, vertical = PpfTheme.spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 440.dp + 60.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.ensemble_videos_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.ink,
                        modifier = Modifier.semantics { heading() },
                    )
                    Spacer(Modifier.width(4.dp))
                    // A plain muted word, not a label shaped like a tag (D-245).
                    Text("· $soon", style = MaterialTheme.typography.titleMedium, color = palette.inkMuted, modifier = Modifier.testTag(VideosTags.SOON))
                }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(Res.string.videos_none_yet), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
                Spacer(Modifier.height(PpfTheme.spacing.md))
            }
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                // The shape of a phone (9:16), as high as the page allows, never wider than 440 dp.
                val playerWidth = minOf(440.dp, maxHeight * 9f / 16f, maxWidth - 60.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(playerWidth, playerWidth * 16f / 9f).clip(RoundedCornerShape(16.dp))) {
                        VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize().testTag(VideosTags.PAGER)) { page ->
                            VideoPage(videos[page], page, videos.size, soon)
                        }
                    }
                    // With a mouse or a keyboard nothing swipes: two plain arrows, in the colours of the page.
                    Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PpfIconButton(
                            icon = Lucide.ChevronUp,
                            contentDescription = stringResource(Res.string.ensemble_videos_previous),
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                            enabled = pagerState.currentPage > 0,
                            tint = palette.ink,
                            modifier = Modifier.testTag(VideosTags.PREVIOUS),
                        )
                        PpfIconButton(
                            icon = Lucide.ChevronDown,
                            contentDescription = stringResource(Res.string.ensemble_videos_next),
                            onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                            enabled = pagerState.currentPage < videos.lastIndex,
                            tint = palette.ink,
                            modifier = Modifier.testTag(VideosTags.NEXT),
                        )
                    }
                }
            }
        }
        return
    }
    Box(modifier.fillMaxSize().background(dark.surface0), contentAlignment = Alignment.Center) {
        Box(Modifier.widthIn(max = 440.dp).fillMaxHeight()) {
            VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize().testTag(VideosTags.PAGER)) { page ->
                VideoPage(videos[page], page, videos.size, soon)
            }
            // « Bientôt » and why, above every page of the series.
            Column(Modifier.align(Alignment.TopStart).padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.ensemble_videos_title) + " · " + soon,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = dark.surface0,
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(dark.ink)
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                        .semantics { heading() }
                        .testTag(VideosTags.SOON),
                )
                Spacer(Modifier.height(8.dp))
                Text(stringResource(Res.string.videos_none_yet), style = MaterialTheme.typography.bodySmall, color = dark.inkMuted)
            }
        }
    }
}

@Composable
private fun VideoPage(video: ExampleVideo, index: Int, total: Int, soon: String) {
    val dark = DarkPalette
    val position = stringResource(Res.string.ensemble_videos_position, index + 1, total)
    BoxWithConstraints(Modifier.fillMaxSize().background(dark.surface0)) {
        // The poster standing in for the video: two discs in the deep colours of the identity (white text stays
        // readable on them) and the title in very large type.
        Box(Modifier.offset(x = maxWidth * 0.35f, y = maxHeight * 0.12f).size(maxWidth * 0.9f).clip(CircleShape).background(LightPalette.brand).clearAndSetSemantics { })
        Box(Modifier.offset(x = -maxWidth * 0.2f, y = maxHeight * 0.42f).size(maxWidth * 0.65f).clip(CircleShape).background(LightPalette.accent).clearAndSetSemantics { })
        Text(
            text = video.title,
            style = MaterialTheme.typography.displaySmall,
            fontWeight = FontWeight.Bold,
            color = dark.ink,
            modifier = Modifier.align(Alignment.CenterStart).padding(start = 20.dp, end = 76.dp),
        )

        // Actions on the right, as plain icons. None is open before playback exists.
        Column(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PpfIconAction(Lucide.Heart, stringResource(Res.string.feed_like), onClick = { }, enabled = false, state = soon, tint = dark.ink)
            PpfIconAction(Lucide.MessageCircle, stringResource(Res.string.feed_comment), onClick = { }, enabled = false, state = soon, tint = dark.ink)
            PpfIconAction(Lucide.Repeat2, stringResource(Res.string.feed_relay), onClick = { }, enabled = false, state = soon, tint = dark.ink)
            PpfIconAction(Lucide.Bookmark, stringResource(Res.string.ensemble_videos_keep), onClick = { }, enabled = false, state = soon, tint = dark.ink)
        }

        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 76.dp, bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Avatar(seed = video.author, letters = video.author.take(1), size = 34.dp, color = LightPalette.brand, modifier = Modifier.clearAndSetSemantics { })
                Spacer(Modifier.width(8.dp))
                Text(video.author, style = MaterialTheme.typography.titleSmall, color = dark.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = video.caption + " " + stringResource(Res.string.badge_example),
                style = MaterialTheme.typography.bodyMedium,
                color = dark.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.ensemble_videos_subtitles) + " · " + position,
                style = MaterialTheme.typography.bodySmall,
                color = dark.inkMuted,
                modifier = Modifier.testTag(VideosTags.POSITION + index),
            )
            if (index == total - 1) {
                Text(stringResource(Res.string.ensemble_videos_end), style = MaterialTheme.typography.bodySmall, color = dark.inkMuted)
            }
        }

        // Where we are in the finite series.
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(dark.border).semantics { stateDescription = position }) {
            Box(Modifier.fillMaxWidth((index + 1f) / total).height(3.dp).background(dark.ink))
        }
    }
}

/**
 * The published videos, one per screen in a finite series (S-145): the player of the platform fills
 * the page, nothing starts by itself, the author and the caption sit at the bottom.
 */
@Composable
private fun PublishedVideos(posts: List<FeedPost>, library: ContentLibrary, windowClass: WindowClass, modifier: Modifier) {
    val dark = DarkPalette
    val scope = rememberCoroutineScope()
    val pagerState = rememberPagerState(pageCount = { posts.size })
    val compact = windowClass.width == WindowWidthClass.COMPACT
    Row(modifier.fillMaxSize().background(dark.surface0), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.widthIn(max = 440.dp).fillMaxHeight()) {
            VerticalPager(state = pagerState, modifier = Modifier.fillMaxSize().testTag(VideosTags.PAGER)) { page ->
                val post = posts[page]
                val video = post.video ?: return@VerticalPager
                val author = if (post.editorial) stringResource(Res.string.app_name) else shortNpub(post.event.pubkey)
                val description = stringResource(Res.string.video_description, author)
                val position = stringResource(Res.string.ensemble_videos_position, page + 1, posts.size)
                Box(Modifier.fillMaxSize()) {
                    val url = library.videoUrl(video.sha256)
                    if (url != null) {
                        VideoPlayer(url, description, Modifier.fillMaxSize())
                    } else {
                        VideoPoster(stringResource(Res.string.video_offline), description, onPlay = null, modifier = Modifier.fillMaxSize())
                    }
                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Avatar(seed = post.event.pubkey, letters = if (post.editorial) "PPF" else avatarLetters(post.event.pubkey), size = 30.dp, color = LightPalette.brand, modifier = Modifier.clearAndSetSemantics { })
                            Spacer(Modifier.width(8.dp))
                            Text(author, style = MaterialTheme.typography.titleSmall, color = dark.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (post.text.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(post.text, style = MaterialTheme.typography.bodyMedium, color = dark.ink, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        }
                        Text(position, style = MaterialTheme.typography.bodySmall, color = dark.inkMuted, modifier = Modifier.testTag(VideosTags.POSITION + page))
                        if (page == posts.lastIndex) Text(stringResource(Res.string.ensemble_videos_end), style = MaterialTheme.typography.bodySmall, color = dark.inkMuted)
                    }
                }
            }
        }
        if (!compact) {
            // With a mouse or a keyboard nothing swipes: two plain arrows.
            Column(Modifier.padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PpfIconButton(
                    icon = Lucide.ChevronUp,
                    contentDescription = stringResource(Res.string.ensemble_videos_previous),
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) } },
                    enabled = pagerState.currentPage > 0,
                    tint = dark.ink,
                    modifier = Modifier.testTag(VideosTags.PREVIOUS),
                )
                PpfIconButton(
                    icon = Lucide.ChevronDown,
                    contentDescription = stringResource(Res.string.ensemble_videos_next),
                    onClick = { scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) } },
                    enabled = pagerState.currentPage < posts.lastIndex,
                    tint = dark.ink,
                    modifier = Modifier.testTag(VideosTags.NEXT),
                )
            }
        }
    }
}
