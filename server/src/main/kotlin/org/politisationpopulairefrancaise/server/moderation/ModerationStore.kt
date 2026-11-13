package org.politisationpopulairefrancaise.server.moderation

import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.signing.TagsJson
import org.politisationpopulairefrancaise.server.backoffice.instant
import org.politisationpopulairefrancaise.server.backoffice.setInstant
import org.politisationpopulairefrancaise.server.backoffice.setText
import org.politisationpopulairefrancaise.server.backoffice.setUuid
import org.politisationpopulairefrancaise.server.backoffice.transaction
import org.politisationpopulairefrancaise.server.backoffice.uuid
import java.sql.Connection
import java.sql.ResultSet
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import javax.sql.DataSource

/** Where a report comes from. The reports of the citizens are the cases of M30 (`contact_case`, sub-type `report`). */
enum class ReportOrigin(val db: String) {
    USER("user"),
    TEAM("team"),
    AI("ai"),
}

/** The level of an alert of an automated tool (cahier des charges, 5.6): red masks for a time, orange only flags. */
enum class AiLevel(val db: String) {
    ORANGE("orange"),
    ROUGE("rouge"),
    ;

    companion object {
        fun of(db: String?): AiLevel? = entries.firstOrNull { it.db == db }
    }
}

/** The human decision on a reported content. */
enum class ModerationDecision(val db: String) {
    KEEP("keep"),
    HIDE("hide"),
    REMOVE("remove"),
    ;

    companion object {
        fun of(db: String?): ModerationDecision? = entries.firstOrNull { it.db == db }
    }
}

/** Why a content is not served to the public any more. */
enum class WithheldState(val db: String) {
    /** A red alert of an automated tool, until the human decision. */
    PROVISIONAL("provisional"),
    HIDDEN("hidden"),
    REMOVED("removed"),
    ;

    companion object {
        fun of(db: String?): WithheldState? = entries.firstOrNull { it.db == db }
    }
}

/** A reported content as stored (table moderation_item), with what the public sees of it now. */
data class ModerationItem(
    val id: UUID,
    val address: String,
    val open: Boolean,
    val createdAt: Instant,
    val aiLevel: AiLevel?,
    val decision: ModerationDecision?,
    val motive: String?,
    val reason: String?,
    val decidedBy: UUID?,
    val decidedAt: Instant?,
    val reportsAtDecision: Int?,
    /** The version of the content the decision was taken on. */
    val decidedEventId: String?,
    val overturnedAt: Instant?,
    val alertId: UUID?,
    val redAlertId: UUID?,
    val pharosOn: LocalDate?,
    val pharosReference: String?,
    val withheld: WithheldState?,
)

/** The open reports of one content: counts by origin and by reason code, never who reported. */
data class ReportTally(
    val user: Int = 0,
    val team: Int = 0,
    val ai: Int = 0,
    val reasons: Map<String, Int> = emptyMap(),
    val lastAt: Instant? = null,
) {
    val total: Int get() = user + team + ai

    fun plus(origin: ReportOrigin, reason: String, count: Int, at: Instant?): ReportTally = copy(
        user = user + if (origin == ReportOrigin.USER) count else 0,
        team = team + if (origin == ReportOrigin.TEAM) count else 0,
        ai = ai + if (origin == ReportOrigin.AI) count else 0,
        reasons = reasons + (reason to (reasons[reason] ?: 0) + count),
        lastAt = listOfNotNull(lastAt, at).maxOrNull(),
    )
}

/** A stored content: its event, its real kind, and its one canonical address (see [ModerationStore.resolve]). */
data class ResolvedContent(val eventId: String, val kind: Int, private val stableAddress: String?) {
    val address: String get() = stableAddress ?: "$kind:$eventId"
}

/** An appeal waiting in the queue: a claim of M30 against a moderation decision, and the decision it was linked to. */
data class PendingAppeal(val caseNumber: String, val receivedAt: Instant, val deadlineAt: Instant?, val itemId: UUID?)

