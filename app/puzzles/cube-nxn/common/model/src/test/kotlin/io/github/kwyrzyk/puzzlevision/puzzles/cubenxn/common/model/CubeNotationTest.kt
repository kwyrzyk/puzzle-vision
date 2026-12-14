package io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.ParseResult
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScrambleText
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.CubeFace.F
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.CubeFace.R
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.CubeFace.U
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource
import org.junit.jupiter.params.provider.ValueSource

class CubeNotationTest {
    @Test
    fun `suffix gives the quarter turns`() {
        assertEquals(FaceMove(R, 1), CubeNotation.parseMove("R"))
        assertEquals(FaceMove(R, 2), CubeNotation.parseMove("R2"))
        assertEquals(FaceMove(R, 3), CubeNotation.parseMove("R'"))
    }

    @Test
    fun `every face letter is a move`() {
        val faces = CubeFace.entries.map { CubeNotation.parseMove(it.name)?.face }
        assertEquals(CubeFace.entries, faces)
    }

    @ParameterizedTest
    @ValueSource(strings = ["r", "X", "R3", "R''", "R2'", "2R", "RU", "R ", ""])
    fun `invalid token is not a move`(token: String) {
        assertNull(CubeNotation.parseMove(token))
    }

    @Test
    fun `scramble text is parsed in order`() {
        val expected = listOf(FaceMove(R, 1), FaceMove(U, 2), FaceMove(F, 3))
        assertEquals(ParseResult.Valid(expected), ScrambleText.parse("R U2 F'", CubeNotation))
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/scrambles_3x3.csv"], numLinesToSkip = 1)
    fun `scrambles of the dataset are valid`(scramble: String) {
        assertInstanceOf(ParseResult.Valid::class.java, ScrambleText.parse(scramble, CubeNotation))
    }

    @Test
    fun `quarter turns outside 1 to 3 are rejected`() {
        assertThrows<IllegalArgumentException> { FaceMove(R, 0) }
        assertThrows<IllegalArgumentException> { FaceMove(R, 4) }
    }
}
