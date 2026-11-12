package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.decider.DeciderCatalog
import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.decider.Election
import org.politisationpopulairefrancaise.core.decider.ElectionRound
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
 * The tags of a published opinion poll (`ppf-type` = `sondage`, decision of the owner of 12 November 2026, D-252:
 * « oui on respectera la loi »). Each poll is listed on its own with the mentions the law asks for at every
 * publication or reuse (loi n° 77-808 du 19 juillet 1977, article 2). The election is named with `ppf-election`
 * and the kind of ballot with `ppf-scrutin`, as for the results.
 */
object PollTags {
    /** The polling institute that carried out the poll. */
    const val INSTITUTE = "ppf-poll-institute"

    /** Who ordered the poll (and who bought it, when the publication says so), as published. */
    const val SPONSOR = "ppf-poll-sponsor"

    /** The days the persons were questioned: `first day | last day` (AAAA-MM-JJ). */
    const val FIELDWORK = "ppf-poll-fieldwork"

    /** The persons questioned: `number | who they are (optional: « inscrits sur les listes électorales »)`. */
    const val SAMPLE = "ppf-poll-sample"

    /** How they were questioned and chosen, as published (« en ligne, méthode des quotas »). */
    const val METHOD = "ppf-poll-method"

    /** The mention about the margins of error, as published. */
    const val MARGINS = "ppf-poll-margins"

    /** The address (https) of the notice of this poll at the Commission des sondages. */
    const val NOTICE = "ppf-poll-notice"

    /**
     * The first publication: `day | medium (optional when the day is the one of the notice) | page (https, optional) |
     * basis of the day (optional: `notice`, the day of the line of the notice on the list of the Commission des sondages;
     * the screens then say « date de la notice »)`.
     */
    const val PUBLISHED = "ppf-poll-published"

    /**
     * A line of non-response as published (« Ne se prononcent pas », abstention, blank vote): `label as published | value
     * (percentage, « <1 » accepted) | basis of the calculation as the notice gives it (optional) | hypothesis
     * (optional)`. Never mixed with the scores nor with the average.
     */
    const val NONRESPONSE = "ppf-poll-nonresponse"

    /** One tested hypothesis: `identifier | round (1 or 2, optional) | the words of the hypothesis, as published`. */
    const val HYPOTHESIS = "ppf-poll-hypothesis"

    /**
     * The score of one candidate in one hypothesis: `hypothesis | address of the sheet in Voir (optional) | name as
     * published (required without a sheet) | percentage as published, one decimal at most (« 24,5 »)`.
     */
    const val SCORE = "ppf-poll-score"

    /**
     * What the poll measures: `intentions-de-vote` (the default when the tag is absent) or `popularite` (a barometer of
     * popularity or of confidence). In a barometer each hypothesis is one question, written with its exact words, and
     * names no round; its figures need not add up to 100 %.
     */
    const val MEASURE = "ppf-poll-measure"
}

/** What a published poll measures. The two are never mixed: only voting intentions are ever averaged. */
enum class PollMeasure(val tagValue: String) {
    /** For whom the persons questioned intend to vote. */
    VOTING_INTENTION("intentions-de-vote"),

    /** A barometer of popularity or of confidence: the questions differ from an institute to another. */
    POPULARITY("popularite"),
    ;

    companion object {
        fun fromTag(value: String?): PollMeasure? = entries.firstOrNull { it.tagValue == value?.trim() }
    }
}

/**
 * A percentage as an institute published it, in tenths of a percent (245 is 24,5 %). Copied, never computed: PPF
 * neither rounds, nor corrects, nor combines the figures of a poll.
 */
