package org.politisationpopulairefrancaise.ui.notifications

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.notifications.NotificationEntry
import org.politisationpopulairefrancaise.core.notifications.Notifications
import org.politisationpopulairefrancaise.ui.AppDependencies

/**
 * The notification centre (S-24) as the screens need it: its entries, newest first, and the unread
 * count of the bell. Everything stays on the device.
 */
class NotificationCenterState(private val notifications: Notifications) {

    var entries: List<NotificationEntry> by mutableStateOf(emptyList())
        private set

    var unreadCount: Long by mutableStateOf(0)
        private set

    /** Whether the user allowed the sender and an excerpt of the messages to be shown. */
    var showDetails: Boolean by mutableStateOf(false)
        private set

    fun reload() {
        val center = notifications.center
        entries = center.entries()
        unreadCount = center.unreadCount()
        showDetails = notifications.settings.load().showDetails
    }

    fun markRead(id: String) {
        notifications.center.markRead(id)
        reload()
    }

    fun markAllRead() {
        notifications.center.markAllRead()
        reload()
    }

    /**
     * Empties the centre. Entry by entry, so that the sources keep how far they were read and the
     * same novelties do not come back at the next round.
     */
    fun clearAll() {
        val center = notifications.center
        center.entries().forEach { center.delete(it.id) }
        reload()
    }

    /**
     * One round while the application is open. It asks the server something only when a category is
     * enabled; otherwise it reads the device alone, for the account's alerts kept in the centre even
     * while their category is off (S-146).
     */
    suspend fun tick() {
        runCatching { withContext(Dispatchers.Default) { notifications.onWake() } }
        reload()
    }

    /** The account of this device was found compromised: the alert joins the centre at once. */
    suspend fun accountCompromised(account: String, detectedAt: Long) {
        runCatching { withContext(Dispatchers.Default) { notifications.accountCompromised(account, detectedAt) } }
        reload()
    }

    companion object {
        /** How often the open application looks for what is new (contract, section 5). */
        const val ROUND_PERIOD_MILLIS: Long = 60_000
    }
}

/**
 * The groups of the notification centre (D-245): today, yesterday, the five days before, and
 * everything older. The days are those of Paris, as everywhere in the application.
 */
enum class NotificationDay {
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    OLDER,
    ;

    companion object {
        fun of(createdAt: Long, now: Long): NotificationDay = when (ParisTime.epochDay(now) - ParisTime.epochDay(createdAt)) {
            // A clock that went back leaves an entry « in the future »: it is of today.
            in Long.MIN_VALUE..0L -> TODAY
            1L -> YESTERDAY
            in 2L..6L -> THIS_WEEK
            else -> OLDER
        }

        /** [entries] by group, the groups in the order of the enum, the entries in their own order (newest first); no empty group. */
        fun group(entries: List<NotificationEntry>, now: Long): List<Pair<NotificationDay, List<NotificationEntry>>> {
            val byDay = entries.groupBy { of(it.createdAt, now) }
            return NotificationDay.entries.mapNotNull { day -> byDay[day]?.let { day to it } }
        }
    }
}

/**
 * The centre for the whole run of the application, filled while it is open: one round at start,
 * then every [NotificationCenterState.ROUND_PERIOD_MILLIS], so the computer and the phones without a
 * distributor still get their notifications. Null without notifications.
 */
@Composable
fun rememberNotificationCenter(dependencies: AppDependencies): NotificationCenterState? {
    val notifications = dependencies.notifications
    val state = remember(notifications) { notifications?.let(::NotificationCenterState) }
    LaunchedEffect(state) {
        val center = state ?: return@LaunchedEffect
        while (true) {
            center.tick()
            delay(NotificationCenterState.ROUND_PERIOD_MILLIS)
        }
    }
    return state
}
