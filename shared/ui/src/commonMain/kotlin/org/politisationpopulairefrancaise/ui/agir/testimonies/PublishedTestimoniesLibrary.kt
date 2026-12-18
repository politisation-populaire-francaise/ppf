package org.politisationpopulairefrancaise.ui.agir.testimonies

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.politisationpopulairefrancaise.core.agir.testimonies.PublicTestimony
import org.politisationpopulairefrancaise.core.agir.testimonies.TestimonyFormats
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.local.LocalStoreOutcome
import org.politisationpopulairefrancaise.core.media.ArgbImage
import org.politisationpopulairefrancaise.core.media.ImageCodec
import org.politisationpopulairefrancaise.core.media.MediaDigest
import org.politisationpopulairefrancaise.core.publication.FetchResult
import org.politisationpopulairefrancaise.core.publication.RemoteEvents
import org.politisationpopulairefrancaise.core.publication.RemoteFilter
import org.politisationpopulairefrancaise.core.publication.TagFilter
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.currentEpochSeconds
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.content.LibraryStatus
import org.politisationpopulairefrancaise.ui.media.platformImageCodec
import org.politisationpopulairefrancaise.ui.media.toImageBitmap

/**
 * The published testimonies (AG-07, VO-08): the contents of kind 30023, `ppf-type` = `temoignage`,
 * that the team wrote after its review. Pulled from the server by their tag with their own cursor,
 * kept only when their signature verifies AND their author is an editorial key of the device
 * ([EditorialTrust]), stored in the device's [LocalEventStore] so that they stay readable offline.
 *
 * Nothing about the reader travels: only the tag and the cursor. The witnesses are never known here:
 * the public version names neither the witness nor the envelope.
 *
 * The photos are served by the server at [PublicTestimony.Photo.path]; [photoSource] fetches their
 * bytes (null: the application does not load them yet, the screens say so). Each one is checked
 * against the SHA-256 written in the signed content before it is drawn.
 */
