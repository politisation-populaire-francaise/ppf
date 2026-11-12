package org.politisationpopulairefrancaise.core.elections.scrutins

import org.politisationpopulairefrancaise.core.agir.agenda.ParisTime
import org.politisationpopulairefrancaise.core.time.CivilDate

/**
 * A date as its source gives it: a year, a month of a year, or a day (`docs/integration/elections.md`, section 10.5:
 * « l'année seule, le mois ou le jour, tels que la source les donne ; rien n'est complété »). Written `2026`,
 * `2026-06` or `2026-06-01` in the contents. Nothing is ever filled in: a year stays a year.
 */
data class PartialDate(val year: Int, val month: Int? = null, val day: Int? = null) : Comparable<PartialDate> {
    init {
        require(month != null || day == null) { "a day needs its month" }
    }

    /** The exact day, when the source gives one. */
    val exactDay: CivilDate? get() = if (month != null && day != null) CivilDate(year, month, day) else null

    /** The first day the date may be: 1 January for a year, the first of the month for a month. */
    val earliest: CivilDate get() = CivilDate(year, month ?: 1, day ?: 1)

    /** The last day the date may be: 31 December for a year, the last of the month for a month. */
    val latest: CivilDate get() = when {
        month == null -> CivilDate(year, 12, 31)
        day == null -> CivilDate(year, month, ParisTime.daysInMonth(year, month))
        else -> CivilDate(year, month, day)
    }

    /** « 2026 », « juin 2026 », « 1er juin 2026 »: exactly as precise as the source. */
    fun toFrench(): String = when {
        month == null -> year.toString()
        day == null -> CivilDate(year, month, 1).monthYearFrench()
        else -> CivilDate(year, month, day).toFrench()
    }

    /** `2026`, `2026-06` or `2026-06-01`, as written in the contents. */
    fun toIso(): String = when {
        month == null -> year.toString().padStart(4, '0')
        day == null -> "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}"
        else -> CivilDate(year, month, day).toIso()
    }

    /** By the first day each may be, then the more precise one last: a list sorted this way never invents an order. */
    override fun compareTo(other: PartialDate): Int = compareValuesBy(this, other, { it.earliest }, { it.month != null }, { it.day != null })

    companion object {
        fun of(date: CivilDate): PartialDate = PartialDate(date.year, date.month, date.day)

        /** Reads `2026`, `2026-06` or `2026-06-01`; null for anything else, including impossible months and days. */
        fun parse(text: String?): PartialDate? {
            val value = text?.trim() ?: return null
            if (!value.all { it in '0'..'9' || it == '-' }) return null
            return when (value.length) {
                4 -> value.toIntOrNull()?.takeIf { it > 0 }?.let { PartialDate(it) }
                7 -> {
                    if (value[4] != '-') return null
                    val year = value.substring(0, 4).toIntOrNull()?.takeIf { it > 0 } ?: return null
                    val month = value.substring(5, 7).toIntOrNull()?.takeIf { it in 1..12 } ?: return null
                    PartialDate(year, month)
                }
                10 -> CivilDate.parseIso(value)?.let(::of)
                else -> null
            }
        }
    }
}
