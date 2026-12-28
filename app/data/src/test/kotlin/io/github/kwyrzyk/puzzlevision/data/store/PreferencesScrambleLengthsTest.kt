package io.github.kwyrzyk.puzzlevision.data.store

import androidx.test.core.app.ApplicationProvider
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PreferencesScrambleLengthsTest {
    private fun store() = PreferencesScrambleLengths(ApplicationProvider.getApplicationContext())

    @Test
    fun lengthsOutliveTheStoreAndGoBackToTheDefault() {
        store()[PuzzleId("3x3")] = 18..25
        assertEquals(18..25, store()[PuzzleId("3x3")])
        assertNull(store()[PuzzleId("clock")])
        store()[PuzzleId("3x3")] = null
        assertNull(store()[PuzzleId("3x3")])
    }
}
