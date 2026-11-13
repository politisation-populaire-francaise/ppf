package org.politisationpopulairefrancaise.server.moderation

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.politisationpopulairefrancaise.core.contact.ContentReports
import org.politisationpopulairefrancaise.core.contact.ReportReason
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.server.backoffice.isHexKey
import org.politisationpopulairefrancaise.server.backoffice.nowSeconds
import org.slf4j.Logger
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import javax.sql.DataSource
import kotlin.time.Duration

/**
 * The entry point of the alerts of an automated tool (cahier des charges, 5.6; contract of the back-office,
 * section 9). The future moderation model calls [raise]; nothing here calls a model.
 *
 * - `rouge` (serious and manifestly illegal): the content is masked for a time, until a member of the team decides;
 * - `orange` (borderline): the content is flagged and stays visible;
 * - the final decision is always human: an alert only puts the content in the queue `reports`, marked
 *   « outil automatisé »;
 * - an automated tool never reads the encrypted exchanges: an alert on one is refused ([AlertOutcome.Encrypted]).
 */
interface ModerationAlerts {
    fun raise(alert: AutomatedAlert): AlertOutcome
}

/** An alert of an automated tool on the public content at [contentAddress]. */
data class AutomatedAlert(
    val contentAddress: String,
    val level: AiLevel,
    val reason: ReportReason,
    /** The short name of the tool (shown to the team), for example `modele-moderation-1`. */
    val tool: String,
) {
    init {
        require(TOOL.matches(tool)) { "The name of the tool is a short identifier" }
    }

    private companion object {
        val TOOL = Regex("^[A-Za-z0-9 ._-]{1,60}$")
    }
}

sealed interface AlertOutcome {
    /** In the queue; [masked] says whether the content was masked for a time by this alert. */
    data class Filed(val itemId: UUID, val masked: Boolean) : AlertOutcome

    data object NotAContent : AlertOutcome

    data object Encrypted : AlertOutcome
}

/** What a report of the team led to. */
sealed interface TeamReportOutcome {
    data class Filed(val itemId: UUID) : TeamReportOutcome

    /** A stable code of [ModerationTexts.ERRORS]. */
    data class Refused(val code: String) : TeamReportOutcome
}

sealed interface DecisionResult {
    data object Done : DecisionResult

    data object NotFound : DecisionResult

    data object AlreadyDecided : DecisionResult
}

sealed interface AppealResult {
    data object Done : AppealResult

    data object NotFound : AppealResult

    data object NotLinked : AppealResult

    data object UnknownDecision : AppealResult

    /** The member took the contested decision: another one examines the appeal. */
    data object OwnDecision : AppealResult
}

/** The motives of a decision to hide or remove: the prohibitions of the content charter (cahier des charges, 9.3). */
enum class CharterMotive(val code: String, val label: String) {
    VIOLENCE("violence", "Appel ou incitation à la violence, aux crimes ou aux délits"),
    PERSONAL_DATA("donnees_personnelles", "Divulgation d’informations personnelles"),
    HARASSMENT("harcelement", "Harcèlement, menaces"),
    DEFAMATION("diffamation", "Diffamation"),
    HATE("haine", "Haine et discrimination"),
    CHILD_ABUSE_TERRORISM("pedocriminalite_terrorisme", "Contenu pédocriminel ou terroriste"),
    COPYRIGHT("droit_auteur", "Contenu protégé par le droit d’auteur, sans autorisation"),
    DELIBERATE_FALSEHOOD("fausse_information", "Fausse information délibérée"),
    OTHER("autre", "Autre motif (à préciser dans le texte)"),
    ;

    companion object {
        fun of(code: String?): CharterMotive? = entries.firstOrNull { it.code == code }
    }
}

/** A reported content with its open reports, as the queue shows it. */
data class ReportedItem(val item: ModerationItem, val tally: ReportTally) {
    val level: Int get() = ModerationPriority.level(tally, item.aiLevel)
    val deadline: Instant get() = ModerationPriority.deadline(item.createdAt, level)
}