class PublishedTestimoniesLibrary(
    private val store: LocalEventStore?,
    private val trust: EditorialTrust,
    private val remote: RemoteEvents?,
    private val scope: CoroutineScope,
    private val clock: () -> Long = ::currentEpochSeconds,
    private val photoSource: (suspend (sha256: String) -> ByteArray?)? = null,
    private val codec: ImageCodec? = null,
    /** Draws decoded pixels; replaceable in the tests, which have no screen. */
    private val draw: (ArgbImage) -> ImageBitmap = { it.toImageBitmap() },
    /** The published testimonies their witnesses withdrew (ids); null when the server does not answer. */
    private val withdrawnSource: (suspend () -> List<String>?)? = null,
) {
    var status: LibraryStatus by mutableStateOf(LibraryStatus.Loading)
        private set

    /** The published testimonies, newest first, one per address. */
    var testimonies: List<PublicTestimony> by mutableStateOf(emptyList())
        private set

    /** The testimony whose page is open. */
    var selected: PublicTestimony? by mutableStateOf(null)
        private set

    private val photos = mutableStateMapOf<String, ImageBitmap>()

    /** True when the photos can be loaded at all (a source and a decoder). */
    val canLoadPhotos: Boolean get() = photoSource != null && codec != null

    private var started = false

    /** Loads the testimonies the first time they are shown; later calls do nothing. */
    fun start() {
        if (started) return
        started = true
        val store = store ?: run {
            status = LibraryStatus.Unavailable
            return
        }
        scope.launch {
            reload(store)
            if (remote == null) status = LibraryStatus.Offline else pull(store, remote)
        }
    }

    /** Asks the server again (no effect without a server or before [start]). */
    fun refresh() {
        val store = store ?: return
        val remote = remote ?: return
        scope.launch { pull(store, remote) }
    }

    /** The testimonies answering the call at [callAddress] (`30023:<key>:<d>`), newest first. */
    fun answering(callAddress: String): List<PublicTestimony> = PublicTestimony.answering(callAddress, testimonies)

    fun open(testimony: PublicTestimony) {
        selected = testimony
        loadPhotos(testimony)
    }

    /** Opens the testimony at [address] (`30023:<key>:<d>`) when it is known. */
    fun openAddress(address: String) {
        testimonies.firstOrNull { it.address.toString() == address }?.let(::open)
    }

    fun close() {
        selected = null
    }

    /** The decoded photo of SHA-256 [sha256], once loaded and checked; null otherwise. */
    fun photo(sha256: String): ImageBitmap? = photos[sha256]

    /** Fetches, checks and decodes the photos of [testimony] (nothing without a source). */
    fun loadPhotos(testimony: PublicTestimony) {
        val source = photoSource ?: return
        val decoder = codec ?: return
        for (photo in testimony.photos) {
            if (photo.sha256 in photos) continue
            scope.launch {
                val image = try {
                    withContext(Dispatchers.Default) {
                        val bytes = source(photo.sha256) ?: return@withContext null
                        if (bytes.size > MAX_PHOTO_BYTES || MediaDigest.sha256Hex(bytes) != photo.sha256) return@withContext null
                        decoder.decode(bytes, PHOTO_SIDE)?.let(draw)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (image != null) photos[photo.sha256] = image
            }
        }
    }

    /** True when [event] may be shown as a published testimony of PPF: well formed, verified, editorial. */
    private fun acceptable(event: SignedEvent): Boolean =
        PublicTestimony.isPublicTestimony(event) && trust.isTrusted(event.pubkey) && event.verify()

    /** Fetches the new published testimonies by their tag (`kind=30023&tag=ppf-type:temoignage`) with this pass's own cursor. */
    private suspend fun pull(store: LocalEventStore, remote: RemoteEvents) {
        status = LibraryStatus.Loading
        val since = store.cursor(CURSOR)
        val filter = RemoteFilter(kinds = listOf(Article.KIND), since = since, limit = PULL_LIMIT)
        val result = try {
            remote.fetchByTags(listOf(TagFilter(Article.TAG_TYPE, TestimonyFormats.PUBLISHED_TYPE)), filter)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            FetchResult.Unavailable(e)
        }
        when (result) {
            is FetchResult.Unavailable -> {
                status = LibraryStatus.Unreachable
                return
            }
            is FetchResult.Events -> {
                val pulled = withContext(Dispatchers.Default) {
                    result.events.count { acceptable(it) && store.store(it) == LocalStoreOutcome.STORED }
                }
                val newest = result.events.maxOfOrNull { it.createdAt }
                val advanceTo = listOfNotNull(newest, since).maxOrNull()?.coerceAtMost(clock())
                if (advanceTo != null) withContext(Dispatchers.Default) { store.setCursor(CURSOR, advanceTo) }
                dropWithdrawn(store)
                reload(store)
                status = LibraryStatus.Synced(pulled)
            }
        }
    }

    /** Erases from this device the testimonies their witnesses withdrew (AG-07): they are no longer shown anywhere. */
    private suspend fun dropWithdrawn(store: LocalEventStore) {
        val withdrawn = try {
            withdrawnSource?.invoke()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        } ?: return
        if (withdrawn.isEmpty()) return
        withContext(Dispatchers.Default) { withdrawn.forEach { id -> store.delete(id) } }
    }

    private suspend fun reload(store: LocalEventStore) {
        val list = withContext(Dispatchers.Default) {
            store.byTag(listOf(Article.KIND), Article.TAG_TYPE, TestimonyFormats.PUBLISHED_TYPE, limit = LOCAL_LIMIT)
                // Checked again on reading: only an editorial key of this device makes a testimony of PPF.
                .filter { trust.isTrusted(it.pubkey) }
                .sortedByDescending { it.createdAt }
                .mapNotNull(PublicTestimony::from)
                .distinctBy { it.address.toString() }
                .sortedWith(compareByDescending<PublicTestimony> { it.publishedAt }.thenBy { it.address.toString() })
        }
        testimonies = list
        selected = selected?.let { current -> list.firstOrNull { it.address == current.address } }
    }

    companion object {
        /** The cursor of this pull in the table `sync_cursor`, apart from the general pull. */
        const val CURSOR: String = "pull:30023:ppf-type=temoignage"

        const val PULL_LIMIT: Int = 200
        const val LOCAL_LIMIT: Int = 500

        /** Decoded near this side, in pixels: enough for the page of a testimony. */
        const val PHOTO_SIDE: Int = 1024

        /** A published photo is a cleaned photo of the device: never larger than this. */
        const val MAX_PHOTO_BYTES: Int = 10 * 1024 * 1024
    }
}

/**
 * The published testimonies as the other screens of Agir reach them (the page of a call for
 * witnesses lists those answering it): the library and how to open one. Null where they are not
 * plugged in; the section of the call is then not shown.
 */
class PublishedTestimoniesAccess(
    val library: PublishedTestimoniesLibrary,
    val open: (PublicTestimony) -> Unit,
)

val LocalPublishedTestimonies = compositionLocalOf<PublishedTestimoniesAccess?> { null }

/**
 * The published testimonies of the device. The server does not serve the photos to the application
 * yet through its port: they are not loaded ([PublishedTestimoniesLibrary.canLoadPhotos] false).
 */
@Composable
fun rememberPublishedTestimoniesLibrary(dependencies: AppDependencies, start: Boolean = true): PublishedTestimoniesLibrary {
    val scope = rememberCoroutineScope()
    return remember(dependencies) {
        PublishedTestimoniesLibrary(
            store = dependencies.contentStore,
            trust = dependencies.editorialTrust,
            remote = dependencies.remote,
            scope = scope,
            codec = platformImageCodec(),
            photoSource = (dependencies.remote as? org.politisationpopulairefrancaise.core.publication.ServerPublicationPort)
                ?.let(org.politisationpopulairefrancaise.core.agir.testimonies.ServerTestimonyTransport::of)
                ?.let { transport -> { sha: String -> transport.publishedPhoto(sha) } },
            withdrawnSource = (dependencies.remote as? org.politisationpopulairefrancaise.core.publication.ServerPublicationPort)
                ?.let(org.politisationpopulairefrancaise.core.agir.testimonies.ServerTestimonyTransport::of)
                ?.let { transport -> { transport.withdrawnPublished() } },
        ).also { if (start) it.start() }
    }
}
