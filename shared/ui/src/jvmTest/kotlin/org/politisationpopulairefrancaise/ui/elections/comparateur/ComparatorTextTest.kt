package org.politisationpopulairefrancaise.ui.elections.comparateur

import kotlin.test.Test
import kotlin.test.assertEquals

/** A figure of the comparator never breaks at the end of a line, and nothing else is changed (CMP-08). */
class ComparatorTextTest {
    /** U+202F, between the groups of thousands. */
    private val n = Char(0x202F)

    /** U+00A0, before a sign or a unit. */
    private val b = Char(0x00A0)

    private fun keep(text: String) = ComparatorText.keepNumbersTogether(text)

    @Test
    fun theGroupsOfThousandsStayTogether() {
        assertEquals("Veut construire 150${n}000 logements", keep("Veut construire 150 000 logements"))
        assertEquals("villes de plus de 50${n}000 habitants", keep("villes de plus de 50 000 habitants"))
        assertEquals("1${n}000${n}000 d’euros", keep("1 000 000 d’euros"))
        assertEquals("(150${n}000).", keep("(150 000)."))
    }

    @Test
    fun aYearIsNeverGluedToAFigureBesideIt() {
        assertEquals("en 2027 300${n}000 logements", keep("en 2027 300 000 logements"))
        assertEquals("300 2027", keep("300 2027"))
        assertEquals("1234 567", keep("1234 567"))
    }

    @Test
    fun aSignOrAUnitStaysOnTheLineOfItsFigure() {
        assertEquals("27,5$b%", keep("27,5 %"))
        assertEquals("1${n}500,50$b€", keep("1 500,50 €"))
        assertEquals("150${n}000$b€ par an", keep("150 000 € par an"))
        assertEquals("plus de 5$b%.", keep("plus de 5 %."))
        assertEquals("à 20${b}h 30", keep("à 20 h 30"))
    }

    @Test
    fun theOtherNumbersAreLeftAlone() {
        assertEquals("le 12 nov. 2026", keep("le 12 nov. 2026"))
        assertEquals("06 12 34 56 78", keep("06 12 34 56 78"))
        assertEquals("A1 234", keep("A1 234"))
        assertEquals("1,5 000", keep("1,5 000"))
        assertEquals("Sans chiffre", keep("Sans chiffre"))
        assertEquals("", keep(""))
    }
}
