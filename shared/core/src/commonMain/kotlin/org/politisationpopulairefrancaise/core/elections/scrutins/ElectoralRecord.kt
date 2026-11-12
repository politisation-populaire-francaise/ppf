package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.decider.DeciderTags
import org.politisationpopulairefrancaise.core.editorial.Article
import org.politisationpopulairefrancaise.core.editorial.ArticleType
import org.politisationpopulairefrancaise.core.signing.ContentAddress
import org.politisationpopulairefrancaise.core.text.FrenchText
import org.politisationpopulairefrancaise.core.voir.Source
import org.politisationpopulairefrancaise.core.voir.VoirCatalog
import org.politisationpopulairefrancaise.core.voir.VoirTags.at
import org.politisationpopulairefrancaise.core.voir.VoirTags.fields
import org.politisationpopulairefrancaise.core.voir.VoirTags.links
import org.politisationpopulairefrancaise.core.voir.VoirTags.sources

/**
 * The tags of the electoral record of one candidate (`ppf-type` = `parcours-electoral`): their own results in the
 * other ballots, one line each, so that hundreds of constituencies are not copied to show one person. The person is a
 * link to their sheet in « Voir » with the role `candidat`. The results of a whole election, with every candidate,
 * stay in `resultats-election` ([ElectionResults]).
 */
object ElectoralRecordTags {
    /**
     * One result of the person: `ballot | day of the round (AAAA, AAAA-MM or AAAA-MM-JJ) | territory | round (1 or 2,
     * optional) | votes (optional) | share of the valid votes as published (optional) | outcome (optional) | page of
     * the official source (https) | list (optional) | place on the list (optional)`.
     *
     * The ballot is the identifier of an [ElectionKind], or `senatoriales` or `primaire`. The outcome is `elu`,
     * `non-elu` or `second-tour` (`elue` and `non-elue` are read the same), and may add or be `liste : N sièges`.
     */
    const val RESULT = "ppf-result"

    /** A ballot the person never stood in, said in words: `ballot | words (« n'était pas candidat(e) »)`. */
    const val NONE = "ppf-none"

    /** The ballots a line may name besides the identifiers of [ElectionKind]. */
    const val SENATORIALES = "senatoriales"
    const val PRIMAIRE = "primaire"

    /**
     * In a `none` line only: every ballot other than the presidential one (« aucune candidature à un scrutin entre … dans
     * les sources lues »), the same rule for everyone in the database of the rubric.
     */
    const val OTHER_BALLOTS = "autres-scrutins"
}

/** What a round gave for the person. Three plain words; nothing about a « victory » or a « defeat ». */
enum class ElectoralOutcome(val tagValue: String) {
    ELECTED("elu"),
    NOT_ELECTED("non-elu"),

    /** Qualified for the second round. */
    RUNOFF("second-tour"),
    ;

    companion object {
        /** Reads `elu`, `elue`, `non-elu`, `non-elue`, `second-tour`, accents and case ignored. */
        fun fromTag(value: String?): ElectoralOutcome? = when (FrenchText.fold(value.orEmpty())) {
            "elu", "elue" -> ELECTED
            "non elu", "non elue" -> NOT_ELECTED
            "second tour" -> RUNOFF
            else -> null
        }
    }
}

/**
 * One result of a person in one round of one ballot, as the official source gives it. A figure the source does not
 * give stays empty; the share is the published one (the counts of the whole constituency are not in this content, so
 * nothing can be computed).
 */
data class ElectoralRecordLine(
    /** The identifier of the ballot: one of [ElectionKind.ids], `senatoriales` or `primaire`. */
    val ballot: String,
    /** The day of the round, as precisely as the source gives it. */
    val day: PartialDate,
    val territory: String?,
    val round: Int?,
    val votes: Long?,
    /** The share of the valid votes, as published by the official source. */
    val share: VoteShare?,
    val outcome: ElectoralOutcome?,
    /** For a list ballot: the seats the list won, when the source gives them. */
    val listSeats: Int?,
    /** The official page the line was read from. */
    val sourceUrl: String,
    /** For a list ballot: the name of the list. */
    val list: String? = null,
    /** For a list ballot: the place of the person on the list. */
    val listRank: Int? = null,
) {
    /** The kind of ballot of the rubric, or null for a senatorial election or a primary. */
    val kind: ElectionKind? get() = ElectionKind.fromId(ballot)
}

/** A ballot the person never stood in, in the words of the content (« n'était pas candidat(e) aux élections présidentielles de 2007 à 2022 »). */
data class ElectoralAbsence(val ballot: String, val words: String)

/**
 * The electoral record of one candidate: their own results in the ballots other than the one they stand for, the most
 * recent first, and the ballots they never stood in, said in words. The same rule of entry for everyone, written in
 * the content. No total, no rate, no « record »: the lines only.
 *
 * [article] is the signed content the record was read from; null for values built in code (tests, previews).
 */
