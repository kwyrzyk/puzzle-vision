package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.scramble.DraftWarnings
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleDraft
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.scramble.warnings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource
import org.junit.jupiter.params.provider.CsvSource

private typealias Draft = ScrambleDraft<ClockMove>

private val RULES = ClockEditRules()

/** Keys that start a move. */
private val MOVE_KEYS = setOf("UR", "DR", "DL", "UL", "U", "R", "D", "L", "ALL", "y2")

private fun moves(text: String) =
    (ScrambleText.parse(text, ClockNotation) as ParseResult.Valid).moves

private fun draft(text: String = "") = ScrambleDraft.of(ClockNotation, moves(text))

/** [draft] after typing [keys], e.g. "U 4 + y2". */
private fun Draft.type(keys: String) =
    keys.split(" ").fold(this) { draft, key -> RULES.typeKey(key, draft) }

private fun Draft.text() = tokensText.joinToString(" ")

/** Pins, digit and sign of a pin turn token. */
private val KEYS_OF_TOKEN = Regex("([A-Z]+)([0-6])([+-])")

/** Keys enabled after typing [keys] into an empty draft. */
private fun enabledAfter(keys: String) = draft().type(keys).let { draft ->
    RULES.keys.filter { RULES.enabled(it, draft) }.toSet()
}

class ClockEditRulesTest {
    @Test
    fun `a move is typed as pins, a digit and a sign`() {
        assertEquals("UR3- y2 ALL6+", draft().type("UR 3 - y2 ALL 6 +").text())
    }

    @Test
    fun `pins alone are not a move yet`() {
        val typed = draft().type("U")
        assertEquals("U", typed.text())
        assertEquals(emptyList<ClockMove>(), typed.moves())
        assertEquals("UR1+", draft("UR1+").type("U 4").toGap(0).text())
    }

    // MOVES: the pin keys and y2.
    @ParameterizedTest
    @CsvSource(
        "U, 0 1 2 3 4 5 6",
        "U 0, +",
        "U 4, + -",
        "U 4 -, MOVES",
        "U 4 +, MOVES",
        "y2, MOVES"
    )
    fun `only the next part of a move is enabled`(keys: String, enabled: String) {
        val expected = enabled.split(" ").flatMap { if (it == "MOVES") MOVE_KEYS else setOf(it) }
        assertEquals(expected.toSet(), enabledAfter(keys))
    }

    @Test
    fun `empty draft and a selected move enable only the move keys`() {
        for (draft in listOf(draft(), draft("UR1+ y2"), draft("UR1+ y2").select(0))) {
            assertEquals(MOVE_KEYS, RULES.keys.filter { RULES.enabled(it, draft) }.toSet())
        }
    }

    @Test
    fun `pin key overwrites a selected move, then typing inserts after it`() {
        val overwritten = draft("UR1+ DR2- y2").select(1).type("L 3 +")
        assertEquals("UR1+ L3+ y2", overwritten.text())
        assertEquals("UR1+ L3+ ALL y2", overwritten.type("ALL").text())
    }

    @ParameterizedTest
    @CsvSource(
        "UR 4 +, UR4",
        "UR 4, UR",
        "UR, ''",
        "ALL, ''",
        "U, ''",
        "y2, ''",
        "U 1 + UR, U1+"
    )
    fun `delete takes back one key`(keys: String, left: String) {
        assertEquals(left, RULES.delete(draft().type(keys)).text())
    }

    @Test
    fun `delete with no token removes the move before the cursor`() {
        assertEquals("UR1+", RULES.delete(draft("UR1+ DR2-")).text())
        assertEquals("", RULES.delete(draft()).text())
    }

    @Test
    fun `next variant swaps the sign, but not of 0, 6 and y2`() {
        val draft = draft("UR3+ D0+ L6+ y2")
        val variants = (0..3).map { RULES.nextVariant(draft.select(it)).moves() }
        assertEquals(moves("UR3- D0+ L6+ y2"), variants[0])
        assertTrue(variants.drop(1).all { it == draft.moves() })
    }

    @Test
    fun `neighbours with the same pins and two flips are a warning`() {
        assertEquals(listOf(0), warnings(draft("UR4+ UR3+ y2"), RULES).mergeable)
        assertEquals(listOf(1), warnings(draft("U1+ y2 y2"), RULES).mergeable)
        assertEquals(emptyList<Int>(), warnings(draft("U1+ UR1+ y2 U1+"), RULES).mergeable)
    }

    @Test
    fun `length range comes from the constructor`() {
        val short = draft("UR1+ y2")
        assertTrue(warnings(short, RULES).lengthOutOfRange)
        assertFalse(warnings(short, ClockEditRules(1..15)).lengthOutOfRange)
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/tnoodle_clock.csv"], numLinesToSkip = 1)
    fun `scrambles drawn by TNoodle are typed by keys and have no warnings`(scramble: String) {
        val keys = scramble.split(" ").joinToString(" ") { token ->
            KEYS_OF_TOKEN.matchEntire(token)?.groupValues?.drop(1)?.joinToString(" ") ?: token
        }
        val typed = draft().type(keys)
        assertEquals(moves(scramble), typed.moves())
        assertEquals(DraftWarnings(emptyList(), false), warnings(typed, RULES))
    }
}
