package org.politisationpopulairefrancaise.server.events

import java.sql.Connection

/**
 * The contents the moderation of the team withholds from the public (table moderation_withheld, V23, D-250): masked
 * for a time by a red alert of an automated tool, hidden or removed by a human decision. The event stays in `events`.
 *
 * Every public reading of `events` carries one of these conditions: [EventRepository] and the indexes that join
 * `events` themselves (agenda, directory of rooms, demands, organisations). A new public reader must carry it too.
 */
object WithheldContents {
    private const val HEAD = "NOT EXISTS (SELECT 1 FROM moderation_withheld mw WHERE "

    /** For a query that reads `events` without an alias. */
    const val NOT_WITHHELD: String = HEAD + "mw.event_id = events.id OR mw.address = events.address)"

    /** For a query that reads `events e`. */
    const val NOT_WITHHELD_E: String = HEAD + "mw.event_id = e.id OR mw.address = e.address)"

    /**
     * For a query that reads `events e` and whose effect cannot be undone (the ballot box of a demand, closed for
     * good): only a human decision counts, never the provisional mask of an automated tool.
     */
    const val NOT_DECIDED_WITHHELD_E: String = HEAD + "mw.state <> 'provisional' AND (mw.event_id = e.id OR mw.address = e.address))"

    /**
     * Whether the version [existingId] stored at [address] must stay as it is: it is withheld, or reported and
     * waiting for a decision. Its author cannot replace it meanwhile, since the replacement would delete the version
     * the team judges (the proof, the legal register and the appeal rest on it).
     */
    fun blocksReplacement(connection: Connection, address: String, existingId: String): Boolean = connection.prepareStatement(
        "SELECT EXISTS (SELECT 1 FROM moderation_withheld WHERE address = ? OR event_id = ? OR content_address = ?) " +
            "OR EXISTS (SELECT 1 FROM moderation_item WHERE status = 'open' AND content_address IN (?, ?))",
    ).use { statement ->
        val byId = "${address.substringBefore(':')}:$existingId"
        statement.setString(1, address)
        statement.setString(2, existingId)
        statement.setString(3, address)
        statement.setString(4, address)
        statement.setString(5, byId)
        val rows = statement.executeQuery()
        rows.next() && rows.getBoolean(1)
    }
}
