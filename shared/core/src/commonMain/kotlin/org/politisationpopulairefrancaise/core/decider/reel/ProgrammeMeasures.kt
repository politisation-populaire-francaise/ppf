package org.politisationpopulairefrancaise.core.decider.reel

import kotlinx.serialization.json.JsonObject

/*
 * Every measure of a programme (`docs/FORMATS.md`, « Mesures des programmes »): the themes and sub-themes common
 * to every candidate come from `mesures.json` (`themes_programme`), the measures from the sheet of each person
 * (`programme.mesures`). The comparator of the programmes puts them side by side, theme by theme, in the neutral
 * order of the file of the themes and the alphabetical order of the index: no score, no ranking, no note.
 */

/** A sub-theme, common to every candidate. */
data class ProgrammeSubtheme(val id: String, val title: String)

/** A theme of the programmes, common to every candidate, with its sub-themes in the order of the file. */
data class ProgrammeTheme(val id: String, val title: String, val subthemes: List<ProgrammeSubtheme>) {
    fun subtheme(id: String?): ProgrammeSubtheme? = subthemes.firstOrNull { it.id == id }
}

/** What the candidate says the measure costs or brings, in their words, only when they give it. */
data class Costing(val amount: String, val detail: String?, val source: SourceRef?)

/**
 * One measure of a programme: its [text] is the exact words of the programme, quoted as they are, never reworded
 * (only the theme and sub-theme are ours); [quote] is read for older packages only and no longer shown;
 * [source] the document and its page.
 */
data class ProgrammeMeasure(
    val id: String,
    val theme: String,
    val subtheme: String,
    val text: String,
    val quote: String?,
    val costing: Costing?,
    val source: SourceRef,
)

/** The themes and sub-themes of the programmes, as `mesures.json` gives them. */
class ProgrammeThemes(val themes: List<ProgrammeTheme>) {
    fun theme(id: String?): ProgrammeTheme? = themes.firstOrNull { it.id == id }

    fun knows(theme: String, subtheme: String): Boolean = theme(theme)?.subtheme(subtheme) != null

    companion object {
        val EMPTY: ProgrammeThemes = ProgrammeThemes(emptyList())

        /** A measure longer than this is not a measure but a page: it is refused. */
        const val MAX_TEXT: Int = 800

        /** Reads `themes_programme` of `mesures.json`; a theme without identifier, title or sub-theme is left out. */
        fun read(root: JsonObject?): ProgrammeThemes = ProgrammeThemes(
            root?.objects("themes_programme").orEmpty().mapNotNull { t ->
                val id = t.string("id")?.takeIf(::isSlug) ?: return@mapNotNull null
                val subthemes = t.objects("sous_themes").mapNotNull { s ->
                    ProgrammeSubtheme(s.string("id")?.takeIf(::isSlug) ?: return@mapNotNull null, s.string("titre") ?: return@mapNotNull null)
                }.distinctBy { it.id }
                if (subthemes.isEmpty()) null else ProgrammeTheme(id, t.string("titre") ?: return@mapNotNull null, subthemes)
            }.distinctBy { it.id },
        )
    }

    /**
     * The measures of `programme.mesures`: a measure without identifier, text or source with a web address, or whose
     * theme and sub-theme are not in the file of the themes, is left out (counted in the second value), never shown
     * half checked. The same identifier twice keeps the first.
     */
    fun measures(programme: JsonObject?): Pair<List<ProgrammeMeasure>, Int> {
        val raw = programme?.objects("mesures").orEmpty()
        val read = raw.mapNotNull { m ->
            val theme = m.string("theme") ?: return@mapNotNull null
            val subtheme = m.string("sous_theme") ?: return@mapNotNull null
            if (!knows(theme, subtheme)) return@mapNotNull null
            val text = m.string("texte")?.takeIf { it.length <= MAX_TEXT } ?: return@mapNotNull null
            val costing = (m["chiffrage"] as? JsonObject)?.let { c ->
                c.string("montant")?.let { Costing(it, c.string("detail"), (c["source"] as? JsonObject)?.let(::sheetSource)) }
            }
            ProgrammeMeasure(
                id = m.string("id")?.takeIf(::isSlug) ?: return@mapNotNull null,
                theme = theme,
                subtheme = subtheme,
                text = text,
                quote = m.string("citation")?.takeIf { it.length <= ActsCatalog.MAX_QUOTE },
                costing = costing,
                source = (m["source"] as? JsonObject)?.let(::sheetSource) ?: return@mapNotNull null,
            )
        }.distinctBy { it.id }
        return read to (raw.size - read.size)
    }
}

/** What a column of the comparison holds for one theme. */
enum class ProgrammeCellState {
    /** Measures of the candidate in this theme (those that match the search). */
    MEASURES,

    /** The programme was read and says nothing on this theme: « Non précisé dans le programme ». */
    UNSPECIFIED,

    /** The programme has measures in this theme, none with the words searched. */
    NO_MATCH,

    /** No measure of this candidate is in the data yet: nothing is deduced from it. */
    NOT_INTEGRATED,
}

