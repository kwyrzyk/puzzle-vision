package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The same wheel on both faces. */
private val FRONT_CORNER = Cell(ClockFace.FRONT, 0)
private val BACK_CORNER = Cell(ClockFace.BACK, 2)

class ClockDecoderTest {
    private val state = scrambled()
    private val readings = ClockFace.entries.flatMap { face ->
        (0 until DIALS_PER_FACE).map { Cell(face, it) }
    }.associateWith { reading(state[it].value) }

    private fun decoded(changes: Map<Cell<ClockFace>, DialReading> = emptyMap()) =
        (ClockDecoder().decode(readings + changes) as Decoded.Read).state

    @Test
    fun `right readings give the state`() {
        assertEquals(state, decoded())
    }

    @Test
    fun `a misread corner stays as read and is a defect`() {
        for (cell in listOf(FRONT_CORNER, BACK_CORNER)) {
            val result = decoded(mapOf(cell to reading((state[cell].value + 4) % HOURS)))
            assertEquals(listOf(cell), result.differences(state))
            assertEquals(listOf(ClockDefect.CORNERS), result.defects())
        }
    }

    @Test
    fun `a misread dial off the corners stays`() {
        val edge = Cell(ClockFace.FRONT, 1)
        val misread = (state[edge].value + 1) % HOURS
        assertEquals(listOf(edge), decoded(mapOf(edge to reading(misread))).differences(state))
    }
}
