package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.links
import org.politisationpopulairefrancaise.core.voir.VoirTags.sources
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/**
 * The tags of a candidacy (`ppf-type` = `candidature`). The person is a link to their sheet in « Voir » with the role
 * `candidat` (the same link as in a comparator sheet); the election is named with `ppf-election` and the kind of
 * ballot with `ppf-scrutin`.
 */
object CandidacyTags {
    /** `declaree`, `officielle` or `retiree` ([CandidacyStatus]). */
    const val STATUS = "ppf-candidacy-status"

    /**
     * The public declaration: `date as the source gives it (AAAA, AAAA-MM, AAAA-MM-JJ, or empty) | where it was made
     * or reported | page (https)`. Always present; with an empty date, [KNOWN_SINCE] is required.
     */
    const val DECLARED = "ppf-candidacy-declared"

    /** The day of the oldest dated source that reports the candidacy, when the day of the declaration was not found (AAAA-MM-JJ). */
    const val KNOWN_SINCE = "ppf-candidacy-known-since"

    /** The official list that names the person: `day of publication | page of the official list (https)`. */
    const val OFFICIAL = "ppf-candidacy-official"

    /** The withdrawal: `day | where it was announced or reported | page (https)`. */
    const val WITHDRAWN = "ppf-candidacy-withdrawn"

    /** The label the person runs under, as they state it (a party, a movement, « sans étiquette »). Optional. */
    const val LABEL = "ppf-candidacy-label"

    /** A short, exact quotation of the declaration ([Candidacy.MAX_QUOTE_LENGTH] characters at most). Optional. */
    const val QUOTE = "ppf-candidacy-quote"

    /** The last time a source confirmed the candidacy: `day | page (https)`. Optional. */
    const val CONFIRMED = "ppf-candidacy-confirmed"

    /** The campaign site (https). Kept in the data, never shown nor linked by the application. Optional. */
    const val CAMPAIGN_SITE = "ppf-campaign-site"
}

/** Where a candidacy stands. The same three words for everyone, each with its date and its source. */
enum class CandidacyStatus(val tagValue: String) {
    /** Declared in public by the person; the official list is not published yet, or does not name them. */
    DECLARED("declaree"),

    /** Named by the official list of the candidates. */
    OFFICIAL("officielle"),

    /** Withdrawn by the person, or ended before the official list. */
    WITHDRAWN("retiree"),
    ;

