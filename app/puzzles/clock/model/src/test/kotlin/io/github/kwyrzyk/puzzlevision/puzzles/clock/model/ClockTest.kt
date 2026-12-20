package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource

/** State with [front] and [back] hours, e.g. "3 12 9 ...", 12 as 0. */
private fun state(front: String, back: String) =
    ClockState((front.split(" ") + back.split(" ")).map { Hour(it.toInt() % HOURS) })

class ClockTest {
    @Test
    fun `solved state shows 12 on every dial`() {
        val solved = Clock.solved()
        val hours = ClockFace.entries.flatMap { face ->
            (0 until DIALS_PER_FACE).map { solved[Cell(face, it)] }
        }
        assertEquals(List(DIALS) { SOLVED_HOUR }, hours)
        assertEquals(emptyList<ClockDefect>(), solved.defects())
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/tnoodle_clock.csv"], numLinesToSkip = 1)
    fun `from scramble matches TNoodle`(scramble: String, front: String, back: String) {
        assertEquals(state(front, back), scrambled(scramble))
    }

    @Test
    fun `hour outside 0 to 11 is rejected`() {
        assertThrows<IllegalArgumentException> { Hour(12) }
        assertThrows<IllegalArgumentException> { Hour(-1) }
    }

    @Test
    fun `a changed corner is a defect`() {
        val state = Clock.solved()
        state[Cell(ClockFace.BACK, 2)] = Hour(1)
        assertEquals(Hour(1), state[Cell(ClockFace.BACK, 2)])
        assertEquals(listOf(ClockDefect.CORNERS), state.defects())
    }

    @Test
    fun `copy is independent`() {
        val state = scrambled()
        val copy = state.copy()
        copy.apply(listOf(ClockMove.Flip))
        assertEquals(scrambled(), state)
        assertNotEquals(state, copy)
    }

    @Test
    fun `rotation in the plane moves the dials and turns the hands`() {
        val turned = rotations(scrambled("UR3+"))[1]
        assertEquals(state("3 3 3 3 6 6 3 6 6", "9 9 9 9 9 9 6 9 9"), turned)
    }

    @Test
    fun `4 rotations in the plane give the state back`() {
        val state = scrambled()
        val rotations = rotations(state)
        assertEquals(4, rotations.toSet().size)
        assertEquals(state, rotations.last().scannedTurned(1, 3))
        assertTrue(rotations.all { it.defects().isEmpty() })
    }
}
