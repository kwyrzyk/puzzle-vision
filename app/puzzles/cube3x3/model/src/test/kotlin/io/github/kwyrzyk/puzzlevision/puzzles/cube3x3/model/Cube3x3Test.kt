package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.verify.compare
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val SCRAMBLE = "B' L' U2 F R2 F2 L2 U' L' U' D' F R U' B' F R2 F' L' F' U D' F' B2 R"

private fun scrambled(text: String = SCRAMBLE) =
    Cube3x3.fromScramble((ScrambleText.parse(text, Cube3x3Notation) as ParseResult.Valid).moves)

/** Facelets of [state] as Kociemba's facelet string. */
private fun facelets(state: Cube3x3State) = FACELETS.joinToString("") { state[it].name }

/** Cells of the corner URF, as Kociemba names them: U9, R1, F3. */
private val URF = listOf(Cell(Cube3x3Face.U, 8), Cell(Cube3x3Face.R, 0), Cell(Cube3x3Face.F, 2))

class Cube3x3Test {
    @Test
    fun `solved state has the color of its face on each facelet`() {
        val solved = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB"
        assertEquals(solved, facelets(Cube3x3.solved()))
    }

    @Test
    fun `from scramble matches Kociemba`() {
        val afterR = "UUFUUFUUFRRRRRRRRRFFDFFDFFDDDBDDBDDBLLLLLLLLLUBBUBBUBB"
        assertEquals(afterR, facelets(scrambled("R")))
        assertEquals(emptyList<Cube3x3Defect>(), scrambled().defects())
    }

    @Test
    fun `a twisted corner is a defect`() {
        val state = Cube3x3.solved()
        URF.zip(listOf(Cube3x3Face.F, Cube3x3Face.U, Cube3x3Face.R)).forEach { (cell, color) ->
            state[cell] = color
        }
        assertEquals(listOf(Cube3x3Defect.CORNER_TWIST), state.defects())
    }

    @Test
    fun `copy is independent`() {
        val state = scrambled()
        val copy = state.copy()
        copy.apply(listOf(Cube3x3Move(Cube3x3Face.R, 1)))
        assertEquals(scrambled(), state)
        assertNotEquals(state, copy)
    }

    @Test
    fun `symmetries are the 24 rotations, the state itself first`() {
        val state = scrambled()
        val symmetries = Cube3x3.symmetries(state)
        assertEquals(state, symmetries.first())
        assertEquals(24, symmetries.toSet().size)
    }

    @Test
    fun `a cube scanned in any rotation matches its scramble`() {
        val expected = scrambled()
        for (scanned in Cube3x3.symmetries(expected)) {
            val comparison = compare(Cube3x3, scanned, expected)
            assertEquals(expected, comparison.scanned)
            assertTrue(comparison.differences.isEmpty())
        }
    }

    @Test
    fun `a rotated cube with a twisted corner differs on that corner`() {
        val expected = scrambled()
        val twisted = expected.copy()
        val colors = URF.map { twisted[it] }
        URF.zip(colors.drop(1) + colors.first()).forEach { (cell, color) -> twisted[cell] = color }
        val scanned = Cube3x3.symmetries(twisted)[5]
        val differences = compare(Cube3x3, scanned, expected).differences
        assertEquals(URF.sortedBy(FACELETS::indexOf), differences)
    }
}