data class PollShare(
    val tenths: Int,
    /**
     * True for a bounded figure published as « <1 » or « <0,5 »: the real value is below [tenths], unknown. It is never
     * used as a number: never in a sum, a mean or a curve; the screens say « moins de 1 % ».
     */
    val below: Boolean = false,
) : Comparable<PollShare> {
    /** Between 0 and 1, for the length of a bar; for a bounded figure, its bound, which the screen marks « moins de ». */
    val fraction: Float get() = tenths / 1_000f

    /** A figure that can be added and averaged. */
    val isNumeric: Boolean get() = !below

    /** « 24,5 % », « 8 % », or « moins de 1 % » for a bounded figure: as published, with a no-break space before the sign. */
    fun toFrench(): String {
        val number = (if (tenths % 10 == 0) "${tenths / 10}" else "${tenths / 10},${tenths % 10}") + " %"
        return if (below) "moins de $number" else number
    }

    override fun compareTo(other: PollShare): Int = compareValuesBy(this, other, { it.tenths }, { !it.below })

    companion object {
        /**
         * Reads « 24,5 », « 24.5 » or « 24 », and the bounded « <1 » or « <0,5 » as published; null for anything else, a
         * negative value, more than 100, or a bound of zero.
         */
        fun parse(text: String?): PollShare? {
            var value = text?.trim()?.removeSuffix("%")?.trim()?.replace(',', '.') ?: return null
            val below = value.startsWith("<")
            if (below) value = value.removePrefix("<").trim()
            val number = parseNumber(value) ?: return null
            if (below && number.tenths == 0) return null
            return number.copy(below = below)
        }

        private fun parseNumber(value: String): PollShare? {
            val parts = value.split('.')
            if (parts.size > 2 || parts[0].isEmpty() || parts[0].length > 3 || !parts[0].all { it in '0'..'9' }) return null
            val decimal = parts.getOrNull(1)
            if (decimal != null && (decimal.length != 1 || decimal[0] !in '0'..'9')) return null
            val tenths = parts[0].toInt() * 10 + (decimal?.toInt() ?: 0)
            return PollShare(tenths).takeIf { tenths <= 1_000 }
        }
    }
}

/** The score of one candidate in one hypothesis: named by the sheet in « Voir » when there is one, else by the published name. */
data class PollScore(
    val candidate: ContentAddress?,
    val name: String?,
    val share: PollShare,
) {
    init {
        require(candidate != null || !name.isNullOrBlank()) { "a candidate is named by a sheet of Voir or by a name" }
    }

    fun concerns(sheet: ContentAddress): Boolean = candidate == sheet

    fun displayName(nameOf: (ContentAddress) -> String?): String = candidate?.let(nameOf) ?: name ?: candidate?.identifier.orEmpty()
}

/**
 * One hypothesis a poll tested: the candidates offered to the persons questioned and the round, in the words of the
 * publication. A poll often tests several; they are never merged.
 */
data class PollHypothesis(
    val id: String,
    /** The round the question is about; null when the publication does not say. */
    val round: Int?,
    val label: String,
    /** In the order of the content. Shown by name ([scoresByName]): the application never ranks candidates. */
    val scores: List<PollScore>,
) {
    fun scoreOf(sheet: ContentAddress): PollScore? = scores.firstOrNull { it.concerns(sheet) }

    /** The lines in alphabetical order of the names, the same order as everywhere else for candidates. */
    fun scoresByName(nameOf: (ContentAddress) -> String?): List<PollScore> =
        scores.sortedBy { FrenchText.fold(it.displayName(nameOf).removePrefix(VoirCatalog.EXAMPLE_MARKER).trim()) }
}

/**
 * A line of non-response as published (« Ne se prononcent pas », abstention, blank vote), often on another basis than the
 * scores: shown apart, with its basis when the notice gives it, never added to the scores nor averaged.
 */
data class PollNonResponse(val label: String, val value: PollShare, val basis: String?, val hypothesis: String?)

/** The score of one candidate in one hypothesis of one poll: what the sheet of a candidate and the comparator show. */
data class PollCandidateScore(val poll: PublishedPoll, val hypothesis: PollHypothesis, val score: PollScore)

