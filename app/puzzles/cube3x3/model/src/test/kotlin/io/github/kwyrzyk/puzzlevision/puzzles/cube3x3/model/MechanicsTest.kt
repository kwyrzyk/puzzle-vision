package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.ParseResult
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScrambleText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource

private const val SOLVED = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB"
private const val SCRAMBLE = "B' L' U2 F R2 F2 L2 U' L' U' D' F R U' B' F R2 F' L' F' U D' F' B2 R"

private fun moves(text: String) =
    (ScrambleText.parse(text, Cube3x3Notation) as ParseResult.Valid).moves

/** [facelets] after [moves]; facelets as Kociemba's facelet strings. */
private fun apply(facelets: String, moves: List<Cube3x3Move>): String {
    var values = IntArray(facelets.length) { Cube3x3Face.valueOf(facelets[it].toString()).ordinal }
    for (move in moves) values = applyMove(values, move)
    return values.joinToString("") { Cube3x3Face.entries[it].name }
}

private fun after(text: String, facelets: String = SOLVED) = apply(facelets, moves(text))

class MechanicsTest {
    // Expected states from Kociemba's twophase solver.
    @ParameterizedTest
    @CsvSource(
        "R, UUFUUFUUFRRRRRRRRRFFDFFDFFDDDBDDBDDBLLLLLLLLLUBBUBBUBB",
        "U, UUUUUUUUUBBBRRRRRRRRRFFFFFFDDDDDDDDDFFFLLLLLLLLLBBBBBB",
        "F', UUUUUURRRDRRDRRDRRFFFFFFFFFLLLDDDDDDLLULLULLUBBBBBBBBB"
    )
    fun `single moves match Kociemba`(move: String, expected: String) {
        assertEquals(expected, after(move))
    }

    @Test
    fun `centers never move`() {
        val scrambled = after(SCRAMBLE)
        val centers = Cube3x3Face.entries.map { scrambled[it.ordinal * 9 + CENTER_INDEX] }
        assertEquals("URFDLB", centers.joinToString(""))
    }

    @ParameterizedTest
    @EnumSource(Cube3x3Face::class)
    fun `turn identities`(face: Cube3x3Face) {
        assertEquals(SOLVED, after("$face $face $face $face"))
        assertEquals(after("$face $face"), after("${face}2"))
        assertEquals(after("$face $face $face"), after("$face'"))
        assertEquals(SOLVED, after("$face $face'"))
    }

    @Test
    fun `opposite faces commute`() {
        for ((a, b) in listOf("U" to "D", "R" to "L", "F" to "B")) {
            assertEquals(after("$a $b"), after("$b $a"))
        }
    }

    @Test
    fun `adjacent faces do not commute`() {
        assertNotEquals(after("R U"), after("U R"))
    }

    @ParameterizedTest
    @CsvSource("R U R' U', 6", "R U, 105")
    fun `sequence returns to solved after its order and not before`(sequence: String, order: Int) {
        var facelets = SOLVED
        for (i in 1..order) {
            facelets = after(sequence, facelets)
            assertEquals(i == order, facelets == SOLVED, "after $i repetitions")
        }
    }

    @Test
    fun `scramble followed by its inverse is solved`() {
        val inverse = moves(SCRAMBLE).reversed().map { Cube3x3Move(it.face, 4 - it.quarterTurns) }
        assertEquals(SOLVED, apply(after(SCRAMBLE), inverse))
    }
}
