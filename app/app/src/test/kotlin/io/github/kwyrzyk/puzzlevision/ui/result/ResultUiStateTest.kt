package io.github.kwyrzyk.puzzlevision.ui.result

import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import io.github.kwyrzyk.puzzlevision.puzzle.Cube3x3StateView
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Notation
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3State
import io.github.kwyrzyk.puzzlevision.ui.components.verdict.VerdictKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ResultUiStateTest {
    private fun cube(text: String) =
        Cube3x3.fromScramble(text.split(" ").map { checkNotNull(Cube3x3Notation.parseMove(it)) })

    private val expected = cube("R2 U' F B2 L D2")

    private fun result(decoded: Decoded<Cube3x3State>, withScramble: Boolean = true) =
        Cube3x3StateView.result(Cube3x3, decoded, expected.takeIf { withScramble })

    @Test
    fun `a mismatch numbers its differences on the net and in the table`() {
        val done = result(Decoded.Read(cube("R2 U' F B2 L D2 U")))
        assertEquals(VerdictKind.Mismatch, done.verdict?.kind)
        val marks = done.faces.flatMap { it.cells }.mapNotNull { it.mark }
        assertEquals(done.differences.map { it.number }, marks.sorted())
        assertEquals((1..done.differences.size).toList(), done.differences.map { it.number })
        assertTrue(done.differences.all { it.read.name != it.expected.name })
    }

    @Test
    fun `a match has no differences`() {
        val done = result(Decoded.Read(expected))
        assertEquals(VerdictKind.Match, done.verdict?.kind)
        assertTrue(done.differences.isEmpty())
        assertEquals(54, done.faces.sumOf { it.cells.size })
    }

    @Test
    fun `without a scramble only the read state is shown`() {
        val done = result(Decoded.Read(expected), withScramble = false)
        assertNull(done.verdict)
        assertEquals(6, done.faces.size)
    }

    @Test
    fun `without a scramble a cube held in another rotation is shown`() {
        val done = result(Decoded.Read(Cube3x3.symmetries(expected)[7]), withScramble = false)
        assertNull(done.verdict)
        assertEquals(6, done.faces.size)
    }

    @Test
    fun `an impossible read shows no net`() {
        val done = result(Decoded.Impossible)
        assertEquals(VerdictKind.Impossible, done.verdict?.kind)
        assertTrue(done.faces.isEmpty())
    }
}
