package io.github.kwyrzyk.puzzlevision.core.verify

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.Defect
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState
import io.github.kwyrzyk.puzzlevision.core.scramble.Notation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private enum class RingFace { A }

/** Four cells in a ring; move m swaps the values at positions 0 and m. */
private class RingState(vararg values: Int) :
    PuzzleState<RingFace, Int, Int>(RingFace.entries, { 4 }, values) {
    override fun defects(): List<Defect> = emptyList()

    override fun copy() = RingState(*values.copyOf())

    override fun applyMove(move: Int) {
        values[0] = values[move].also { values[move] = values[0] }
    }

    override fun encode(value: Int) = value

    override fun decode(code: Int) = code

    /** The ring turned by [steps] cells. */
    fun turned(steps: Int) = RingState(*IntArray(4) { values[(it + steps) % 4] })
}

/** The ring can be held turned by any of its 4 cells. */
private object Ring : PuzzleDefinition<RingState, RingFace, Int, Int> {
    override val id = PuzzleId("ring")
    override val notation = object : Notation<Int> {
        override fun parseMove(token: String) = token.toIntOrNull()

        override fun moveToken(move: Int) = move.toString()
    }

    override fun solved() = RingState(0, 1, 2, 3)

    override fun symmetries(state: RingState) = (0 until 4).map(state::turned)
}

private fun cells(vararg indices: Int) = indices.map { Cell(RingFace.A, it) }

class PuzzleComparisonResultTest {
    @Test
    fun `from scramble applies the moves to the solved state`() {
        assertEquals(RingState(2, 0, 1, 3), Ring.fromScramble(listOf(1, 2)))
    }

    @Test
    fun `a state matches itself`() {
        val state = RingState(0, 1, 2, 3)
        assertEquals(PuzzleComparisonResult(state, cells()), compare(Ring, state, state.copy()))
    }

    @Test
    fun `a state scanned in another orientation matches`() {
        val expected = RingState(0, 1, 2, 3)
        val comparison = compare(Ring, RingState(2, 3, 0, 1), expected)
        assertEquals(PuzzleComparisonResult(expected, cells()), comparison)
    }

    @Test
    fun `differences are the cells that differ after the best turn`() {
        val comparison = compare(Ring, RingState(1, 9, 3, 0), RingState(0, 1, 2, 3))
        assertEquals(PuzzleComparisonResult(RingState(0, 1, 9, 3), cells(2)), comparison)
    }

    @Test
    fun `on a tie the state as scanned wins`() {
        val comparison = compare(Ring, RingState(1, 2, 3, 4), RingState(9, 9, 9, 9))
        assertEquals(PuzzleComparisonResult(RingState(1, 2, 3, 4), cells(0, 1, 2, 3)), comparison)
    }
}
