package org.politisationpopulairefrancaise.core.elections.paroles

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.links
import org.politisationpopulairefrancaise.core.voir.VoirTags.sources
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/**
 * The tags of the two kinds of facts the criteria tree of the comparator asks for (`docs/integration/
 * elections-criteres.md`, family « Paroles et actes »): a public statement (`ppf-type` = `declaration`) and a change
 * of position (`ppf-type` = `changement-position`). The person is a link to their sheet in « Voir » with the role
 * `personne`; the themes are named with `ppf-theme`, one tag per theme; the sources with `ppf-source`.
 */
object StatementTags {
    /** The exact words of the person, short ([PublicStatement.MAX_QUOTE_LENGTH] characters at most). */
    const val QUOTE = "ppf-statement-quote"

    /** The day the words were said or published (AAAA-MM-JJ). */
    const val SAID = "ppf-statement-date"

    /** Where they were said, in a few neutral words (« Entretien à la radio », « Discours à l'Assemblée nationale »). Optional. */
    const val CONTEXT = "ppf-statement-context"

    /** The subject of a change of position, in a few neutral words (« Âge de départ à la retraite »). */
    const val SUBJECT = "ppf-change-subject"

    /** Link role from a change of position to the earlier of its two statements. */
    const val ROLE_EARLIER = "avant"

    /** Link role from a change of position to the later of its two statements. */
    const val ROLE_LATER = "apres"

    /** A theme identifier: lowercase letters, digits and hyphens (`retraites`, `pouvoir-d-achat`). */
    fun isThemeId(value: String): Boolean = value.isNotEmpty() && value.all { it in 'a'..'z' || it in '0'..'9' || it == '-' }
}

/**
 * A public statement of a person (`ppf-type` = `declaration`): a short, exact quotation, the day it was said, where,
 * its themes and its source. Only the person's own words and where to check them: no summary by PPF, no judgment,
 * no word such as « contradiction » or « mensonge » (cahier fonctionnel, M17). A statement contradicted by a fact is
 * another kind of content, the fact `declaration-contredite` of « Voir ».
 *
 * [article] is the signed content the statement was read from; null for values built in code (tests, previews).
 */
data class PublicStatement(
    val article: Article?,
    /** The sheet of the person in « Voir ». */
    val person: ContentAddress,
    val quote: String,
    val saidOn: CivilDate,
    val context: String?,
    /** The identifiers of the themes of the statement, in the order of the content; one at least. */
    val themes: List<String>,
    /** Where the words can be checked: one source with its address at least. */
    val sources: List<Source>,
) {
    val address: ContentAddress? get() = article?.address

    /** Fictional words of a fictional person, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = quote.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    fun hasTheme(theme: String): Boolean = theme in themes

    companion object {
        /** A quotation stays short: the exact sentence, not the speech (the same limit as the quotations of the comparator). */
        const val MAX_QUOTE_LENGTH: Int = 300

        /**
         * Reads a statement; null when the block is not well formed: no person or several, no quotation or one
         * longer than [MAX_QUOTE_LENGTH], no day, no theme or a theme that is not an identifier, or no source with
         * its web address. A quotation that cannot be checked is not shown at all.
         */
        fun from(article: Article): PublicStatement? {
            if (article.type != ArticleType.DECLARATION) return null
            val event = article.event
            val person = event.links(VoirTags.ROLE_PERSON).singleOrNull() ?: return null
            val quote = event.value(StatementTags.QUOTE)?.takeIf { it.length <= MAX_QUOTE_LENGTH } ?: return null
            val saidOn = CivilDate.parseIso(event.value(StatementTags.SAID)) ?: return null
            val themes = themesOf(article) ?: return null
            val sources = event.sources()
            if (sources.none { it.url != null }) return null
            return PublicStatement(article, person, quote, saidOn, event.value(StatementTags.CONTEXT), themes, sources)
        }

        /** The themes of a block: one at least, each an identifier, none twice; null otherwise. */
        internal fun themesOf(article: Article): List<String>? {
            val themes = article.event.fields(DeciderTags.THEME).map { it.at(0) ?: return null }
            if (themes.isEmpty() || themes.distinct().size != themes.size || !themes.all(StatementTags::isThemeId)) return null
            return themes
        }
    }
}

