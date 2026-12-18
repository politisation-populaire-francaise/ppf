package org.politisationpopulairefrancaise.ui.agir.calls

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.agir.calls.Call
import org.politisationpopulairefrancaise.core.agir.calls.CallFieldKind
import org.politisationpopulairefrancaise.core.agir.calls.CallFields
import org.politisationpopulairefrancaise.core.agir.calls.CallResponse
import org.politisationpopulairefrancaise.core.agir.calls.CallRules
import org.politisationpopulairefrancaise.core.agir.calls.CallType
import org.politisationpopulairefrancaise.core.messaging.MessagingSigner
import org.politisationpopulairefrancaise.core.notifications.NotificationCategory
import org.politisationpopulairefrancaise.core.reminders.Reminder
import org.politisationpopulairefrancaise.core.signing.EventSigner
import org.politisationpopulairefrancaise.ui.account.LocalCanPublish
import org.politisationpopulairefrancaise.ui.account.PublishBlockedNotice
import org.politisationpopulairefrancaise.ui.agir.AgirRubric
import org.politisationpopulairefrancaise.ui.agir.AgirRubrics
import org.politisationpopulairefrancaise.ui.agir.poster.PosterTags
import org.politisationpopulairefrancaise.ui.agir.testimonies.LocalTestify
import org.politisationpopulairefrancaise.ui.agir.testimonies.PublishedTestimoniesForCall
import org.politisationpopulairefrancaise.ui.components.InfoBox
import org.politisationpopulairefrancaise.ui.components.LeaveDialogTags
import org.politisationpopulairefrancaise.ui.components.LeavePpfDialog
import org.politisationpopulairefrancaise.ui.components.PpfActionIcon
import org.politisationpopulairefrancaise.ui.components.PpfCoverPlaceholder
import org.politisationpopulairefrancaise.ui.components.PpfGauge
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfInfoRow
import org.politisationpopulairefrancaise.ui.components.PpfInitial
import org.politisationpopulairefrancaise.ui.components.PpfInitialStack
import org.politisationpopulairefrancaise.ui.components.PpfKeyFigures
import org.politisationpopulairefrancaise.ui.components.PpfListRow
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfMeaningLabel
import org.politisationpopulairefrancaise.ui.components.PpfPrimaryButton
import org.politisationpopulairefrancaise.ui.components.PpfSectionHeader
import org.politisationpopulairefrancaise.ui.components.PpfSummaryThenFull
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.PpfTextField
import org.politisationpopulairefrancaise.ui.components.PpfTintBlock
import org.politisationpopulairefrancaise.ui.components.ReportContentDialog
import org.politisationpopulairefrancaise.ui.components.color
import org.politisationpopulairefrancaise.ui.components.eventReminderTimes
import org.politisationpopulairefrancaise.ui.components.figureLine
import org.politisationpopulairefrancaise.ui.components.ink
import org.politisationpopulairefrancaise.ui.components.leavingHost
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.content.OwnDemandState
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.revendications.AdaptivePanel
import org.politisationpopulairefrancaise.ui.theme.Callout
import org.politisationpopulairefrancaise.ui.theme.CalloutType
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/**
 * What the page of a call opens in the rest of « Agir » (« Pour vous aider », « Donner à la caisse »): the rubric of
 * the home to show. Provided by the screen of « Agir »; null elsewhere, and the rows are then not shown.
 */
val LocalCallHelp = staticCompositionLocalOf<((AgirRubric) -> Unit)?> { null }

/** The tools of « Agir » that help with a call of this type, the most useful first. */
internal fun helpRubrics(type: CallType): List<AgirRubric> = when (type) {
    CallType.GREVE -> listOf(AgirRubrics.STRIKE, AgirRubrics.HELP, AgirRubrics.SOLIDARITY)
    CallType.MANIFESTER, CallType.BLOQUER -> listOf(AgirRubrics.MANIFESTATION, AgirRubrics.KITS)
    CallType.SOUTENIR, CallType.COLLECTE, CallType.BENEVOLES -> listOf(AgirRubrics.HELP, AgirRubrics.SOLIDARITY)
    CallType.TEMOINS -> listOf(AgirRubrics.MANIFESTATION, AgirRubrics.KITS)
    else -> listOf(AgirRubrics.FEDERER, AgirRubrics.KITS)
}