/**
 * The tables of the moderation (V23), plain JDBC as the rest of the server. Never logs anything: a database message
 * could quote a row. It reads `contact_case` (the reports of the citizens, where they already are) and `events` (the
 * public content in question, even when it is withheld), and closes the cases of a decided content.
 */
internal class ModerationStore(private val dataSource: DataSource) {

    fun <T> tx(block: (Connection) -> T): T = dataSource.transaction(block)

    fun <T> read(block: (Connection) -> T): T = dataSource.connection.use(block)

    // Items ------------------------------------------------------------------------------------------------

    /**
     * Takes in the reports of the citizens: opens an item for every reported content that exists on this server, is
     * not an encrypted exchange and has no open item yet; returns how many were opened. A report of a content the
     * team already hid or removed opens nothing: its case is closed (the decision already answers it), so that a new
     * report can never bring a decided content back to the queue, nor online.
     */
    fun syncUserReports(connection: Connection, now: Instant): Int {
        connection.prepareStatement(
            """
            UPDATE contact_case SET status = 'closed', closed_at = ?, last_activity_at = ?
            WHERE number IN (
                SELECT r.number FROM $REPORT_CASES
                JOIN moderation_withheld w ON w.content_address = r.canonical AND w.state IN ('hidden', 'removed')
            )
            """.trimIndent(),
        ).use { update ->
            update.setInstant(1, now)
            update.setInstant(2, now)
            update.executeUpdate()
        }
        return connection.prepareStatement(
            """
            INSERT INTO moderation_item (id, content_address, created_at)
            SELECT gen_random_uuid(), r.canonical, min(r.received_at)
            FROM $REPORT_CASES
            WHERE NOT EXISTS (SELECT 1 FROM moderation_item i WHERE i.content_address = r.canonical AND i.status = 'open')
            GROUP BY r.canonical
            ON CONFLICT DO NOTHING
            """.trimIndent(),
        ).use { it.executeUpdate() }
    }

    /** The open item of [address], created now when none exists; its row is locked until the end of the transaction. */
    fun openItem(connection: Connection, address: String, now: Instant): ModerationItem {
        // A decision committed between the INSERT (which then found the item open) and the SELECT leaves nothing open: again.
        repeat(OPEN_ATTEMPTS) {
            connection.prepareStatement("INSERT INTO moderation_item (id, content_address, created_at) VALUES (?, ?, ?) ON CONFLICT DO NOTHING").use { insert ->
                insert.setObject(1, UUID.randomUUID())
                insert.setString(2, address)
                insert.setInstant(3, now)
                insert.executeUpdate()
            }
            findOpen(connection, address, lock = true)?.let { return it }
        }
        error("No open item after $OPEN_ATTEMPTS attempts")
    }

    fun findOpen(connection: Connection, address: String, lock: Boolean = false): ModerationItem? =
        connection.prepareStatement("$SELECT WHERE i.content_address = ? AND i.status = 'open'" + if (lock) " FOR UPDATE OF i" else "").use { statement ->
            statement.setString(1, address)
            val rows = statement.executeQuery()
            if (rows.next()) rows.toItem() else null
        }

    /** The last decision taken on [address], whatever it was. */
    fun lastDecided(connection: Connection, address: String): ModerationItem? =
        connection.prepareStatement("$SELECT WHERE i.content_address = ? AND i.status = 'decided' ORDER BY i.decided_at DESC, i.created_at DESC, i.id LIMIT 1").use { statement ->
            statement.setString(1, address)
            val rows = statement.executeQuery()
            if (rows.next()) rows.toItem() else null
        }

    fun find(connection: Connection, id: UUID, lock: Boolean = false): ModerationItem? =
        connection.prepareStatement("$SELECT WHERE i.id = ?" + if (lock) " FOR UPDATE OF i" else "").use { statement ->
            statement.setObject(1, id)
            val rows = statement.executeQuery()
            if (rows.next()) rows.toItem() else null
        }

