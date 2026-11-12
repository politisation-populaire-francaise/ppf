package org.politisationpopulairefrancaise.core.elections.argent

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.signing.SignedEvent
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/** The quality of the person when the declaration was filed: it sets what the law lets PPF show. */
enum class DeclarantQuality(val tagValue: String) {
    MEMBER_OF_PARLIAMENT("parlementaire"),
    MEMBER_OF_EUROPEAN_PARLIAMENT("depute-europeen"),
    MINISTER("ministre"),

    /** A minister who left office: their final declaration of assets is published for six months. */
    FORMER_MINISTER("ancien-ministre"),
    LOCAL_EXECUTIVE("elu-local"),

    /** A candidate to the presidential election: declarations published « sans contrôle » of the HATVP. */
    PRESIDENTIAL_CANDIDATE("candidat-presidentielle"),
    ;

    /** The HATVP publishes the declaration of a presidential candidate without checking it: the screens say so. */
    val uncheckedByHatvp: Boolean get() = this == PRESIDENTIAL_CANDIDATE

    companion object {
        fun fromTag(value: String?): DeclarantQuality? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** The declaration as the HATVP publishes it: the day it was filed, its official page, the day the page was updated. */
data class HatvpDeclaration(val filedOn: CivilDate, val url: String, val updatedOn: CivilDate?)

/** One line of the declared incomes: an activity, a year, the net amount before tax (null when « néant » is declared). */
data class DeclaredIncome(val activity: String, val year: Int, val netBeforeTax: Amount?)

/** A management or advisory position, as declared. */
data class Directorship(val organisation: String, val function: String, val period: String?, val remuneration: Amount?)

/** A direct holding in a company, as declared: number of shares, percentage when known, value, remuneration. */
data class Holding(val company: String, val shares: Long?, val percentage: Percentage?, val value: Amount?, val remuneration: Amount?)

/** The professional activity of the spouse as published, never their name; the employer is a company, never a person. */
data class SpouseActivity(val activity: String, val employer: String?)

/** The parts of a declaration of interests that may be declared « néant ». */
enum class InterestSection(val tagValue: String) {
    INCOMES("revenus"),
    DIRECTORSHIPS("fonctions"),
    HOLDINGS("participations"),
    SPOUSE("conjoint"),
    ;

    companion object {
        fun fromTag(value: String?): InterestSection? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

private fun readDeclaration(event: SignedEvent): HatvpDeclaration? = event.fields(MoneyTags.HATVP_DECLARATION).firstOrNull()?.let { f ->
    val filed = CivilDate.parseIso(f.at(0)) ?: return null
    val url = f.at(1)?.takeIf(MoneyFields::isHttps) ?: return null
    val updated = f.at(2)?.let { CivilDate.parseIso(it) ?: return null }
    HatvpDeclaration(filed, url, updated)
}

/**
 * An extract of a declaration of interests published by the HATVP (code électoral, article LO 135-1 III; loi
 * n° 2013-907, articles 5 and 12), reused under the Licence Ouverte without being altered, with its source and the
 * date of its update: incomes by activity and by year, management and advisory positions, direct holdings, and the
 * professional activity of the spouse (never their name). Investment funds are not declared: the screens say so.
 *
 * The content is not read at all when it carries a field for a name, an address, an account or a bank
 * ([MoneyFields.onlyAllowed]).
 */
data class InterestsDeclaration(
    val article: Article?,
    val person: ContentAddress,
    val quality: DeclarantQuality,
    val declaration: HatvpDeclaration,
    val incomes: List<DeclaredIncome>,
    val directorships: List<Directorship>,
    val holdings: List<Holding>,
    val spouseActivity: SpouseActivity?,
    /** The sections declared « néant ». */
    val declaredNone: Set<InterestSection>,
) {
    val address: ContentAddress? get() = article?.address

    /** « Déclaration non contrôlée par la HATVP », for the declaration of a presidential candidate. */
    val uncheckedByHatvp: Boolean get() = quality.uncheckedByHatvp

    val isExample: Boolean get() = article?.title?.trimStart()?.startsWith(VoirCatalog.EXAMPLE_MARKER) == true

    /** The incomes of one activity, the most recent year first. */
    fun incomesOf(activity: String): List<DeclaredIncome> = incomes.filter { it.activity == activity }.sortedByDescending { it.year }

    companion object {
        private val ALLOWED = setOf(MoneyTags.HATVP_DECLARATION, MoneyTags.QUALITY, MoneyTags.INCOME, MoneyTags.DIRECTORSHIP, MoneyTags.HOLDING, MoneyTags.SPOUSE_ACTIVITY, MoneyTags.DECLARED_NONE)

        fun from(article: Article): InterestsDeclaration? {
            if (article.type != ArticleType.DECLARATION_INTERETS) return null
            val event = article.event
            if (!MoneyFields.onlyAllowed(event, ALLOWED)) return null
            val person = MoneyFields.person(event) ?: return null
            val quality = DeclarantQuality.fromTag(event.value(MoneyTags.QUALITY)) ?: return null
            val declaration = readDeclaration(event) ?: return null
            val incomes = event.fields(MoneyTags.INCOME).map { f ->
                val activity = f.at(0) ?: return null
                val year = f.at(1)?.takeIf { it.length == 4 }?.toIntOrNull() ?: return null
                val text = f.at(2) ?: return null
                val amount = if (text.equals("neant", ignoreCase = true) || text.equals("néant", ignoreCase = true)) null else Amount.parse(text) ?: return null
                DeclaredIncome(activity, year, amount)
            }
            val directorships = event.fields(MoneyTags.DIRECTORSHIP).map { f ->
                Directorship(
                    organisation = f.at(0) ?: return null,
                    function = f.at(1) ?: return null,
                    period = f.at(2),
                    remuneration = f.at(3)?.let { Amount.parse(it) ?: return null },
                )
            }
            val holdings = event.fields(MoneyTags.HOLDING).map { f ->
                Holding(
                    company = f.at(0) ?: return null,
                    shares = f.at(1)?.let { text -> text.filterNot { it == ' ' || it == ' ' || it == ' ' }.toLongOrNull()?.takeIf { it >= 0 } ?: return null },
                    percentage = f.at(2)?.let { Percentage.parse(it) ?: return null },
                    value = f.at(3)?.let { Amount.parse(it) ?: return null },
                    remuneration = f.at(4)?.let { Amount.parse(it) ?: return null },
                )
            }
            val spouse = event.fields(MoneyTags.SPOUSE_ACTIVITY).let { lines ->
                if (lines.size > 1) return null
                lines.firstOrNull()?.let { f -> SpouseActivity(f.at(0) ?: return null, f.at(1)) }
            }
            val none = event.fields(MoneyTags.DECLARED_NONE).map { InterestSection.fromTag(it.at(0)) ?: return null }.toSet()
            // A section is either declared « néant » or filled, never both.
            if (InterestSection.INCOMES in none && incomes.isNotEmpty()) return null
            if (InterestSection.DIRECTORSHIPS in none && directorships.isNotEmpty()) return null
            if (InterestSection.HOLDINGS in none && holdings.isNotEmpty()) return null
            if (InterestSection.SPOUSE in none && spouse != null) return null
            return InterestsDeclaration(article, person, quality, declaration, incomes, directorships, holdings, spouse, none)
        }
    }
}

/** The categories of a declaration of assets, debts included. Only their totals are ever shown. */
enum class AssetCategory(val tagValue: String) {
    REAL_ESTATE("immeubles"),
    SECURITIES("valeurs-mobilieres"),
    LIFE_INSURANCE("assurance-vie"),
    BANK_DEPOSITS("comptes-et-livrets"),
    VEHICLES("vehicules"),
    BUSINESSES("fonds-de-commerce"),
    OTHER("autres-biens"),
    DEBTS("dettes"),
    ;

    companion object {
        fun fromTag(value: String?): AssetCategory? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/**
 * A declaration of assets, shown only as its link and the totals by category, debts included, with the quality of
 * the person when it was filed; never the declaration copied nor archived by PPF.
 *
 * Only the declarations the law publishes: ministers in office, former ministers for six months, candidates to the
 * presidential election (published by the HATVP at the latest fifteen days before the first round, « sans
 * contrôle »). The reader refuses the declaration of a member of Parliament or of a local elected official: publishing
 * it, even one figure seen at the prefecture, is punished (loi n° 2013-907, article 26 III; code pénal, article
 * 226-1). Its page must be the one of the HATVP.
 */
data class AssetDeclaration(
    val article: Article?,
    val person: ContentAddress,
    val quality: DeclarantQuality,
    val declaration: HatvpDeclaration,
    /** One total per category, debts included, in the order of [AssetCategory]. */
    val totals: Map<AssetCategory, Amount>,
) {
    val address: ContentAddress? get() = article?.address

    val uncheckedByHatvp: Boolean get() = quality.uncheckedByHatvp

    val isExample: Boolean get() = article?.title?.trimStart()?.startsWith(VoirCatalog.EXAMPLE_MARKER) == true

    companion object {
        private val ALLOWED = setOf(MoneyTags.HATVP_DECLARATION, MoneyTags.QUALITY, MoneyTags.ASSET_TOTAL)

        /** The qualities whose declaration of assets the law publishes. */
        val PUBLISHED_QUALITIES: Set<DeclarantQuality> = setOf(DeclarantQuality.MINISTER, DeclarantQuality.FORMER_MINISTER, DeclarantQuality.PRESIDENTIAL_CANDIDATE)

        /** The official pages of the HATVP. */
        fun isHatvpPage(url: String): Boolean = url.startsWith("https://www.hatvp.fr/") || url.startsWith("https://hatvp.fr/")

        /** The pages of the demonstrations, reserved for examples. */
        const val EXAMPLE_PAGES: String = "https://example.org/exemple/"

        fun from(article: Article): AssetDeclaration? {
            if (article.type != ArticleType.PATRIMOINE) return null
            val event = article.event
            if (!MoneyFields.onlyAllowed(event, ALLOWED)) return null
            val person = MoneyFields.person(event) ?: return null
            val quality = DeclarantQuality.fromTag(event.value(MoneyTags.QUALITY)) ?: return null
            // Never the declaration of assets of a member of Parliament or of a local elected official (article 26 III).
            if (quality !in PUBLISHED_QUALITIES) return null
            // The page of the HATVP; a demonstration ([EXEMPLE]) points to example.org instead, never to a made-up page of the HATVP.
            val example = article.title.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)
            val declaration = readDeclaration(event)?.takeIf { isHatvpPage(it.url) || (example && it.url.startsWith(EXAMPLE_PAGES)) } ?: return null
            val lines = event.fields(MoneyTags.ASSET_TOTAL).map { f ->
                val category = AssetCategory.fromTag(f.at(0)) ?: return null
                category to (Amount.parse(f.at(1)) ?: return null)
            }
            if (lines.isEmpty() || lines.map { it.first }.distinct().size != lines.size) return null
            val totals = lines.toMap()
            return AssetDeclaration(article, person, quality, declaration, AssetCategory.entries.mapNotNull { c -> totals[c]?.let { c to it } }.toMap())
        }
    }
}