/**
 * The page of a call, decluttered (D-245, D-246): the place of its cover, the type and the time left
 * in the colour of its meaning, the title, who calls, the key figures of its type, its kitty when it
 * has one, the summary shown whole and the long text behind « Tout lire », ONE filled button for the
 * answer (kept on the device, AP-03), the secondary actions as icons (share, poster, reminder,
 * report), then where and when, the practical information of its type (AP-10), the links behind the
 * « Vous quittez PPF » warning, the tools that help, the news, who supports it, what makes it grow
 * (AP-07) and, for its author, the closing (AP-09).
 */
@Composable
internal fun CallDetail(
    call: Call,
    library: CallsLibrary,
    accountKey: String?,
    compact: Boolean,
    onBack: (() -> Unit)?,
    verified: Boolean,
    onCreateEvent: ((Call) -> Unit)?,
    onCreateDemand: ((Call) -> Unit)?,
    onOpenLink: (url: String, fundraising: Boolean) -> Unit,
    onClose: (Call) -> Unit,
    closeOutcome: CallSendOutcome?,
    modifier: Modifier = Modifier,
    onMakePoster: ((Call) -> Unit)? = null,
    /** The key of the account, to read the names signed up to the slots of the user's own call (AP-11). */
    messagingSigner: MessagingSigner? = null,
    /** The signer of the account: the author of a call removes a fake signup to its slots (AP-11). */
    eventSigner: EventSigner? = null,
) {
    val palette = PpfTheme.palette
    val now = library.now()
    val own = library.ownCall(call)
    val extras = callExtras(call)
    val meaning = callMeaning(call.type)
    val help = LocalCallHelp.current
    val padding = if (compact) 20.dp else 24.dp
    var sharing by remember(call.address) { mutableStateOf(false) }
    var reporting by remember(call.address) { mutableStateOf(false) }
    val published = own == null || own.state == OwnDemandState.PUBLISHED

    Column(modifier.background(palette.surface0).verticalScroll(rememberScrollState()).testTag(CallTags.DETAIL)) {
        Column(Modifier.readingWidth()) {
            Row(Modifier.padding(start = if (onBack != null) 4.dp else padding, end = 8.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (onBack != null) {
                    PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.appels_back), onBack, Modifier.testTag(CallTags.DETAIL_BACK), tint = palette.ink)
                    Spacer(Modifier.width(4.dp))
                }
                Text(stringResource(Res.string.appel_page_title), style = MaterialTheme.typography.titleMedium, color = palette.ink, modifier = Modifier.weight(1f))
                PpfIconButton(Lucide.Share2, stringResource(Res.string.appel_action_share), { sharing = true }, Modifier.testTag(CallTags.SHARE_TOP), tint = palette.ink)
            }
            // On a phone the cover runs edge to edge; on wider windows it keeps the margins and round corners of the page.
            val coverModifier = if (compact) Modifier else Modifier.padding(horizontal = padding).clip(RoundedCornerShape(20.dp))
            PpfCoverPlaceholder(meaning, typeIcon(call.type), coverModifier.testTag(CallTags.DETAIL_COVER), height = if (compact) 168.dp else 200.dp)

            Column(Modifier.padding(horizontal = padding, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                Column {
                    val due = call.dueAt?.takeIf { call.isOpen }
                    PpfMeaningLabel(meaning, meaningText(call, now), Modifier.testTag(if (due != null) CallTags.COUNTDOWN else CallTags.DETAIL_LABEL))
                    Spacer(Modifier.height(6.dp))
                    Text(shownTitle(call), style = MaterialTheme.typography.headlineSmall, color = palette.ink, modifier = Modifier.testTag(CallTags.DETAIL_TITLE).semantics { heading() })
                    if (own != null) {
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(ownStateLabel(own.state)), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, modifier = Modifier.testTag(CallTags.OWN_STATE + own.state.name.lowercase()))
                    }
                }
                Organiser(call, verified || extras?.organiserVerified == true)
                own?.reason?.takeIf { own.state == OwnDemandState.NOT_PUBLISHED }?.let { reason ->
                    InfoBox(Lucide.Info) { Text(stringResource(Res.string.appels_own_reason, reason), style = MaterialTheme.typography.bodyMedium) }
                }
                closeOutcome?.let { CloseOutcomeBox(it) }

                val figures = callFigures(call, extras, now).take(3).map { figureWords(it) }
                if (figures.isNotEmpty()) {
                    Column {
                        PpfKeyFigures(figures, Modifier.testTag(CallTags.FIGURES))
                        // No public counter of answers exists yet: said once, where a gauge would be expected.
                        if (call.goal != null && extras?.participants == null) {
                            Spacer(Modifier.height(8.dp))
                            Text(stringResource(Res.string.appels_no_progress), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.testTag(CallTags.GOAL))
                        }
                    }
                }
                extras?.kitty?.let { Kitty(it, onGive = help?.let { open -> { open(AgirRubrics.SOLIDARITY) } }) }

                val reading = remember(call.event.id) { callReading(call) }
                SelectionContainer {
                    PpfSummaryThenFull(
                        summaryTitle = stringResource(Res.string.appel_summary_title),
                        summary = reading.summary,
                        fullText = reading.fullText,
                        readAllLabel = pluralStringResource(Res.plurals.appel_read_all, reading.minutes, reading.minutes),
                        readLessLabel = stringResource(Res.string.appel_read_less),
                        modifier = Modifier.testTag(CallTags.READING),
                    )
                }
                call.report?.let { report ->
                    Callout(CalloutType.EN_BREF, title = stringResource(Res.string.appels_section_report), modifier = Modifier.testTag(CallTags.REPORT)) {
                        SelectionContainer { Text(report, style = MaterialTheme.typography.bodyLarge) }
                    }
                }

                Answer(call, library)
                Actions(
                    call = call,
                    library = library,
                    now = now,
                    onShare = { sharing = true },
                    // AG-61: a poster of a published, open call; it publishes nothing.
                    onMakePoster = onMakePoster?.takeIf { call.isOpen && published },
                    onReport = { reporting = true },
                )

                val isAuthor = accountKey != null && call.author == accountKey
                SlotsCard(call, library.slots, messagingSigner?.takeIf { isAuthor }, eventSigner?.takeIf { isAuthor }, published = published)
                if (call.type == CallType.TEMOINS) {
                    InfoBox(Lucide.ShieldCheck) { Text(stringResource(Res.string.appels_witnesses_info), style = MaterialTheme.typography.bodyMedium) }
                }
                if (call.type.isBlockade) {
                    // D-199: the legal notice travels with every call to block.
                    Callout(CalloutType.ATTENTION, title = stringResource(Res.string.appels_blockade_title), modifier = Modifier.testTag(CallTags.BLOCKADE_NOTICE)) {
                        Text(stringResource(Res.string.appels_blockade_law), style = MaterialTheme.typography.bodyMedium)
                    }
                }

                WhenAndWhere(call)
                PracticalInformation(call, onOpenLink)
                if (call.type.isFundraising) {
                    InfoBox(Lucide.Heart) { Text(stringResource(Res.string.appels_fundraising_info), style = MaterialTheme.typography.bodyMedium) }
                }
                if (call.links.isNotEmpty()) {
                    Column {
                        call.links.forEachIndexed { index, link ->
                            val label = when (call.type) {
                                CallType.PETITION -> Res.string.appels_open_petition
                                CallType.COLLECTE -> Res.string.appels_open_fundraising
                                else -> Res.string.appels_open_link
                            }
                            PpfListRow(
                                title = stringResource(label),
                                detail = leavingHost(link),
                                icon = Lucide.Globe,
                                onClick = { onOpenLink(link, call.type.isFundraising) },
                                divider = index < call.links.lastIndex,
                                modifier = Modifier.testTag(CallTags.LINK + index),
                            )
                        }
                    }
                }

                if (help != null) {
                    Column {
                        PpfSectionHeader(stringResource(Res.string.appel_help_title))
                        val rubrics = helpRubrics(call.type)
                        rubrics.forEachIndexed { index, rubric ->
                            PpfListRow(
                                title = stringResource(rubric.title),
                                detail = stringResource(rubric.text),
                                icon = rubric.icon,
                                onClick = { help(rubric) },
                                divider = index < rubrics.lastIndex,
                                modifier = Modifier.testTag(CallTags.HELP + rubric.id),
                            )
                        }
                    }
                }
                extras?.news?.takeIf { it.isNotEmpty() }?.let { news ->
                    Column(Modifier.testTag(CallTags.NEWS)) {
                        PpfSectionHeader(stringResource(Res.string.appel_news_title))
                        news.forEachIndexed { index, item -> PpfInfoRow(item.title, detail = item.whenLabel, divider = index < news.lastIndex) }
                    }
                }
                extras?.let { Supporters(it) }

                Column {
                    PpfSectionHeader(stringResource(Res.string.appel_more_title))
                    if (onCreateEvent != null) {
                        PpfListRow(stringResource(Res.string.appels_make_event), { onCreateEvent(call) }, Modifier.testTag(CallTags.MAKE_EVENT), icon = Lucide.Calendar)
                    }
                    if (onCreateDemand != null) {
                        PpfListRow(stringResource(Res.string.appels_make_demand), { onCreateDemand(call) }, Modifier.testTag(CallTags.MAKE_DEMAND), icon = Lucide.ScrollText)
                    }
                    // The discussion room of a call (AP-06) waits for its specification.
                    PpfInfoRow(
                        title = stringResource(Res.string.appels_discuss),
                        detail = stringResource(Res.string.appels_discuss_soon),
                        icon = Lucide.MessagesSquare,
                        divider = false,
                        unavailable = true,
                        modifier = Modifier.testTag(CallTags.DISCUSS),
                    )
                }

                // Only a published call is closed: the server publishes its closing at once (decision of the owner, 2026-11-07).
                if (isAuthor && call.isOpen && own?.state == OwnDemandState.PUBLISHED) {
                    PpfTextButton(onClick = { onClose(call) }, text = stringResource(Res.string.appels_close), color = palette.accentInk, modifier = Modifier.testTag(CallTags.CLOSE))
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }

    if (sharing) ShareSheet(call, compact, onDismiss = { sharing = false })
    // S-38, D-234: any user may report the call to the team.
    if (reporting) ReportContentDialog(call.address.toString(), onDismiss = { reporting = false })
}

/** Who calls: an initial, the name of the organiser (or the key of the account), whether it is verified and where. */
@Composable
private fun Organiser(call: Call, verified: Boolean) {
    val palette = PpfTheme.palette
    val launchedBy = stringResource(Res.string.appels_launched_by, shortNpub(call.author))
    val organiser = organiserName(call)
    val name = organiser ?: launchedBy
    val detail = listOfNotNull(
        stringResource(Res.string.appels_verified_org).takeIf { verified },
        call.territory,
        launchedBy.takeIf { organiser != null },
    ).joinToString(" · ")
    Row(Modifier.fillMaxWidth().testTag(CallTags.ORGANISER).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.CenterVertically) {
        PpfInitial(organiser ?: call.territory)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall, color = palette.ink)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
        }
    }
}

