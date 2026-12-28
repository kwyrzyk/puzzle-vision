package io.github.kwyrzyk.puzzlevision.core.scramble

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class KeyGridTest {
    private fun typed(text: String, row: Int, column: Int, rowSpan: Int = 1, columnSpan: Int = 1) =
        PlacedKey(Key.Typed(text), row, column, rowSpan, columnSpan)

    @Test
    fun `keys with gaps and spans`() {
        val grid =
            KeyGrid(2, 3, listOf(typed("a", 0, 0, rowSpan = 2), typed("b", 1, 1, columnSpan = 2)))
        assertEquals(listOf(0 to 0, 1 to 0), grid.keys[0].cells)
        assertEquals(listOf(1 to 1, 1 to 2), grid.keys[1].cells)
    }

    @Test
    fun `key outside the grid`() {
        assertThrows<IllegalArgumentException> {
            KeyGrid(2, 2, listOf(typed("a", 1, 1, columnSpan = 2)))
        }
        assertThrows<IllegalArgumentException> { KeyGrid(2, 2, listOf(typed("a", -1, 0))) }
    }

    @Test
    fun `overlapping keys`() {
        assertThrows<IllegalArgumentException> {
            KeyGrid(2, 2, listOf(typed("a", 0, 0, rowSpan = 2), typed("b", 1, 0)))
        }
    }
}
