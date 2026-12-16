package org.politisationpopulairefrancaise.core.endirect

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LiveNowTest {
    private val now = 1_000_000L

    private fun item(id: String, kind: LiveNowKind = LiveNowKind.MOBILISATION, start: Long = now - 60, end: Long = now + 60, place: String? = null) =
        LiveNowItem(id, kind, "Titre $id", start, end, place)

    @Test
    fun onlyWhatIsHappeningNowIsShownAndFiveAtMost() {
        val items = (1..8).map { item("n$it", start = now - it * 10L) } +
            item("over", end = now) + item("coming", start = now + 1)
        val shown = LiveNow.shown(items, now)
        assertEquals(LiveNow.MAX_ITEMS, shown.size)
        // The latest started first; what is over or not started is never shown.
        assertEquals(listOf("n1", "n2", "n3", "n4", "n5"), shown.map { it.id })
        assertTrue(LiveNow.shown(listOf(item("over", end = now), item("coming", start = now + 1)), now).isEmpty())
    }

    @Test
    fun theKindsAndTheTerritoryFilter() {
        val items = listOf(
            item("greve", LiveNowKind.STRIKE, place = "Lyon"),
            item("vote", LiveNowKind.PARLIAMENT),
            item("manif", LiveNowKind.MOBILISATION, place = "Place de la République, Paris"),
        )
        val noStrike = LiveNowFilter.ALL.toggle(LiveNowKind.STRIKE)
        assertEquals(setOf("vote", "manif"), LiveNow.shown(items, now, noStrike).map { it.id }.toSet())
        // Near me only: the national vote (no place) and the strike elsewhere are left out.
        assertEquals(listOf("manif"), LiveNow.shown(items, now, LiveNowFilter(nearOnly = true), "paris").map { it.id })
        // Without a known territory the choice cannot hide anything.
        assertEquals(3, LiveNow.shown(items, now, LiveNowFilter(nearOnly = true), null).size)
        assertTrue(LiveNow.shown(items, now, LiveNowFilter(emptySet())).isEmpty())
    }

    @Test
    fun theChoiceIsKeptWithTheBoardAndReadBack() {
        val filter = LiveNowFilter(setOf(LiveNowKind.PARLIAMENT, LiveNowKind.JUSTICE), nearOnly = true)
        assertFalse(filter.isAll)
        assertEquals(filter, LiveNowFilter.decode(filter.encode()))
        val board = LiveBoard.default().select(LivePreset.POLITIQUE.id).withNow(filter)
        assertEquals(board, LiveBoard.decode(board.encode()))
        // A new device, an old save or a broken line: everything is shown.
        assertTrue(LiveBoard.decode(LiveBoard.default().encode()).now.isAll)
        assertEquals(LiveNowFilter.ALL, LiveNowFilter.decode("n'importe quoi"))
        assertTrue(LiveBoard.default().addPersonalView("Perso").withNow(filter).let { it.removePersonalView(it.selected.id) }.now == filter)
    }
}
