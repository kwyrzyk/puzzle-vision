package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class Cube3x3DisplayTest {
    @Test
    fun `every key of the rules once and one delete key`() {
        val keys = Cube3x3Display.keyGrid.keys.map { it.key }
        val expected = Cube3x3EditRules().keys.map(Key::Typed) + Key.Delete
        assertEquals(expected.size, keys.size)
        assertEquals(expected.toSet(), keys.toSet())
    }
}