/**
 * One published opinion poll about an election, with every mention shown beside its figures: the institute, who
 * ordered it, the days and the number of persons questioned, the method, the mention about the margins of error, the
 * notice at the Commission des sondages, and where and when it was first published. A poll missing one of them is
 * not read at all ([from]): it could not be shown lawfully.
 *
 * A poll is shown as it was published: this model computes nothing, draws no trend, ranks nobody and names no
 * « leader ». The one figure computed from the polls is the average of the published polls, validated by the owner
 * with its precautions (`docs/integration/elections.md`, section 10.4): it lives apart, in `AverageOfPolls.kt`, is
 * never called a poll, and follows the same two silent days.
 *
 * Reading a poll does not make it visible: only [PollCatalog.visible] hands polls to a screen, and it hides them all
 * the day before and the day of every round ([PollFreeze]).
 *
 * [article] is the signed content the poll was read from; null for values built in code (tests, previews).
 */
data class PublishedPoll(
    val article: Article?,
    val kind: ElectionKind,
    val election: Election,
    val institute: String,
    val sponsor: String,
    val fieldworkFrom: CivilDate,
    val fieldworkTo: CivilDate,
    val sampleSize: Int,
    /** Who the persons questioned are (« inscrits sur les listes électorales »), when the publication says so. */
    val sampleDescription: String?,
    val method: String,
    val marginsMention: String,
    val noticeUrl: String,
    val publishedOn: CivilDate,
    /** The medium of the first publication. */
    /** The medium of the first publication; null when only the day of the notice is known ([publishedOnIsNoticeDate]). */
    val publishedBy: String?,
    val publicationUrl: String?,
    val hypotheses: List<PollHypothesis>,
    val sources: List<Source>,
    /** Voting intentions, or a barometer of popularity whose hypotheses are its questions. */
    val measure: PollMeasure = PollMeasure.VOTING_INTENTION,
    /** True when [publishedOn] is the day of the line of the notice on the list of the Commission des sondages: the screens say « date de la notice ». */
    val publishedOnIsNoticeDate: Boolean = false,
    /** The lines of non-response, apart from the scores: never added to them, never averaged. */
    val nonResponses: List<PollNonResponse> = emptyList(),
) {
    val address: ContentAddress? get() = article?.address

    /** A fictional poll of a fictional institute, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = institute.trimStart().startsWith(VoirCatalog.EXAMPLE_MARKER)

    fun hypothesis(id: String): PollHypothesis? = hypotheses.firstOrNull { it.id == id }

    /** The scores of [sheet] in every hypothesis that offered this candidate; empty when the poll never tested them. */
    fun scoresOf(sheet: ContentAddress): List<PollCandidateScore> =
        hypotheses.mapNotNull { hypothesis -> hypothesis.scoreOf(sheet)?.let { PollCandidateScore(this, hypothesis, it) } }

    companion object {
        /** The basis of the day of publication when it is the day of the notice. */
        const val NOTICE_DATE: String = "notice"

        /** A poll tests a handful of hypotheses; more would be a mistake of entry. */
        const val MAX_HYPOTHESES: Int = 30

        /** The published percentages of one hypothesis are rounded: together they may pass 100 % by a little, never by more. */
        const val MAX_TOTAL_TENTHS: Int = 1_020

        /**
         * Reads a poll; null when the block is not well formed: an unknown ballot, a missing mention (institute,
         * sponsor, days and number of persons questioned, method, margins of error, notice, publication), days out of
         * order, a notice that is not an https address, a hypothesis without scores, a score that cannot be read, a
         * candidate listed twice in a hypothesis, or percentages that add up to far more than 100 %.
         */
        fun from(article: Article): PublishedPoll? {
            if (article.type != ArticleType.SONDAGE) return null
            val event = article.event
            val kind = ElectionKind.fromId(event.value(ScrutinTags.KIND)) ?: return null
            val election = event.fields(DeciderTags.ELECTION).firstNotNullOfOrNull { f ->
                val id = f.at(0) ?: return@firstNotNullOfOrNull null
                val label = f.at(1) ?: return@firstNotNullOfOrNull null
                Election(id, label, CivilDate.parseIso(f.at(2)))
            } ?: return null
            val institute = event.value(PollTags.INSTITUTE) ?: return null
            val sponsor = event.value(PollTags.SPONSOR) ?: return null
            val method = event.value(PollTags.METHOD) ?: return null
            val margins = event.value(PollTags.MARGINS) ?: return null
            val notice = event.value(PollTags.NOTICE)?.takeIf { it.startsWith("https://") } ?: return null
            val fieldwork = event.fields(PollTags.FIELDWORK).firstOrNull() ?: return null
            val firstDay = CivilDate.parseIso(fieldwork.at(0)) ?: return null
            val lastDay = CivilDate.parseIso(fieldwork.at(1)) ?: return null
            val sample = event.fields(PollTags.SAMPLE).firstOrNull() ?: return null
            val size = sample.at(0)?.filterNot { it == ' ' || it == ' ' || it == ' ' }?.toIntOrNull()?.takeIf { it > 0 } ?: return null
            val published = event.fields(PollTags.PUBLISHED).firstOrNull() ?: return null
            val publishedOn = CivilDate.parseIso(published.at(0)) ?: return null
            val noticeDate = when (published.at(3)) {
                null -> false
                NOTICE_DATE -> true
                else -> return null
            }
            // The medium of the first publication is required, unless the day is the one of the notice.
            val publishedBy = published.at(1) ?: if (noticeDate) null else return null
            val publicationUrl = published.at(2)?.let { url -> url.takeIf { it.startsWith("https://") } ?: return null }
            if (lastDay < firstDay || publishedOn < lastDay) return null

            val scoreFields = event.fields(PollTags.SCORE).map { f ->
                val hypothesis = f.at(0) ?: return null
                val sheet = f.at(1)?.let { text -> runCatching { ContentAddress.parse(text) }.getOrNull() ?: return null }
                val name = f.at(2)
                if (sheet == null && name == null) return null
                val share = PollShare.parse(f.at(3)) ?: return null
                hypothesis to PollScore(sheet, name, share)
            }
            val measure = event.value(PollTags.MEASURE)?.let { PollMeasure.fromTag(it) ?: return null } ?: PollMeasure.VOTING_INTENTION
            val hypotheses = event.fields(PollTags.HYPOTHESIS).map { f ->
                val id = f.at(0) ?: return null
                val round = f.at(1)?.let { text -> text.toIntOrNull()?.takeIf { it in 1..ElectionResults.MAX_ROUNDS } ?: return null }
                val label = f.at(2) ?: return null
                val scores = scoreFields.filter { it.first == id }.map { it.second }
                if (scores.isEmpty()) return null
                // Voting intentions add up to about 100 %; the questions of a barometer are about each person apart and name no round.
                // A bounded « <1 » is not a number: it counts for nothing in this check.
                if (measure == PollMeasure.VOTING_INTENTION && scores.filter { it.share.isNumeric }.sumOf { it.share.tenths } > MAX_TOTAL_TENTHS) return null
                if (measure == PollMeasure.POPULARITY && round != null) return null
                if (scores.mapNotNull { it.candidate }.let { it.distinct().size != it.size }) return null
                if (scores.filter { it.candidate == null }.map { FrenchText.fold(it.name.orEmpty()) }.let { it.distinct().size != it.size }) return null
                PollHypothesis(id, round, label, scores)
            }
            if (hypotheses.isEmpty() || hypotheses.size > MAX_HYPOTHESES || hypotheses.map { it.id }.distinct().size != hypotheses.size) return null
            // A score for a hypothesis the block does not describe: the block is not read.
            if (scoreFields.any { (id, _) -> hypotheses.none { it.id == id } }) return null
            val nonResponses = event.fields(PollTags.NONRESPONSE).map { f ->
                val label = f.at(0) ?: return null
                val value = PollShare.parse(f.at(1)) ?: return null
                val hypothesis = f.at(3)?.let { id -> id.takeIf { hypotheses.any { it.id == id } } ?: return null }
                PollNonResponse(label, value, f.at(2), hypothesis)
            }
            return PublishedPoll(
                article = article,
                kind = kind,
                election = election,
                institute = institute,
                sponsor = sponsor,
                fieldworkFrom = firstDay,
                fieldworkTo = lastDay,
                sampleSize = size,
                sampleDescription = sample.at(1),
                method = method,
                marginsMention = margins,
                noticeUrl = notice,
                publishedOn = publishedOn,
                publishedBy = publishedBy,
                publicationUrl = publicationUrl,
                hypotheses = hypotheses,
                sources = event.sources(),
                measure = measure,
                publishedOnIsNoticeDate = noticeDate,
                nonResponses = nonResponses,
            )
        }
    }
}