/**
 * A change of position (`ppf-type` = `changement-position`): two statements of the same person on the same subject,
 * named by their addresses, to be shown side by side with their days and their sources. Nothing else: no comment, no
 * verdict, no word that qualifies the change. The content has no body; the reader compares the two quotations.
 *
 * The two statements are separate contents (`declaration`): a change that names a statement the device does not have
 * is simply not shown ([StatementCatalog]).
 */
data class PositionChange(
    val article: Article?,
    /** The sheet of the person in « Voir ». */
    val person: ContentAddress,
    /** The subject, in a few neutral words. */
    val subject: String,
    val themes: List<String>,
    /** The address of the earlier statement. */
    val earlier: ContentAddress,
    /** The address of the later statement. */
    val later: ContentAddress,
) {
    val address: ContentAddress? get() = article?.address

    companion object {
        /** Reads a change of position; null when the person, the subject, a theme or one of the two statements is missing, or when both are the same. */
        fun from(article: Article): PositionChange? {
            if (article.type != ArticleType.CHANGEMENT_POSITION) return null
            val event = article.event
            val person = event.links(VoirTags.ROLE_PERSON).singleOrNull() ?: return null
            val subject = event.value(StatementTags.SUBJECT) ?: return null
            val themes = PublicStatement.themesOf(article) ?: return null
            val earlier = event.links(StatementTags.ROLE_EARLIER).singleOrNull() ?: return null
            val later = event.links(StatementTags.ROLE_LATER).singleOrNull() ?: return null
            if (earlier == later) return null
            return PositionChange(article, person, subject, themes, earlier, later)
        }
    }
}

/** A change of position with its two statements found: the earlier one, then the later one. What a screen shows side by side. */
data class PositionChangePair(val change: PositionChange, val earlier: PublicStatement, val later: PublicStatement) {
    val person: ContentAddress get() = change.person
    val subject: String get() = change.subject
}

/**
 * The public statements and the changes of position, assembled on the device from the trusted editorial contents and
 * downloaded in one block: the server never learns which person a reader looks at. No count, no total, no rate: the
 * lists only.
 */
class StatementCatalog(
    /** Every statement, the most recent first. */
    val statements: List<PublicStatement>,
    /** Every change of position whose two statements are on the device, the most recent later statement first. */
    val changes: List<PositionChangePair>,
) {
    /** The statements of [person], the most recent first; [theme] keeps one theme only. */
    fun statementsOf(person: ContentAddress, theme: String? = null): List<PublicStatement> =
        statements.filter { it.person == person && (theme == null || it.hasTheme(theme)) }

    /** The changes of position of [person], the most recent first; [theme] keeps one theme only. */
    fun changesOf(person: ContentAddress, theme: String? = null): List<PositionChangePair> =
        changes.filter { it.person == person && (theme == null || theme in it.change.themes) }

    val isEmpty: Boolean get() = statements.isEmpty() && changes.isEmpty()

    companion object {
        val EMPTY: StatementCatalog = StatementCatalog(emptyList(), emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.DECLARATION, ArticleType.CHANGEMENT_POSITION)

        /**
         * From statements and changes built in code or already read. A change is kept only when its two statements
         * are found by [addressOf], are of the person it names, and were said on different days, the earlier first.
         */
        fun of(
            statements: List<PublicStatement>,
            changes: List<PositionChange>,
            addressOf: (PublicStatement) -> ContentAddress? = { it.address },
        ): StatementCatalog {
            val byAddress = statements.mapNotNull { statement -> addressOf(statement)?.let { it to statement } }.toMap()
            val pairs = changes.mapNotNull { change ->
                val earlier = byAddress[change.earlier] ?: return@mapNotNull null
                val later = byAddress[change.later] ?: return@mapNotNull null
                if (earlier.person != change.person || later.person != change.person || earlier.saidOn >= later.saidOn) return@mapNotNull null
                PositionChangePair(change, earlier, later)
            }
            return StatementCatalog(
                statements = statements.sortedWith(compareByDescending<PublicStatement> { it.saidOn }.thenBy { it.quote }),
                changes = pairs.sortedWith(compareByDescending<PositionChangePair> { it.later.saidOn }.thenBy { it.subject }),
            )
        }

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts.
         */
        fun from(articles: List<Article>): StatementCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            return of(latest.mapNotNull(PublicStatement::from), latest.mapNotNull(PositionChange::from))
        }
    }
}