/** The kitty of a call on the pale green of support: what is gathered, the goal, the gauge and the way to give. */
@Composable
private fun Kitty(kitty: CallKitty, onGive: (() -> Unit)?) {
    val palette = PpfTheme.palette
    val green = PpfMeaning.SUPPORT
    PpfTintBlock(Modifier.testTag(CallTags.KITTY), meaning = green) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(kitty.label.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall, color = palette.ink, modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.appel_percent, kitty.percent), style = MaterialTheme.typography.bodySmall, color = green.ink())
        }
        Spacer(Modifier.height(10.dp))
        PpfGauge(kitty.fraction, color = green.color(), track = palette.surface0)
        Spacer(Modifier.height(8.dp))
        Text(
            figureLine(listOf(euros(kitty.current) to stringResource(Res.string.appel_kitty_line, euros(kitty.goal)))),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.ink,
        )
        if (onGive != null) {
            Text(
                stringResource(Res.string.appel_kitty_give),
                style = MaterialTheme.typography.titleSmall,
                color = green.ink(),
                modifier = Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button, onClick = onGive)
                    .padding(top = 14.dp, bottom = 10.dp, end = 12.dp)
                    .testTag(CallTags.KITTY_GIVE),
            )
        }
    }
}

/** AP-03: the answer adapted to the type, kept on this device only. The one filled button of the page. */
@Composable
private fun Answer(call: Call, library: CallsLibrary) {
    val palette = PpfTheme.palette
    val responded = library.isResponded(call)
    Column {
        val testify = call.type.response == CallResponse.TESTIFY
        // "Je témoigne" opens "Témoigner" linked to this call (AG-07), where Agir plugs it in.
        val testifyHere = LocalTestify.current
        when {
            testify -> PpfPrimaryButton(
                { testifyHere?.invoke(call.address.toString(), call.displayTitle) },
                stringResource(responseResource(call.type.response)),
                enabled = testifyHere != null && call.isOpen,
                icon = Lucide.Eye,
                modifier = Modifier.fillMaxWidth().testTag(CallTags.ANSWER),
            )
            !call.isOpen && !responded -> PpfPrimaryButton({}, stringResource(responseResource(call.type.response)), enabled = false, modifier = Modifier.fillMaxWidth().testTag(CallTags.ANSWER))
            responded -> {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.testTag(CallTags.ANSWER_DONE)) {
                    Icon(Lucide.CircleCheck, contentDescription = null, tint = palette.success, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(Res.string.appels_answer_done), style = MaterialTheme.typography.bodyLarge, color = palette.success)
                }
                PpfTextButton({ library.toggleResponse(call) }, stringResource(Res.string.appels_answer_withdraw), Modifier.testTag(CallTags.ANSWER_WITHDRAW))
            }
            else -> PpfPrimaryButton({ library.toggleResponse(call) }, stringResource(responseResource(call.type.response)), modifier = Modifier.fillMaxWidth().testTag(CallTags.ANSWER))
        }
        Spacer(Modifier.height(6.dp))
        val note = when {
            testify && testifyHere != null -> Res.string.temoignages_call_note
            testify -> Res.string.appels_answer_testify_soon
            !call.isOpen -> Res.string.appels_answer_closed
            else -> Res.string.appels_answer_private
        }
        Text(stringResource(note), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.testTag(CallTags.ANSWER_NOTE))
        // The testimonies the team published in answer to this call (AG-07), where Agir plugs them in.
        if (testify) {
            Spacer(Modifier.height(16.dp))
            PublishedTestimoniesForCall(call.address.toString())
        }
    }
}

