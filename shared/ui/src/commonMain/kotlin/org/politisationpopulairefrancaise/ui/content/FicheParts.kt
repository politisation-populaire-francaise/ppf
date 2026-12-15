package org.politisationpopulairefrancaise.ui.content

import org.politisationpopulairefrancaise.ui.comprendre.ComprendreFinder

/**
 * A long content cut for reading (decision of the owner, 15 December 2026, D-246): its « En bref »
 * box, always shown whole; what comes before the first heading; its sections, of which the first
 * ones are shown and the others wait behind « Tout lire »; and its sources, always shown.
 */
data class FicheParts(
    /** The Markdown of the `::: en-bref` box, markers included; empty when the content has none. */
    val summary: String,
    /** What the content says before its first `##` heading (a notice, an introduction). */
    val lead: String,
    val sections: List<Section>,
    /** The Markdown of the section « Sources », without its heading; empty when there is none. */
    val sources: String,
) {
    data class Section(val title: String, val text: String) {
        val markdown: String get() = "## $title\n\n$text"
    }

    /** How many sections are shown before « Tout lire »; all of them when the rest would be short. */
    val shownSections: Int by lazy {
        var words = wordsOf(lead)
        var shown = 0
        for (section in sections) {
            if (shown > 0 && words >= OPEN_WORDS) break
            words += wordsOf(section.text)
            shown++
        }
        val rest = sections.drop(shown).sumOf { wordsOf(it.text) }
        if (rest < MIN_HIDDEN_WORDS) sections.size else shown
    }

    val hiddenSections: List<Section> get() = sections.drop(shownSections)

    /** The reading time of what waits behind « Tout lire », in whole minutes. */
    val hiddenMinutes: Int get() = ComprendreFinder.readingMinutes(hiddenSections.joinToString(" ") { it.text })

    companion object {
        /** About one screen and a half of text is shown before « Tout lire ». */
        const val OPEN_WORDS: Int = 220

        /** Hiding less than this is not worth a button. */
        const val MIN_HIDDEN_WORDS: Int = 120

        private const val SUMMARY_START = "::: en-bref"
        private const val BLOCK_END = ":::"
        private const val SOURCES = "sources"
        private val HEADING = Regex("^##\\s+(.+)$")

        private fun wordsOf(text: String): Int = text.split(' ', '\n', '\t').count { it.isNotBlank() }

        fun of(body: String): FicheParts {
            val lines = body.lines()
            // The « En bref » box, wherever the author put it (the first one counts).
            val start = lines.indexOfFirst { it.trim() == SUMMARY_START }
            val end = if (start >= 0) (start + 1 until lines.size).firstOrNull { lines[it].trim() == BLOCK_END } else null
            val summary = if (start >= 0 && end != null) lines.subList(start, end + 1).joinToString("\n") else ""
            val rest = if (start >= 0 && end != null) lines.subList(0, start) + lines.subList(end + 1, lines.size) else lines

            val lead = StringBuilder()
            val sections = mutableListOf<Section>()
            var title: String? = null
            val text = StringBuilder()
            var inBlock = false
            fun flush() {
                val current = title
                if (current == null) lead.append(text) else sections += Section(current, text.toString().trim())
                text.clear()
            }
            for (line in rest) {
                // A heading inside a `:::` box belongs to the box, not to the outline.
                val trimmed = line.trim()
                if (trimmed.startsWith(BLOCK_END)) inBlock = if (trimmed == BLOCK_END) false else true
                val heading = if (inBlock) null else HEADING.matchEntire(line.trimEnd())
                if (heading != null) {
                    flush()
                    title = heading.groupValues[1].trim()
                } else {
                    text.append(line).append('\n')
                }
            }
            flush()
            val sourcesAt = sections.indexOfLast { it.title.trim().lowercase() == SOURCES }
            val sources = if (sourcesAt >= 0) sections.removeAt(sourcesAt).text else ""
            return FicheParts(summary, lead.toString().trim(), sections, sources)
        }
    }
}
