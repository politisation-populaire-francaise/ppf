package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.elections.paroles.PositionChangePair
import org.politisationpopulairefrancaise.core.elections.paroles.PublicStatement
import org.politisationpopulairefrancaise.core.revendications.RevendicationThemes
import org.politisationpopulairefrancaise.core.time.CivilDate
import org.politisationpopulairefrancaise.core.voir.Fact
import org.politisationpopulairefrancaise.core.voir.FactKind
import org.politisationpopulairefrancaise.core.voir.Source

/*
 * The tab « Discours » of the sheet of a candidate (owner's decision of 12 November 2026, contract section 10.4:
 * « regroupe les engagements, promesses, les contradictions doivent être mises en avant »). Three blocks, in this
 * order for everyone: the contradictions first (statements contradicted by the facts, changes of position, words
 * and a vote side by side), then the commitments and promises with what became of them, then the positions taken,
 * theme by theme. The vocabulary of the cahier fonctionnel (M17) is unchanged: never « mensonge », no verdict
 * added, no count. In a contradiction both elements are always there, each with its date and its source.
 *
 * The statements and the changes of position are those of the ballots lot (`core/elections/paroles`): the sheet
 * reads them from their catalog and adds nothing to them.
 */

/** The blocks of « Discours », in their order: the contradictions come first. */
enum class SpeechBlock(val id: String) {
    CONTRADICTIONS("contradictions"),
    COMMITMENTS("engagements-et-promesses"),
    POSITIONS("prises-de-position"),
}

/**
 * Words of the person as the last block lists them: from a public statement of the catalog, or from an official
 * statement recorded as a sourced fact of « Voir » ([fact]). Always the exact words, their day and where to check them.
 */
data class SpokenWords(
    val date: CivilDate,
    val text: String,
    /** Where they were said, in a few neutral words, when the source gives it. */
    val context: String?,
    val sources: List<Source>,
    val fact: Fact? = null,
)

/** The words of one theme, the latest first; [theme] is null for those that have none. */
data class ThemeStatements(val theme: String?, val statements: List<SpokenWords>)

class CandidateSpeech(
    /** Statements contradicted by the facts (sourced facts of « Voir »), the latest first. */
    val contradicted: List<Fact>,
    /** Changes of position with their two statements, the latest first (by the day of the later statement). */
    val changes: List<PositionChangePair>,
    /** Words set beside a vote (sourced facts of « Voir »), the latest first. */
    val wordsAndVotes: List<Fact>,
    /** Promises, each with what became of it, the latest first. */
    val promises: List<Fact>,
    /**
     * The positions taken, theme by theme: the themes of the demands in their usual order, then the other themes
     * by identifier, then the words without a theme. A statement with several themes is listed under each of them.
     */
    val byTheme: List<ThemeStatements>,
) {
    /** True when the first block has nothing to show: it then says so, it does not disappear. */
    val hasNoContradiction: Boolean get() = contradicted.isEmpty() && changes.isEmpty() && wordsAndVotes.isEmpty()

    companion object {
        val EMPTY = CandidateSpeech(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

        /**
         * [facts] are the sourced facts of « Voir » that name the person, the latest first; [statements] and
         * [changes] are those of the person in the catalog of the statements. The official statements among the
         * facts join the last block, with the theme of their topics.
         */
        fun build(facts: List<Fact>, statements: List<PublicStatement>, changes: List<PositionChangePair>): CandidateSpeech {
            val spoken = statements.flatMap { statement ->
                val words = SpokenWords(statement.saidOn, statement.quote, statement.context, statement.sources)
                statement.themes.map { theme -> theme to words }
            }
            val official = facts.filter { it.kind == FactKind.OFFICIAL_STATEMENT }.map { fact ->
                val words = SpokenWords(fact.date, fact.quote?.takeIf { it.isNotBlank() } ?: fact.title, fact.place, fact.sources, fact)
                RevendicationThemes.of(fact.article.topics).firstOrNull()?.id to words
            }
            val all: List<Pair<String?, SpokenWords>> = spoken + official
            val known = RevendicationThemes.ALL.map { it.id }
            val others = all.mapNotNull { it.first }.filter { it !in known }.distinct().sorted()
            val order: List<String?> = known + others + listOf(null)
            val latestFirst = compareByDescending<SpokenWords> { it.date }.thenBy { it.text }
            return CandidateSpeech(
                contradicted = facts.filter { it.kind == FactKind.CONTRADICTED_STATEMENT },
                changes = changes.sortedWith(compareByDescending<PositionChangePair> { it.later.saidOn }.thenBy { it.subject }),
                wordsAndVotes = facts.filter { it.kind == FactKind.STATEMENT_VS_VOTE },
                promises = facts.filter { it.kind == FactKind.PROMISE },
                byTheme = order.mapNotNull { theme ->
                    all.filter { it.first == theme }.map { it.second }.sortedWith(latestFirst).takeIf { it.isNotEmpty() }?.let { ThemeStatements(theme, it) }
                },
            )
        }
    }
}
