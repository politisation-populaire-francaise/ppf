package org.politisationpopulairefrancaise.ui.notifications

import org.politisationpopulairefrancaise.ui.components.readingWidth
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.politisationpopulairefrancaise.core.WindowClass
import org.politisationpopulairefrancaise.core.WindowWidthClass
import org.politisationpopulairefrancaise.core.notifications.AccountAlerts
import org.politisationpopulairefrancaise.core.notifications.NotificationCategory
import org.politisationpopulairefrancaise.core.notifications.NotificationEntry
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.core.voir.parlement.VoteAlertCodes
import org.politisationpopulairefrancaise.ui.components.PpfIconButton
import org.politisationpopulairefrancaise.ui.components.PpfIconDisc
import org.politisationpopulairefrancaise.ui.components.PpfLinkWord
import org.politisationpopulairefrancaise.ui.components.PpfMeaning
import org.politisationpopulairefrancaise.ui.components.PpfStateMessage
import org.politisationpopulairefrancaise.ui.components.PpfTabs
import org.politisationpopulairefrancaise.ui.components.PpfTextButton
import org.politisationpopulairefrancaise.ui.components.SystemBack
import org.politisationpopulairefrancaise.ui.components.shortNpub
import org.politisationpopulairefrancaise.ui.icons.Lucide
import org.politisationpopulairefrancaise.ui.messages.listTimeLabel
import org.politisationpopulairefrancaise.ui.resources.*
import org.politisationpopulairefrancaise.ui.theme.PpfTheme

/** Test tags of the notification centre. */
object NotificationCenterTags {
    const val SCREEN = "notification-center"
    const val BACK = "notification-center-back"
    const val ENTRY = "notification-entry-" // followed by the entry id
    const val UNREAD = "notification-unread-" // followed by the entry id
    const val MARK_ALL = "notification-center-mark-all"
    const val CLEAR = "notification-center-clear"
    const val CLEAR_CONFIRM = "notification-center-clear-confirm"
    const val CLEAR_CANCEL = "notification-center-clear-cancel"
    const val EMPTY = "notification-center-empty"
    const val SETTINGS = "notification-center-settings"
    const val KIND = "notification-kind-" // followed by "all" or the name of the category in lowercase
    const val DAY = "notification-day-" // followed by the name of the group in lowercase
    const val KIND_EMPTY = "notification-kind-empty"
}

private fun NotificationCategory.icon(): ImageVector = when (this) {
    NotificationCategory.MESSAGES -> Lucide.MessageCircle
    NotificationCategory.MOBILISATIONS -> Lucide.Megaphone
    NotificationCategory.VOTES -> Lucide.Vote
    NotificationCategory.FOLLOWED -> Lucide.Bookmark
    NotificationCategory.TEAM -> Lucide.ShieldCheck
    NotificationCategory.ACCOUNT -> Lucide.KeyRound
}

/** Red for the mobilisations, blue for what is political or said to the person, neutral for the rest (D-245). */
private fun NotificationCategory.meaning(): PpfMeaning? = when (this) {
    NotificationCategory.MOBILISATIONS -> PpfMeaning.URGENT
    NotificationCategory.MESSAGES, NotificationCategory.VOTES -> PpfMeaning.POLITICS
    else -> null
}

private fun NotificationDay.label() = when (this) {
    NotificationDay.TODAY -> Res.string.notif_day_today
    NotificationDay.YESTERDAY -> Res.string.notif_day_yesterday
    NotificationDay.THIS_WEEK -> Res.string.notif_day_week
    NotificationDay.OLDER -> Res.string.notif_day_older
}

/**
 * The notification centre (S-24), decluttered (D-245): what the device notified, newest first, as
 * simple rows grouped by day, with a dot (and the words « Non lu » for screen readers) on the
 * unread ones. The kinds are text tabs; « Tout marquer comme lu » is a text link; the settings are
 * behind the wheel. Tapping an entry marks it read and [onOpen] opens what it points to when the
 * application knows the way. Kept on the device only. The system's back closes it.
 */
