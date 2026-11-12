package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.sources
import org.politisationpopulairefrancaise.core.voir.VoirTags.value

/**
 * The tags of the blocks of the « Élections » rubric (`docs/integration/elections.md`): like the blocks of « Voir »
 * and « Décider », NIP-23 events whose `ppf-type` says what they are. The election itself is named with the tag of
 * « Décider » ([DeciderTags.ELECTION] = `identifier | label | first round`), the sources with `ppf-source`.
 */
object ScrutinTags {
    /** The kind of ballot: the stable identifier of an [ElectionKind] (`presidentielle`, `legislatives`…). */
    const val KIND = "ppf-scrutin"

    // The page of one kind of ballot (`ppf-type` = `scrutin`, [Scrutin]).
    /** What is elected, in a few words. */
    const val ELECTS = "ppf-elects"

    /** Who votes, in a few words. */
    const val VOTERS = "ppf-voters"

    /** How the vote works, in one line. */
    const val VOTING_SYSTEM = "ppf-voting-system"

    /** How long the mandate lasts; absent when nobody is elected (referendums). */
    const val TERM = "ppf-term"

    /** The last vote: `words to show | first voting day (AAAA-MM-JJ, optional)`. */
    const val LAST_VOTE = "ppf-last-vote"

    /** The next vote: `words to show | first voting day (AAAA-MM-JJ, optional)`. */
    const val NEXT_VOTE = "ppf-next-vote"

    /** `annoncee`, `convoquee` or `non-fixee` ([VoteStatus]). */
    const val VOTE_STATUS = "ppf-vote-status"

    /** The identifier of the election of the personal electoral calendar (DE-28) that carries the dates of the next vote. */
    const val CALENDAR = "ppf-calendar"

    /** When the official list of the candidates is expected at the latest: `day (AAAA-MM-JJ) | official source (https)`. */
    const val OFFICIAL_LIST = "ppf-official-list"

    /**
     * One round of a past election, as the official results give it: `number | voting day | registered voters
     * (optional) | voters (optional) | valid votes`.
     */
    const val RESULT_ROUND = "ppf-result-round"

    /**
     * The votes of one candidate in one round: `round | address of the sheet in Voir (optional) | name as the official
     * results write it (required without a sheet) | votes`. The share of the valid votes is never typed: it is
     * computed from the votes and the valid votes of the round.
     */
    const val SCORE = "ppf-score"
}

/**
 * A share of the valid votes (« suffrages exprimés »), in hundredths of a percent: 2785 is 27,85 %, the precision
 * of the official results. Always computed from the two official counts, rounded half up; never typed by hand.
 */
data class VoteShare(val hundredths: Int) : Comparable<VoteShare> {
    /** Between 0 and 1, for the length of a bar. */
    val fraction: Float get() = hundredths / 10_000f

    /** « 27,85 % », « 8,00 % »: two decimals, like the official results, with a no-break space before the sign. */
    fun toFrench(): String = "${hundredths / 100},${(hundredths % 100).toString().padStart(2, '0')} %"

    override fun compareTo(other: VoteShare): Int = hundredths.compareTo(other.hundredths)

    companion object {
        /** The share of [votes] among [expressed] valid votes; null when there is nothing to divide by or [votes] does not fit. */
        fun of(votes: Long, expressed: Long): VoteShare? {
            if (expressed <= 0 || votes < 0 || votes > expressed) return null
            return VoteShare(((votes * 20_000 + expressed) / (2 * expressed)).toInt())
        }

        /**
         * Reads a percentage as an official source publishes it, two decimals at most (« 21,95 », « 21.9 », « 22 »);
         * null for anything else, a negative value or more than 100. Only for results whose counts are not in the
         * content (the electoral record of one candidate): everywhere else the share is computed.
         */
        fun parse(text: String?): VoteShare? {
            val value = text?.trim()?.removeSuffix("%")?.trim()?.replace(',', '.') ?: return null
            val parts = value.split('.')
            if (parts.size > 2 || parts[0].isEmpty() || parts[0].length > 3 || !parts[0].all { it in '0'..'9' }) return null
            val decimals = parts.getOrNull(1)
            if (decimals != null && (decimals.isEmpty() || decimals.length > 2 || !decimals.all { it in '0'..'9' })) return null
            val hundredths = parts[0].toInt() * 100 + (decimals?.padEnd(2, '0')?.toInt() ?: 0)
            return VoteShare(hundredths).takeIf { hundredths <= 10_000 }
        }
    }
}

/**
 * The votes of one candidate in one round. The candidate is named by the address of their sheet in « Voir » when
 * they have one ([sheet]), otherwise by their [name] as the official results write it.
 */
data class CandidateScore(
    val sheet: ContentAddress?,
    val name: String?,
    val votes: Long,
) {
    init {
        require(sheet != null || !name.isNullOrBlank()) { "a candidate is named by a sheet of Voir or by a name" }
        require(votes >= 0) { "votes cannot be negative" }
    }

    fun concerns(candidate: ContentAddress): Boolean = sheet == candidate

    /** The name to show: the one of the sheet in « Voir » ([nameOf]) when there is one, else the one of the results. */
    fun displayName(nameOf: (ContentAddress) -> String?): String = sheet?.let(nameOf) ?: name ?: sheet?.identifier.orEmpty()
}