/** One sub-theme of a theme: the measures of each candidate, in the order of the candidates. */
data class SubthemeRow(val subtheme: ProgrammeSubtheme, val cells: List<List<ProgrammeMeasure>>)

/** One theme of the comparison. */
data class ProgrammeThemeBlock(
    val theme: ProgrammeTheme,
    /** What each column holds, in the order of the candidates. */
    val states: List<ProgrammeCellState>,
    /** How many measures each candidate has in the theme (whatever the search), in the order of the candidates. */
    val counts: List<Int>,
    /** The sub-themes where one candidate at least has a measure shown. */
    val rows: List<SubthemeRow>,
) {
    /** The measures shown for the candidate at [index], sub-theme by sub-theme. */
    fun measuresOf(index: Int): List<ProgrammeMeasure> = rows.flatMap { it.cells[index] }
}

/** The programmes of [persons] side by side, theme by theme. */
class ProgrammeComparison(
    val persons: List<PersonSheet>,
    val blocks: List<ProgrammeThemeBlock>,
    /** Every theme of the file, for the filter, even those no candidate speaks of. */
    val themes: List<ProgrammeTheme>,
    val query: String,
) {
    /** True when no candidate compared has a measure in the data yet. */
    val nothingIntegrated: Boolean get() = persons.isNotEmpty() && persons.all { it.programme.measures.isEmpty() }

    /** How many measures are shown, all candidates together. */
    val shownCount: Int get() = blocks.sumOf { b -> b.rows.sumOf { r -> r.cells.sumOf { it.size } } }
}

object ProgrammeComparator {
    /** At least two candidates to compare. */
    const val MIN_CANDIDATES: Int = 2

    /**
     * Compares the programmes of [persons] (in the order of the index whatever the order given). [theme] keeps one
     * theme only (null: all of them). [query] keeps the measures whose text, quotation, costing or sub-theme hold
     * every word typed, without regard to case or accents. A theme is kept when one candidate at least has a
     * measure in it, or when it was asked by [theme].
     */
    fun compare(data: DeciderData, persons: List<PersonSheet>, theme: String? = null, query: String = ""): ProgrammeComparison {
        val ordered = data.selection(persons.map { it.slug })
        val words = searchWords(query)
        val all = data.programmeThemes.themes
        val asked = all.firstOrNull { it.id == theme }
        val blocks = (if (asked != null) listOf(asked) else all).mapNotNull { t ->
            val inTheme = ordered.map { p -> p.programme.measures.filter { it.theme == t.id } }
            val shown = inTheme.map { list -> list.filter { m -> matches(m, t, words) } }
            val states = ordered.indices.map { i ->
                when {
                    ordered[i].programme.measures.isEmpty() -> ProgrammeCellState.NOT_INTEGRATED
                    inTheme[i].isEmpty() -> ProgrammeCellState.UNSPECIFIED
                    shown[i].isEmpty() -> ProgrammeCellState.NO_MATCH
                    else -> ProgrammeCellState.MEASURES
                }
            }
            val rows = t.subthemes.mapNotNull { s ->
                val cells = shown.map { list -> list.filter { it.subtheme == s.id } }
                if (cells.all { it.isEmpty() }) null else SubthemeRow(s, cells)
            }
            val keep = asked != null || (if (words.isEmpty()) inTheme.any { it.isNotEmpty() } else rows.isNotEmpty())
            if (keep) ProgrammeThemeBlock(t, states, inTheme.map { it.size }, rows) else null
        }
        return ProgrammeComparison(ordered, blocks, all, query.trim())
    }

    private fun matches(measure: ProgrammeMeasure, theme: ProgrammeTheme, words: List<String>): Boolean {
        if (words.isEmpty()) return true
        val haystack = searchKey(
            listOfNotNull(measure.text, measure.quote, measure.costing?.amount, measure.costing?.detail, theme.subtheme(measure.subtheme)?.title).joinToString(" "),
        )
        return words.all { it in haystack }
    }

    /** The words of a search, lower case and without accents. */
    fun searchWords(query: String): List<String> = searchKey(query).split(' ').filter { it.isNotBlank() }

    /** Lower case, without accents nor ligatures, typographic apostrophes made plain, one space between words. */
    fun searchKey(text: String): String {
        val out = StringBuilder(text.length)
        for (c in text.lowercase()) {
            when (c) {
                'à', 'á', 'â', 'ã', 'ä', 'å' -> out.append('a')
                'ç' -> out.append('c')
                'è', 'é', 'ê', 'ë' -> out.append('e')
                'ì', 'í', 'î', 'ï' -> out.append('i')
                'ñ' -> out.append('n')
                'ò', 'ó', 'ô', 'õ', 'ö' -> out.append('o')
                'ù', 'ú', 'û', 'ü' -> out.append('u')
                'ý', 'ÿ' -> out.append('y')
                'œ' -> out.append("oe")
                'æ' -> out.append("ae")
                '’', '‘', '\'' -> out.append(' ')
                else -> out.append(if (c.isLetterOrDigit() || c == '%' || c == '€') c else ' ')
            }
        }
        return out.toString().split(' ').filter { it.isNotEmpty() }.joinToString(" ")
    }
}