    /**
     * The open items, at most [limit]: those an automated tool masked for a time and the red alerts first, then the
     * other alerts, then the oldest, so that the limit never leaves an urgent one out.
     */
    fun openItems(connection: Connection, limit: Int): List<ModerationItem> =
        connection.prepareStatement(
            "$SELECT WHERE i.status = 'open' ORDER BY " +
                "EXISTS (SELECT 1 FROM moderation_withheld p WHERE p.content_address = i.content_address AND p.state = 'provisional') DESC, " +
                "COALESCE(i.ai_level = 'rouge', false) DESC, (i.ai_level IS NOT NULL) DESC, i.created_at, i.id LIMIT ?",
        ).use { statement ->
            statement.setInt(1, limit)
            statement.executeQuery().items()
        }

    fun countOpen(connection: Connection): Int = connection.prepareStatement("SELECT count(*) FROM moderation_item WHERE status = 'open'").use { statement ->
        val rows = statement.executeQuery()
        rows.next()
        rows.getInt(1)
    }

    /** The newest decisions first; [withheldOnly] keeps the hidden and removed contents not given back by an appeal. */
    fun decided(connection: Connection, limit: Int, withheldOnly: Boolean = false): List<ModerationItem> {
        val filter = if (withheldOnly) " AND i.decision IN ('hide', 'remove') AND i.overturned_at IS NULL" else ""
        return connection.prepareStatement("$SELECT WHERE i.status = 'decided'$filter ORDER BY i.decided_at DESC LIMIT ?").use { statement ->
            statement.setInt(1, limit)
            statement.executeQuery().items()
        }
    }

    fun setAiLevel(connection: Connection, id: UUID, level: AiLevel) {
        connection.prepareStatement("UPDATE moderation_item SET ai_level = ? WHERE id = ?").use { update ->
            update.setString(1, level.db)
            update.setObject(2, id)
            update.executeUpdate()
        }
    }

    /** [eventId]: the version of the content the member decided on (null when the content is not on this server). */
    fun markDecided(connection: Connection, id: UUID, decision: ModerationDecision, motive: String?, reason: String?, by: UUID, reports: Int, eventId: String?, now: Instant) {
        connection.prepareStatement(
            """
            UPDATE moderation_item SET status = 'decided', decision = ?, decision_motive = ?, decision_reason = ?, decided_by = ?, decided_at = ?,
                reports_at_decision = ?, decided_event_id = ?
            WHERE id = ? AND status = 'open'
            """.trimIndent(),
        ).use { update ->
            update.setString(1, decision.db)
            update.setText(2, motive)
            update.setText(3, reason)
            update.setObject(4, by)
            update.setInstant(5, now)
            update.setInt(6, reports)
            update.setText(7, eventId)
            update.setObject(8, id)
            check(update.executeUpdate() == 1) { "The item was open" }
        }
    }

    fun markOverturned(connection: Connection, id: UUID, by: UUID, now: Instant) {
        connection.prepareStatement("UPDATE moderation_item SET overturned_by = ?, overturned_at = ? WHERE id = ?").use { update ->
            update.setObject(1, by)
            update.setInstant(2, now)
            update.setObject(3, id)
            update.executeUpdate()
        }
    }

    fun setPharos(connection: Connection, id: UUID, on: LocalDate, reference: String, by: UUID, now: Instant): Boolean =
        connection.prepareStatement("UPDATE moderation_item SET pharos_on = ?, pharos_reference = ?, pharos_by = ?, pharos_recorded_at = ? WHERE id = ?").use { update ->
            update.setObject(1, on)
            update.setString(2, reference)
            update.setObject(3, by)
            update.setInstant(4, now)
            update.setObject(5, id)
            update.executeUpdate() == 1
        }

    // Alerts of the dashboard --------------------------------------------------------------------------------

    /** The open items whose alert (or whose red alert) was not posted yet. */
    fun needingAlert(connection: Connection): List<ModerationItem> =
        connection.prepareStatement("$SELECT WHERE i.status = 'open' AND (i.alert_id IS NULL OR (i.ai_level = 'rouge' AND i.red_alert_id IS NULL)) ORDER BY i.created_at LIMIT 200").use { statement ->
            statement.executeQuery().items()
        }

