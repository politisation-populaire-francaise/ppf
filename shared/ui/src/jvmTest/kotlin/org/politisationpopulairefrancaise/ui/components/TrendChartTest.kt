package org.politisationpopulairefrancaise.ui.components

import org.politisationpopulairefrancaise.core.time.CivilDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The plain logic of the curve and of the widget lines: no screen. */
class TrendChartTest {

    private val today = CivilDate(2026, 11, 12)

    private fun day(daysAgo: Int) = CivilDate.fromEpochDays(today.toEpochDays() - daysAgo)

    private fun point(daysAgo: Int, value: Double = 20.0) = TrendPoint(day(daysAgo), value, "$value %")

    private fun institute(name: String, vararg daysAgo: Int, marker: TrendMarker = TrendMarker.CIRCLE) =
        TrendSeries(name, daysAgo.map { point(it) }, line = false, dots = true, marker = marker)

    private val average = TrendSeries("[EXEMPLE] Moyenne", listOf(point(1), point(8)), line = true, dots = false)

    @Test
    fun theMiddleRuleIsAlwaysAWholeNumber() {
        assertEquals(20.0, niceTop(12.0))
        assertEquals(30.0, niceTop(22.0), "25 is no longer a top: its half would be written « 12 % » for 12,5")
        assertEquals(80.0, niceTop(70.0), "nor 75")
        assertEquals(10.0, niceTop(0.0))
        assertEquals(130.0, niceTop(121.0))
        listOf(0.0, 4.0, 12.0, 22.0, 37.0, 55.0, 61.0, 77.0, 99.0, 121.0).forEach { highest ->
            val half = niceTop(highest) / 2
            assertEquals(half, kotlin.math.floor(half), "half of the top for $highest")
        }
    }

    @Test
    fun theAverageIsInTheBrandColourAndTheInstitutesNeverShareAColourNorAShape() {
        // The caller gives the four shapes in turn: the fifth institute would repeat the first one.
        val shapes = listOf(TrendMarker.CIRCLE, TrendMarker.SQUARE, TrendMarker.TRIANGLE, TrendMarker.DIAMOND)
        val institutes = (0 until 7).map { institute("[EXEMPLE] Institut $it", 3, 10, marker = shapes[it % shapes.size]) }
        val styles = assertNotNull(trendStyles(institutes + average, colours = 7))
        assertNull(styles.last().colorIndex, "the average is in the brand colour, whatever the number of institutes")
        assertEquals((0 until 7).toList(), styles.dropLast(1).map { it.colorIndex }, "one colour each, in order, never cycled")
        assertEquals(7, styles.dropLast(1).map { it.marker }.toSet().size, "one shape each")
        // With three institutes the average keeps the same colour: the same treatment for every candidate.
        assertNull(assertNotNull(trendStyles(institutes.take(3) + average, colours = 7)).last().colorIndex)
    }

    @Test
    fun beyondTheColoursOnlyTheTableIsLeft() {
        val institutes = (0 until 8).map { institute("[EXEMPLE] Institut $it", 3) }
        assertNull(trendStyles(institutes, colours = 7), "two series of one colour would no longer be readable")
        assertNotNull(trendStyles(institutes.take(7) + average, colours = 7), "the brand colour of the average is not taken from the list")
    }

    @Test
    fun aCurveOpensOnSixMonthsOrTheNextPeriodThatHoldsAValue() {
        assertEquals(TrendPeriod.SIX_MONTHS, openingPeriod(listOf(institute("[EXEMPLE] A", 10, 400)), today, TrendPeriod.SIX_MONTHS))
        assertEquals(TrendPeriod.ONE_YEAR, openingPeriod(listOf(institute("[EXEMPLE] A", 300)), today, TrendPeriod.SIX_MONTHS))
        assertEquals(TrendPeriod.ALL, openingPeriod(listOf(institute("[EXEMPLE] A", 900)), today, TrendPeriod.SIX_MONTHS))
        assertEquals(TrendPeriod.SIX_MONTHS, openingPeriod(emptyList(), today, TrendPeriod.SIX_MONTHS))
    }

    @Test
    fun theRowsOfTheTableComeTheLatestFirst() {
        val rows = trendRows(listOf(institute("[EXEMPLE] A", 20, 2), institute("[EXEMPLE] B", 2, 9)))
        assertEquals(listOf(day(2) to 0, day(2) to 1, day(9) to 1, day(20) to 0), rows.map { it.second.date to it.first })
        assertTrue(TREND_TABLE_STEP == 10)
    }

    @Test
    fun anEnlargedTextGetsMoreLinesNeverFewer() {
        assertEquals(2, widgetLineCount(2, 1f))
        assertEquals(2, widgetLineCount(2, 0.85f))
        assertEquals(3, widgetLineCount(2, 1.5f))
        assertEquals(6, widgetLineCount(3, 2f))
        assertEquals(Int.MAX_VALUE, widgetLineCount(Int.MAX_VALUE, 2f))
    }
}
