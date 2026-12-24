package io.github.kwyrzyk.puzzlevision.ui.capture

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrambleChoiceTest {
    /** A tilted square. */
    private val diamond =
        listOf(Point(5.0, 0.0), Point(10.0, 5.0), Point(5.0, 10.0), Point(0.0, 5.0))

    @Test
    fun aTapInsideAnOutlineHitsIt() {
        assertTrue(inside(diamond, Point(5.0, 5.0)))
        assertFalse(inside(diamond, Point(1.0, 1.0)))
        assertFalse(inside(diamond, Point(11.0, 5.0)))
    }
}
