package org.politisationpopulairefrancaise.ui.agir.calls

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.calls.CallDue
import org.politisationpopulairefrancaise.core.agir.calls.CallQuery
import org.politisationpopulairefrancaise.core.agir.calls.CallSort
import org.politisationpopulairefrancaise.core.agir.calls.CallStatusFilter
import org.politisationpopulairefrancaise.core.agir.calls.CallType
import org.politisationpopulairefrancaise.core.agir.poster.PosterContent
import org.politisationpopulairefrancaise.ui.account.AccountSession
import org.politisationpopulairefrancaise.ui.account.AccountUiState
import org.politisationpopulairefrancaise.ui.agir.poster.PosterExporter
import org.politisationpopulairefrancaise.ui.agir.poster.PosterScreen
import org.politisationpopulairefrancaise.ui.agir.poster.rememberPlatformPosterExporter
import org.politisationpopulairefrancaise.ui.components.BadgeStyle
import org.politisationpopulairefrancaise.ui.components.ExampleBadge
import org.politisationpopulairefrancaise.ui.components.InfoBox
import org.politisationpopulairefrancaise.ui.components.PageHeader
import org.politisationpopulairefrancaise.ui.components.PpfBadge
import org.politisationpopulairefrancaise.ui.components.PpfCard
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfRadioRow
import org.politisationpopulairefrancaise.ui.components.PpfRemovableChip
import org.politisationpopulairefrancaise.ui.components.PpfSecondaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSelectableChip
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.components.PpfToolbarButton
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.content.OwnDemandState
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags, also useful for accessibility tooling. */
object CallTags {
    const val SCREEN = "calls-screen"
    const val BACK = "calls-back"
    const val BLOCKADE_NOTICE = "calls-blockade-notice"
    const val WALL = "calls-wall"
    const val TAB = "calls-tab-" // followed by the tab name in lowercase
    const val FILTERS = "calls-filters"
    const val FILTER_PANEL = "calls-filter-panel"
    const val FILTER_TYPE = "calls-filter-type-" // followed by the type tag value
    const val FILTER_STATUS = "calls-filter-status-" // followed by open, closed, all
    const val FILTER_DUE = "calls-filter-due-" // followed by any, this_week, this_month, none
    const val FILTER_TERRITORY = "calls-filter-territory-" // followed by the folded territory
    const val FILTER_WORDS = "calls-filter-words"
    const val CHIP = "calls-chip-" // followed by type:<tag>, territory:<key>, due, status, words
    const val CLEAR_ALL = "calls-clear-all"
    const val SORT = "calls-sort"
    const val SORT_OPTION = "calls-sort-" // followed by newest, deadline
    const val SORT_NOTE = "calls-sort-note"
    const val LAUNCH = "calls-launch"
    const val URGENT = "calls-urgent"
    const val QUICK_TYPE = "calls-quick-type-"
    const val QUICK_NEAR = "calls-quick-near"
    const val COUNT = "calls-count"
    const val CARD = "call-" // followed by the slug
    const val EMPTY = "calls-empty"
    const val EMPTY_CLEAR = "calls-empty-clear"
    const val CLEAR_ANSWERS = "calls-clear-answers"
    const val OWN_STATE = "call-own-state-" // followed by the state in lowercase
    const val ANSWERED_BADGE = "call-answered"
    const val DETAIL = "call-detail"
    const val DETAIL_BACK = "call-detail-back"
    const val ANSWER = "call-answer"
    const val ANSWER_DONE = "call-answer-done"
    const val ANSWER_WITHDRAW = "call-answer-withdraw"
    const val ANSWER_NOTE = "call-answer-note"
    const val GOAL = "call-goal"
    const val COUNTDOWN = "call-countdown"
    const val REPORT = "call-report"
    const val LINK = "call-link-" // followed by the index of the link
    const val SOURCE_LINK = "call-source-link"
    const val SHARE_TEXT = "call-share-text"
    const val SHARE_COPY = "call-share-copy"
    const val MAKE_EVENT = "call-make-event"
    const val MAKE_DEMAND = "call-make-demand"
    const val DISCUSS = "call-discuss"
    const val CLOSE = "call-close"
    const val CLOSE_DIALOG = "call-close-dialog"
    const val CLOSE_REPORT = "call-close-report"
    const val CLOSE_KEEP = "call-close-keep"
    const val CLOSE_CONFIRM = "call-close-confirm"
    const val CLOSE_OUTCOME = "call-close-outcome"
    const val LEAVE_DIALOG = "call-leave-dialog"
    const val LEAVE_STAY = "call-leave-stay"
    const val LEAVE_OPEN = "call-leave-open"
    const val KEEP = "calls-keep"