/**
 * How urgent a reported content is (D-251): the red alerts of a tool and the reports « illicite » first. The deadlines
 * are goals of the team, counted from the first report, not legal deadlines.
 */
object ModerationPriority {
    fun level(tally: ReportTally, aiLevel: AiLevel?): Int {
        val reasons = tally.reasons.keys
        val base = when {
            aiLevel == AiLevel.ROUGE || ReportReason.ILLEGAL.wire in reasons -> 5
            ReportReason.HATE.wire in reasons || ReportReason.PERSONAL_DATA.wire in reasons -> 4
            aiLevel == AiLevel.ORANGE || ReportReason.DECEPTION.wire in reasons -> 3
            else -> 2
        }
        return if (tally.total >= MANY_REPORTS) minOf(5, base + 1) else base
    }

    fun deadline(firstReport: Instant, level: Int): Instant = firstReport.plusSeconds(
        when (level) {
            5 -> 24L * 3600
            4 -> 48L * 3600
            else -> 7L * 24 * 3600
        },
    )

    const val MANY_REPORTS: Int = 5
}

/**
 * The moderation of reported contents (contract of the back-office, section 9, step 2): one item per reported
 * content, whatever the origin of its reports (citizens, team, automated tool), a human decision (keep, hide,
 * remove), the appeals, the record of a transmission to PHAROS, and the alerts of the dashboard.
 *
 * The queues `reports` and `appeals` and the section `moderation` of the back-office call it; the journal of the
 * team is written by the base, never here. [postAlert] posts an alert on the dashboard (title, level, link) and
 * returns its id; null when no dashboard is plugged.
 */
