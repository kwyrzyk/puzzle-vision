package io.github.kwyrzyk.puzzlevision.core.scramble

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Moves with the same letter merge; scrambles have 2 or 3 moves. Keys are not used here. */
private object TestRules : MoveEditRules<String> {
    override val keys = emptyList<String>()
    override val defaultLengths = 2..3

    override fun enabled(key: String, draft: ScrambleDraft<String>) = error("unused")

    override fun typeKey(key: String, draft: ScrambleDraft<String>) = error("unused")

    override fun nextVariant(draft: ScrambleDraft<String>) = error("unused")

    override fun mergeable(first: String, second: String) = first[0] == second[0]
}

private fun draft(vararg moves: String) = ScrambleDraft.of(TestNotation, moves.toList())

private fun warnings(draft: ScrambleDraft<String>) = warnings(draft, TestRules)

class WarningsTest {
    @Test
    fun `lengths set by the user replace the puzzle's ones`() {
        assertTrue(warnings(draft("a1", "b1"), TestRules, 4..4).lengthOutOfRange)
        assertFalse(warnings(draft("a1", "b1", "c1", "a1"), TestRules, 4..4).lengthOutOfRange)
    }

    @Test
    fun `mergeable neighbours are marked at the first of them`() {
        assertEquals(listOf(1), warnings(draft("a1", "b1", "b2", "c1")).mergeable)
        assertEquals(listOf(0, 1), warnings(draft("a1", "a2", "a3")).mergeable)
        assertEquals(emptyList<Int>(), warnings(draft("a1", "b1", "a1")).mergeable)
    }

    @Test
    fun `a token is checked once it is a move`() {
        val typing = draft("a1", "b1").toGap(1).newToken("a")
        assertEquals(emptyList<Int>(), warnings(typing).mergeable)
        assertEquals(listOf(0), warnings(typing.write("a2")).mergeable)
    }

    @Test
    fun `length out of the range is a warning`() {
        assertTrue(warnings(draft("a1")).lengthOutOfRange)
        assertFalse(warnings(draft("a1", "b1")).lengthOutOfRange)
        assertTrue(warnings(draft("a1", "b1", "c1", "a1")).lengthOutOfRange)
        assertTrue(warnings(draft("a1").newToken("b")).lengthOutOfRange)
    }
}