/**
 * When the polls are hidden: the day before and the day of every round of a vote (loi n° 77-808 du 19 juillet 1977,
 * article 11: no publication, no broadcast, no comment of any poll on those two days). It starts with the freeze of
 * the rounds already used by the comparator ([ElectionRound.freezeStart]: 0 h, Paris time, the day before the first
 * voting day, overseas included) and, to stay on the safe side, lasts until the end of the voting day, Paris time,
 * later than the closing of the polling stations. To be confirmed by the lawyer before the public opening.
 */
object PollFreeze {
    fun start(round: ElectionRound): Long = round.freezeStart

    /** Midnight, Paris time, at the end of the voting day in mainland France. */
    fun end(round: ElectionRound): Long = ParisTime.startOfDay(ParisTime.epochDayOf(round.day) + 1)

    /** The round whose two silent days include [epochSeconds], if any. */
    fun frozenRound(epochSeconds: Long, rounds: List<ElectionRound>): ElectionRound? =
        rounds.firstOrNull { epochSeconds >= start(it) && epochSeconds < end(it) }

    fun isFrozen(epochSeconds: Long, rounds: List<ElectionRound>): Boolean = frozenRound(epochSeconds, rounds) != null

    /**
     * Every round known on the device: those of the electoral calendar (DE-28) and those of the comparator sheets.
     * A round of any election hides the polls of all of them: the law speaks of every poll related to the vote, and
     * hiding too much for two days is the safe mistake.
     */
    fun roundsOf(decider: DeciderCatalog): List<ElectionRound> =
        (decider.elections.flatMap { it.rounds } + decider.comparators.flatMap { it.rounds }).distinct()
}