class Moderation(
    dataSource: DataSource,
    private val clock: Clock = Clock.systemUTC(),
    private val postAlert: ((title: String, level: Int, link: String) -> UUID?)? = null,
) : ModerationAlerts {
    private val store = ModerationStore(dataSource)

    private fun now(): Instant = clock.nowSeconds()

    // Reading ------------------------------------------------------------------------------------------------

    /**
     * Takes in the contents the citizens reported since the last call (their cases of M30) and posts the alerts of the
     * dashboard still due: one per new content, one more for a first red alert, never two for the same thing.
     */
    @Synchronized
    fun refresh() {
        store.tx { connection -> store.syncUserReports(connection) }
        val poster = postAlert ?: return
        val due = store.read { connection -> withTallies(connection, store.needingAlert(connection)) }
        due.forEach { reported ->
            val red = reported.item.aiLevel == AiLevel.ROUGE
            val id = runCatching { poster(if (red) ModerationTexts.ALERT_RED else ModerationTexts.ALERT_NEW, reported.level, reportPath(reported.item.id)) }.getOrNull()
            if (id != null) store.tx { connection -> store.setAlert(connection, reported.item.id, id, red) }
        }
    }

    fun pendingCount(): Int {
        refresh()
        return store.read(store::countOpen)
    }

    /** The contents waiting for a decision: the most important first, then by deadline. */
    fun pending(): List<ReportedItem> {
        refresh()
        return store.read { connection -> withTallies(connection, store.openItems(connection, MAX_OPEN)) }
            .sortedWith(compareByDescending<ReportedItem> { it.level }.thenBy { it.deadline }.thenBy { it.item.id })
    }

    fun find(id: UUID): ReportedItem? = store.read { connection -> store.find(connection, id)?.let { withTallies(connection, listOf(it)).single() } }

    /** The last decisions, newest first. */
    fun recentDecisions(limit: Int = 30): List<ModerationItem> = store.read { store.decided(it, limit) }

    /** The public content in question, as stored: the team sees it even when the public does not any more. */
    fun contentOf(item: ModerationItem): SignedEvent? = store.read { store.event(it, item.address) }

    fun teamNotes(itemId: UUID): List<String> = store.read { store.teamNotes(it, itemId) }

    private fun withTallies(connection: java.sql.Connection, items: List<ModerationItem>): List<ReportedItem> {
        val tallies = store.tallies(connection, items)
        return items.map { ReportedItem(it, tallies[it.id] ?: ReportTally()) }
    }

    // Reports of the team and of the automated tools -------------------------------------------------------------

    /**
     * A moderator reports a content from the back-office: [input] is the id of the content (64 hexadecimal
     * characters) or its address. The content joins the queue; nothing is hidden.
     */
    fun reportByTeam(reporter: UUID, input: String, reason: ReportReason?, note: String?): TeamReportOutcome {
        if (reason == null) return TeamReportOutcome.Refused("bad_reason")
        val typed = input.trim()
        val address = store.read { connection ->
            when {
                isHexKey(typed) -> store.addressOfEvent(connection, typed)
                ContentReports.isContentAddress(typed) && store.event(connection, typed) != null -> typed
                else -> null
            }
        } ?: return TeamReportOutcome.Refused("bad_address")
        if (isEncrypted(address)) return TeamReportOutcome.Refused("encrypted")
        val text = note?.trim()?.take(MAX_NOTE)?.ifEmpty { null }
        val id = store.tx { connection ->
            val item = store.openItem(connection, address, now())
            store.addReport(connection, item.id, ReportOrigin.TEAM, reason.wire, null, reporter, text, now())
            item.id
        }
        refresh()
        return TeamReportOutcome.Filed(id)
    }

    override fun raise(alert: AutomatedAlert): AlertOutcome {
        val address = alert.contentAddress.trim()
        if (!ContentReports.isContentAddress(address)) return AlertOutcome.NotAContent
        if (isEncrypted(address)) return AlertOutcome.Encrypted
        val now = now()
        val outcome = store.tx { connection ->
            val item = store.openItem(connection, address, now)
            if (!store.hasAiReport(connection, item.id, alert.reason.wire, alert.level)) {
                store.addReport(connection, item.id, ReportOrigin.AI, alert.reason.wire, alert.level, null, alert.tool, now)
            }
            if (item.aiLevel != AiLevel.ROUGE && item.aiLevel != alert.level) store.setAiLevel(connection, item.id, alert.level)
            // Red masks for a time, unless a human already said to keep this content online: the human word stays.
            val mask = alert.level == AiLevel.ROUGE && item.withheld == null && !store.humanKept(connection, address)
            if (mask) store.withhold(connection, item, WithheldState.PROVISIONAL, now)
            AlertOutcome.Filed(item.id, mask)
        }
        refresh()
        return outcome
    }

    // Decisions --------------------------------------------------------------------------------------------------

    /**
     * The human decision on a reported content. `keep` serves it again if a red alert had masked it; `hide` and
     * `remove` stop serving it (the event stays stored for the proof and the appeal). The cases of the citizens who
     * reported it are closed, and the alerts of the dashboard about it leave.
     */
    fun decide(itemId: UUID, decision: ModerationDecision, motive: CharterMotive?, reason: String?, actor: UUID): DecisionResult {
        val now = now()
        return store.tx { connection ->
            val item = store.find(connection, itemId, lock = true) ?: return@tx DecisionResult.NotFound
            if (!item.open) return@tx DecisionResult.AlreadyDecided
            val answered = store.tallies(connection, listOf(item))[item.id]?.total ?: 0
            when (decision) {
                ModerationDecision.KEEP -> store.release(connection, item.address)
                ModerationDecision.HIDE -> store.withhold(connection, item, WithheldState.HIDDEN, now)
                ModerationDecision.REMOVE -> store.withhold(connection, item, WithheldState.REMOVED, now)
            }
            store.closeUserCases(connection, item.address, now)
            store.markDecided(connection, item.id, decision, motive?.code.takeIf { decision != ModerationDecision.KEEP }, reason?.trim()?.take(MAX_REASON)?.ifEmpty { null }, actor, answered, now)
            store.dismissAlerts(connection, item, actor, now)
            DecisionResult.Done
        }
    }

    /** Records that a member reported the content to PHAROS on the official site: the date and the file number only. */
    fun recordPharos(itemId: UUID, on: LocalDate?, reference: String?, actor: UUID): Boolean {
        val file = reference?.trim().orEmpty()
        if (on == null || on.isAfter(LocalDate.now(clock.withZone(PARIS))) || !PHAROS_REFERENCE.matches(file)) return false
        return store.tx { connection -> store.setPharos(connection, itemId, on, file, actor, now()) }
    }

    // Appeals ----------------------------------------------------------------------------------------------------

    fun pendingAppeals(): List<PendingAppeal> = store.read { store.pendingAppeals(it, MAX_OPEN) }

    fun pendingAppeal(caseNumber: String): PendingAppeal? = store.read { store.pendingAppeal(it, caseNumber) }

    fun item(id: UUID): ModerationItem? = store.read { store.find(it, id) }

    /** The decisions an appeal may contest: the contents hidden or removed and not given back, newest first. */
    fun contestable(limit: Int = 50): List<ModerationItem> = store.read { store.decided(it, limit, withheldOnly = true) }

    /** Says which decision the claim contests (the text of the claim is encrypted: a member reads it and links it). */
    fun linkAppeal(caseNumber: String, itemId: UUID, actor: UUID): AppealResult = store.tx { connection ->
        store.pendingAppeal(connection, caseNumber, lock = true) ?: return@tx AppealResult.NotFound
        val item = store.find(connection, itemId)?.takeIf { it.decision != null && it.decision != ModerationDecision.KEEP && it.overturnedAt == null }
            ?: return@tx AppealResult.UnknownDecision
        if (item.decidedBy == actor) return@tx AppealResult.OwnDecision
        store.linkAppeal(connection, caseNumber, item, actor, now())
        AppealResult.Done
    }

    /**
     * Examines the appeal: [overturn] gives the content back to the public, otherwise the decision stands. Never by
     * the member who took the contested decision. The case stays open in « Échanges » for the answer to the person.
     */
    fun decideAppeal(caseNumber: String, overturn: Boolean, reason: String, actor: UUID): AppealResult {
        val now = now()
        return store.tx { connection ->
            val appeal = store.pendingAppeal(connection, caseNumber, lock = true) ?: return@tx AppealResult.NotFound
            val item = appeal.itemId?.let { store.find(connection, it, lock = true) } ?: return@tx AppealResult.NotLinked
            if (item.decidedBy == actor) return@tx AppealResult.OwnDecision
            if (overturn) {
                store.release(connection, item.address)
                store.markOverturned(connection, item.id, actor, now)
            }
            store.decideAppeal(connection, caseNumber, overturn, reason.trim().take(MAX_REASON), actor, now)
            AppealResult.Done
        }
    }

    // Periodic task ----------------------------------------------------------------------------------------------

    /** Takes in the new reports and posts their alerts every [interval], so that the dashboard shows them unasked. */
    fun start(scope: CoroutineScope, interval: Duration, log: Logger): Job = scope.launch(Dispatchers.IO) {
        while (isActive) {
            try {
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Only the class: a database message could quote a row.
                log.warn("Moderation: the reports could not be taken in (${e::class.simpleName}); next attempt in $interval.")
            }
            delay(interval)
        }
    }

    companion object {
        const val REPORTS_QUEUE: String = "reports"
        const val APPEALS_QUEUE: String = "appeals"
        const val MAX_REASON: Int = 1_000
        const val MAX_NOTE: Int = 500
        private const val MAX_OPEN: Int = 500
        private val PARIS: ZoneId = ZoneId.of("Europe/Paris")
        private val PHAROS_REFERENCE = Regex("^[A-Za-z0-9 ./_-]{1,60}$")

        /**
         * The kinds of the encrypted exchanges (direct messages, seals, gift wraps): never moderated here, an
         * automated tool never reads them and only their recipient can report them (S-127).
         */
        private val ENCRYPTED_KINDS: Set<Int> = setOf(4, 13, 14, 15, 1059, 1060)

        fun isEncrypted(address: String): Boolean = address.substringBefore(':').toIntOrNull() in ENCRYPTED_KINDS

        /** The page of an item in the queue `reports`. */
        fun reportPath(id: UUID): String = "/files/$REPORTS_QUEUE/$id"
    }
}
