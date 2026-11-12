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

    /** The public declaration: `day | where it was made or reported | page (https)`. Always present. */
    const val DECLARED = "ppf-candidacy-declared"

    /** The official list that names the person: `day of publication | page of the official list (https)`. */
    const val OFFICIAL = "ppf-candidacy-official"

    /** The withdrawal: `day | where it was announced or reported | page (https)`. */
    const val WITHDRAWN = "ppf-candidacy-withdrawn"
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
    val declared: CandidacyStep,
    val official: CandidacyStep?,
    val withdrawn: CandidacyStep?,
    val sources: List<Source>,
) {
    val address: ContentAddress? get() = article?.address

    /** Fictional, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = election.label.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    /** The step that gives the current status: the withdrawal, the official list or the declaration. */
    val currentStep: CandidacyStep get() = when (status) {
        CandidacyStatus.WITHDRAWN -> withdrawn ?: declared
        CandidacyStatus.OFFICIAL -> official ?: declared
        CandidacyStatus.DECLARED -> declared
    }

    val isWithdrawn: Boolean get() = status == CandidacyStatus.WITHDRAWN

    companion object {
        /**
         * Reads a candidacy; null when the block is not well formed: an unknown ballot, no election, no person or
         * several, an unknown status, no declaration with its day, its source and its https page, an official
         * candidacy without the official list, a withdrawn one without its withdrawal, or steps out of order.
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
            val declared = event.fields(CandidacyTags.DECLARED).firstOrNull()?.let { reportedStep(it) ?: return null } ?: return null
            val official = event.fields(CandidacyTags.OFFICIAL).firstOrNull()?.let { f ->
                val date = CivilDate.parseIso(f.at(0)) ?: return null
                val url = f.at(1)?.takeIf { it.startsWith("https://") } ?: return null
                CandidacyStep(date, null, url)
            }
            val withdrawn = event.fields(CandidacyTags.WITHDRAWN).firstOrNull()?.let { reportedStep(it) ?: return null }
            if (status == CandidacyStatus.OFFICIAL && official == null) return null
            // A withdrawn candidacy says when and where; a candidacy that is not withdrawn carries no withdrawal.
            if ((status == CandidacyStatus.WITHDRAWN) != (withdrawn != null)) return null
            if (official != null && official.date < declared.date) return null
            if (withdrawn != null && withdrawn.date < declared.date) return null
            return Candidacy(article, kind, election, candidate, status, declared, official, withdrawn, event.sources())
        }

        /** `day | who reported it | page (https)`: the three are required. */
        private fun reportedStep(fields: List<String?>): CandidacyStep? {
            val date = CivilDate.parseIso(fields.at(0)) ?: return null
            val source = fields.at(1) ?: return null
            val url = fields.at(2)?.takeIf { it.startsWith("https://") } ?: return null
            return CandidacyStep(date, source, url)
        }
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
    fun of(candidate: ContentAddress): List<Candidacy> = all.filter { it.candidate == candidate }.sortedByDescending { it.declared.date }

    /** True once the official list of [electionId] is published on [today]: at least one candidacy is official. */
    fun hasOfficialList(electionId: String, today: CivilDate): Boolean =
        of(electionId).any { it.official != null && it.official.date <= today }

    /**
     * The candidacies the rubric lists for [electionId] on [today]: every publicly declared one until the official
     * list, then the official ones only (« à la publication de la liste officielle, la rubrique s'y aligne »).
     * Withdrawn candidacies and declarations dated after [today] are left out ([withdrawn] keeps the former visible).
     */
    fun listed(electionId: String, today: CivilDate): List<Candidacy> {
        val current = of(electionId).filter { !it.isWithdrawn && it.declared.date <= today }
        return if (hasOfficialList(electionId, today)) current.filter { it.status == CandidacyStatus.OFFICIAL } else current
    }

    /** The withdrawn candidacies of [electionId] on [today]: said apart, never silently erased. */
    fun withdrawn(electionId: String, today: CivilDate): List<Candidacy> =
        of(electionId).filter { it.isWithdrawn && (it.withdrawn?.date ?: it.declared.date) <= today }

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
