package io.github.kwyrzyk.puzzlevision.ui.capture

import androidx.compose.ui.unit.IntRect
import io.github.kwyrzyk.puzzlevision.core.store.BandPlace
import org.junit.Assert.assertEquals
import org.junit.Test

class ScrambleBandTest {
    private val band = ScrambleBand(top = 0.25f, height = 0.5f)

    @Test
    fun theBandStaysInThePreview() {
        assertEquals(0f, band.moved(-1f).top)
        assertEquals(0.5f, band.moved(1f).top)
        assertEquals(1f, band.resized(1f).bottom)
        assertEquals(ScrambleBand.MIN_HEIGHT, band.resized(-1f).height)
    }

    @Test
    fun aSavedPlaceIsUsedWithinThePreview() {
        assertEquals(ScrambleBand(0.5f, 0.3f), ScrambleBand.start(BandPlace(0.5f, 0.3f)))
        assertEquals(1f, ScrambleBand.start(BandPlace(0.5f, 1f)).bottom)
        assertEquals(1f, ScrambleBand.start(BandPlace(0.9f, 0.3f)).bottom)
    }

    /** The upper part of the upright image, on the image as the sensor gives it. */
    @Test
    fun theBandIsCutFromATurnedPhoto() {
        val upper = ScrambleBand(top = 0.1f, height = 0.2f)
        val seen = IntRect(100, 50, 1100, 550)
        assertEquals(IntRect(100, 100, 1100, 200), bandPart(seen, 0, upper))
        assertEquals(IntRect(200, 50, 400, 550), bandPart(seen, 90, upper))
        assertEquals(IntRect(100, 400, 1100, 500), bandPart(seen, 180, upper))
        assertEquals(IntRect(800, 50, 1000, 550), bandPart(seen, 270, upper))
    }
}