/** The secondary actions, as icons with a short label: share, poster, reminder, report. */
@Composable
private fun Actions(call: Call, library: CallsLibrary, now: Long, onShare: () -> Unit, onMakePoster: ((Call) -> Unit)?, onReport: () -> Unit) {
    val palette = PpfTheme.palette
    // « Me le rappeler »: the day before and two hours before, on the device only, like the events of the agenda (S-98).
    val reminders = library.slots.reminders
    val owner = "agir:appel:${call.address}"
    val due = call.dueAt?.takeIf { call.isOpen }
    val times = due?.let { eventReminderTimes(it, now) }.orEmpty()
    var reminded by remember(owner) { mutableStateOf(reminders?.upcomingOf(owner, now)?.isNotEmpty() == true) }
    val dayBefore = stringResource(Res.string.event_reminder_day_before)
    val soon = stringResource(Res.string.event_reminder_soon)
    Column {
        Row(Modifier.fillMaxWidth()) {
            PpfActionIcon(Lucide.Share2, stringResource(Res.string.appel_action_share), onShare, Modifier.weight(1f).testTag(CallTags.SHARE))
            if (onMakePoster != null) {
                PpfActionIcon(Lucide.Printer, stringResource(Res.string.appel_action_poster), { onMakePoster(call) }, Modifier.weight(1f).testTag(PosterTags.MAKE))
            }
            if (reminders != null && due != null && (times.isNotEmpty() || reminded)) {
                PpfActionIcon(
                    icon = Lucide.Bell,
                    label = stringResource(if (reminded) Res.string.appel_action_reminded else Res.string.appel_action_remind),
                    onClick = {
                        if (reminded) {
                            reminders.dropPlan(owner)
                            reminded = false
                        } else {
                            times.forEach { at ->
                                val detail = if (due - at > 3 * 3_600) dayBefore else soon
                                reminders.schedule(Reminder("$owner:$at", owner, NotificationCategory.MOBILISATIONS, call.displayTitle, detail, dueAt = at, createdAt = now))
                            }
                            reminded = true
                        }
                    },
                    modifier = Modifier.weight(1f).testTag(CallTags.REMIND),
                    active = reminded,
                )
            }
            PpfActionIcon(Lucide.Flag, stringResource(Res.string.appel_action_report), onReport, Modifier.weight(1f).testTag(CallTags.REPORT_ACTION))
        }
        if (reminded) {
            Text(stringResource(Res.string.appel_reminder_on), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle, modifier = Modifier.padding(top = 4.dp).testTag(CallTags.REMIND_NOTE))
        }
    }
}

