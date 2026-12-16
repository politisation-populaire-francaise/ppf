package org.politisationpopulairefrancaise.ui.feed

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick

/** Opens a view of the feed from its quiet filter (« Tout ⌄ »), then checks that the menu marks it. */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.chooseFeedView(filter: FeedFilter) {
    onNodeWithTag(FeedTags.FILTER).performClick()
    waitForIdle()
    onNodeWithTag(FeedTags.TAB + filter.id).performClick()
    waitForIdle()
    mainClock.advanceTimeBy(1_000)
    waitForIdle()
    onNodeWithTag(FeedTags.FILTER).performClick()
    waitForIdle()
    onNodeWithTag(FeedTags.TAB + filter.id).assertIsSelected().performClick()
    waitForIdle()
}