/**
 * The published polls, assembled on the device from the trusted editorial contents and downloaded in one block: the
 * server never learns which candidate a person looks at. Polls leave this catalog only through [visible], which
 * applies the two silent days: there is no other way to list them.
 */
class PollCatalog private constructor(private val published: List<PublishedPoll>) {
    /** How many polls are known, visible or not: for the tools of the team, never for a screen. */
    val size: Int get() = published.size

    /**
     * The polls a screen may show at [epochSeconds], the most recently published first: none at all during the two
     * silent days of any of [rounds] ([PollFreeze]), and never a poll dated after today.
     */
    fun visible(epochSeconds: Long, rounds: List<ElectionRound>): List<PublishedPoll> {
        if (PollFreeze.isFrozen(epochSeconds, rounds)) return emptyList()
        val today = ParisTime.moment(epochSeconds).date
        return published.filter { it.publishedOn <= today }
    }

    /** The visible polls about the election named [electionId]. */
    fun visibleOf(electionId: String, epochSeconds: Long, rounds: List<ElectionRound>): List<PublishedPoll> =
        visible(epochSeconds, rounds).filter { it.election.id == electionId }

    /** The visible scores of [sheet], poll by poll and hypothesis by hypothesis, the most recent poll first. Never combined. */
    fun visibleScoresOf(sheet: ContentAddress, epochSeconds: Long, rounds: List<ElectionRound>): List<PollCandidateScore> =
        visible(epochSeconds, rounds).flatMap { it.scoresOf(sheet) }

    companion object {
        val EMPTY: PollCatalog = PollCatalog(emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.SONDAGE)

        /** From polls built in code or already read: the most recent publication first, then the institute. */
        fun of(polls: List<PublishedPoll>): PollCatalog =
            PollCatalog(polls.sortedWith(compareByDescending<PublishedPoll> { it.publishedOn }.thenBy { FrenchText.fold(it.institute) }.thenBy { it.address?.identifier.orEmpty() }))

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts.
         */
        fun from(articles: List<Article>): PollCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            return of(latest.mapNotNull(PublishedPoll::from))
        }
    }
}