/** The place and the dates of a call (start and end, deadline), as plain lines. */
@Composable
private fun WhenAndWhere(call: Call) {
    val lines = buildList {
        call.location?.let { add(Lucide.MapPin to it) }
        val start = call.start
        val end = call.end
        if (start != null) add(Lucide.Calendar to if (end != null) stringResource(Res.string.appels_period, parisDateTime(start), parisDateTime(end)) else stringResource(Res.string.appels_starts_on, parisDateTime(start)))
        call.deadline?.let { add(Lucide.Clock to stringResource(Res.string.appels_due_on, parisDateTime(it))) }
    }
    if (lines.isEmpty()) return
    Column {
        PpfSectionHeader(stringResource(Res.string.appel_when_where))
        Spacer(Modifier.height(4.dp))
        lines.forEach { (icon, text) ->
            Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.Top) {
                Icon(icon, contentDescription = null, tint = PpfTheme.palette.inkMuted, modifier = Modifier.padding(top = 2.dp).size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(text, style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.ink)
            }
        }
    }
}

/** The specific fields of the type, labelled; a source that is a link opens behind the warning. */
@Composable
private fun PracticalInformation(call: Call, onOpenLink: (String, Boolean) -> Unit) {
    val specific = CallFields.specific(call.type).filter { it.kind != CallFieldKind.DATE_TIME }
    val shown = specific.mapNotNull { field -> call.fields[field.tag]?.let { field to it } }
    if (shown.isEmpty()) return
    Column {
        PpfSectionHeader(stringResource(Res.string.appels_section_details))
        shown.forEachIndexed { index, (field, value) ->
            Spacer(Modifier.height(if (index == 0) 4.dp else 12.dp))
            Text(stringResource(fieldLabelResource(field.tag, call.type)), style = MaterialTheme.typography.bodySmall, color = PpfTheme.palette.inkMuted)
            val text = when (field.kind) {
                CallFieldKind.CHOICE -> choiceLabelResource(field.tag, value)?.let { stringResource(it) } ?: value
                CallFieldKind.FLAG -> stringResource(Res.string.appels_remote_yes)
                CallFieldKind.NUMBER -> value.toLongOrNull()?.let(::frenchNumber) ?: value
                else -> value
            }
            SelectionContainer { Text(text, style = MaterialTheme.typography.bodyLarge, color = PpfTheme.palette.ink) }
            if (field.tag == CallFields.SOURCE && CallRules.isValidLink(value)) {
                PpfTextButton({ onOpenLink(value, false) }, stringResource(Res.string.appels_open_source), Modifier.testTag(CallTags.SOURCE_LINK))
            }
        }
    }
}

