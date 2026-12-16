package org.politisationpopulairefrancaise.core.elections.justice

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.elections.scrutins.PartialDate
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.FactStatus
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.links
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/**
 * The tags of a public accusation (`ppf-type` = `accusation-publique`, section 10.6). The person accused is a link to
 * their sheet in « Voir » with the role `personne`; the domain is [JusticeTags.DOMAIN]; a case of « Voir » that
 * followed may be linked with the role [ROLE_CASE].
 */
object AccusationTags {
    /** `plainte-publique`, `temoignage-public` or `enquete-presse` ([AccusationNature]). */
    const val NATURE = "ppf-accusation-nature"

    /** When the accusation was made public: AAAA, AAAA-MM or AAAA-MM-JJ, as the source gives it. */
    const val DATE = "ppf-accusation-date"

    /** Who accuses, exactly as the source says it (« une ancienne collaboratrice, selon le média … »). */
    const val ACCUSER = "ppf-accusation-accuser"

    /** How many persons accuse, as the source gives it, when it gives a number. */
    const val ACCUSER_COUNT = "ppf-accusation-accuser-count"

    /** The identified source: `medium | day of publication (AAAA-MM-JJ) | exact title | page (https)`. Required. */
    const val SOURCE = "ppf-accusation-source"

    /** A short, exact quotation of the source ([PublicAccusation.MAX_QUOTE_LENGTH] characters at most). Optional. */
    const val QUOTE = "ppf-accusation-quote"

    /** The public answer of the person accused: `day (AAAA-MM-JJ) | page (https) | short exact quotation`. Optional. */
    const val RESPONSE = "ppf-accusation-response"

    /**
     * What is known to have followed: `outcome | day (optional) | page (https, required except for aucune-connue)`
     * ([AccusationOutcome]). Absent: nothing known.
     */
    const val OUTCOME = "ppf-accusation-outcome"

    /** Link role from an accusation to the case of « Voir » that followed it, when there is one. */
    const val ROLE_CASE = "affaire"
}

/** How the accusation was made public. Never a rumour: always a person identified or a press investigation identified. */
enum class AccusationNature(val tagValue: String) {
    /** A complaint made public by the person who filed it or reported by an identified medium. */
    PUBLIC_COMPLAINT("plainte-publique"),

    /** A public testimony of an identified person. */
    PUBLIC_TESTIMONY("temoignage-public"),

    /** An identified press investigation naming its sources or their number. */
    PRESS_INVESTIGATION("enquete-presse"),
    ;

