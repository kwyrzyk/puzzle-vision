package io.github.kwyrzyk.puzzlevision.data.store

import androidx.test.core.app.ApplicationProvider
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PreferencesPickedScramblesTest {
    private fun store() = PreferencesPickedScrambles(ApplicationProvider.getApplicationContext())

    private val cube = PuzzleId("3x3")
    private val clock = PuzzleId("clock")

    @Test
    fun nothingIsPickedAtFirst() = assertNull(store().picked(cube))

    @Test
    fun aPickOutlivesTheStoreAndKeepsPuzzlesApart() {
        store().pick(cube, 7)
        store().pick(clock, 0)
        assertEquals(7L, store().picked(cube))
        assertEquals(0L, store().picked(clock))
    }

    @Test
    fun thePuzzleOutlivesTheStoreAndIsNoScramblePick() {
        assertNull(store().puzzle)
        store().puzzle = clock
        assertEquals(clock, store().puzzle)
        assertNull(store().picked(clock))
    }

    @Test
    fun noneClearsThePick() {
        store().pick(cube, 7)
        store().pick(cube, null)
        assertNull(store().picked(cube))
    }
}