/** « Soutenu par 18 collectifs et 3 organisations vérifiées »: the initials, the count, and the list on demand. */
@Composable
private fun Supporters(extras: CallExtras) {
    val names = extras.collectives + extras.organisations
    if (names.isEmpty()) return
    val palette = PpfTheme.palette
    var open by rememberSaveable { mutableStateOf(false) }
    val title = pluralStringResource(Res.plurals.appel_supporters_collectives, extras.collectives.size, extras.collectives.size)
    val detail = extras.organisations.size.takeIf { it > 0 }?.let { pluralStringResource(Res.plurals.appel_supporters_organisations, it, it) }
    val toggle = stringResource(if (open) Res.string.appel_supporters_hide else Res.string.appel_supporters_show)
    Column {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.Button, onClickLabel = toggle) { open = !open }
                .padding(vertical = 8.dp)
                .testTag(CallTags.SUPPORTERS),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PpfInitialStack(names)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = palette.ink)
                if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
            Icon(if (open) Lucide.ChevronDown else Lucide.ChevronRight, contentDescription = null, tint = palette.borderStrong, modifier = Modifier.size(20.dp))
        }
        if (open) {
            Column(Modifier.testTag(CallTags.SUPPORTERS_LIST)) {
                names.forEachIndexed { index, name ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PpfInitial(name, size = 32.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(name, style = MaterialTheme.typography.bodyLarge, color = palette.ink)
                    }
                    if (index < names.lastIndex) androidx.compose.material3.HorizontalDivider(color = palette.border)
                }
            }
        }
    }
}

