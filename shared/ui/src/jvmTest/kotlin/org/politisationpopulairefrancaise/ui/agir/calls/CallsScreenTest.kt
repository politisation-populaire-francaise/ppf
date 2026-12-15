package org.politisationpopulairefrancaise.ui.agir.calls

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.v2.runComposeUiTest
import org.politisationpopulairefrancaise.core.agir.calls.CallStatus
import org.politisationpopulairefrancaise.core.agir.calls.CallType
import org.politisationpopulairefrancaise.ui.agir.assertTextUnder
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The wall of calls, its filters, the detail of a call, the answer kept on the device, and the warning before a link. */
@OptIn(ExperimentalTestApi::class)
class CallsScreenTest {

    private fun androidx.compose.ui.test.ComposeUiTest.cardsShown(): Set<String> =
        (Examples.OPEN + Examples.CLOSED).filter { onAllNodesWithTag(CallTags.CARD + it).fetchSemanticsNodes().isNotEmpty() }.toSet()

    /** The slugs of the cards shown, in the order of the semantics tree (the order of the wall). */
    private fun androidx.compose.ui.test.ComposeUiTest.cardOrder(): List<String> {
        val slugs = (Examples.OPEN + Examples.CLOSED).associateBy { CallTags.CARD + it }
        return onAllNodes(androidx.compose.ui.test.SemanticsMatcher("a call card") { node ->
            val tag = androidx.compose.ui.semantics.SemanticsProperties.TestTag
            tag in node.config && node.config[tag] in slugs.keys
        }).fetchSemanticsNodes().map { slugs.getValue(it.config[androidx.compose.ui.semantics.SemanticsProperties.TestTag]) }
    }

    /** A text of the detail pane (the card of the list may say the same). */
    private fun androidx.compose.ui.test.ComposeUiTest.inDetail(text: String) =
        onNode(hasText(text, substring = true) and hasAnyAncestor(hasTestTag(CallTags.DETAIL)), useUnmergedTree = true)

