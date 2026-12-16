package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockMove.Flip
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockMove.PinTurn
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockPin.DL
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockPin.DR
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockPin.UR
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class ClockNotationTest {
    @ParameterizedTest
    @CsvSource(
        "UL1+, UL",
        "UR1+, UR",
        "DL1+, DL",
        "DR1+, DR",
        "U1+, UL UR",
        "R1+, UR DR",
        "D1+, DL DR",
        "L1+, UL DL",
        "ALL1+, UL UR DL DR"
    )
    fun `letters give the pins`(token: String, pins: String) {
        val expected = pins.split(" ").map(ClockPin::valueOf).toSet()
        assertEquals(PinTurn(expected, 1), ClockNotation.parseMove(token))
    }

    @ParameterizedTest
    @CsvSource("UR0+, 0", "UR3+, 3", "UR6+, 6", "UR1-, -1", "UR5-, -5")
    fun `sign gives the direction`(token: String, hours: Int) {
        assertEquals(PinTurn(setOf(UR), hours), ClockNotation.parseMove(token))
    }

    @Test
    fun `y2 is a flip`() {
        assertEquals(Flip, ClockNotation.parseMove("y2"))
    }

    @ParameterizedTest
    @ValueSource(
        strings = ["UR7+", "UR3", "ur3+", "ALL", "y", "y2'", "UR-3", "UR0-", "UR6-", "UR3+ ", ""]
    )
    fun `invalid token is not a move`(token: String) {
        assertNull(ClockNotation.parseMove(token))
    }

    @Test
    fun `scramble text is parsed in order`() {
        val expected = listOf(PinTurn(setOf(UR), 3), Flip, PinTurn(setOf(DR), -2))
        assertEquals(ParseResult.Valid(expected), ScrambleText.parse("UR3+ y2 DR2-", ClockNotation))
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/tnoodle_clock.csv"], numLinesToSkip = 1)
    fun `scrambles drawn by TNoodle are valid`(scramble: String) {
        assertInstanceOf(ParseResult.Valid::class.java, ScrambleText.parse(scramble, ClockNotation))
    }

    @Test
    fun `every token is written as it is read`() {
        val letters = listOf("UR", "DR", "DL", "UL", "U", "R", "D", "L", "ALL")
        val turns = (0..6).map { "$it+" } + (1..5).map { "$it-" }
        val tokens = letters.flatMap { pins -> turns.map { pins + it } } + "y2"
        for (token in tokens) {
            assertEquals(token, ClockNotation.moveToken(ClockNotation.parseMove(token)!!))
        }
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/tnoodle_clock.csv"], numLinesToSkip = 1)
    fun `scrambles drawn by TNoodle are written back unchanged`(scramble: String) {
        val moves = (ScrambleText.parse(scramble, ClockNotation) as ParseResult.Valid).moves
        assertEquals(scramble, ScrambleText.format(moves, ClockNotation))
    }

    @Test
    fun `turns of 0 and 6 hours are written with plus`() {
        assertEquals("UR6+", ClockNotation.moveToken(PinTurn(setOf(UR), -6)))
        assertEquals("UR0+", ClockNotation.moveToken(PinTurn(setOf(UR), 0)))
    }

    @Test
    fun `pins without letters cannot be written`() {
        val diagonal = PinTurn(setOf(UR, DL), 1)
        assertThrows<IllegalArgumentException> { ClockNotation.moveToken(diagonal) }
    }

    @Test
    fun `turn without pins or over 6 hours is rejected`() {
        assertThrows<IllegalArgumentException> { PinTurn(emptySet(), 1) }
        assertThrows<IllegalArgumentException> { PinTurn(setOf(UR), 7) }
        assertThrows<IllegalArgumentException> { PinTurn(setOf(UR), -7) }
    }
}