/** AP-07: the share kit, a text ready to copy, in a sheet from the bottom on phones. */
@Composable
private fun ShareSheet(call: Call, compact: Boolean, onDismiss: () -> Unit) {
    val palette = PpfTheme.palette
    // The suspending LocalClipboard needs a ClipEntry built by platform code; plain text is enough here.
    @Suppress("DEPRECATION")
    val clipboard = LocalClipboardManager.current
    var copied by remember(call.address) { mutableStateOf(false) }
    val share = shareText(call)
    AdaptivePanel(compact = compact, onDismiss = onDismiss, modifier = Modifier.testTag(CallTags.SHARE_PANEL)) { close ->
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Text(stringResource(Res.string.appels_share_title), style = MaterialTheme.typography.titleLarge, color = palette.ink, modifier = Modifier.padding(top = 16.dp).semantics { heading() })
            Text(stringResource(Res.string.appels_share_help), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            Spacer(Modifier.height(12.dp))
            PpfTintBlock(Modifier.testTag(CallTags.SHARE_TEXT)) {
                SelectionContainer { Text(share, style = MaterialTheme.typography.bodyMedium, color = palette.ink) }
            }
            Spacer(Modifier.height(12.dp))
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            PpfTextButton(close, stringResource(Res.string.appel_share_close), Modifier.testTag(CallTags.SHARE_CLOSE))
            Spacer(Modifier.weight(1f))
            PpfPrimaryButton(
                onClick = {
                    clipboard.setText(AnnotatedString(share))
                    copied = true
                },
                text = stringResource(if (copied) Res.string.appels_share_copied else Res.string.appels_share_copy),
                icon = if (copied) Lucide.Check else Lucide.Copy,
                modifier = Modifier.testTag(CallTags.SHARE_COPY),
            )
        }
    }
}

/** The text of the share kit: title, summary, territory, date, and where to find the call. No link to a third party. */
@Composable
private fun shareText(call: Call): String {
    val lines = buildList {
        add(call.displayTitle)
        call.summary?.let { add(it) }
        add(stringResource(Res.string.appels_share_territory, call.territory))
        dueLabel(call.deadline, call.start)?.let { add(it) }
        call.location?.let { add(it) }
        add(stringResource(Res.string.appels_share_footer))
    }
    return lines.joinToString("\n")
}

@Composable
private fun CloseOutcomeBox(outcome: CallSendOutcome) {
    val text = when (outcome) {
        CallSendOutcome.PUBLISHED -> Res.string.appels_close_done
        CallSendOutcome.SENT_FOR_REVIEW -> Res.string.appels_close_review
        CallSendOutcome.WAITING_FOR_SERVER -> Res.string.appels_close_waiting
        CallSendOutcome.REFUSED -> Res.string.appels_close_refused
        CallSendOutcome.FAILED -> Res.string.appels_close_failed
    }
    InfoBox(Lucide.Info, Modifier.testTag(CallTags.CLOSE_OUTCOME)) { Text(stringResource(text), style = MaterialTheme.typography.bodyMedium) }
}

/**
 * "Vous quittez PPF" (AP-08, point of attention 12): the host of the page, the safe choice first
 * and most visible ("Rester sur PPF"), then "Ouvrir la page". For a fundraising, a word on fake ones.
 */
