package org.politisationpopulairefrancaise.core.decider.reel

import org.politisationpopulairefrancaise.core.db.PpfDatabase
import org.politisationpopulairefrancaise.core.elus.ElusDigest
import org.politisationpopulairefrancaise.core.publication.ElusDownload
import org.politisationpopulairefrancaise.core.publication.RemoteEvents

/** The package as kept on the device: the exact JSON, its sha256 and when it was downloaded (seconds since 1970). */
data class StoredDeciderPackage(val sha256: String, val json: String, val downloadedAt: Long)

/** Where the device keeps the package of the sheets of Décider (D-277): one package at most. */
interface DeciderDataStorage {
    fun stored(): StoredDeciderPackage?

    fun save(stored: StoredDeciderPackage)

    fun delete()
}

/** The package in the local database (DeciderData.sq). */
class DeciderDataStore(private val database: PpfDatabase) : DeciderDataStorage {
    private val queries get() = database.deciderDataQueries

    override fun stored(): StoredDeciderPackage? =
        queries.selectPackage().executeAsOneOrNull()?.let { StoredDeciderPackage(it.sha256, it.json, it.downloaded_at) }

    override fun save(stored: StoredDeciderPackage) {
        queries.savePackage(stored.sha256, stored.json, stored.downloadedAt)
    }

    override fun delete() {
        queries.deletePackage()
    }
}

/** The same in memory, for the life of the process (tests, previews, a device without database). */
class InMemoryDeciderDataStorage : DeciderDataStorage {
    private var package_: StoredDeciderPackage? = null

    override fun stored(): StoredDeciderPackage? = package_

    override fun save(stored: StoredDeciderPackage) {
        package_ = stored
    }

    override fun delete() {
        package_ = null
    }
}

/**
 * The real sheets of Décider on the device (D-277): read from the copy of the device first, so that they show
 * without network once downloaded, then brought up to date from the server, which is asked for the whole package
 * only, the same for everyone (`If-None-Match` with the sha256 already held). Nothing about the person or what they
 * look at is sent.
 *
 * - The server has a package: it is kept when it reads as one, with the rules of the site ([DeciderDataPackage.decode]).
 * - The server says it holds none (`404`): the copy is erased, the application shows its [EXEMPLE] sheets again.
 * - No network, or any other answer: the copy stays as it is.
 */
class DeciderDataSync(
    private val storage: DeciderDataStorage,
    private val clock: () -> Long,
) {
    /** The sheets of the copy of the device; null when there is none or it cannot be read. */
    fun onDevice(): DeciderSheets? = storage.stored()?.let { DeciderDataPackage.read(it.json) }

    /** Asks [server] for the package and keeps what it answers; returns the sheets now on the device. */
    suspend fun refresh(server: RemoteEvents?): DeciderSheets? {
        if (server == null) return onDevice()
        val held = storage.stored()
        when (val answer = server.fetchDeciderData(etag = held?.sha256)) {
            is ElusDownload.Body -> {
                val text = answer.bytes.decodeToString()
                if (DeciderDataPackage.decode(text) != null) {
                    storage.save(StoredDeciderPackage(ElusDigest.sha256Hex(answer.bytes), text, clock()))
                }
            }
            ElusDownload.UnknownPackage -> if (held != null) storage.delete()
            ElusDownload.NotModified, is ElusDownload.Unavailable -> Unit
        }
        return onDevice()
    }
}