    @Test
    fun theWallShowsTheOpenExampleCallsAndOpensOneBesideTheListOnWideWindows() = runComposeUiTest {
        val harness = showCalls(width = 1000, height = 740)
        assertEquals(11, harness.calls.calls.size)
        assertEquals(Examples.OPEN.toSet(), cardsShown())
        onNodeWithTag(CallTags.COUNT).assertTextContains("10 appels")
        onAllNodesWithText("Signer une pétition", substring = true).onFirst().assertExists()

        onNodeWithTag(CallTags.CARD + Examples.MEETING).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.DETAIL).assertExists()
        onNodeWithTag(CallTags.WALL).assertExists()
        onNodeWithTag(CallTags.DETAIL_BACK).assertDoesNotExist()
        inDetail("Assemblée de quartier sur la hausse des loyers").assertExists()
        // The fields of the type, and the date in Paris time.
        onNodeWithText("[EXEMPLE] Collectif fictif des locataires des Tilleuls").performScrollTo().assertExists()
        inDetail("Le 14 novembre 2026 à 18\u00A0h\u00A030").assertExists()
        assertTextUnder(CallTags.COUNTDOWN, "dans 8 jours")
    }

    /** Opens the sheet of filters from the quiet line of the wall. */
    private fun androidx.compose.ui.test.ComposeUiTest.openFilters() {
        onNodeWithTag(CallTags.FILTERS).performClick()
        waitForIdle()
        onNodeWithTag(CallTags.FILTER_PANEL).assertExists()
    }

    /** Closes the sheet with its one filled button. */
    private fun androidx.compose.ui.test.ComposeUiTest.closeFilters() {
        onNodeWithTag(CallTags.FILTER_APPLY).performClick()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        onNodeWithTag(CallTags.FILTER_PANEL).assertDoesNotExist()
    }

    @Test
    fun theQuietLineOpensASheetWithEveryFilterAndTheSort() = runComposeUiTest {
        val harness = showCalls(width = 360, height = 700)
        // No chip and no filter on the wall itself: one line, which says where and what.
        onNodeWithTag(CallTags.FILTERS).assertTextContains("tous les types", substring = true)
        onNodeWithTag(CallTags.FILTER_PANEL).assertDoesNotExist()
        onNodeWithTag(CallTags.FILTER_WORDS).assertDoesNotExist()
        openFilters()
        // Everything the old toolbar offered is in the sheet.
        org.politisationpopulairefrancaise.core.agir.calls.CallSort.entries.forEach { onNodeWithTag(CallTags.SORT_OPTION + it.name.lowercase()).performScrollTo().assertExists() }
        CallType.entries.forEach { onNodeWithTag(CallTags.FILTER_TYPE + it.tagValue).performScrollTo().assertExists() }
        listOf("open", "closed", "all").forEach { onNodeWithTag(CallTags.FILTER_STATUS + it).performScrollTo().assertExists() }
        listOf("any", "this_month", "none").forEach { onNodeWithTag(CallTags.FILTER_DUE + it).performScrollTo().assertExists() }
        onNodeWithTag(CallTags.FILTER_TERRITORY + "nord").performScrollTo().assertExists()
        onNodeWithTag(CallTags.FILTER_WORDS).performScrollTo().assertExists()

        onNodeWithTag(CallTags.FILTER_TYPE + CallType.GREVE.tagValue).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.FILTER_APPLY).assertTextContains("Voir 1 appel", substring = true)
        closeFilters()
        assertEquals(setOf(Examples.STRIKE), cardsShown())
        // One type chosen: the line names it.
        onNodeWithTag(CallTags.FILTERS).assertTextContains("grève", substring = true)
        onNodeWithTag(CallTags.CLEAR_ALL).performClick()
        waitForIdle()
        assertEquals(0, harness.calls.query.constraintCount)
        onNodeWithTag(CallTags.FILTERS).assertTextContains("tous les types", substring = true)
    }

    @Test
    fun filtersNarrowTheWallAndAreRemovedFromTheSheet() = runComposeUiTest {
        val harness = showCalls()
        openFilters()
        onNodeWithTag(CallTags.FILTER_TYPE + CallType.PETITION.tagValue).performScrollTo().performClick()
        waitForIdle()
        assertEquals(setOf(Examples.PETITION), cardsShown())
        onNodeWithTag(CallTags.FILTER_TYPE + CallType.PETITION.tagValue).performScrollTo().performClick()
        waitForIdle()
        assertEquals(Examples.OPEN.toSet(), cardsShown())

        // This month, in Paris: the meeting of the 14th and the march of the 21st.
        onNodeWithTag(CallTags.FILTER_DUE + "this_month").performScrollTo().performClick()
        waitForIdle()
        assertEquals(setOf(Examples.MEETING, Examples.MARCH), cardsShown())
        onNodeWithTag(CallTags.FILTER_DUE + "none").performScrollTo().performClick()
        waitForIdle()
        assertEquals(setOf(Examples.INFORMATION, Examples.CLEAN_UP), cardsShown())
        onNodeWithTag(CallTags.FILTER_DUE + "any").performScrollTo().performClick()

        // Closed calls stay readable.
        onNodeWithTag(CallTags.FILTER_STATUS + "closed").performScrollTo().performClick()
        waitForIdle()
        assertEquals(setOf(Examples.CLOSED), cardsShown())
        onNodeWithTag(CallTags.FILTER_STATUS + "all").performScrollTo().performClick()
        waitForIdle()
        assertEquals(11, cardsShown().size)

        // A territory and words.
        onNodeWithTag(CallTags.FILTER_STATUS + "open").performScrollTo().performClick()
        onNodeWithTag(CallTags.FILTER_TERRITORY + "nord").performScrollTo().performClick()
        waitForIdle()
        assertEquals(setOf(Examples.MARCH), cardsShown())
        onNodeWithTag(CallTags.FILTER_CLEAR).performClick()
        waitForIdle()
        onNodeWithTag(CallTags.FILTER_WORDS).performScrollTo().performTextInput("guichet")
        waitForIdle()
        assertEquals(setOf(Examples.PETITION), cardsShown())
        onNodeWithTag(CallTags.FILTER_WORDS).performTextInput(" introuvable")
        waitForIdle()
        closeFilters()
        onNodeWithTag(CallTags.EMPTY_CLEAR).performScrollTo().performClick()
        waitForIdle()
        assertEquals(Examples.OPEN.toSet(), cardsShown())
        assertEquals(0, harness.calls.query.constraintCount)
    }

    @Test
    fun theSortByDeadlineIsOfferedAndPopularityIsExplainedAsAbsent() = runComposeUiTest {
        val harness = showCalls()
        openFilters()
        onNodeWithTag(CallTags.SORT_NOTE).performScrollTo().assertTextContains("Pas de tri par popularité", substring = true)
        onNodeWithTag(CallTags.SORT_OPTION + "deadline").performScrollTo().performClick()
        waitForIdle()
        closeFilters()
        // The cards in the order of the wall: the closest date first, the calls without a date, then the facts already past.
        val order = cardOrder()
        assertEquals(
            listOf(Examples.MEETING, Examples.MARCH, Examples.STRIKE, Examples.INTERPELLATION, Examples.PETITION, Examples.VOLUNTEERS, Examples.DOOR_TO_DOOR),
            order.take(7),
        )
        // Then the calls without a date (their order between them is not the point), the facts already past last.
        assertEquals(setOf(Examples.INFORMATION, Examples.CLEAN_UP), order.drop(7).take(2).toSet())
        assertEquals(Examples.WITNESSES, order.last())
        assertEquals(org.politisationpopulairefrancaise.core.agir.calls.CallSort.DEADLINE, harness.calls.query.sort)
        openFilters()
        onNodeWithTag(CallTags.SORT_OPTION + "newest").performScrollTo().performClick()
        waitForIdle()
        closeFilters()
        assertEquals(
            listOf(Examples.CLEAN_UP, Examples.DOOR_TO_DOOR, Examples.INTERPELLATION, Examples.INFORMATION, Examples.STRIKE, Examples.MEETING, Examples.MARCH, Examples.WITNESSES, Examples.PETITION, Examples.VOLUNTEERS),
            cardOrder(),
        )
    }

    @Test
    fun aCardHoldsEverythingAboutItsCall() = runComposeUiTest {
        showCalls(width = 360, height = 700)
        val card = hasTestTag(CallTags.CARD + Examples.STRIKE)
        onNodeWithTag(CallTags.CARD + Examples.STRIKE).performScrollTo()
        // The cover, the meaning with its word, the title, the organiser, the figures and the kitty: one card, nothing beside it.
        listOf(CallTags.CARD_COVER, CallTags.CARD_LABEL, CallTags.CARD_TITLE, CallTags.CARD_ORGANISER, CallTags.CARD_FIGURES, CallTags.CARD_GAUGE, CallTags.CARD_KITTY).forEach { tag ->
            assertEquals(1, onAllNodes(hasTestTag(tag) and hasAnyAncestor(card), useUnmergedTree = true).fetchSemanticsNodes().size, tag)
        }
        assertTextUnder(CallTags.CARD_LABEL, "Faire grève", under = card)
        assertTextUnder(CallTags.CARD_LABEL, "dans 31 jours", under = card)
        assertTextUnder(CallTags.CARD_TITLE, "[EXEMPLE]", under = card)
        assertTextUnder(CallTags.CARD_ORGANISER, "Syndicat fictif des soignants", under = card)
        assertTextUnder(CallTags.CARD_FIGURES, "participants", under = card)
        assertTextUnder(CallTags.CARD_FIGURES, "18", under = card)
        assertTextUnder(CallTags.CARD_KITTY, "caisse de grève", under = card)

        // The minimal case: a call without a count nor a kitty shows no gauge and no empty figure.
        val plain = hasTestTag(CallTags.CARD + Examples.INFORMATION)
        onNodeWithTag(CallTags.CARD + Examples.INFORMATION).performScrollTo()
        assertEquals(0, onAllNodes(hasTestTag(CallTags.CARD_GAUGE) and hasAnyAncestor(plain), useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(0, onAllNodes(hasTestTag(CallTags.CARD_FIGURES) and hasAnyAncestor(plain), useUnmergedTree = true).fetchSemanticsNodes().size)
        assertEquals(1, onAllNodes(hasTestTag(CallTags.CARD_TITLE) and hasAnyAncestor(plain), useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun theSummaryShowsWholeAndReadAllOpensTheLongText() = runComposeUiTest {
        val harness = showCalls(width = 360, height = 700)
        val strike = harness.call(Examples.STRIKE)
        harness.calls.open(strike)
        waitForIdle()
        onNodeWithTag(CallTags.READING).performScrollTo()
        inDetail("En bref").assertExists()
        inDetail(requireNotNull(strike.summary)).assertExists()
        onNodeWithText("Replier le texte").assertDoesNotExist()
        onNodeWithText("Tout lire", substring = true).performScrollTo().performClick()
        waitForIdle()
        onNodeWithText("Tout lire", substring = true).assertDoesNotExist()
        onNodeWithText("Replier le texte").performScrollTo().assertExists()
        // The long text is there in full, down to its last words.
        inDetail(strike.text.trim().takeLast(40)).assertExists()
        onNodeWithText("Replier le texte").performClick()
        waitForIdle()
        onNodeWithText("Tout lire", substring = true).assertExists()

        // The page of the complex case: figures, kitty, news and supporters, unfolded on demand.
        onNodeWithTag(CallTags.FIGURES).performScrollTo().assertExists()
        onNodeWithTag(CallTags.KITTY).performScrollTo().assertExists()
        onNodeWithTag(CallTags.NEWS).performScrollTo().assertExists()
        onNodeWithTag(CallTags.SUPPORTERS_LIST).assertDoesNotExist()
        onNodeWithTag(CallTags.SUPPORTERS).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.SUPPORTERS_LIST).assertExists()
    }

    @Test
    fun aPlainCallShowsNoEmptyBlock() = runComposeUiTest {
        // The minimal case: no count, no kitty, no news, no supporters; the page keeps its summary and its one button.
        val harness = showCalls(width = 360, height = 700)
        harness.calls.open(harness.call(Examples.INFORMATION))
        waitForIdle()
        onNodeWithTag(CallTags.READING).performScrollTo().assertExists()
        onNodeWithTag(CallTags.ANSWER).performScrollTo().assertExists()
        listOf(CallTags.FIGURES, CallTags.KITTY, CallTags.NEWS, CallTags.SUPPORTERS, CallTags.GOAL).forEach { onNodeWithTag(it).assertDoesNotExist() }
    }

    @Test
    fun theKeyFiguresDependOnTheTypeOfTheCall() = runComposeUiTest {
        val harness = showCalls()
        fun kinds(slug: String) = harness.call(slug).let { callFigures(it, callExtras(it), NOW).map { figure -> figure.kind } }
        // A strike with a count: the people first, the collectifs, what is proper to it, then the days left.
        assertEquals(listOf(CallFigureKind.PARTICIPANTS, CallFigureKind.COLLECTIVES, CallFigureKind.CUSTOM, CallFigureKind.DAYS_LEFT), kinds(Examples.STRIKE))
        // A petition: its signatures first, its goal, what is proper to it, its deadline.
        assertEquals(listOf(CallFigureKind.SIGNATURES, CallFigureKind.GOAL, CallFigureKind.CUSTOM, CallFigureKind.DAYS_LEFT), kinds(Examples.PETITION))
        assertEquals(CallFigureKind.VOLUNTEERS, kinds(Examples.VOLUNTEERS).first())
        assertEquals(CallFigureKind.DAYS_LEFT, kinds(Examples.VOLUNTEERS).last())
        assertEquals(emptyList(), kinds(Examples.INFORMATION))
        assertEquals(emptyList(), kinds(Examples.CLOSED).filter { it == CallFigureKind.DAYS_LEFT })
        // With a count, the same petition counts signatures.
        val petition = harness.call(Examples.PETITION)
        assertEquals(CallFigureKind.SIGNATURES, callFigures(petition, CallExtras(participants = 12), NOW).first().kind)
        assertEquals(39L, callFigures(petition, null, NOW).last().value)
        // The colour says the meaning: red for a strike, green for mutual aid, blue for the rest.
        assertEquals(PpfMeaning.URGENT, callMeaning(CallType.GREVE))
        assertEquals(PpfMeaning.SUPPORT, callMeaning(CallType.BENEVOLES))
        assertEquals(PpfMeaning.POLITICS, callMeaning(CallType.PETITION))
    }

    @Test
    fun anAnswerStaysOnTheDeviceAndCanBeWithdrawnOrErased() = runComposeUiTest {
        val server = CallServer()
        val harness = showCalls(remote = server)
        onNodeWithTag(CallTags.CARD + Examples.PETITION).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.ANSWER).performScrollTo().assertTextContains("J’ai signé", substring = true).performClick()
        waitForIdle()
        onNodeWithTag(CallTags.ANSWER_DONE).assertExists()
        onNodeWithTag(CallTags.ANSWER_NOTE).assertTextContains("reste sur cet appareil", substring = true)
        val address = harness.call(Examples.PETITION).address.toString()
        waitUntil(timeoutMillis = 5_000) { harness.responses.all() == setOf(address) }
        // Nothing left the device.
        assertEquals(emptyList(), server.received)

        onNodeWithTag(CallTags.TAB + "answered").performClick()
        waitForIdle()
        assertEquals(setOf(Examples.PETITION), cardsShown())
        onNodeWithTag(CallTags.ANSWERED_BADGE, useUnmergedTree = true).assertExists()

        // Erasing asks first, the safe choice first.
        onNodeWithTag(CallTags.CLEAR_ANSWERS).performScrollTo().performClick()
        waitForIdle()
        assertTrue(onNodeWithTag(CallTags.KEEP).getBoundsInRoot().top < onNodeWithTag(CallTags.CONFIRM).getBoundsInRoot().top)
        onNodeWithTag(CallTags.KEEP).performClick()
        waitForIdle()
        assertEquals(setOf(address), harness.responses.all())
        onNodeWithTag(CallTags.CLEAR_ANSWERS).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.CONFIRM).performClick()
        waitForIdle()
        waitUntil(timeoutMillis = 5_000) { harness.responses.count() == 0L }
        onNodeWithTag(CallTags.EMPTY).assertExists()
    }

    @Test
    fun anAnswerAlreadyGivenIsShownAgainAfterARestart() = runComposeUiTest {
        val database = org.politisationpopulairefrancaise.core.local.JvmDatabase.inMemory()
        val first = CallsHarness(database)
        first.responses.respond("30023:23484985405d16929a93f9aea29135678ad0ced909bf5a264f7b923d619b012f:${Examples.MEETING}")
        showCalls(database = database)
        onNodeWithTag(CallTags.CARD + Examples.MEETING).performScrollTo()
        onAllNodesWithTag(CallTags.ANSWERED_BADGE, useUnmergedTree = true).fetchSemanticsNodes().let { assertEquals(1, it.size) }
        onNodeWithTag(CallTags.CARD + Examples.MEETING).performClick()
        waitForIdle()
        onNodeWithTag(CallTags.ANSWER_DONE).performScrollTo().assertExists()
        onNodeWithTag(CallTags.ANSWER_WITHDRAW).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.ANSWER).assertExists()
    }

    @Test
    fun witnessesWaitForTheSecureChannelAndClosedCallsShowTheirReport() = runComposeUiTest {
        val harness = showCalls()
        onNodeWithTag(CallTags.CARD + Examples.WITNESSES).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.ANSWER).performScrollTo().assertIsNotEnabled().assertTextContains("Je témoigne", substring = true)
        onNodeWithTag(CallTags.ANSWER_NOTE).assertTextContains("canal sécurisé", substring = true)
        onNodeWithText("Du 31 octobre 2026 à 17\u00A0h au 31 octobre 2026 à 19\u00A0h").performScrollTo().assertExists()

        val closed = harness.call(Examples.CLOSED)
        assertEquals(CallStatus.CLOSED, closed.status)
        harness.calls.open(closed)
        waitForIdle()
        onNodeWithTag(CallTags.REPORT).performScrollTo().assertExists()
        // The summary of the card and the report both say it.
        assertTrue(onAllNodesWithText("320 personnes ont écrit", substring = true).fetchSemanticsNodes().isNotEmpty())
        onNodeWithTag(CallTags.ANSWER).performScrollTo().assertIsNotEnabled()
        onNodeWithTag(CallTags.ANSWER_NOTE).assertTextContains("clos", substring = true)
        onNodeWithTag(CallTags.COUNTDOWN).assertDoesNotExist()
    }

    @Test
    fun everyLinkGoesThroughTheWarningWithTheSafeChoiceFirst() = runComposeUiTest {
        val harness = showCalls()
        onNodeWithTag(CallTags.CARD + Examples.PETITION).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.LINK + 0).performScrollTo().performClick()
        assertTextUnder(CallTags.LINK + 0, "Ouvrir la pétition")
        waitForIdle()
        onNodeWithTag(CallTags.LEAVE_DIALOG).assertExists()
        onNode(hasText("example.org", substring = true) and hasAnyAncestor(hasTestTag(CallTags.LEAVE_DIALOG))).assertExists()
        assertTrue(onNodeWithTag(CallTags.LEAVE_STAY).getBoundsInRoot().top < onNodeWithTag(CallTags.LEAVE_OPEN).getBoundsInRoot().top)
        onNodeWithTag(CallTags.LEAVE_STAY).performClick()
        waitForIdle()
        onNodeWithTag(CallTags.LEAVE_DIALOG).assertDoesNotExist()
        assertEquals(emptyList(), harness.opened)

        onNodeWithTag(CallTags.LINK + 0).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.LEAVE_OPEN).performClick()
        waitForIdle()
        assertEquals(listOf("https://example.org/petition-bureau-de-poste"), harness.opened)

        // A source that is a link goes through the same warning.
        harness.calls.open(harness.call(Examples.INFORMATION))
        waitForIdle()
        onNodeWithTag(CallTags.SOURCE_LINK).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.LEAVE_DIALOG).assertExists()
        onNodeWithTag(CallTags.LEAVE_STAY).performClick()
        waitForIdle()
        assertEquals(1, harness.opened.size)
    }

    @Test
    fun theGoalAndTheCountdownShowWithoutAProgressBar() = runComposeUiTest {
        showCalls()
        onNodeWithTag(CallTags.CARD + Examples.PETITION).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.FIGURES).performScrollTo().assertExists()
        listOf("742", "signatures", "objectif").forEach { assertTextUnder(CallTags.FIGURES, it) }
        // The example carries a count: no note about a missing progress bar. Without a count, the note says why.
        onNodeWithTag(CallTags.GOAL).assertDoesNotExist()
        assertTextUnder(CallTags.COUNTDOWN, "dans 39")
    }

    @Test
    fun theShareKitIsReadyAndTheHooksAppearOnlyWhenGiven() = runComposeUiTest {
        var event: String? = null
        var demand: String? = null
        showCalls(onCreateEvent = { event = it.slug }, onCreateDemand = { demand = it.slug })
        onNodeWithTag(CallTags.CARD + Examples.MARCH).performScrollTo().performClick()
        waitForIdle()
        // The share kit sits behind the share icon, in a sheet.
        onNodeWithTag(CallTags.SHARE_TEXT).assertDoesNotExist()
        onNodeWithTag(CallTags.SHARE).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.SHARE_TEXT).assertExists()
        onNodeWithText("Retrouvez cet appel dans l’application", substring = true).assertExists()
        onNodeWithTag(CallTags.SHARE_CLOSE).performClick()
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        onNodeWithTag(CallTags.DISCUSS).performScrollTo().assertIsNotEnabled()
        onNodeWithTag(CallTags.MAKE_EVENT).performScrollTo().performClick()
        onNodeWithTag(CallTags.MAKE_DEMAND).performScrollTo().performClick()
        assertEquals(Examples.MARCH, event)
        assertEquals(Examples.MARCH, demand)
    }

    @Test
    fun withoutHooksTheGrowButtonsAreAbsent() = runComposeUiTest {
        showCalls()
        onNodeWithTag(CallTags.CARD + Examples.MARCH).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.SHARE_TOP).performClick()
        waitForIdle()
        onNodeWithTag(CallTags.SHARE_COPY).assertExists()
        onNodeWithTag(CallTags.MAKE_EVENT).assertDoesNotExist()
        onNodeWithTag(CallTags.MAKE_DEMAND).assertDoesNotExist()
    }

    @Test
    fun phonesAndTabletsShowOnePaneWithABackButton() = runComposeUiTest {
        var back = 0
        showCalls(width = 360, height = 700, onBack = { back++ })
        onNodeWithTag(CallTags.BACK).performClick()
        assertEquals(1, back)
        onNodeWithTag(CallTags.CARD + Examples.VOLUNTEERS).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.DETAIL).assertExists()
        onNodeWithTag(CallTags.WALL).assertDoesNotExist()
        onNodeWithTag(CallTags.DETAIL_BACK).performClick()
        waitForIdle()
        onNodeWithTag(CallTags.WALL).assertExists()
        onNodeWithTag(CallTags.DETAIL).assertDoesNotExist()
    }

    @Test
    fun aTabletInLandscapeKeepsOnePane() = runComposeUiTest {
        showCalls(width = 760, height = 600)
        onNodeWithTag(CallTags.CARD + Examples.MEETING).performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag(CallTags.DETAIL).assertExists()
        onNodeWithTag(CallTags.WALL).assertDoesNotExist()
        onNodeWithTag(CallTags.DETAIL_BACK).assertExists()
    }
}