    companion object {
        fun fromTag(value: String?): AccusationNature? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** What is known to have followed an accusation, in the same words for everyone. */
enum class AccusationOutcome(val tagValue: String) {
    NONE_KNOWN("aucune-connue"),
    COMPLAINT("plainte"),
    INVESTIGATION("enquete"),
    NO_FURTHER_ACTION("classement"),
    DISMISSAL("non-lieu"),
    ACQUITTAL("relaxe"),
    CONVICTION("condamnation"),

    /** The person who accused was convicted for false accusation (« dénonciation calomnieuse »). */
    FALSE_ACCUSATION_CONVICTION("condamnation-denonciation-calomnieuse"),
    ;

    companion object {
        fun fromTag(value: String?): AccusationOutcome? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** The identified source of an accusation. The screens show the medium and the day; the exact title stays in the data. */
data class AccusationSource(val medium: String, val publishedOn: CivilDate, val title: String, val url: String)

/** The public answer of the person accused, in their own short words. */
data class AccusationResponse(val day: CivilDate, val url: String, val quote: String)

/** What followed, with its day and its page when one is known. */
data class AccusationFollowUp(val outcome: AccusationOutcome, val day: CivilDate?, val url: String?)

/**
 * A public accusation (decision of the owner of 12 November 2026, section 10.6: « on inscrit même les accusations,
 * leur nombre etc tout ce qui est public »): made publicly by identified persons or reported by an identified press
 * investigation, with the number of accusers as the source gives it. Always: the status « allégué » ([status]), the
 * exact attribution (« selon … »), the public answer of the person accused when there is one, what followed, and the
 * presumption of innocence. Never a rumour without an identified source, never an element of private life that is
 * not an offence alleged or judged; never an adjective of PPF.
 *
 * [article] is the signed content the accusation was read from; null for values built in code (tests, previews).
 */
data class PublicAccusation(
    val article: Article?,
    /** The sheet in « Voir » of the person accused. */
    val person: ContentAddress,
    val domain: JusticeDomain,
    val nature: AccusationNature,
    val date: PartialDate,
    /** Who accuses, as the source says it. */
    val accuser: String,
    /** How many persons accuse, as the source gives it; null when it gives no number. */
    val accuserCount: Int?,
    val source: AccusationSource,
    val quote: String?,
    val response: AccusationResponse?,
    val followUp: AccusationFollowUp,
    /** The case of « Voir » that followed, when there is one. */
    val case: ContentAddress?,
) {
    val address: ContentAddress? get() = article?.address

    /** Always « allégué »: an accusation is never shown as established, whatever followed. */
    val status: FactStatus get() = FactStatus.ALLEGED

    val section: JusticeSection get() = JusticeSection.of(domain)

    /** A fictional accusation, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = source.medium.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    companion object {
        /** A quotation stays short: the exact words, not the article. */
        const val MAX_QUOTE_LENGTH: Int = 300

        /**
         * Reads a public accusation; null when the block is not well formed. Above all, an accusation without its
         * identified source (medium, day, exact title, https page) is never read: no rumour. Also refused: no person
         * or several, no domain, no nature, no date or one that cannot be read, no accuser, a number of accusers that
         * is not a positive whole number, a quotation or an answer that is too long or without its page, an unknown
         * follow-up, or a known follow-up without its page.
         */
        fun from(article: Article): PublicAccusation? {
            if (article.type != ArticleType.ACCUSATION_PUBLIQUE) return null
            val event = article.event
            val person = event.links(VoirTags.ROLE_PERSON).singleOrNull() ?: return null
            val domain = JusticeDomain.fromTag(event.value(JusticeTags.DOMAIN)) ?: return null
            val nature = AccusationNature.fromTag(event.value(AccusationTags.NATURE)) ?: return null
            val date = PartialDate.parse(event.value(AccusationTags.DATE)) ?: return null
            val accuser = event.value(AccusationTags.ACCUSER) ?: return null
            val accuserCount = event.value(AccusationTags.ACCUSER_COUNT)?.let { text -> text.toIntOrNull()?.takeIf { it >= 1 } ?: return null }

            val sourceFields = event.fields(AccusationTags.SOURCE).firstOrNull() ?: return null
            val source = AccusationSource(
                medium = sourceFields.at(0) ?: return null,
                publishedOn = CivilDate.parseIso(sourceFields.at(1)) ?: return null,
                title = sourceFields.at(2) ?: return null,
                url = sourceFields.at(3)?.takeIf(::isHttps) ?: return null,
            )
            val quote = event.value(AccusationTags.QUOTE)?.let { text -> text.takeIf { it.length <= MAX_QUOTE_LENGTH } ?: return null }
            val response = event.fields(AccusationTags.RESPONSE).firstOrNull()?.let { f ->
                AccusationResponse(
                    day = CivilDate.parseIso(f.at(0)) ?: return null,
                    url = f.at(1)?.takeIf(::isHttps) ?: return null,
                    quote = f.at(2)?.takeIf { it.length <= MAX_QUOTE_LENGTH } ?: return null,
                )
            }
            val followUp = event.fields(AccusationTags.OUTCOME).firstOrNull()?.let { f ->
                val outcome = AccusationOutcome.fromTag(f.at(0)) ?: return null
                val day = f.at(1)?.let { CivilDate.parseIso(it) ?: return null }
                val url = f.at(2)?.let { url -> url.takeIf(::isHttps) ?: return null }
                if (outcome != AccusationOutcome.NONE_KNOWN && url == null) return null
                AccusationFollowUp(outcome, day, url)
            } ?: AccusationFollowUp(AccusationOutcome.NONE_KNOWN, null, null)
            val case = event.links(AccusationTags.ROLE_CASE).let { if (it.size > 1) return null else it.firstOrNull() }
            return PublicAccusation(article, person, domain, nature, date, accuser, accuserCount, source, quote, response, followUp, case)
        }

        private fun isHttps(value: String): Boolean = value.startsWith("https://")
    }
}

/** The public accusations, assembled on the device from the trusted editorial contents. */
class PublicAccusationCatalog(
    /** The most recent first. */
    val all: List<PublicAccusation>,
) {
    /** The accusations against [person], the most recent first. */
    fun of(person: ContentAddress): List<PublicAccusation> = all.filter { it.person == person }

    val isEmpty: Boolean get() = all.isEmpty()

    companion object {
        val EMPTY: PublicAccusationCatalog = PublicAccusationCatalog(emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.ACCUSATION_PUBLIQUE)

        /** From accusations built in code or already read: the most recent first (by the last day each date may be), then by source. */
        fun of(accusations: List<PublicAccusation>): PublicAccusationCatalog =
            PublicAccusationCatalog(accusations.sortedWith(compareByDescending<PublicAccusation> { it.date.latest }.thenBy { it.source.url }))

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts.
         */
        fun from(articles: List<Article>): PublicAccusationCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            return of(latest.mapNotNull(PublicAccusation::from))
        }
    }
}