data class ElectoralRecord(
    val article: Article?,
    /** The sheet of the person in « Voir ». */
    val candidate: ContentAddress,
    /** The most recent round first. */
    val lines: List<ElectoralRecordLine>,
    val absences: List<ElectoralAbsence>,
    val sources: List<Source>,
) {
    val address: ContentAddress? get() = article?.address

    /** Fictional, shown with the [EXEMPLE] mark. */
    val isExample: Boolean get() = article?.title?.trimStart()?.startsWith(VoirCatalog.EXAMPLE_MARKER) ?: lines.any { it.territory?.trimStart()?.startsWith(VoirCatalog.EXAMPLE_MARKER) == true }

    /** The lines of one ballot (`legislatives`, `senatoriales`…), the most recent first. */
    fun linesOf(ballot: String): List<ElectoralRecordLine> = lines.filter { it.ballot == ballot }

    fun absenceOf(ballot: String): ElectoralAbsence? = absences.firstOrNull { it.ballot == ballot }

    companion object {
        /** The ballots a line may name. */
        val BALLOTS: Set<String> = ElectionKind.ids.toSet() + ElectoralRecordTags.SENATORIALES + ElectoralRecordTags.PRIMAIRE

        /**
         * Reads an electoral record; null when the block is not well formed: no person or several, a line whose
         * ballot is unknown, whose day, round, votes, share or outcome cannot be read, or whose source is not an https
         * page, or neither a line nor an absence. A wrong figure could mislead: the whole block is then not read.
         */
        fun from(article: Article): ElectoralRecord? {
            if (article.type != ArticleType.PARCOURS_ELECTORAL) return null
            val event = article.event
            val candidate = event.links(DeciderTags.ROLE_CANDIDATE).singleOrNull() ?: return null
            val lines = event.fields(ElectoralRecordTags.RESULT).map { f ->
                val ballot = f.at(0)?.takeIf { it in BALLOTS } ?: return null
                val day = PartialDate.parse(f.at(1)) ?: return null
                val round = f.at(3)?.let { text -> text.toIntOrNull()?.takeIf { it in 1..ElectionResults.MAX_ROUNDS } ?: return null }
                val votes = f.at(4)?.let { text ->
                    val digits = text.filterNot { it == ' ' || it == ' ' || it == ' ' }
                    digits.takeIf { it.isNotEmpty() && it.length <= 12 && it.all { c -> c in '0'..'9' } }?.toLong() ?: return null
                }
                val share = f.at(5)?.let { VoteShare.parse(it) ?: return null }
                val (outcome, listSeats) = f.at(6)?.let { readOutcome(it) ?: return null } ?: (null to null)
                val sourceUrl = f.at(7)?.takeIf { it.startsWith("https://") } ?: return null
                val listRank = f.at(9)?.let { text -> text.toIntOrNull()?.takeIf { it >= 1 } ?: return null }
                ElectoralRecordLine(ballot, day, f.at(2), round, votes, share, outcome, listSeats, sourceUrl, list = f.at(8), listRank = listRank)
            }
            val absences = event.fields(ElectoralRecordTags.NONE).map { f ->
                val ballot = f.at(0)?.takeIf { it in BALLOTS || it == ElectoralRecordTags.OTHER_BALLOTS } ?: return null
                ElectoralAbsence(ballot, f.at(1) ?: return null)
            }
            if (lines.isEmpty() && absences.isEmpty()) return null
            return ElectoralRecord(article, candidate, lines.sortedWith(RECENT_FIRST), absences, event.sources())
        }

        /** The most recent round first; for the same day, the second round before the first. */
        internal val RECENT_FIRST: Comparator<ElectoralRecordLine> =
            compareByDescending<ElectoralRecordLine> { it.day.latest }.thenByDescending { it.round ?: 0 }.thenBy { it.ballot }

        /**
         * `elu`, `non-elu`, `second-tour`, `liste : 3 sièges`, or both separated by a semicolon (`elue ; liste : 3
         * sièges`); null when a part cannot be read.
         */
        internal fun readOutcome(text: String): Pair<ElectoralOutcome?, Int?>? {
            var outcome: ElectoralOutcome? = null
            var seats: Int? = null
            text.split(';').map { it.trim() }.filter { it.isNotEmpty() }.forEach { part ->
                val folded = FrenchText.fold(part)
                if (folded.startsWith("liste")) {
                    seats = folded.split(' ').firstNotNullOfOrNull { it.toIntOrNull() } ?: return null
                } else {
                    outcome = ElectoralOutcome.fromTag(part) ?: return null
                }
            }
            if (outcome == null && seats == null) return null
            return outcome to seats
        }
    }
}

/** The electoral records, one per person, assembled on the device from the trusted editorial contents. */
class ElectoralRecordCatalog(val all: List<ElectoralRecord>) {
    /** The record of [candidate], or null when none is published: the screen then says so, it never shows an empty record. */
    fun of(candidate: ContentAddress): ElectoralRecord? = all.firstOrNull { it.candidate == candidate }

    val isEmpty: Boolean get() = all.isEmpty()

    companion object {
        val EMPTY: ElectoralRecordCatalog = ElectoralRecordCatalog(emptyList())

        /** The editorial types read here, to ask the local copy for them. */
        val TYPES: List<ArticleType> = listOf(ArticleType.PARCOURS_ELECTORAL)

        /**
         * Builds the catalog from articles already checked (signature, trusted author). Malformed blocks are left
         * out; for a given address only the most recent version counts, and for a given person the record updated last.
         */
        fun from(articles: List<Article>): ElectoralRecordCatalog {
            val latest = articles.groupBy { it.address }.values.map { versions -> versions.maxBy { it.updatedAt } }
            val records = latest.mapNotNull(ElectoralRecord::from)
            return ElectoralRecordCatalog(records.groupBy { it.candidate }.values.map { same -> same.maxBy { it.article?.updatedAt ?: Long.MIN_VALUE } })
        }
    }
}
