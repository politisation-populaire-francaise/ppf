package org.politisationpopulairefrancaise.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** The grouping of a timeline by year and the packing of the widgets into rows: plain logic, no screen. */
class VerticalTimelineTest {

    private data class Point(val name: String, val year: Int)

    @Test
    fun groupsByYearTheLatestFirstAndKeepsTheOrderInsideAYear() {
        val points = listOf(Point("a", 2026), Point("b", 2026), Point("c", 2024), Point("d", 2019), Point("e", 2019), Point("f", 2014))
        val years = groupTimelineByYear(points) { it.year }
        assertEquals(listOf(2026, 2024, 2019, 2014), years.map { it.year })
        assertEquals(listOf(2, 1, 2, 1), years.map { it.items.size }, "« 2019 : 2 faits »")
        assertEquals(listOf("d", "e"), years[2].items.map { it.name })
        assertEquals(listOf(true, true, false, false), years.map { it.openByDefault }, "the two latest years start open, the others folded")
    }

    @Test
    fun yearsAreSortedEvenWhenThePointsAreNot() {
        val years = groupTimelineByYear(listOf(Point("a", 2019), Point("b", 2026), Point("c", 2019)), openYears = 1) { it.year }
        assertEquals(listOf(2026, 2019), years.map { it.year })
        assertEquals(listOf("a", "c"), years[1].items.map { it.name })
        assertEquals(listOf(true, false), years.map { it.openByDefault })
        assertTrue(groupTimelineByYear(emptyList<Point>()) { it.year }.isEmpty())
    }

    @Test
    fun theReaderOpensAndFoldsAYear() {
        val years = groupTimelineByYear(listOf(Point("a", 2026), Point("b", 2025), Point("c", 2019))) { it.year }
        val state = TimelineYearsState()
        assertTrue(state.isOpen(years[0]))
        assertFalse(state.isOpen(years[2]))
        state.toggle(years[2])
        state.toggle(years[0])
        assertTrue(state.isOpen(years[2]))
        assertFalse(state.isOpen(years[0]))
        assertTrue(state.isOpen(years[1]), "the others keep their default")
    }

    @Test
    fun widgetsArePackedInTheirOrder() {
        // The identity on two columns, then eight widgets of one column, on a grid of three.
        val spans = listOf(2, 1, 1, 1, 1, 1, 1, 1, 1)
        assertEquals(listOf(listOf(0, 1), listOf(2, 3, 4), listOf(5, 6, 7), listOf(8)), packWidgetRows(spans.indices.toList(), 3) { spans[it] })
        // On two columns the identity takes the whole first row.
        assertEquals(listOf(listOf(0), listOf(1, 2), listOf(3, 4), listOf(5, 6), listOf(7, 8)), packWidgetRows(spans.indices.toList(), 2) { spans[it] })
        // On one column every widget has its own row, whatever its span.
        assertEquals(spans.indices.map { listOf(it) }, packWidgetRows(spans.indices.toList(), 1) { spans[it] })
        assertEquals(listOf(1, 2, 3), listOf(org.politisationpopulairefrancaise.core.WindowWidthClass.COMPACT, org.politisationpopulairefrancaise.core.WindowWidthClass.MEDIUM, org.politisationpopulairefrancaise.core.WindowWidthClass.EXPANDED).map(::widgetColumns))
    }
}
