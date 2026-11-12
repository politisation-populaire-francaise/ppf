package org.politisationpopulairefrancaise.core.elections.candidat

import org.politisationpopulairefrancaise.core.revendications.RevendicationThemes
import org.politisationpopulairefrancaise.core.signing.ContentAddress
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
 * The formats « déclaration » and « changement de position » belong to the ballots lot (to come); the sheet reads
 * them through [CandidateStatementsSource] meanwhile.
 */

/** Words of the person in public, with their date, their theme when they have one, and where they were read. */
data class PublicStatement(
    val date: CivilDate,
    /** The identifier of a theme of the demands, or null. */
    val theme: String?,
    /** The words, quoted as they were said or written. */
    val text: String,
    /** Where and when they were said, in a few words (« Entretien à la radio »), when the source gives it. */
    val context: String?,
    val source: Source?,
    /** The sourced fact of « Voir » the words come from, when they do. */
    val fact: Fact? = null,
)

/** Two positions of the same person on the same subject, each one dated and sourced: shown side by side, without a verdict. */
data class PositionChange(
    /** What the two positions are about, in neutral words. */
    val subject: String,
    val theme: String?,
    val before: PublicStatement,
    val after: PublicStatement,
)

/** Where the sheet reads the statements and the changes of position. The same source for every candidate. */
interface CandidateStatementsSource {
    fun statementsOf(candidate: ContentAddress): List<PublicStatement>

    fun changesOf(candidate: ContentAddress): List<PositionChange>

    /** Nothing is integrated yet: the blocks say so, in the same words for everyone. */
    object None : CandidateStatementsSource {
        override fun statementsOf(candidate: ContentAddress): List<PublicStatement> = emptyList()
        override fun changesOf(candidate: ContentAddress): List<PositionChange> = emptyList()
    }
}

/** The blocks of « Discours », in their order: the contradictions come first. */
enum class SpeechBlock(val id: String) {
    CONTRADICTIONS("contradictions"),
    COMMITMENTS("engagements-et-promesses"),
    POSITIONS("prises-de-position"),
}

/** The statements of one theme, the latest first; [theme] is null for those that have none. */
data class ThemeStatements(val theme: String?, val statements: List<PublicStatement>)

class CandidateSpeech(
    /** Statements contradicted by the facts (sourced facts of « Voir »), the latest first. */
    val contradicted: List<Fact>,
    /** Changes of position, the latest first (by the date of the later position). */
    val changes: List<PositionChange>,
    /** Words set beside a vote (sourced facts of « Voir »), the latest first. */
    val wordsAndVotes: List<Fact>,
    /** Promises, each with what became of it, the latest first. */
    val promises: List<Fact>,
    /** The positions taken, theme by theme in the order of the themes of the demands, then those without a theme. */
    val byTheme: List<ThemeStatements>,
) {
    /** True when the first block has nothing to show: it then says so, it does not disappear. */
    val hasNoContradiction: Boolean get() = contradicted.isEmpty() && changes.isEmpty() && wordsAndVotes.isEmpty()

    companion object {
        val EMPTY = CandidateSpeech(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())

        /**
         * [facts] are the sourced facts of « Voir » that name the person, the latest first. The official statements
         * among them join [statements] in the last block, with the theme of their topics.
         */
        fun build(facts: List<Fact>, statements: List<PublicStatement>, changes: List<PositionChange>): CandidateSpeech {
            val official = facts.filter { it.kind == FactKind.OFFICIAL_STATEMENT }.map { fact ->
                PublicStatement(
                    date = fact.date,
                    theme = RevendicationThemes.of(fact.article.topics).firstOrNull()?.id,
                    text = fact.quote?.takeIf { it.isNotBlank() } ?: fact.title,
                    context = fact.place,
                    source = fact.sources.firstOrNull(),
                    fact = fact,
                )
            }
            val all = (statements + official).sortedWith(compareByDescending<PublicStatement> { it.date }.thenBy { it.text })
            val themes = RevendicationThemes.ALL.map { it.id }
            val grouped = themes.mapNotNull { theme -> all.filter { it.theme == theme }.takeIf { it.isNotEmpty() }?.let { ThemeStatements(theme, it) } }
            val others = all.filter { it.theme == null || it.theme !in themes }
            return CandidateSpeech(
                contradicted = facts.filter { it.kind == FactKind.CONTRADICTED_STATEMENT },
                changes = changes.sortedWith(compareByDescending<PositionChange> { it.after.date }.thenBy { it.subject }),
                wordsAndVotes = facts.filter { it.kind == FactKind.STATEMENT_VS_VOTE },
                promises = facts.filter { it.kind == FactKind.PROMISE },
                byTheme = grouped + listOfNotNull(others.takeIf { it.isNotEmpty() }?.let { ThemeStatements(null, it) }),
            )
        }
    }
}
