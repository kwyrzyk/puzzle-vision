package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

private val SOLVED = List(DIALS) { SOLVED_HOUR.value }

private fun moves(text: String) =
    (ScrambleText.parse(text, ClockNotation) as ParseResult.Valid).moves

/** Hours of all dials after [text], starting from [hours]. */
private fun after(text: String, hours: List<Int> = SOLVED): List<Int> {
    var values = hours.toIntArray()
    for (move in moves(text)) values = applyMove(values, move)
    return values.toList()
}

/** Hours written as in the TNoodle fixture, e.g. "3 12 9", with 12 as 0. */
private fun hours(text: String) = text.split(" ").map { it.toInt() % HOURS }

class MechanicsTest {
    @Test
    fun `pin turn moves its front block and its back corner the other way`() {
        val expected = SOLVED.toMutableList()
        for (id in listOf(1, 2, 4, 5)) expected[id] = 3
        expected[9] = 9
        assertEquals(expected, after("UR3+"))
    }

    @Test
    fun `flip swaps the faces`() {
        val turned = after("UR3+")
        assertEquals(turned.drop(DIALS_PER_FACE) + turned.take(DIALS_PER_FACE), after("y2", turned))
    }

    @ParameterizedTest
    @ValueSource(strings = ["y2 y2", "ALL0+", "UR3+ UR3-", "U5+ U5-", "ALL6+ ALL6+", "DL4- DL4+"])
    fun `sequences that change nothing`(sequence: String) {
        assertEquals(SOLVED, after(sequence))
    }

    @Test
    fun `pin turns commute`() {
        assertEquals(after("UR3+ DL2- ALL1+"), after("ALL1+ DL2- UR3+"))
    }

    @Test
    fun `pin turn does not commute with a flip`() {
        assertNotEquals(after("UR1+ y2"), after("y2 UR1+"))
    }

    // Front and back as drawn by TNoodle, each face from its own side with 12 at the top.
    @ParameterizedTest
    @CsvFileSource(resources = ["/tnoodle_clock.csv"], numLinesToSkip = 1)
    fun `scrambles match TNoodle`(scramble: String, front: String, back: String) {
        assertEquals(hours(front) + hours(back), after(scramble))
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/tnoodle_clock.csv"], numLinesToSkip = 1)
    fun `scrambled states have no defects`(scramble: String) {
        assertEquals(emptyList<ClockDefect>(), defects(after(scramble).toIntArray()))
    }

    @ParameterizedTest
    @CsvSource(
        "0, 1, CORNERS",
        "11, 1, CORNERS",
        // the same wheel on both faces
        "0 11, 3 9, ''",
        "0 2, 1 1, CORNERS",
        // edges and centers are free
        "1, 5, ''",
        "4, 7, ''",
        "13, 3, ''"
    )
    fun `defects of edited states`(ids: String, hours: String, expected: String) {
        val values = SOLVED.toIntArray()
        for ((id, hour) in ids.split(" ").zip(hours.split(" "))) values[id.toInt()] = hour.toInt()
        val expectedDefects =
            expected.split(" ").filter(String::isNotEmpty).map(ClockDefect::valueOf)
        assertEquals(expectedDefects, defects(values))
    }

    @ParameterizedTest
    @CsvSource("UL, 0 1 3 4, 11", "D, 3 4 5 6 7 8, 15 17", "ALL, 0 1 2 3 4 5 6 7 8, 9 11 15 17")
    fun `pins out choose the dials`(pins: String, front: String, back: String) {
        val changed = after("${pins}1+").withIndex().filter { it.value != 0 }.map { it.index }
        assertEquals((front.split(" ") + back.split(" ")).map(String::toInt), changed)
    }
}
