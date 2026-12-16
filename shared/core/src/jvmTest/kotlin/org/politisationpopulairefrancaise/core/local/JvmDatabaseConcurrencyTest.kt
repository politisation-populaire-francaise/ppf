package org.politisationpopulairefrancaise.core.local

import org.politisationpopulairefrancaise.core.agir.agenda.AgendaResponse
import org.politisationpopulairefrancaise.core.agir.agenda.AgendaStore
import java.nio.file.Files
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.concurrent.thread
import kotlin.test.Test
import kotlin.test.assertEquals

class JvmDatabaseConcurrencyTest {
    /**
     * At startup several libraries import their bundled contents at once, each on its own thread and so on
     * its own connection to the file: a writer must wait for its turn, never fail with SQLITE_BUSY.
     */
    @Test
    fun writersOnSeveralThreadsWaitForTheirTurnOnTheFile() {
        val file = Files.createTempFile("ppf-concurrency-", ".db")
        Files.delete(file)
        file.toFile().deleteOnExit()
        val database = JvmDatabase.open(file)
        val store = AgendaStore(database)
        val failures = CopyOnWriteArrayList<Throwable>()
        val writers = (0 until 6).map { writer ->
            thread {
                try {
                    repeat(20) { batch ->
                        database.transaction {
                            store.responses() // a read first, as an import that checks what it already holds
                            repeat(25) { store.respond("31923:$writer:$batch-$it", AgendaResponse.GOING, endsAt = 5_000) }
                        }
                    }
                } catch (e: Throwable) {
                    failures += e
                }
            }
        }
        writers.forEach { it.join() }
        assertEquals(emptyList(), failures.map { it.toString() })
        assertEquals(6L * 20 * 25, store.countResponses())
    }
}
