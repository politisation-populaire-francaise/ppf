package org.politisationpopulairefrancaise.ui.elections.scrutin

import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.editorial.EditorialTrust
import org.politisationpopulairefrancaise.core.elections.scrutins.CandidacyCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ElectionResultsCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.PollCatalog
import org.politisationpopulairefrancaise.core.elections.scrutins.ScrutinCatalog
import org.politisationpopulairefrancaise.core.local.LocalEventStore
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.ui.AppDependencies
import org.politisationpopulairefrancaise.ui.resources.Res

/**
 * Everything the page of a ballot reads, assembled on the device: the pages of the ballots, the results of the past
 * elections, the candidacies, the published polls (handed out only through [PollCatalog.visible]), and the contents
 * of « Décider » (electoral calendar, comparator sheets) and « Voir » (the sheets of the candidates and of their
 * parties) it reuses without copying them. Nothing is asked to the server for one ballot or one candidate: the
 * whole set is on the device, so the server never learns which one a person looks at.
 */
internal class ScrutinContents(
    val scrutins: ScrutinCatalog,
    val results: ElectionResultsCatalog,
    val decider: DeciderCatalog,
    val voir: VoirCatalog,
    val candidacies: CandidacyCatalog = CandidacyCatalog.EMPTY,
    val polls: PollCatalog = PollCatalog.EMPTY,
    /**
     * True when the contents of the rubric could not be read (the bundled file unreadable, or the reading itself
     * failed): the page then says so and offers to try again, instead of saying that the page does not exist yet.
     */
    val failed: Boolean = false,
) {
    companion object {
        val EMPTY = ScrutinContents(ScrutinCatalog.EMPTY, ElectionResultsCatalog.EMPTY, DeciderCatalog.EMPTY, VoirCatalog.from(emptyList()))

        /** Nothing could be read: a failure, said as such by the page. */
        val FAILED = ScrutinContents(ScrutinCatalog.EMPTY, ElectionResultsCatalog.EMPTY, DeciderCatalog.EMPTY, VoirCatalog.from(emptyList()), failed = true)
    }
}

internal object ScrutinContentsLoader {
    /** The signed contents of the « Élections » rubric bundled with the application (`:tools:content-signer:run`). */
    const val BUNDLE: String = "files/contents/elections.json"
    private const val VOIR_BUNDLE: String = "files/contents/voir.json"
    private const val DECIDER_BUNDLE: String = "files/contents/decider.json"

    /** At most this many blocks of each type are read from the local copy. */
    private const val LIMIT: Int = 1_000

    private val json = Json { ignoreUnknownKeys = true }

    /**
     * Reads the bundled file of the rubric and the local copy ([store]), keeping only what the editorial team signed
     * ([trust]). The contents of « Voir » and « Décider » are normally in the local copy, imported by the shell at
     * start; when they are not (a page opened on its own, a device without a database), their bundled files are read.
     */
    suspend fun load(
        store: LocalEventStore?,
        trust: EditorialTrust,
        read: suspend (String) -> ByteArray? = { path -> runCatching { Res.readBytes(path) }.getOrNull() },
    ): ScrutinContents = withContext(Dispatchers.Default) {
        // The bundled file of the rubric is always shipped with the application: not reading it is a failure.
        var ownUnreadable = false
        suspend fun bundled(path: String, own: Boolean = false): List<SignedEvent> {
            val bytes = read(path)
            if (bytes == null) {
                if (own) ownUnreadable = true
                return emptyList()
            }
            val events = runCatching { json.decodeFromString(ListSerializer(SignedEvent.serializer()), bytes.decodeToString()) }.getOrNull()
            if (events == null) {
                if (own) ownUnreadable = true
                return emptyList()
            }
            return events.filter { trust.isTrusted(it.pubkey) && it.verify() }
        }
        fun stored(types: List<ArticleType>): List<SignedEvent> = store?.let { local ->
            types.flatMap { type -> local.byTag(listOf(Article.KIND), Article.TAG_TYPE, type.tagValue, limit = LIMIT) }.filter { trust.isTrusted(it.pubkey) }
        }.orEmpty()

        val own = bundled(BUNDLE, own = true) + stored(ScrutinCatalog.TYPES + ElectionResultsCatalog.TYPES + CandidacyCatalog.TYPES + PollCatalog.TYPES)
        val voirStored = stored(VoirCatalog.TYPES)
        val voirEvents = voirStored.ifEmpty { bundled(VOIR_BUNDLE) }
        val deciderStored = stored(DeciderCatalog.TYPES)
        val deciderEvents = deciderStored.ifEmpty { bundled(DECIDER_BUNDLE) }

        val ownArticles = own.mapNotNull(Article::from)
        ScrutinContents(
            scrutins = ScrutinCatalog.from(ownArticles),
            results = ElectionResultsCatalog.from(ownArticles),
            decider = DeciderCatalog.from(deciderEvents.mapNotNull(Article::from)),
            voir = VoirCatalog.from(voirEvents.mapNotNull(Article::from)),
            candidacies = CandidacyCatalog.from(ownArticles),
            polls = PollCatalog.from(ownArticles),
            failed = ownUnreadable,
        )
    }
}

/**
 * The contents of the pages of the ballots, read once per screen and again for each new [attempt] (« Réessayer »);
 * null while they are being read. A failure is kept as such ([ScrutinContents.FAILED]), never taken for an absent
 * page; a cancellation (the page left) is not a failure.
 */
@Composable
internal fun rememberScrutinContents(dependencies: AppDependencies, attempt: Int = 0): ScrutinContents? =
    produceState<ScrutinContents?>(initialValue = null, dependencies, attempt) {
        value = null
        value = try {
            ScrutinContentsLoader.load(dependencies.contentStore, dependencies.editorialTrust)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            ScrutinContents.FAILED
        }
    }.value
