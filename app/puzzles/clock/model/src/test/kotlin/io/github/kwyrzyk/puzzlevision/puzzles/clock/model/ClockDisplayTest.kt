package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class ClockDisplayTest {
    @Test
    fun `every key of the rules once and one delete key`() {
        val keys = ClockDisplay.keyGrid.keys.map { it.key }
        val expected = ClockEditRules().keys.map(Key::Typed) + Key.Delete
        assertEquals(expected.size, keys.size)
        assertEquals(expected.toSet(), keys.toSet())
    }
}