    fun setAlert(connection: Connection, id: UUID, alert: UUID, red: Boolean) {
        connection.prepareStatement(
            "UPDATE moderation_item SET alert_id = COALESCE(alert_id, ?), red_alert_id = CASE WHEN ? THEN COALESCE(red_alert_id, ?) ELSE red_alert_id END WHERE id = ?",
        ).use { update ->
            update.setObject(1, alert)
            update.setBoolean(2, red)
            update.setObject(3, alert)
            update.setObject(4, id)
            update.executeUpdate()
        }
    }

    /** The decision answers the alerts of the item: they leave the dashboard, in the name of the member who decided. */
    fun dismissAlerts(connection: Connection, item: ModerationItem, by: UUID, now: Instant) {
        val ids = listOfNotNull(item.alertId, item.redAlertId).distinct()
        if (ids.isEmpty()) return
        connection.prepareStatement("UPDATE team_dashboard_alert SET dismissed_by = ?, dismissed_at = ? WHERE id = ANY (?) AND dismissed_at IS NULL").use { update ->
            update.setObject(1, by)
            update.setInstant(2, now)
            update.setArray(3, connection.createArrayOf("uuid", ids.toTypedArray()))
            update.executeUpdate()
        }
    }

    // Reports ------------------------------------------------------------------------------------------------

    fun addReport(connection: Connection, itemId: UUID, origin: ReportOrigin, reason: String, level: AiLevel?, reporter: UUID?, note: String?, now: Instant) {
        connection.prepareStatement(
            "INSERT INTO moderation_report (id, item_id, origin, reason, ai_level, reporter, note, created_at) VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
        ).use { insert ->
            insert.setObject(1, UUID.randomUUID())
            insert.setObject(2, itemId)
            insert.setString(3, origin.db)
            insert.setString(4, reason)
            insert.setText(5, level?.db)
            insert.setUuid(6, reporter)
            insert.setText(7, note)
            insert.setInstant(8, now)
            insert.executeUpdate()
        }
    }

    /** Whether an automated tool already raised [level] (or red) with [reason] on this item: the same alert is not counted twice. */
    fun hasAiReport(connection: Connection, itemId: UUID, reason: String, level: AiLevel): Boolean = connection.prepareStatement(
        "SELECT 1 FROM moderation_report WHERE item_id = ? AND origin = 'ai' AND reason = ? AND (ai_level = ? OR ai_level = 'rouge')",
    ).use { statement ->
        statement.setObject(1, itemId)
        statement.setString(2, reason)
        statement.setString(3, level.db)
        statement.executeQuery().next()
    }

    /** The notes the members of the team wrote when they reported (never who). */
    fun teamNotes(connection: Connection, itemId: UUID): List<String> =
        connection.prepareStatement("SELECT note FROM moderation_report WHERE item_id = ? AND origin = 'team' AND note IS NOT NULL ORDER BY created_at").use { statement ->
            statement.setObject(1, itemId)
            val rows = statement.executeQuery()
            buildList { while (rows.next()) add(rows.getString(1)) }
        }

    /** The reports of [items]: those of the citizens still open (counted where they are), of the team and of the tools. */
    fun tallies(connection: Connection, items: List<ModerationItem>): Map<UUID, ReportTally> {
        if (items.isEmpty()) return emptyMap()
        val tallies = items.associateTo(mutableMapOf()) { it.id to ReportTally() }
        val open = items.filter { it.open }
        if (open.isNotEmpty()) {
            val byAddress = open.associate { it.address to it.id }
            connection.prepareStatement(
                """
                SELECT r.canonical, COALESCE(r.report_reason, 'autre'), count(*), max(r.received_at) AS last_at
                FROM $REPORT_CASES WHERE r.canonical = ANY (?)
                GROUP BY 1, 2
                """.trimIndent(),
            ).use { statement ->
                statement.setArray(1, connection.createArrayOf("text", byAddress.keys.toTypedArray()))
                val rows = statement.executeQuery()
                while (rows.next()) {
                    val id = byAddress[rows.getString(1)] ?: continue
                    tallies[id] = tallies.getValue(id).plus(ReportOrigin.USER, rows.getString(2), rows.getInt(3), rows.instant("last_at"))
                }
            }
        }
        connection.prepareStatement("SELECT item_id, origin, reason, count(*), max(created_at) AS last_at FROM moderation_report WHERE item_id = ANY (?) GROUP BY 1, 2, 3").use { statement ->
            statement.setArray(1, connection.createArrayOf("uuid", items.map { it.id }.toTypedArray()))
            val rows = statement.executeQuery()
            while (rows.next()) {
                val id = rows.uuid("item_id") ?: continue
                val origin = if (rows.getString(2) == ReportOrigin.AI.db) ReportOrigin.AI else ReportOrigin.TEAM
                tallies[id] = tallies.getValue(id).plus(origin, rows.getString(3), rows.getInt(4), rows.instant("last_at"))
            }
        }
        return tallies
    }