/** One round of a past election: its day, the official counts and the votes of every candidate. */
data class RoundResults(
    val number: Int,
    val day: CivilDate,
    /** « Inscrits », when the source gives them. */
    val registered: Long?,
    /** « Votants », when the source gives them. */
    val voters: Long?,
    /** « Suffrages exprimés »: what every share is computed from. */
    val expressed: Long,
    /** In the order of the content. Shown by name ([scoresByName]): the application never ranks candidates. */
    val scores: List<CandidateScore>,
) {
    /** The share of the valid votes of [score], a line of this round. */
    fun shareOf(score: CandidateScore): VoteShare? = VoteShare.of(score.votes, expressed)

    fun scoreOf(candidate: ContentAddress): CandidateScore? = scores.firstOrNull { it.concerns(candidate) }

    /** The turnout among the registered voters, when both counts are known. */
    val turnout: VoteShare? get() = if (registered != null && voters != null) VoteShare.of(voters, registered) else null

    /** True when the lines add up to the valid votes: every candidate of the round is listed. */
    val isComplete: Boolean get() = scores.sumOf { it.votes } == expressed

    /**
     * The lines in alphabetical order of the names (accents and case ignored, the [EXEMPLE] mark left out): the same
     * order as everywhere else for candidates (cahier des charges, 9.2), never the order of the votes.
     */
    fun scoresByName(nameOf: (ContentAddress) -> String?): List<CandidateScore> =
        scores.sortedBy { FrenchText.fold(it.displayName(nameOf).removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()) }

    /**
     * The last polling stations of mainland France close at 20 h, Paris time: no result is shown before (code
     * électoral, article L. 52-2).
     */
    val closesAt: Long get() = ParisTime.toEpochSeconds(day, CLOSING_HOUR, 0)

    fun isClosed(epochSeconds: Long): Boolean = epochSeconds >= closesAt

    companion object {
        const val CLOSING_HOUR: Int = 20
    }
}

/** The votes of one candidate in one round of one election: what the sheet of a candidate and the comparator show. */
data class CandidateRoundScore(
    val results: ElectionResults,
    val round: RoundResults,
    val score: CandidateScore,
) {
    val share: VoteShare? get() = round.shareOf(score)
}

/**
 * The official results of a past election (`ppf-type` = `resultats-election`): the ballot ([kind]), the election,
 * its rounds with the votes and the share of the valid votes of every candidate, and the official source they were
 * read from with the day it was read. Only official, proclaimed results: never an estimate, never before the last
 * polling stations close ([visibleRounds]). No rank, no winner mark, no colour: the counts as published.
 *
 * [article] is the signed content the results were read from; null for values built in code (tests, previews).
 */
