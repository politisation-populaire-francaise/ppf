package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.isWebAddress
import org.politisationpopulairefrancaise.core.voir.VoirTags.sources
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/** Where the date of the next vote of a ballot stands (`docs/integration/elections.md`, section 4). */
enum class VoteStatus(val tagValue: String) {
    /** Announced by an official page; the decree of convocation is still to be published. */
    ANNOUNCED("annoncee"),

    /** Set by a decree published in the Journal officiel. */
    CONVENED("convoquee"),

    /** No day is set yet: only a year or a month is known, or nothing at all. */
    NOT_SET("non-fixee"),
    ;

    companion object {
        fun fromTag(value: String?): VoteStatus? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/**
 * When a vote took or takes place, in the words of the page (« 18 avril et 2 mai 2027 », « Mars 2028, jour non
 * fixé ») and, when the day is known, its first voting day in mainland France.
 */
data class VoteMoment(val label: String, val firstDay: CivilDate?)

/** The day the official list of the candidates is expected at the latest, with the official text that sets the rule. */
data class OfficialListDate(val date: CivilDate, val source: String)

/**
 * One kind of ballot of the « Élections » rubric (`ppf-type` = `scrutin`): what is elected, who votes, how, for how
 * long, the last and the next vote. A real content written from the official sources it cites, each with the day it
 * was read; the particular cases (Paris, the metropolis of Lyon, New Caledonia…) are in the Markdown body.
 *
 * The dates of the next vote, its deadlines and its reminders are not copied here: [calendarElection] names the
 * election of the personal electoral calendar (DE-28, `core.decider.ElectionCalendar`) that carries them.
 */
data class Scrutin(
    val article: Article,
    val kind: ElectionKind,
    val elects: String,
    val voters: String,
    val votingSystem: String,
    /** Null when nobody is elected (referendums) or when the mandates differ too much to be said in one line. */
    val term: String?,
    val lastVote: VoteMoment?,
    val nextVote: VoteMoment?,
    val status: VoteStatus,
    val calendarElection: String?,
    val officialList: OfficialListDate?,
    val sources: List<Source>,
) {
    val address: ContentAddress get() = article.address
    val title: String get() = article.title

    /** The details and the particular cases, in Markdown. */
    val body: String get() = article.body

    /** What makes the signing tool hesitate, in plain words for the team. */
    fun warnings(): List<String> = buildList {
        sources.filter { it.date == null }.forEach { add("source without the day it was read: ${it.name}") }
        sources.filter { it.url == null }.forEach { add("source without its address: ${it.name}") }
        if (lastVote == null) add("no last vote")
        if (nextVote == null) add("no next vote")
    }

    companion object {
        /**
         * Reads the page of a ballot; null when the block is not well formed: an unknown ballot, a missing line of
         * « L'essentiel », a date that cannot be read, a vote said announced or convened without its day, or no
         * official source with its address and the day it was read.
         */
        fun from(article: Article): Scrutin? {
            if (article.type != ArticleType.SCRUTIN) return null
            val event = article.event
            val kind = ElectionKind.fromId(event.value(ScrutinTags.KIND)) ?: return null
            val elects = event.value(ScrutinTags.ELECTS) ?: return null
            val voters = event.value(ScrutinTags.VOTERS) ?: return null
            val votingSystem = event.value(ScrutinTags.VOTING_SYSTEM) ?: return null
            val status = VoteStatus.fromTag(event.value(ScrutinTags.VOTE_STATUS)) ?: return null
            // A line that is written but cannot be read makes the whole block unread; an absent line is simply unknown.
            val lastVote = event.fields(ScrutinTags.LAST_VOTE).firstOrNull()?.let { readMoment(it) ?: return null }
            val nextVote = event.fields(ScrutinTags.NEXT_VOTE).firstOrNull()?.let { readMoment(it) ?: return null }
            // An announced or convened vote has its day; a vote without a day is « non fixée ».
            if ((status != VoteStatus.NOT_SET) != (nextVote?.firstDay != null)) return null
            if (lastVote?.firstDay != null && nextVote?.firstDay != null && nextVote.firstDay <= lastVote.firstDay) return null
            val officialList = event.fields(ScrutinTags.OFFICIAL_LIST).firstOrNull()?.let { f ->
                val date = CivilDate.parseIso(f.at(0)) ?: return null
                val source = f.at(1)?.takeIf { it.startsWith("https://") } ?: return null
                OfficialListDate(date, source)
            }
            val sources = event.sources()
            if (sources.none { it.url?.let(::isWebAddress) == true && it.date != null }) return null
            return Scrutin(
                article = article,
                kind = kind,
                elects = elects,
                voters = voters,
                votingSystem = votingSystem,
                term = event.value(ScrutinTags.TERM),
                lastVote = lastVote,
                nextVote = nextVote,
                status = status,
                calendarElection = event.value(ScrutinTags.CALENDAR),
                officialList = officialList,
                sources = sources,
            )
        }

        /** `words | first day (optional)`; null when the words are missing or the day cannot be read. */
        private fun readMoment(fields: List<String?>): VoteMoment? {
            val label = fields.at(0) ?: return null
            val dayText = fields.at(1) ?: return VoteMoment(label, null)
            return VoteMoment(label, CivilDate.parseIso(dayText) ?: return null)
        }
    }
}

/** The pages of the ballots, one per kind, in the order of the menu. */
class ScrutinCatalog(
    /** In the order of [ElectionKind.menuOrder]; a kind without a published page is simply absent. */
    val all: List<Scrutin>,
) {
    fun of(kind: ElectionKind): Scrutin? = all.firstOrNull { it.kind == kind }

    val isEmpty: Boolean get() = all.isEmpty()

    companion object {
        val EMPTY: ScrutinCatalog = ScrutinCatalog(emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.SCRUTIN)

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts, and for a given kind the page updated last.
         */
        fun from(articles: List<Article>): ScrutinCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            val byKind = latest.mapNotNull(Scrutin::from).groupBy { it.kind }
            return ScrutinCatalog(ElectionKind.menuOrder.mapNotNull { kind -> byKind[kind]?.maxBy { it.article.updatedAt } })
        }
    }
}
