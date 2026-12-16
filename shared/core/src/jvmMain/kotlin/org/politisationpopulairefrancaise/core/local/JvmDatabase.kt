package org.politisationpopulairefrancaise.core.local

import app.cash.sqldelight.db.QueryResult
import org.politisationpopulairefrancaise.core.db.PpfDatabase
import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties

/** Opens the local database on the JVM (desktop); the schema is created or migrated automatically. */
object JvmDatabase {
    private val opened = java.util.concurrent.CopyOnWriteArrayList<SharedMemoryDriver>()

    fun open(file: Path): PpfDatabase {
        file.toAbsolutePath().parent?.let(Files::createDirectories)
        // One connection lent to one thread at a time (see SharedMemoryDriver): several libraries import
        // their bundled contents at once at startup and must take their turn. The waiting time and the
        // write-ahead log are for a second window of the application opened on the same file.
        val settings = Properties().apply {
            setProperty("busy_timeout", "30000")
            setProperty("journal_mode", "WAL")
        }
        val driver = SharedMemoryDriver("jdbc:sqlite:${file.toAbsolutePath()}", settings)
        // Same bookkeeping as SQLDelight's own file driver: the version of the schema is in user_version.
        val wanted = PpfDatabase.Schema.version
        try {
            val current = driver.executeQuery(null, "PRAGMA user_version", { cursor -> QueryResult.Value(if (cursor.next().value) cursor.getLong(0) ?: 0L else 0L) }, 0).value
            if (current == 0L) {
                PpfDatabase.Schema.create(driver).value
                driver.execute(null, "PRAGMA user_version = $wanted", 0).value
            } else if (current < wanted) {
                PpfDatabase.Schema.migrate(driver, current, wanted).value
                driver.execute(null, "PRAGMA user_version = $wanted", 0).value
            }
        } catch (failure: Throwable) {
            // A file left open could not be removed nor opened again by the caller.
            runCatching { driver.close() }
            throw failure
        }
        opened += driver
        return PpfDatabase(driver)
    }

    /** Closes the files opened by [open]: the application never needs it, a test that deletes its file does (Windows). */
    internal fun closeFiles() {
        opened.forEach { runCatching { it.close() } }
        opened.clear()
    }

    /**
     * For tests: lives only as long as the driver. Safe when several threads use it at once (contents
     * imported in the background while a screen reads): see [SharedMemoryDriver].
     */
    fun inMemory(): PpfDatabase {
        val driver = SharedMemoryDriver()
        PpfDatabase.Schema.create(driver)
        return PpfDatabase(driver)
    }
}