    companion object {
        fun fromTag(value: String?): CandidacyStatus? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/** One dated step of a candidacy with its source: who reported it ([source], absent for the official list) and the page. */
data class CandidacyStep(val date: CivilDate, val source: String?, val url: String)

/**
 * The public declaration of a candidacy: when, as precisely as the source says ([date]: a year, a month or a day),
 * where it was made or reported ([source]) and the page ([url]). When the date of the declaration was not found,
 * [date] is null and [knownSince] gives the day of the oldest dated source that reports the candidacy: the screen
 * then says « connue depuis le … », never a made-up date.
 */
data class CandidacyDeclaration(
    val date: PartialDate?,
    val knownSince: CivilDate?,
    val source: String,
    val url: String,
) {
    init {
        require(date != null || knownSince != null) { "a declaration has its date, or the day it is known since" }
    }

    /** The first day the candidacy is known to be public: the earliest day of [date], else [knownSince]. Used to list and to order, never shown as the date of the declaration. */
    val publicSince: CivilDate get() = date?.earliest ?: knownSince ?: error("unreachable: checked at construction")
}

/**
 * The candidacy of one person to one election (decision of the owner of 12 November 2026: « oui tous les candidats
 * déclarés publiquement jusqu'à la liste officielle »). Every candidacy carries the date and the source of its public
 * declaration; when the official list is published the rubric follows it ([CandidacyCatalog.listed]). It replaces,
 * for the « Élections » rubric, the rule of 7 November « les candidats déclarés qui le demandent » (D-117, Q1).
 *
 * The same lines for everyone: no word about the chances, the weight or the seriousness of a candidacy.
 *
 * [article] is the signed content the candidacy was read from; null for values built in code (tests, previews).
 */
data class Candidacy(
    val article: Article?,
    val kind: ElectionKind,
    val election: Election,
    /** The sheet of the person in « Voir ». */
    val candidate: ContentAddress,
    val status: CandidacyStatus,
    val declared: CandidacyDeclaration,
    val official: CandidacyStep?,
    val withdrawn: CandidacyStep?,
    val sources: List<Source>,
    /** The label the person runs under, as they state it; null when the content gives none. */
    val label: String? = null,
    /** A short, exact quotation of the declaration; null when none was found word for word. */
    val quote: String? = null,
    /** The last time a source confirmed the candidacy: its day and its page. */
    val lastConfirmed: CandidacyStep? = null,
    /**
     * The campaign site. Kept in the data only: the application never shows it nor links to it (no link to a campaign
     * site other than the programme: PPF gives no advantage to a candidate, code électoral, article L. 52-8).
     */
    val campaignSite: String? = null,
) {
    val address: ContentAddress? get() = article?.address

    /** Fictional, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = election.label.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    /** The day of the step that gives the current status: the withdrawal, the official list, or the first day the declaration is known. */
    val currentDay: CivilDate get() = when (status) {
        CandidacyStatus.WITHDRAWN -> withdrawn?.date ?: declared.publicSince
        CandidacyStatus.OFFICIAL -> official?.date ?: declared.publicSince
        CandidacyStatus.DECLARED -> declared.publicSince
    }

    val isWithdrawn: Boolean get() = status == CandidacyStatus.WITHDRAWN

    companion object {
        /** A quotation stays short: the exact sentence, not the speech. */
        const val MAX_QUOTE_LENGTH: Int = 300

        /**
         * Reads a candidacy; null when the block is not well formed: an unknown ballot, no election, no person or
         * several, an unknown status, no declaration with its source and its https page, a declaration with neither
         * its date nor the day it is known since, a date that cannot be read, an official candidacy without the
         * official list, a withdrawn one without its withdrawal, steps out of order, a quotation that is too long,
         * or an address that is not https.
         */
        fun from(article: Article): Candidacy? {
            if (article.type != ArticleType.CANDIDATURE) return null
            val event = article.event
            val kind = ElectionKind.fromId(event.value(ScrutinTags.KIND)) ?: return null
            val election = event.fields(DeciderTags.ELECTION).firstNotNullOfOrNull { f ->
                val id = f.at(0) ?: return@firstNotNullOfOrNull null
                val label = f.at(1) ?: return@firstNotNullOfOrNull null
                Election(id, label, CivilDate.parseIso(f.at(2)))
            } ?: return null
            val candidate = event.links(DeciderTags.ROLE_CANDIDATE).singleOrNull() ?: return null
            val status = CandidacyStatus.fromTag(event.value(CandidacyTags.STATUS)) ?: return null

            val declaredFields = event.fields(CandidacyTags.DECLARED).firstOrNull() ?: return null
            // A date that is written but cannot be read makes the block unread; an empty one needs « known since ».
            val declaredDate = declaredFields.at(0)?.let { PartialDate.parse(it) ?: return null }
            val knownSince = event.value(CandidacyTags.KNOWN_SINCE)?.let { CivilDate.parseIso(it) ?: return null }
            if (declaredDate == null && knownSince == null) return null
            val declaredSource = declaredFields.at(1) ?: return null
            val declaredUrl = declaredFields.at(2)?.takeIf(::isHttps) ?: return null
            val declared = CandidacyDeclaration(declaredDate, knownSince, declaredSource, declaredUrl)

            val official = event.fields(CandidacyTags.OFFICIAL).firstOrNull()?.let { f ->
                val date = CivilDate.parseIso(f.at(0)) ?: return null
                val url = f.at(1)?.takeIf(::isHttps) ?: return null
                CandidacyStep(date, null, url)
            }
            val withdrawn = event.fields(CandidacyTags.WITHDRAWN).firstOrNull()?.let { f ->
                val date = CivilDate.parseIso(f.at(0)) ?: return null
                val source = f.at(1) ?: return null
                val url = f.at(2)?.takeIf(::isHttps) ?: return null
                CandidacyStep(date, source, url)
            }
            if (status == CandidacyStatus.OFFICIAL && official == null) return null
            // A withdrawn candidacy says when and where; a candidacy that is not withdrawn carries no withdrawal.
            if ((status == CandidacyStatus.WITHDRAWN) != (withdrawn != null)) return null
            if (official != null && official.date < declared.publicSince) return null
            if (withdrawn != null && withdrawn.date < declared.publicSince) return null

            val quote = event.value(CandidacyTags.QUOTE)?.let { text -> text.takeIf { it.length <= MAX_QUOTE_LENGTH } ?: return null }
            val lastConfirmed = event.fields(CandidacyTags.CONFIRMED).firstOrNull()?.let { f ->
                val date = CivilDate.parseIso(f.at(0)) ?: return null
                val url = f.at(1)?.takeIf(::isHttps) ?: return null
                CandidacyStep(date, null, url)
            }
            val campaignSite = event.value(CandidacyTags.CAMPAIGN_SITE)?.let { url -> url.takeIf(::isHttps) ?: return null }
            return Candidacy(
                article = article,
                kind = kind,
                election = election,
                candidate = candidate,
                status = status,
                declared = declared,
                official = official,
                withdrawn = withdrawn,
                sources = event.sources(),
                label = event.value(CandidacyTags.LABEL),
                quote = quote,
                lastConfirmed = lastConfirmed,
                campaignSite = campaignSite,
            )
        }

        private fun isHttps(value: String): Boolean = value.startsWith("https://")
    }
}

/**
 * Every candidacy known on the device, assembled from the trusted editorial contents and downloaded in one block:
 * the server never learns which candidate a person looks at. One candidacy per person and election.
 */
class CandidacyCatalog(
    /** In no meaningful order: a screen sorts by name. */
    val all: List<Candidacy>,
) {
    /** Every candidacy to the election named [electionId], withdrawn ones included. */
    fun of(electionId: String): List<Candidacy> = all.filter { it.election.id == electionId }

    /** The candidacy of [candidate] to the election named [electionId]. */
    fun of(electionId: String, candidate: ContentAddress): Candidacy? = all.firstOrNull { it.election.id == electionId && it.candidate == candidate }

    /** Every candidacy of [candidate], the most recently declared first. */
    fun of(candidate: ContentAddress): List<Candidacy> = all.filter { it.candidate == candidate }.sortedByDescending { it.declared.publicSince }

    /** True once the official list of [electionId] is published on [today]: at least one candidacy is official. */
    fun hasOfficialList(electionId: String, today: CivilDate): Boolean =
        of(electionId).any { it.official != null && it.official.date <= today }

    /**
     * The candidacies the rubric lists for [electionId] on [today]: every publicly declared one until the official
     * list, then the official ones only (« à la publication de la liste officielle, la rubrique s'y aligne »).
     * Withdrawn candidacies and declarations dated after [today] are left out ([withdrawn] keeps the former visible).
     */
    fun listed(electionId: String, today: CivilDate): List<Candidacy> {
        val current = of(electionId).filter { !it.isWithdrawn && it.declared.publicSince <= today }
        return if (hasOfficialList(electionId, today)) current.filter { it.status == CandidacyStatus.OFFICIAL } else current
    }

    /** The withdrawn candidacies of [electionId] on [today]: said apart, never silently erased. */
    fun withdrawn(electionId: String, today: CivilDate): List<Candidacy> =
        of(electionId).filter { it.isWithdrawn && it.currentDay <= today }

    val isEmpty: Boolean get() = all.isEmpty()

    companion object {
        val EMPTY: CandidacyCatalog = CandidacyCatalog(emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.CANDIDATURE)

        /**
         * From candidacies built in code or already read. For one person and one election only one counts: the one
         * updated last when they come from contents, else the last of the list.
         */
        fun of(candidacies: List<Candidacy>): CandidacyCatalog =
            CandidacyCatalog(candidacies.groupBy { it.election.id to it.candidate }.values.map { same -> same.maxByOrNull { it.article?.updatedAt ?: Long.MIN_VALUE }?.takeIf { it.article != null } ?: same.last() })

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts.
         */
        fun from(articles: List<Article>): CandidacyCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            return of(latest.mapNotNull(Candidacy::from))
        }
    }
}