data class ElectionResults(
    val article: Article?,
    val kind: ElectionKind,
    val election: Election,
    val rounds: List<RoundResults>,
    val sources: List<Source>,
) {
    val address: ContentAddress? get() = article?.address

    /** Fictional results, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = election.label.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    /** The day of the first round. */
    val firstDay: CivilDate? get() = rounds.firstOrNull()?.day

    fun round(number: Int): RoundResults? = rounds.firstOrNull { it.number == number }

    /** The rounds whose polling stations are closed at [epochSeconds], in their order (code électoral, article L. 52-2). */
    fun visibleRounds(epochSeconds: Long): List<RoundResults> = rounds.filter { it.isClosed(epochSeconds) }

    /** The votes of [candidate] round by round; empty when they were not a candidate of this election. */
    fun scoresOf(candidate: ContentAddress): List<CandidateRoundScore> =
        rounds.mapNotNull { round -> round.scoreOf(candidate)?.let { CandidateRoundScore(this, round, it) } }

    /** Every candidate of this election who has a sheet in « Voir ». */
    val sheets: List<ContentAddress> get() = rounds.flatMap { round -> round.scores.mapNotNull { it.sheet } }.distinct()

    /**
     * What makes the signing tool hesitate, in plain words for the team: the counts come from the official source,
     * the tool only says what looks odd.
     */
    fun warnings(): List<String> = buildList {
        rounds.filterNot { it.isComplete }.forEach { round ->
            add("round ${round.number}: the votes listed (${round.scores.sumOf { it.votes }}) do not add up to the valid votes (${round.expressed}): candidates are missing")
        }
        if (sources.none { it.date != null }) add("no source with the day it was read")
    }

    companion object {
        /** A two-round election has two rounds at most; a referendum has one. */
        const val MAX_ROUNDS: Int = 2

        /**
         * Reads the results of an election; null when the block is not well formed: an unknown ballot, a round or a
         * line that cannot be read, counts that contradict each other (more votes than valid votes, more voters than
         * registered voters), a candidate listed twice, or no official source with a web address. A wrong count
         * could mislead: the whole block is then not read at all.
         */
        fun from(article: Article): ElectionResults? {
            if (article.type != ArticleType.RESULTATS_ELECTION) return null
            val event = article.event
            val kind = ElectionKind.fromId(event.value(ScrutinTags.KIND)) ?: return null
            val election = event.fields(DeciderTags.ELECTION).firstNotNullOfOrNull { f ->
                val id = f.at(0) ?: return@firstNotNullOfOrNull null
                val label = f.at(1) ?: return@firstNotNullOfOrNull null
                Election(id, label, CivilDate.parseIso(f.at(2)))
            } ?: return null
            val scoreFields = event.fields(ScrutinTags.SCORE).map { f ->
                val round = f.at(0)?.toIntOrNull() ?: return null
                val sheet = f.at(1)?.let { text -> runCatching { ContentAddress.parse(text) }.getOrNull() ?: return null }
                val name = f.at(2)
                if (sheet == null && name == null) return null
                val votes = f.at(3)?.let(::count) ?: return null
                round to CandidateScore(sheet, name, votes)
            }
            val rounds = event.fields(ScrutinTags.RESULT_ROUND).map { f ->
                val number = f.at(0)?.toIntOrNull()?.takeIf { it in 1..MAX_ROUNDS } ?: return null
                val day = CivilDate.parseIso(f.at(1)) ?: return null
                val registered = f.at(2)?.let { count(it) ?: return null }
                val voters = f.at(3)?.let { count(it) ?: return null }
                val expressed = f.at(4)?.let(::count)?.takeIf { it > 0 } ?: return null
                if (voters != null && expressed > voters) return null
                if (registered != null && voters != null && voters > registered) return null
                val scores = scoreFields.filter { it.first == number }.map { it.second }
                if (scores.isEmpty() || scores.sumOf { it.votes } > expressed) return null
                if (scores.mapNotNull { it.sheet }.let { it.distinct().size != it.size }) return null
                if (scores.filter { it.sheet == null }.map { FrenchText.fold(it.name.orEmpty()) }.let { it.distinct().size != it.size }) return null
                RoundResults(number, day, registered, voters, expressed, scores)
            }.sortedBy { it.number }
            if (rounds.isEmpty() || rounds.map { it.number }.distinct().size != rounds.size) return null
            if (rounds.zipWithNext().any { (a, b) -> b.day <= a.day }) return null
            // A line for a round the block does not describe: the block is not read.
            if (scoreFields.any { (number, _) -> rounds.none { it.number == number } }) return null
            val sources = event.sources()
            if (sources.none { it.url != null }) return null
            return ElectionResults(article, kind, election, rounds, sources)
        }

        /** A count of voters or votes: digits only, as the official results publish them once the spaces are removed. */
        private fun count(text: String): Long? {
            val digits = text.filterNot { it == ' ' || it == ' ' || it == ' ' }
            return digits.takeIf { it.isNotEmpty() && it.length <= 12 && it.all { c -> c in '0'..'9' } }?.toLong()
        }
    }
}

/**
 * Every published result of the past elections, assembled on the device from the trusted editorial contents. The
 * whole set is downloaded in one block: the server never learns which candidate or which election a person looks at.
 */
class ElectionResultsCatalog(
    /** The most recent election first. */
    val all: List<ElectionResults>,
) {
    /** The results of the ballots of [kind], the most recent election first. */
    fun of(kind: ElectionKind): List<ElectionResults> = all.filter { it.kind == kind }

    /** The last election of [kind] with at least one round whose polling stations are closed at [epochSeconds]. */
    fun latest(kind: ElectionKind, epochSeconds: Long): ElectionResults? =
        of(kind).firstOrNull { it.visibleRounds(epochSeconds).isNotEmpty() }

    /** The results of the election named [electionId] (the identifier of [Election]). */
    fun ofElection(electionId: String): ElectionResults? = all.firstOrNull { it.election.id == electionId }

    /**
     * The votes of [candidate] in every round already closed at [epochSeconds], the most recent election first,
     * then the rounds in their order; [kind] keeps one kind of ballot only (« dernière présidentielle »).
     */
    fun scoresOf(candidate: ContentAddress, epochSeconds: Long, kind: ElectionKind? = null): List<CandidateRoundScore> =
        all.filter { kind == null || it.kind == kind }
            .flatMap { results -> results.scoresOf(candidate).filter { it.round.isClosed(epochSeconds) } }

    val isEmpty: Boolean get() = all.isEmpty()

    companion object {
        val EMPTY: ElectionResultsCatalog = ElectionResultsCatalog(emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.RESULTATS_ELECTION)

        private val FAR_PAST = CivilDate(1, 1, 1)

        /** From results built in code or already read. */
        fun of(results: List<ElectionResults>): ElectionResultsCatalog =
            ElectionResultsCatalog(results.sortedWith(compareByDescending<ElectionResults> { it.firstDay ?: FAR_PAST }.thenBy { it.election.label }))

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts.
         */
        fun from(articles: List<Article>): ElectionResultsCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            return of(latest.mapNotNull(ElectionResults::from))
        }
    }
}
