package io.github.kwyrzyk.puzzlevision.core.puzzle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

private enum class TestFace { A, B }

/** Face A has 2 cells, face B 3; move m swaps the values at positions 0 and m. */
private class TestState(vararg values: Int) :
    PuzzleState<TestFace, Int, Int>(TestFace.entries, { if (it == TestFace.A) 2 else 3 }, values) {
    override fun defects(): List<Defect> = emptyList()

    override fun copy() = TestState(*values.copyOf())

    override fun applyMove(move: Int) {
        values[0] = values[move].also { values[move] = values[0] }
    }

    override fun encode(value: Int) = value

    override fun decode(code: Int) = code
}

/** Values are letters, kept as codes 0 for a, 1 for b, ... */
private class LetterState(vararg values: Int) :
    PuzzleState<TestFace, Int, Char>(TestFace.entries, { if (it == TestFace.A) 2 else 3 }, values) {
    override fun defects(): List<Defect> = emptyList()

    override fun copy() = LetterState(*values.copyOf())

    override fun applyMove(move: Int) = Unit

    override fun encode(value: Char) = value - 'a'

    override fun decode(code: Int) = 'a' + code
}

class PuzzleStateTest {
    @Test
    fun `get reads cells face by face`() {
        val state = TestState(0, 1, 2, 3, 4)
        assertEquals(1, state[Cell(TestFace.A, 1)])
        assertEquals(2, state[Cell(TestFace.B, 0)])
        assertEquals(4, state[Cell(TestFace.B, 2)])
    }

    @Test
    fun `set changes one cell`() {
        val state = TestState(0, 1, 2, 3, 4)
        state[Cell(TestFace.B, 1)] = 9
        assertEquals(TestState(0, 1, 2, 9, 4), state)
    }

    @Test
    fun `cells and faces may hold the same values`() {
        val state = TestState(5, 5, 5, 5, 5)
        assertEquals(5, state[Cell(TestFace.A, 0)])
        assertEquals(5, state[Cell(TestFace.B, 2)])
    }

    @Test
    fun `index outside the face is rejected`() {
        val state = TestState(0, 1, 2, 3, 4)
        assertThrows<IllegalArgumentException> { state[Cell(TestFace.A, 2)] }
        assertThrows<IllegalArgumentException> { state[Cell(TestFace.B, -1)] }
    }

    @Test
    fun `wrong number of values is rejected`() {
        assertThrows<IllegalArgumentException> { TestState(0, 1, 2, 3) }
    }

    @Test
    fun `apply makes moves in order`() {
        val state = TestState(0, 1, 2, 3, 4)
        state.apply(listOf(1, 2))
        assertEquals(TestState(2, 0, 1, 3, 4), state)
    }

    @Test
    fun `differences are cells with different values in state order`() {
        val state = TestState(0, 1, 2, 3, 4)
        val expected = listOf(Cell(TestFace.A, 1), Cell(TestFace.B, 2))
        assertEquals(expected, state.differences(TestState(0, 9, 2, 3, 9)))
    }

    @Test
    fun `identical states have no differences`() {
        val state = TestState(0, 1, 2, 3, 4)
        assertEquals(emptyList<Cell<TestFace>>(), state.differences(state.copy()))
    }

    @Test
    fun `copy is independent of the original`() {
        val state = TestState(0, 1, 2, 3, 4)
        val copy = state.copy()
        copy[Cell(TestFace.A, 0)] = 9
        assertEquals(0, state[Cell(TestFace.A, 0)])
        assertNotEquals(state, copy)
    }

    @Test
    fun `get and set convert values to codes`() {
        val state = LetterState(0, 1, 2, 3, 4)
        assertEquals('c', state[Cell(TestFace.B, 0)])
        state[Cell(TestFace.A, 1)] = 'z'
        assertEquals(LetterState(0, 25, 2, 3, 4), state)
    }
}
