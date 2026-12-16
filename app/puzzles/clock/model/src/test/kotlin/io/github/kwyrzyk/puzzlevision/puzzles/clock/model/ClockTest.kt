package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.verify.compare
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource

private const val SCRAMBLE = "UR0+ DR4- DL5- UL1+ U3- R5- D0+ L2- ALL6+ y2 U0+ R5- D4+ L4+ ALL3-"

private fun scrambled(text: String = SCRAMBLE) =
    Clock.fromScramble((ScrambleText.parse(text, ClockNotation) as ParseResult.Valid).moves)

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
        val turned = Clock.symmetries(scrambled("UR3+"))[1]
        assertEquals(state("3 3 3 3 6 6 3 6 6", "9 9 9 9 9 9 6 9 9"), turned)
    }

    @Test
    fun `symmetries are the 4 rotations in the plane, the state itself first`() {
        val state = scrambled()
        val symmetries = Clock.symmetries(state)
        assertEquals(state, symmetries.first())
        assertEquals(4, symmetries.toSet().size)
        assertEquals(state, symmetries.last().rotated())
        assertTrue(symmetries.all { it.defects().isEmpty() })
    }

    @Test
    fun `a clock scanned rotated in its plane matches its scramble`() {
        val expected = scrambled()
        for (scanned in Clock.symmetries(expected)) {
            val comparison = compare(Clock, scanned, expected)
            assertEquals(expected, comparison.scanned)
            assertTrue(comparison.differences.isEmpty())
        }
    }

    @Test
    fun `a clock scanned from the back does not match`() {
        val expected = scrambled()
        val flipped = expected.copy()
        flipped.apply(listOf(ClockMove.Flip))
        assertTrue(compare(Clock, flipped, expected).differences.isNotEmpty())
    }
}
