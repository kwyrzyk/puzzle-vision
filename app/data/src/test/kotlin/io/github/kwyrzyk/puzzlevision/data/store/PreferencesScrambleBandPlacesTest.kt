package io.github.kwyrzyk.puzzlevision.data.store

import androidx.test.core.app.ApplicationProvider
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.BandPlace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PreferencesScrambleBandPlacesTest {
    private fun store() = PreferencesScrambleBandPlaces(ApplicationProvider.getApplicationContext())

    @Test
    fun aPlaceOutlivesTheStoreAndKeepsPuzzlesApart() {
        store()[PuzzleId("3x3")] = BandPlace(0.4f, 0.25f)
        assertEquals(BandPlace(0.4f, 0.25f), store()[PuzzleId("3x3")])
        assertNull(store()[PuzzleId("clock")])
    }
}