    /** Closes the cases of the citizens who reported [address] (the decision answers them); returns how many. */
    fun closeUserCases(connection: Connection, address: String, now: Instant): Int =
        connection.prepareStatement(
            "UPDATE contact_case SET status = 'closed', closed_at = ?, last_activity_at = ? WHERE number IN (SELECT r.number FROM $REPORT_CASES WHERE r.canonical = ?)",
        ).use { update ->
            update.setInstant(1, now)
            update.setInstant(2, now)
            update.setString(3, address)
            update.executeUpdate()
        }

    // Withheld contents ----------------------------------------------------------------------------------------

    /** Stops serving the content of [item] (see EventRepository.NOT_REMOVED); a later state replaces an earlier one. */
    fun withhold(connection: Connection, item: ModerationItem, state: WithheldState, now: Instant) {
        val parts = item.address.split(':', limit = 3)
        // A stable address (`<kind>:<author>:<identifier>`, or `<kind>:<author>` for a replaceable content) names every
        // version published there; `<kind>:<event id>` names one event.
        val current = currentEventId(connection, item.address)
        val stable = current != null || parts.size == 3
        val eventId = if (stable) current else parts[1]
        connection.prepareStatement(
            """
            INSERT INTO moderation_withheld (content_address, item_id, event_id, address, state, since) VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (content_address) DO UPDATE SET item_id = EXCLUDED.item_id, event_id = EXCLUDED.event_id, address = EXCLUDED.address, state = EXCLUDED.state, since = EXCLUDED.since
            """.trimIndent(),
        ).use { insert ->
            insert.setString(1, item.address)
            insert.setObject(2, item.id)
            insert.setText(3, eventId)
            insert.setText(4, item.address.takeIf { stable })
            insert.setString(5, state.db)
            insert.setInstant(6, now)
            insert.executeUpdate()
        }
    }

    /**
     * A decision to keep serves the content again only when an automated tool had masked it for a time: it never
     * undoes an earlier human decision to hide or remove (that is the work of an appeal, by another member).
     */
    fun releaseProvisional(connection: Connection, address: String): Boolean =
        connection.prepareStatement("DELETE FROM moderation_withheld WHERE content_address = ? AND state = 'provisional'").use { delete ->
            delete.setString(1, address)
            delete.executeUpdate() == 1
        }

    /** An appeal won serves the content again only if the contested decision ([itemId]) is the one that still withholds it. */
    fun releaseDecision(connection: Connection, address: String, itemId: UUID): Boolean =
        connection.prepareStatement("DELETE FROM moderation_withheld WHERE content_address = ? AND item_id = ? AND state IN ('hidden', 'removed')").use { delete ->
            delete.setString(1, address)
            delete.setObject(2, itemId)
            delete.executeUpdate() == 1
        }

    fun withheldState(connection: Connection, address: String): WithheldState? =
        connection.prepareStatement("SELECT state FROM moderation_withheld WHERE content_address = ?").use { statement ->
            statement.setString(1, address)
            val rows = statement.executeQuery()
            if (rows.next()) WithheldState.of(rows.getString(1)) else null
        }

    // The public content in question ---------------------------------------------------------------------------

