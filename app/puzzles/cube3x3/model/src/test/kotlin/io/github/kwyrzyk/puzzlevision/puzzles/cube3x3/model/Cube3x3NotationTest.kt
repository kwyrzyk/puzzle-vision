package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Face.F
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Face.R
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Face.U
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource
import org.junit.jupiter.params.provider.ValueSource

class Cube3x3NotationTest {
    @Test
    fun `suffix gives the quarter turns`() {
        assertEquals(Cube3x3Move(R, 1), Cube3x3Notation.parseMove("R"))
        assertEquals(Cube3x3Move(R, 2), Cube3x3Notation.parseMove("R2"))
        assertEquals(Cube3x3Move(R, 3), Cube3x3Notation.parseMove("R'"))
    }

    @Test
    fun `every face letter is a move`() {
        val faces = Cube3x3Face.entries.map { Cube3x3Notation.parseMove(it.name)?.face }
        assertEquals(Cube3x3Face.entries, faces)
    }

    @ParameterizedTest
    @ValueSource(strings = ["r", "X", "R3", "R''", "R2'", "2R", "RU", "R ", ""])
    fun `invalid token is not a move`(token: String) {
        assertNull(Cube3x3Notation.parseMove(token))
    }

    @Test
    fun `scramble text is parsed in order`() {
        val expected = listOf(Cube3x3Move(R, 1), Cube3x3Move(U, 2), Cube3x3Move(F, 3))
        assertEquals(ParseResult.Valid(expected), ScrambleText.parse("R U2 F'", Cube3x3Notation))
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/scrambles_cube3x3.csv"], numLinesToSkip = 1)
    fun `scrambles of the dataset are valid`(scramble: String) {
        assertInstanceOf(
            ParseResult.Valid::class.java,
            ScrambleText.parse(scramble, Cube3x3Notation)
        )
    }

    @Test
    fun `every move is written as it is read`() {
        assertEquals("R'", Cube3x3Notation.moveToken(Cube3x3Move(R, 3)))
        for (face in Cube3x3Face.entries) {
            for (quarterTurns in 1..3) {
                val move = Cube3x3Move(face, quarterTurns)
                assertEquals(move, Cube3x3Notation.parseMove(Cube3x3Notation.moveToken(move)))
            }
        }
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/scrambles_cube3x3.csv"], numLinesToSkip = 1)
    fun `scrambles of the dataset are written back unchanged`(scramble: String) {
        val moves = (ScrambleText.parse(scramble, Cube3x3Notation) as ParseResult.Valid).moves
        assertEquals(scramble, ScrambleText.format(moves, Cube3x3Notation))
    }

    @Test
    fun `quarter turns outside 1 to 3 are rejected`() {
        assertThrows<IllegalArgumentException> { Cube3x3Move(R, 0) }
        assertThrows<IllegalArgumentException> { Cube3x3Move(R, 4) }
    }
}
