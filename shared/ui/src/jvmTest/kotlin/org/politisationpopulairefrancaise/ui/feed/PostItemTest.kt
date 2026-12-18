package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.theme.PpfTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A publication of « Ensemble » (D-247): several images make a carousel that says where it is, a
 * publication without media shows its text and nothing coloured in its place, a long caption opens
 * with « plus », and the actions that are not open yet say « Bientôt ». Every content is [EXEMPLE].
 */
@OptIn(ExperimentalTestApi::class)
class PostItemTest {
    private val long = "[EXEMPLE] " + "Réunion publique jeudi à 19 h à la maison des associations, ouverte à toutes et à tous. ".repeat(6)

    private fun post(key: String, text: String, slides: List<PostSlide>) = PostView(
        key = key, authorName = "Collectif du 11e", authorSeed = key, authorLetters = "C", meta = "Collectif · il y a 2 h",
        text = text, slides = slides, topics = listOf("mobilisation"), organisation = true, example = true,
    )

    private val three = listOf(
        PostSlide("Jeudi 19 h, on se réunit.", "Maison des associations", PpfMeaning.URGENT, strong = true),
        PostSlide("Venez avec vos voisins.", null, PpfMeaning.SUPPORT),
        PostSlide("Vos droits avant de partir.", null, PpfMeaning.POLITICS),
    )

    private fun ComposeUiTest.show(post: PostView, wide: Boolean = false, width: Int = 360, onLike: () -> Unit = {}, liked: () -> Boolean = { false }) {
        setContent {
            Box(Modifier.requiredSize(width.dp, 760.dp).verticalScroll(rememberScrollState())) {
                PpfTheme(darkTheme = false) {
                    PostItem(
                        post = post, liked = liked(), onLike = onLike, followed = false, onToggleFollow = {}, onOpenAuthor = {},
                        wide = wide, likeTag = "like", followTag = "follow", authorTag = "author",
                    )
                }
            }
        }
        waitForIdle()
    }

    private fun state(text: String) = SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, text)

    private fun ComposeUiTest.count(tag: String) = onAllNodesWithTag(tag).fetchSemanticsNodes().size

    @Test
    fun severalImagesMakeACarouselThatSaysWhereItIs() = runComposeUiTest {
        show(post("abc", "[EXEMPLE] Réunion jeudi.", three))
        onNodeWithTag(PostTags.MEDIA + "abc").assert(state("Image 1 sur 3"))
        onNodeWithText("Jeudi 19 h, on se réunit.").assertExists()
        onNodeWithTag(PostTags.MEDIA + "abc").performTouchInput { swipeLeft() }
        waitForIdle()
        onNodeWithTag(PostTags.MEDIA + "abc").assert(state("Image 2 sur 3"))
        onNodeWithText("Venez avec vos voisins.").assertExists()
        // On a phone the pages turn with the finger: no arrows.
        assertEquals(0, count(PostTags.NEXT + "abc"))
    }

    @Test
    fun onAWideWindowTwoArrowsTurnThePages() = runComposeUiTest {
        show(post("abc", "[EXEMPLE] Réunion jeudi.", three), wide = true, width = 600)
        onNodeWithContentDescription("Image précédente").assertIsNotEnabled()
        onNodeWithTag(PostTags.NEXT + "abc").performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(PostTags.MEDIA + "abc").assert(state("Image 2 sur 3"))
        onNodeWithTag(PostTags.NEXT + "abc").performClick()
        waitForIdle()
        onNodeWithTag(PostTags.MEDIA + "abc").assert(state("Image 3 sur 3"))
        onNodeWithContentDescription("Image suivante").assertIsNotEnabled()
    }

    @Test
    fun aSingleImageIsNotACarousel() = runComposeUiTest {
        show(post("abc", "[EXEMPLE] Réunion jeudi.", three.take(1)))
        assertEquals(1, count(PostTags.MEDIA + "abc"))
        val node = onNodeWithTag(PostTags.MEDIA + "abc").fetchSemanticsNode()
        assertTrue(SemanticsProperties.StateDescription !in node.config, "one image has no position to tell")
    }

    @Test
    fun withoutMediaTheTextItselfIsShownAndNothingStandsInForAPicture() = runComposeUiTest {
        show(post("abc", "Quelle fiche pratique vous manque le plus ?", emptyList()))
        assertEquals(0, count(PostTags.MEDIA + "abc"))
        onNodeWithTag(PostTags.TEXT + "abc").assert(hasText("Quelle fiche pratique vous manque le plus ?"))
        // A short text has nothing to unfold.
        assertEquals(0, count(PostTags.MORE + "abc"))
        onNodeWithText("#mobilisation").assertExists()
    }

    @Test
    fun aLongCaptionOpensWithPlusAndClosesAgain() = runComposeUiTest {
        show(post("abc", long, three))
        onNodeWithTag(PostTags.MORE + "abc").performScrollTo().assert(hasText("plus")).performClick()
        waitForIdle()
        onNodeWithTag(PostTags.MORE + "abc").performScrollTo().assert(hasText("moins"))
        onNodeWithText("#mobilisation").assertExists()
        onNodeWithTag(PostTags.MORE + "abc").performClick()
        waitForIdle()
        onNodeWithTag(PostTags.MORE + "abc").assert(hasText("plus"))
    }

    @Test
    fun likingTogglesAndTheActionsNotOpenYetSaySo() = runComposeUiTest {
        var liked by mutableStateOf(false)
        show(post("abc", "[EXEMPLE] Réunion jeudi.", three), onLike = { liked = !liked }, liked = { liked })
        onNodeWithTag("like").performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag("like").assertIsSelected()
        onNodeWithContentDescription("Commenter").assertIsNotEnabled().assert(state("Bientôt"))
        // Relaying and saving are open (18 December 2026): no « Bientôt » any more.
        onNodeWithContentDescription("Enregistrer").assertIsEnabled()
        onNodeWithContentDescription("Relayer").assertIsEnabled()
        onNodeWithTag("follow").assert(hasText("Suivre"))
    }
}