    private fun currentEventId(connection: Connection, address: String): String? =
        connection.prepareStatement("SELECT id FROM events WHERE address = ?").use { statement ->
            statement.setString(1, address)
            val rows = statement.executeQuery()
            if (rows.next()) rows.getString(1) else null
        }

    /** The event a content address names, read straight from `events`: the team sees it even when it is withheld. */
    fun event(connection: Connection, address: String): SignedEvent? {
        val parts = address.split(':', limit = 3)
        val byId = if (parts.size == 2) eventWhere(connection, "id", parts[1]) else null
        return byId ?: eventWhere(connection, "address", address)
    }

    /**
     * The stored content that [typed] names: an event id (64 hexadecimal characters) or a content address in any of
     * its forms. Null when no such event is stored, or when the kind written in the address is not the kind of the
     * event (so that one content cannot be filed under several addresses, nor an encrypted exchange under another kind).
     */
    fun resolve(connection: Connection, typed: String): ResolvedContent? {
        val parts = typed.split(':', limit = 3)
        val sql = when (parts.size) {
            1 -> "id = ?"
            2 -> "id = ? OR address = ?"
            else -> "address = ?"
        }
        return connection.prepareStatement("SELECT id, kind, address FROM events WHERE $sql LIMIT 2").use { statement ->
            when (parts.size) {
                1 -> statement.setString(1, typed)
                2 -> {
                    statement.setString(1, parts[1])
                    statement.setString(2, typed)
                }
                else -> statement.setString(1, typed)
            }
            val rows = statement.executeQuery()
            val found = buildList { while (rows.next()) add(ResolvedContent(rows.getString(1), rows.getInt(2), rows.getString(3))) }
            if (parts.size == 1) found.firstOrNull() else found.firstOrNull { it.kind == parts[0].toIntOrNull() }
        }
    }

    private fun eventWhere(connection: Connection, column: String, value: String): SignedEvent? =
        connection.prepareStatement("SELECT id, pubkey, created_at, kind, tags::text AS tags, content, sig FROM events WHERE $column = ? LIMIT 1").use { statement ->
            statement.setString(1, value)
            val rows = statement.executeQuery()
            if (!rows.next()) {
                null
            } else {
                SignedEvent(
                    id = rows.getString("id"),
                    pubkey = rows.getString("pubkey"),
                    createdAt = rows.getLong("created_at"),
                    kind = rows.getInt("kind"),
                    tags = TagsJson.decode(rows.getString("tags")),
                    content = rows.getString("content"),
                    sig = rows.getString("sig"),
                )
            }
        }

    // Appeals --------------------------------------------------------------------------------------------------

    /** The claims against a moderation decision still open and not examined yet, by deadline then by reception. */
    fun pendingAppeals(connection: Connection, limit: Int): List<PendingAppeal> = connection.prepareStatement("$APPEALS ORDER BY c.deadline_at NULLS LAST, c.received_at, c.number LIMIT ?").use { statement ->
        statement.setInt(1, limit)
        val rows = statement.executeQuery()
        buildList { while (rows.next()) add(rows.toAppeal()) }
    }

    fun pendingAppeal(connection: Connection, caseNumber: String, lock: Boolean = false): PendingAppeal? =
        connection.prepareStatement("$APPEALS AND c.number = ?" + if (lock) " FOR UPDATE OF c" else "").use { statement ->
            statement.setString(1, caseNumber)
            val rows = statement.executeQuery()
            if (rows.next()) rows.toAppeal() else null
        }

    /** Links the claim to the decision it contests, and names its author on the case, so that « Échanges » keeps them away too. */
    fun linkAppeal(connection: Connection, caseNumber: String, item: ModerationItem, by: UUID, now: Instant) {
        connection.prepareStatement(
            """
            INSERT INTO moderation_appeal (case_number, item_id, linked_by, linked_at) VALUES (?, ?, ?, ?)
            ON CONFLICT (case_number) DO UPDATE SET item_id = EXCLUDED.item_id, linked_by = EXCLUDED.linked_by, linked_at = EXCLUDED.linked_at
            """.trimIndent(),
        ).use { insert ->
            insert.setString(1, caseNumber)
            insert.setObject(2, item.id)
            insert.setObject(3, by)
            insert.setInstant(4, now)
            insert.executeUpdate()
        }
        connection.prepareStatement("UPDATE contact_case SET decision_author = ? WHERE number = ?").use { update ->
            update.setUuid(1, item.decidedBy)
            update.setString(2, caseNumber)
            update.executeUpdate()
        }
    }

