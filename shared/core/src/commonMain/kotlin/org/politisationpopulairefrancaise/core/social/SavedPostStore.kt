package org.politisationpopulairefrancaise.core.social

import org.politisationpopulairefrancaise.core.db.PpfDatabase
import org.politisationpopulairefrancaise.core.signing.isLowercaseHex
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds

/**
 * The publications saved for later (S-07), kept on the device only: nothing here is ever sent to the
 * server, which never learns what someone keeps. Ids are lowercase hex event ids.
 */
class SavedPostStore(private val database: PpfDatabase, private val clock: () -> Long = ::currentEpochSeconds) {

    private val queries get() = database.savedPostQueries

    /** Saves a publication; saving it again changes nothing (the first date is kept). */
    fun save(eventId: String) {
        require(isValidId(eventId)) { "A saved id must be 64 lowercase hexadecimal characters" }
        queries.insert(eventId, clock())
    }

    fun remove(eventId: String) {
        queries.deleteById(eventId)
    }

    /** Every saved id, most recently saved first. */
    fun all(): List<String> = queries.selectAll().executeAsList()

    /** Forgets every saved publication (the quick erase of the device). */
    fun clear() {
        queries.deleteAll()
    }

    companion object {
        fun isValidId(eventId: String): Boolean = isLowercaseHex(eventId, 64)
    }
}