    // The decluttered wall and page (D-245).
    const val FILTER_CLEAR = "calls-filter-clear"
    const val FILTER_APPLY = "calls-filter-apply"
    const val CARD_COVER = "call-card-cover"
    const val CARD_LABEL = "call-card-label"
    const val CARD_TITLE = "call-card-title"
    const val CARD_ORGANISER = "call-card-organiser"
    const val CARD_FIGURES = "call-card-figures"
    const val CARD_GAUGE = "call-card-gauge"
    const val CARD_KITTY = "call-card-kitty"
    const val DETAIL_COVER = "call-detail-cover"
    const val DETAIL_LABEL = "call-detail-label"
    const val DETAIL_TITLE = "call-detail-title"
    const val ORGANISER = "call-organiser"
    const val FIGURES = "call-figures"
    const val KITTY = "call-kitty"
    const val KITTY_GIVE = "call-kitty-give"
    const val READING = "call-reading"
    const val SHARE = "call-share"
    const val SHARE_TOP = "call-share-top"
    const val SHARE_PANEL = "call-share-panel"
    const val SHARE_CLOSE = "call-share-close"
    const val REMIND = "call-remind"
    const val REMIND_NOTE = "call-remind-note"
    const val REPORT_ACTION = "call-report-action"
    const val HELP = "call-help-" // followed by the id of the rubric of Agir
    const val NEWS = "call-news"
    const val SUPPORTERS = "call-supporters"
    const val SUPPORTERS_LIST = "call-supporters-list"
    const val CONFIRM = "calls-confirm"
}

/** A link waiting for the "Vous quittez PPF" warning. */
internal data class LeavingLink(val url: String, val fundraising: Boolean)

/**
 * The calls of the Agir space (AP-01 to AP-10), as one standalone screen: the wall of calls with
 * its tabs (all calls, the user's own, the ones the user answered), filters and sort (AP-05), the
 * detail of a call with the answer kept on the device (AP-03), its goal and countdown (AP-04), its
 * report once closed (AP-09) and what makes it grow (AP-07), and the form to launch one (AP-01,
 * AP-10). Two panes on wide windows (list and detail), one pane with a back button otherwise.
 * Every external link goes through the "Vous quittez PPF" warning, the safe choice first.
 *
 * @param onBack shows a back arrow above the wall when not null (to the home of the Agir space)
 * @param isVerifiedOrganisation whether a key belongs to a verified organisation (contract, section
 *   4): only those may launch a fundraising; false for everyone until the directory is plugged in
 * @param onCreateEvent "Transformer en événement" (AP-07), shown only when given
 * @param onCreateDemand "En faire une revendication" (AP-07), shown only when given
 * @param onCreateAccount the button of the form for people without an account, shown only when given
 */
