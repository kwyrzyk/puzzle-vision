package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.ParseResult
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScrambleText
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockMove.Flip
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockMove.PinTurn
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
    fun `turn without pins or over 6 hours is rejected`() {
        assertThrows<IllegalArgumentException> { PinTurn(emptySet(), 1) }
        assertThrows<IllegalArgumentException> { PinTurn(setOf(UR), 7) }
        assertThrows<IllegalArgumentException> { PinTurn(setOf(UR), -7) }
    }
}