@Composable
fun NotificationCenterScreen(
    center: NotificationCenterState,
    windowClass: WindowClass,
    onBack: () -> Unit,
    onOpen: (NotificationEntry) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
    /** The clock, for the groups by day; the tests give their own. */
    now: Long = currentEpochSeconds(),
) {
    val palette = PpfTheme.palette
    val compact = windowClass.width == WindowWidthClass.COMPACT
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    var kindName by rememberSaveable { mutableStateOf<String?>(null) }
    SystemBack(enabled = true, onBack = onBack)
    // The kinds that have something to show, in the order of the settings; « Toutes » first.
    val kinds = remember(center.entries) { NotificationCategory.entries.filter { category -> center.entries.any { it.category == category } } }
    val kind = kinds.firstOrNull { it.name == kindName }
    val shown = remember(center.entries, kind) { if (kind == null) center.entries else center.entries.filter { it.category == kind } }
    val groups = remember(shown, now) { NotificationDay.group(shown, now) }

    Column(
        modifier = modifier.fillMaxSize().background(palette.surface0).verticalScroll(rememberScrollState())
            .padding(horizontal = if (compact) 20.dp else 24.dp, vertical = 8.dp),
    ) {
        Column(Modifier.readingWidth().testTag(NotificationCenterTags.SCREEN)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PpfIconButton(Lucide.ArrowLeft, stringResource(Res.string.notif_center_back), onBack, Modifier.testTag(NotificationCenterTags.BACK), tint = palette.ink)
                Spacer(Modifier.width(4.dp))
                Text(
                    stringResource(Res.string.notif_center_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = palette.ink,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                PpfIconButton(Lucide.Settings, stringResource(Res.string.notif_center_settings), onSettings, Modifier.testTag(NotificationCenterTags.SETTINGS), tint = palette.ink)
            }
            if (center.entries.isEmpty()) {
                // Nothing yet: one icon, one sentence, one action (everything is off at first, principle 10).
                PpfStateMessage(
                    icon = Lucide.Bell,
                    title = stringResource(Res.string.notif_center_empty_title),
                    sentence = stringResource(Res.string.notif_intro),
                    actionLabel = stringResource(Res.string.notif_center_settings),
                    onAction = onSettings,
                    filled = true,
                    modifier = Modifier.padding(top = 48.dp).testTag(NotificationCenterTags.EMPTY),
                )
                return@Column
            }
            if (kinds.size > 1) {
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
                    PpfTabs(
                        labels = listOf(stringResource(Res.string.notif_kind_all)) + kinds.map { stringResource(it.label()) },
                        selected = if (kind == null) 0 else kinds.indexOf(kind) + 1,
                        onSelect = { index -> kindName = kinds.getOrNull(index - 1)?.name },
                        tagFor = { index -> NotificationCenterTags.KIND + (kinds.getOrNull(index - 1)?.name?.lowercase() ?: "all") },
                    )
                }
                HorizontalDivider(color = palette.border)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Nothing left to mark: the link stays in its place, muted, and does nothing.
                PpfLinkWord(
                    stringResource(Res.string.notif_center_mark_all),
                    onClick = center::markAllRead,
                    modifier = Modifier.testTag(NotificationCenterTags.MARK_ALL),
                    muted = center.unreadCount == 0L,
                )
                Spacer(Modifier.weight(1f))
                PpfLinkWord(stringResource(Res.string.notif_center_clear), onClick = { confirmClear = true }, modifier = Modifier.testTag(NotificationCenterTags.CLEAR), muted = true)
            }
            if (shown.isEmpty()) {
                PpfStateMessage(icon = Lucide.Bell, sentence = stringResource(Res.string.notif_kind_empty), modifier = Modifier.testTag(NotificationCenterTags.KIND_EMPTY))
            }
            groups.forEach { (day, entries) ->
                val unread = entries.count { !it.read }
                val dayLabel = stringResource(day.label())
                Text(
                    text = if (unread > 0) stringResource(Res.string.notif_day_with_unread, dayLabel, pluralStringResource(Res.plurals.notif_unread_count, unread, unread)) else dayLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.inkMuted,
                    modifier = Modifier.padding(top = 16.dp, bottom = 2.dp).semantics { heading() }.testTag(NotificationCenterTags.DAY + day.name.lowercase()),
                )
                entries.forEachIndexed { index, entry ->
                    EntryRow(entry, center.showDetails, now, divider = index < entries.lastIndex) { onOpen(entry) }
                }
            }
            Row(Modifier.padding(top = 20.dp, bottom = 16.dp), verticalAlignment = Alignment.Top) {
                Icon(Lucide.Lock, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.padding(top = 2.dp).size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(Res.string.notif_center_kept), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = palette.surface2,
            titleContentColor = palette.ink,
            textContentColor = palette.inkMuted,
            shape = MaterialTheme.shapes.medium,
            icon = { Icon(Lucide.TriangleExclamationPoint, contentDescription = null, tint = palette.warning) },
            title = { Text(stringResource(Res.string.notif_center_clear_title), style = MaterialTheme.typography.titleMedium) },
            text = { Text(stringResource(Res.string.notif_center_clear_text), style = MaterialTheme.typography.bodyLarge) },
            dismissButton = {
                TextButton(onClick = { confirmClear = false }, modifier = Modifier.testTag(NotificationCenterTags.CLEAR_CANCEL)) {
                    Text(stringResource(Res.string.notif_center_cancel), color = palette.brand)
                }
            },
            confirmButton = {
                TextButton(onClick = { confirmClear = false; center.clearAll() }, modifier = Modifier.testTag(NotificationCenterTags.CLEAR_CONFIRM)) {
                    Text(stringResource(Res.string.notif_center_clear_confirm), color = palette.accentInk)
                }
            },
        )
    }
}

@Composable
private fun EntryRow(entry: NotificationEntry, showDetails: Boolean, now: Long, divider: Boolean, onClick: () -> Unit) {
    val palette = PpfTheme.palette
    // A private message names its sender and shows an excerpt only if the user allowed details.
    val (title, detail) = when (entry.category) {
        NotificationCategory.MESSAGES ->
            if (showDetails) stringResource(Res.string.notif_center_message_from, shortNpub(entry.title)) to entry.detail
            else stringResource(Res.string.notif_center_message_generic) to null
        // The account's alerts (S-146) carry a fixed code, translated here; the detail is at most a key.
        NotificationCategory.ACCOUNT -> when (entry.title) {
            AccountAlerts.PHRASE_CHECK ->
                stringResource(Res.string.notif_center_account_phrase) to stringResource(Res.string.notif_center_account_phrase_detail)
            AccountAlerts.OWN_COMPROMISED ->
                stringResource(Res.string.notif_center_account_own) to stringResource(Res.string.notif_center_account_own_detail)
            AccountAlerts.CONTACT_COMPROMISED ->
                stringResource(Res.string.notif_center_account_contact) to
                    stringResource(Res.string.notif_center_account_contact_detail, shortNpub(entry.detail.orEmpty()))
            else -> entry.title to entry.detail
        }
        // « Mes élus ont voté » (VO-34): a fixed title; the followed word only if the user allowed details.
        NotificationCategory.VOTES -> when (entry.title) {
            VoteAlertCodes.MY_OFFICIALS -> {
                val count = entry.detail?.toIntOrNull() ?: 0
                stringResource(Res.string.voir_alert_title) to pluralStringResource(Res.plurals.voir_alert_my_officials, count, count)
            }
            VoteAlertCodes.WORD ->
                stringResource(Res.string.voir_alert_title) to
                    (entry.detail?.takeIf { showDetails }?.let { stringResource(Res.string.voir_alert_word, it) } ?: stringResource(Res.string.voir_alert_word_generic))
            else -> entry.title to entry.detail
        }
        else -> entry.title to entry.detail
    }
    // A simple row: the icon of its kind in a pale disc, the title (bold while unread), the detail, the hour and the dot.
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag(NotificationCenterTags.ENTRY + entry.id)
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = 56.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.Top,
        ) {
            // The kind is said in words to a screen reader: the icon alone would not tell it.
            val kind = stringResource(entry.category.label())
            PpfIconDisc(entry.category.icon(), Modifier.semantics { contentDescription = kind }, meaning = entry.category.meaning())
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (entry.read) FontWeight.Normal else FontWeight.Bold,
                    color = palette.ink,
                )
                if (!detail.isNullOrBlank()) {
                    Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(listTimeLabel(entry.createdAt, now), style = MaterialTheme.typography.bodySmall, color = palette.inkMuted)
                if (!entry.read) {
                    val unread = stringResource(Res.string.notif_center_unread)
                    Spacer(Modifier.height(6.dp))
                    // The dot says « Non lu » in words to screen readers: never the colour alone.
                    Box(
                        Modifier.size(10.dp).clip(CircleShape).background(palette.brand)
                            .semantics { contentDescription = unread }
                            .testTag(NotificationCenterTags.UNREAD + entry.id),
                    )
                }
            }
        }
        if (divider) HorizontalDivider(color = palette.border)
    }
}