    fun decideAppeal(connection: Connection, caseNumber: String, overturned: Boolean, reason: String, by: UUID, now: Instant) {
        connection.prepareStatement("UPDATE moderation_appeal SET outcome = ?, decided_by = ?, decided_at = ?, reason = ? WHERE case_number = ? AND outcome IS NULL").use { update ->
            update.setString(1, if (overturned) "overturned" else "upheld")
            update.setObject(2, by)
            update.setInstant(3, now)
            update.setString(4, reason)
            update.setString(5, caseNumber)
            check(update.executeUpdate() == 1) { "The appeal was pending" }
        }
    }

    // Rows -----------------------------------------------------------------------------------------------------

    private fun ResultSet.items(): List<ModerationItem> = buildList { while (next()) add(toItem()) }

    private fun ResultSet.toItem(): ModerationItem = ModerationItem(
        id = uuid("id")!!,
        address = getString("content_address"),
        open = getString("status") == "open",
        createdAt = instant("created_at")!!,
        aiLevel = AiLevel.of(getString("ai_level")),
        decision = ModerationDecision.of(getString("decision")),
        motive = getString("decision_motive"),
        reason = getString("decision_reason"),
        decidedBy = uuid("decided_by"),
        decidedAt = instant("decided_at"),
        reportsAtDecision = getObject("reports_at_decision") as Int?,
        decidedEventId = getString("decided_event_id"),
        overturnedAt = instant("overturned_at"),
        alertId = uuid("alert_id"),
        redAlertId = uuid("red_alert_id"),
        pharosOn = getObject("pharos_on", LocalDate::class.java),
        pharosReference = getString("pharos_reference"),
        withheld = WithheldState.of(getString("withheld")),
    )

    private fun ResultSet.toAppeal(): PendingAppeal = PendingAppeal(getString("number"), instant("received_at")!!, instant("deadline_at"), uuid("item_id"))

    private companion object {
        const val SELECT =
            "SELECT i.id, i.content_address, i.status, i.created_at, i.ai_level, i.decision, i.decision_motive, i.decision_reason, i.decided_by, i.decided_at, " +
                "i.reports_at_decision, i.decided_event_id, i.overturned_at, i.alert_id, i.red_alert_id, i.pharos_on, i.pharos_reference, " +
                "(SELECT w.state FROM moderation_withheld w WHERE w.content_address = i.content_address) AS withheld FROM moderation_item i"

        const val OPEN_ATTEMPTS = 3

        /**
         * The open reports of the citizens (`r`), each with the canonical address of the content it names: the
         * stable address of the event when it has one, `<kind>:<event id>` otherwise. A report whose content is not
         * on this server, whose kind is not the kind of the event, or that names an encrypted exchange is left out:
         * it stays a case of « Échanges » and never enters the queue.
         */
        const val REPORT_CASES =
            "(SELECT c.number, c.received_at, c.report_reason, COALESCE(e.address, e.kind || ':' || e.id) AS canonical " +
                "FROM contact_case c JOIN events e ON (e.id = split_part(c.report_content, ':', 2) OR e.address = c.report_content) " +
                "WHERE c.report_content IS NOT NULL AND c.status <> 'closed' AND e.kind::text = split_part(c.report_content, ':', 1) " +
                "AND e.kind NOT IN (4, 13, 14, 15, 1059, 1060)) r"

        const val APPEALS =
            "SELECT c.number, c.received_at, c.deadline_at, a.item_id FROM contact_case c LEFT JOIN moderation_appeal a ON a.case_number = c.number " +
                "WHERE c.type = 'claim' AND c.motif = 'moderation_decision' AND c.status <> 'closed' AND a.outcome IS NULL"
    }
}