@Composable
fun CallsScreen(
    library: CallsLibrary,
    session: AccountSession,
    windowClass: WindowClass,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isVerifiedOrganisation: (pubkeyHex: String) -> Boolean = { false },
    onCreateEvent: ((Call) -> Unit)? = null,
    onCreateDemand: ((Call) -> Unit)? = null,
    onCreateAccount: (() -> Unit)? = null,
    posterExporter: PosterExporter = rememberPlatformPosterExporter(),
) {
    // The shell keeps the library for the whole run and starts it here, the first time the calls are shown.
    LaunchedEffect(library) { library.start() }
    // AG-61: the call whose poster is being made (memory only).
    var posterOf by remember { mutableStateOf<Call?>(null) }
    val compact = windowClass.width == WindowWidthClass.COMPACT
    val twoPanes = windowClass.width == WindowWidthClass.EXPANDED
    val account = session.state as? AccountUiState.Ready
    val composer = library.composer
    var leaving by remember { mutableStateOf<LeavingLink?>(null) }
    var closing by remember { mutableStateOf<Call?>(null) }
    var closeOutcome by remember { mutableStateOf<Pair<String, CallSendOutcome>?>(null) }
    var clearAnswers by remember { mutableStateOf(false) }

    // The caller's modifier may carry its own test tag (the first one wins): the screen's goes on an inner box.
    // The surface gives every text of the screen the ink of the theme (light and dark).
    Surface(modifier.fillMaxSize(), color = PpfTheme.palette.surface0, contentColor = PpfTheme.palette.ink) {
        Box(Modifier.fillMaxSize().testTag(CallTags.SCREEN)) {
            if (composer.open) {
                CallComposerScreen(
                    composer = composer,
                    calls = library.calls,
                    signer = session.signer,
                    canFundraise = account?.let { isVerifiedOrganisation(it.publicKey.hex) } == true,
                    windowClass = windowClass,
                    onClose = { composer.open = false },
                    onOpenCall = { call ->
                        composer.open = false
                        library.open(call)
                    },
                    onCreateAccount = onCreateAccount,
                    onSent = library::onCallSent,
                )
                return@Box
            }
            val poster = posterOf
            if (poster != null) {
                val content = remember(poster.event.id) { PosterContent.of(poster) }
                // The author as the detail names them ("Lancé par").
                PosterScreen(content, listOf(shortNpub(poster.author)), compact, posterExporter, onBack = { posterOf = null }, modifier = Modifier.fillMaxSize())
                return@Box
            }
            val detail: @Composable (Call, (() -> Unit)?) -> Unit = { call, back ->
                CallDetail(
                    call = call,
                    library = library,
                    accountKey = account?.publicKey?.hex,
                    compact = compact,
                    onBack = back,
                    verified = isVerifiedOrganisation(call.author),
                    onCreateEvent = onCreateEvent,
                    onCreateDemand = onCreateDemand,
                    onOpenLink = { url, fundraising -> leaving = LeavingLink(url, fundraising) },
                    onClose = { closing = it },
                    closeOutcome = closeOutcome?.takeIf { it.first == call.address.toString() }?.second,
                    modifier = Modifier.fillMaxSize(),
                    onMakePoster = { posterOf = it },
                    messagingSigner = session.messagingSigner,
                    eventSigner = session.signer,
                )
            }
            val selected = library.selected
            when {
                twoPanes -> Row(Modifier.fillMaxSize()) {
                    Wall(library, account != null, compact = false, onBack, onClearAnswers = { clearAnswers = true }, Modifier.width(400.dp).fillMaxHeight(), isVerifiedOrganisation)
                    VerticalDivider(color = PpfTheme.palette.border)
                    if (selected != null) {
                        detail(selected, null)
                    } else {
                        Column(Modifier.fillMaxSize().padding(24.dp)) {
                            PageHeader(stringResource(Res.string.appels_title), stringResource(Res.string.appels_detail_placeholder))
                        }
                    }
                }
                selected != null -> detail(selected, library::close)
                else -> Wall(library, account != null, compact, onBack, onClearAnswers = { clearAnswers = true }, Modifier.fillMaxSize(), isVerifiedOrganisation)
            }
        }
    }

    leaving?.let { link ->
        LeaveDialog(link, onStay = { leaving = null }, onDone = { leaving = null })
    }
    closing?.let { call ->
        CloseDialog(
            call = call,
            signer = session.signer,
            library = library,
            onKeep = { closing = null },
            onClosed = { outcome ->
                closeOutcome = call.address.toString() to outcome
                closing = null
            },
        )
    }
    if (clearAnswers) {
        SafeDialog(
            title = stringResource(Res.string.appels_clear_answers_title),
            text = stringResource(Res.string.appels_clear_answers_text),
            keepLabel = stringResource(Res.string.appels_clear_answers_keep),
            confirmLabel = stringResource(Res.string.appels_clear_answers_confirm),
            onKeep = { clearAnswers = false },
            onConfirm = {
                library.clearResponses()
                clearAnswers = false
            },
        )
    }
}

