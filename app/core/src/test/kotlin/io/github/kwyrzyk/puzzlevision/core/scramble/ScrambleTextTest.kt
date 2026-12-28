package io.github.kwyrzyk.puzzlevision.core.scramble

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Notation with two moves, a and b. */
private object TwoMoveNotation : Notation<String> {
    override fun parseMove(token: String) = token.takeIf { it in setOf("a", "b") }

    override fun moveToken(move: String) = move
}

private fun parse(text: String) = ScrambleText.parse(text, TwoMoveNotation)

class ScrambleTextTest {
    @Test
    fun `moves are written separated by single spaces`() {
        assertEquals("a b a", ScrambleText.format(listOf("a", "b", "a"), TwoMoveNotation))
        assertEquals("", ScrambleText.format(emptyList(), TwoMoveNotation))
    }

    @Test
    fun `moves are parsed in order`() {
        assertEquals(ParseResult.Valid(listOf("a", "b", "a")), parse("a b a"))
    }

    @Test
    fun `empty text has no moves`() {
        assertEquals(ParseResult.Valid(emptyList<String>()), parse(""))
        assertEquals(ParseResult.Valid(emptyList<String>()), parse("   "))
    }

    @Test
    fun `any whitespace separates moves`() {
        assertEquals(ParseResult.Valid(listOf("a", "b", "b")), parse("  a\tb\n  b "))
    }

    @Test
    fun `the first invalid token is reported`() {
        assertEquals(ParseResult.Invalid(2, "x"), parse("a b x b y"))
    }

    @Test
    fun `moves without whitespace between them are one invalid token`() {
        assertEquals(ParseResult.Invalid(1, "ab"), parse("a ab b"))
    }

    @Test
    fun `invalid token repeated is reported at its first place`() {
        assertEquals(ParseResult.Invalid(1, "x"), parse("a x x"))
    }

    @Test
    fun `complete moves skip a move being typed wherever it is`() {
        assertEquals(listOf("a", "b", "a"), ScrambleText.completeMoves("a c b a", TwoMoveNotation))
        assertEquals(emptyList<String>(), ScrambleText.completeMoves("", TwoMoveNotation))
    }
}
