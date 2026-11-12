package org.politisationpopulairefrancaise.ui.elections.comparateur

/**
 * The typography of the figures in the words of the comparator. The texts of the sources write « 150 000 logements »
 * with ordinary spaces: a line could then end on « 150 » and start again on « 000 », and a reader would read 150.
 * The groups of thousands are joined by a narrow no-break space (U+202F, the separator of `FrenchNumbers`), and a
 * figure keeps its sign or its unit on its line (U+00A0 before %, € and the units). Nothing else changes: a year is
 * never glued to a figure beside it (« en 2027 300 000 » keeps its first space), a date or a telephone number is left
 * alone. Pure and the same for every candidate.
 */
internal object ComparatorText {
    /** U+202F, between the groups of thousands. */
    private val NARROW_NO_BREAK: Char = Char(0x202F)

    /** U+00A0, between a figure and its sign or its unit. */
    private val NO_BREAK: Char = Char(0x00A0)

    /** The signs and units that stay on the line of their figure. */
    private val UNITS: Set<String> = setOf(
        "%", "‰", "€", "$", "£", "k€", "M€", "Md€", "Mds€",
        "M", "Md", "Mds", "million", "millions", "milliard", "milliards",
        "km", "km²", "m", "m²", "m³", "cm", "mm", "ha", "kg", "g", "t", "Mt", "l", "L",
        "h", "min", "°C", "kW", "MW", "GW", "kWh", "MWh", "GWh", "TWh",
    )

    /** The marks that may end a unit: « 5 %. », « 3 km, ». */
    private const val AFTER_UNIT: String = ".,;:!?)»"

    fun keepNumbersTogether(text: String): String {
        if (text.none { it.isDigit() }) return text
        val out = StringBuilder(text.length)
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (c.isDigit() && startsNumber(text, i)) {
                var j = i
                while (j < text.length && text[j].isDigit()) j++
                out.appendRange(text, i, j)
                // A group of one to three digits, then groups of exactly three, each after one space.
                if (j - i <= 3) {
                    while (j < text.length && text[j] == ' ' && isGroup(text, j + 1)) {
                        out.append(NARROW_NO_BREAK)
                        out.appendRange(text, j + 1, j + 4)
                        j += 4
                    }
                }
                i = j
                continue
            }
            if (c == ' ' && i > 0 && text[i - 1].isDigit() && unitAt(text, i + 1)) {
                out.append(NO_BREAK)
            } else {
                out.append(c)
            }
            i++
        }
        return out.toString()
    }

    /** True when the digit at [index] starts a figure: not inside a word, not the decimals of « 1,5 ». */
    private fun startsNumber(text: String, index: Int): Boolean {
        if (index == 0) return true
        val before = text[index - 1]
        if (before.isLetterOrDigit()) return false
        return !((before == ',' || before == '.') && index >= 2 && text[index - 2].isDigit())
    }

    /** Exactly three digits at [index], which end the figure (no fourth digit, no letter glued to them). */
    private fun isGroup(text: String, index: Int): Boolean {
        if (index + 3 > text.length) return false
        for (k in index until index + 3) if (!text[k].isDigit()) return false
        val after = text.getOrNull(index + 3) ?: return true
        return !after.isLetterOrDigit()
    }

    /** A sign or a unit of [UNITS] at [index], as a whole word. */
    private fun unitAt(text: String, index: Int): Boolean {
        var end = index
        while (end < text.length && text[end] != ' ' && text[end] !in AFTER_UNIT) end++
        // « % » and « € » may be followed by a mark at once; an empty word is no unit.
        if (end == index) return false
        return text.substring(index, end) in UNITS
    }
}
