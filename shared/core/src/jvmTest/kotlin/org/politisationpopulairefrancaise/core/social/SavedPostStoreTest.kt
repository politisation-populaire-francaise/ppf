package org.politisationpopulairefrancaise.core.social

import org.politisationpopulairefrancaise.core.local.JvmDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SavedPostStoreTest {
    private var now = 1_700_000_000L
    private val store = SavedPostStore(JvmDatabase.inMemory(), clock = { now })

    @Test
    fun savesOnTheDeviceNewestFirstRemovesAndClears() {
        val first = "a".repeat(64)
        val second = "b".repeat(64)
        store.save(first)
        now += 10
        store.save(second)
        now += 10
        store.save(first) // saved again: its first date is kept
        assertEquals(listOf(second, first), store.all())
        store.remove(second)
        assertEquals(listOf(first), store.all())
        store.clear()
        assertEquals(emptyList(), store.all())
        assertFailsWith<IllegalArgumentException> { store.save("not an id") }
    }
}
