package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource

class LayoutTest {
    // As in the drawing of Layout.kt.
    @ParameterizedTest
    @CsvSource(
        "UL, 0 1 3 4, 0, 11",
        "UR, 1 2 4 5, 2, 9",
        "DL, 3 4 6 7, 6, 17",
        "DR, 4 5 7 8, 8, 15"
    )
    fun `block and corners of a pin`(pin: ClockPin, block: String, front: Int, back: Int) {
        assertEquals(block.split(" ").map(String::toInt), pin.block)
        assertEquals(front, pin.frontCorner)
        assertEquals(back, pin.backCorner)
    }

    @ParameterizedTest
    @EnumSource(ClockPin::class)
    fun `corner of a pin is in its block`(pin: ClockPin) {
        assertTrue(pin.frontCorner in pin.block)
    }
}
