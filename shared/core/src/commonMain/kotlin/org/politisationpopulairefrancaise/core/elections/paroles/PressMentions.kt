package org.politisationpopulairefrancaise.core.elections.paroles

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.links
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/**
 * The tags of a press mention (`ppf-type` = `mention-presse`, `docs/integration/elections.md`, section 10.5): what an
 * identified medium wrote about a person on one criterion, shown in the block « Dans la presse » under the figures
 * (first use: the participation in the votes). The person is a link to their sheet in « Voir » with the role
 * `personne`.
 */
object PressMentionTags {
    /** The criterion the mention is about: a criterion identifier of the comparator (`votes:participation`). */
    const val CRITERION = "ppf-press-criterion"

    /** The article: `medium | day of publication (AAAA-MM-JJ) | exact title | page (https)`. */
    const val ARTICLE = "ppf-press-article"

    /** A short, exact quotation of the article ([PressMention.MAX_QUOTE_LENGTH] characters at most). */
    const val QUOTE = "ppf-press-quote"

    /** Who wrote the quoted words, when the article names them (the journalist, or the person quoted by the article). Optional. */
    const val AUTHOR = "ppf-press-author"

    /** The criterion of the participation in the public votes, the first use of the press mentions. */
    const val CRITERION_PARTICIPATION = "votes:participation"

    /** A criterion identifier: lowercase letters, digits, hyphens and colons (`votes:participation`). */
    fun isCriterionId(value: String): Boolean = value.isNotEmpty() && value.all { it in 'a'..'z' || it in '0'..'9' || it == '-' || it == ':' }
}

/**
 * A press mention: what an identified medium wrote about a person on one criterion, attributed to its author, without
 * any adjective or label of PPF (method M17). The same block for everyone, empty said empty.
 *
 * The screens show the medium and the day only, with the quotation and a link; the exact [title] stays in the data
 * (section 10.5: « les écrans affichent le média et la date ; le titre exact reste dans les données »).
 *
 * [article] is the signed content the mention was read from; null for values built in code (tests, previews).
 */
data class PressMention(
    val article: Article?,
    /** The sheet of the person in « Voir ». */
    val person: ContentAddress,
    val criterion: String,
    val medium: String,
    val publishedOn: CivilDate,
    /** The exact title of the article: kept in the data, not shown on the screens. */
    val title: String,
    val url: String,
    val quote: String,
    val author: String?,
) {
    val address: ContentAddress? get() = article?.address

    /** A fictional mention of a fictional medium, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = medium.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    companion object {
        /** A quotation stays short: the exact words, not the article. */
        const val MAX_QUOTE_LENGTH: Int = 300

        /**
         * Reads a press mention; null when the block is not well formed: no person or several, no criterion or one
         * that is not an identifier, no medium, no day, no exact title, no https page, or no quotation, or one longer
         * than [MAX_QUOTE_LENGTH]. A mention that cannot be checked is not shown at all.
         */
        fun from(article: Article): PressMention? {
            if (article.type != ArticleType.MENTION_PRESSE) return null
            val event = article.event
            val person = event.links(VoirTags.ROLE_PERSON).singleOrNull() ?: return null
            val criterion = event.value(PressMentionTags.CRITERION)?.takeIf(PressMentionTags::isCriterionId) ?: return null
            val press = event.fields(PressMentionTags.ARTICLE).firstOrNull() ?: return null
            val medium = press.at(0) ?: return null
            val publishedOn = CivilDate.parseIso(press.at(1)) ?: return null
            val title = press.at(2) ?: return null
            val url = press.at(3)?.takeIf { it.startsWith("https://") } ?: return null
            val quote = event.value(PressMentionTags.QUOTE)?.takeIf { it.length <= MAX_QUOTE_LENGTH } ?: return null
            return PressMention(article, person, criterion, medium, publishedOn, title, url, quote, event.value(PressMentionTags.AUTHOR))
        }
    }
}

/** The press mentions, assembled on the device from the trusted editorial contents. No count, no total: the lists only. */
class PressMentionCatalog(
    /** The most recent first. */
    val all: List<PressMention>,
) {
    /** The mentions of [person] on [criterion], the most recent first: the block « Dans la presse » of that criterion. */
    fun of(person: ContentAddress, criterion: String): List<PressMention> = all.filter { it.person == person && it.criterion == criterion }

    /** Every mention of [person], the most recent first. */
    fun of(person: ContentAddress): List<PressMention> = all.filter { it.person == person }

    val isEmpty: Boolean get() = all.isEmpty()

    companion object {
        val EMPTY: PressMentionCatalog = PressMentionCatalog(emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.MENTION_PRESSE)

        /** From mentions built in code or already read: the most recent first, then by medium. */
        fun of(mentions: List<PressMention>): PressMentionCatalog =
            PressMentionCatalog(mentions.sortedWith(compareByDescending<PressMention> { it.publishedOn }.thenBy { it.medium }.thenBy { it.url }))

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts.
         */
        fun from(articles: List<Article>): PressMentionCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            return of(latest.mapNotNull(PressMention::from))
        }
    }
}