@Composable
internal fun LeaveDialog(link: LeavingLink, onStay: () -> Unit, onDone: () -> Unit) {
    LeavePpfDialog(
        url = link.url,
        title = stringResource(Res.string.appels_leave_title),
        text = stringResource(Res.string.appels_leave_text, leavingHost(link.url)),
        stayLabel = stringResource(Res.string.appels_leave_stay),
        openLabel = stringResource(Res.string.appels_leave_open),
        onStay = onStay,
        onDone = onDone,
        tags = LeaveDialogTags(CallTags.LEAVE_DIALOG, CallTags.LEAVE_STAY, CallTags.LEAVE_OPEN),
        note = if (link.fundraising) stringResource(Res.string.appels_leave_fundraising) else null,
    )
}

/** AP-09: the report of a closing, then "Garder l'appel ouvert" first and "Clore l'appel" second. */
@Composable
internal fun CloseDialog(call: Call, signer: EventSigner?, library: CallsLibrary, onKeep: () -> Unit, onClosed: (CallSendOutcome) -> Unit) {
    val palette = PpfTheme.palette
    val scope = rememberCoroutineScope()
    var report by remember(call.address) { mutableStateOf("") }
    var working by remember(call.address) { mutableStateOf(false) }
    val issues = CallRules.checkReport(report)
    val canPublish = LocalCanPublish.current
    AlertDialog(
        onDismissRequest = { if (!working) onKeep() },
        containerColor = palette.surface2,
        titleContentColor = palette.ink,
        textContentColor = palette.inkMuted,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.testTag(CallTags.CLOSE_DIALOG),
        title = { Text(stringResource(Res.string.appels_close_title), style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(Res.string.appels_close_text), style = MaterialTheme.typography.bodyMedium)
                PpfTextField(
                    value = report,
                    onValueChange = { report = it },
                    placeholder = stringResource(Res.string.appels_close_placeholder),
                    modifier = Modifier.fillMaxWidth().testTag(CallTags.CLOSE_REPORT),
                    minLines = 4,
                )
                Text(stringResource(Res.string.appels_counter, report.trim().length, CallRules.REPORT_MAX), style = MaterialTheme.typography.bodySmall, color = palette.inkSubtle)
                issues.forEach { Text(issueText(it, call.type), style = MaterialTheme.typography.bodySmall, color = palette.accentInk) }
                // The report is published: a compromised account no longer closes its call (S-146).
                PublishBlockedNotice()
            }
        },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PpfPrimaryButton(onClick = onKeep, text = stringResource(Res.string.appels_close_keep), enabled = !working, modifier = Modifier.fillMaxWidth().testTag(CallTags.CLOSE_KEEP))
                PpfTextButton(
                    onClick = {
                        val author = signer ?: return@PpfTextButton
                        working = true
                        scope.launch {
                            val outcome = library.closeCall(author, call, report)
                            working = false
                            onClosed(outcome)
                        }
                    },
                    text = stringResource(Res.string.appels_close_confirm),
                    enabled = canPublish && signer != null && issues.isEmpty() && !working,
                    color = palette.accentInk,
                    modifier = Modifier.testTag(CallTags.CLOSE_CONFIRM),
                )
            }
        },
    )
}

/** A warning before a change that cannot be undone, the safe choice first and most visible. */
@Composable
internal fun SafeDialog(title: String, text: String, keepLabel: String, confirmLabel: String, onKeep: () -> Unit, onConfirm: () -> Unit) {
    val palette = PpfTheme.palette
    AlertDialog(
        onDismissRequest = onKeep,
        containerColor = palette.surface2,
        titleContentColor = palette.ink,
        textContentColor = palette.inkMuted,
        shape = MaterialTheme.shapes.medium,
        icon = { Icon(Lucide.TriangleExclamationPoint, contentDescription = null, tint = palette.warning) },
        title = { Text(title, style = MaterialTheme.typography.titleMedium) },
        text = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PpfPrimaryButton(onClick = onKeep, text = keepLabel, modifier = Modifier.fillMaxWidth().testTag(CallTags.KEEP))
                PpfTextButton(onClick = onConfirm, text = confirmLabel, color = palette.accentInk, modifier = Modifier.testTag(CallTags.CONFIRM))
            }
        },
    )
}
