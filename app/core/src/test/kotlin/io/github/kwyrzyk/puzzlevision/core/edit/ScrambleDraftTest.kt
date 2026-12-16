package io.github.kwyrzyk.puzzlevision.core.edit

import io.github.kwyrzyk.puzzlevision.core.puzzle.Notation
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

/** Moves are a letter a-c and a digit 1-3, e.g. "a1"; a letter alone is a token in progress. */
private object TestNotation : Notation<String> {
    private val MOVE = Regex("[abc][123]")

    override fun parseMove(token: String) = token.takeIf { MOVE.matches(it) }

    override fun moveToken(move: String) = move
}

private fun draft(vararg moves: String) = ScrambleDraft.of(TestNotation, moves.toList())

class ScrambleDraftTest {
    @Test
    fun `new draft has the cursor at the end and no token`() {
        val draft = draft("a1", "b1")
        assertEquals(listOf("a1", "b1"), draft.tokensText)
        assertNull(draft.editingTokenIdx)
        assertNull(draft.selectedMoveIdx)
        assertEquals("b1", draft.currentTokenText)
    }

    @Test
    fun `new token is shown at the cursor and becomes a move when complete`() {
        val draft = draft("a1", "b1").toGap(1).newToken("c")
        assertEquals(listOf("a1", "c", "b1"), draft.tokensText)
        assertEquals(1, draft.editingTokenIdx)
        assertEquals(listOf("a1", "c2", "b1"), draft.write("c2").toGap(0).moves())
    }

    @Test
    fun `incomplete token is dropped when the cursor moves`() {
        val draft = draft("a1", "b1").toGap(1).newToken("c").toGap(3)
        assertEquals(listOf("a1", "b1"), draft.tokensText)
        assertEquals("b1", draft.currentTokenText)
    }

    @Test
    fun `commit keeps a complete token and the next one goes after it`() {
        val draft = draft("a1").newToken("b").write("b2").commit().newToken("c").write("c3")
        assertEquals(listOf("a1", "b2", "c3"), draft.moves())
    }

    @Test
    fun `commit drops an incomplete token`() {
        val draft = draft("a1").newToken("b").commit().newToken("c").write("c1")
        assertEquals(listOf("a1", "c1"), draft.moves())
    }

    @Test
    fun `selected move is overwritten, then new tokens go after it`() {
        val selected = draft("a1", "b1", "c1").select(1)
        assertEquals(1, selected.selectedMoveIdx)
        assertEquals("b1", selected.currentTokenText)
        val draft = selected.editToken("c").write("c3").commit().newToken("a").write("a2")
        assertEquals(listOf("a1", "c3", "a2", "c1"), draft.moves())
    }

    @Test
    fun `overwritten move comes back if its token is incomplete`() {
        val draft = draft("a1", "b1", "c1").select(1).editToken("c").toGap(0)
        assertEquals(listOf("a1", "b1", "c1"), draft.tokensText)
    }

    @Test
    fun `edit token without a selection changes the move before the cursor`() {
        val draft = draft("a1", "b1")
        assertEquals(listOf("a1", "b2"), draft.editToken("b2").moves())
        assertEquals(listOf("a2", "b1"), draft.toGap(1).editToken("a2").moves())
        assertThrows<IllegalArgumentException> { draft.toGap(0).editToken("c1") }
    }

    @Test
    fun `write goes on with the token`() {
        val draft = draft("a1").select(0).editToken("a3").write("b3")
        assertEquals(listOf("b3", "c1"), draft.commit().newToken("c").write("c1").moves())
        assertThrows<IllegalArgumentException> { draft("a1").write("a2") }
    }

    @Test
    fun `a token starts only with none being typed`() {
        val typing = draft("a1").newToken("b")
        assertThrows<IllegalArgumentException> { typing.newToken("c") }
        assertThrows<IllegalArgumentException> { typing.editToken("c2") }
    }

    @Test
    fun `commit leaves the cursor after the move`() {
        val draft = draft("a1", "b1").toGap(1).newToken("c").write("c2").commit()
        assertEquals(listOf("a1", "c2", "b1"), draft.tokensText)
        assertEquals("c2", draft.currentTokenText)
        assertNull(draft.editingTokenIdx)
    }

    @Test
    fun `delete removes the last character of the token, then moves before the cursor`() {
        var draft = draft("a1", "b1").newToken("c").write("c2")
        draft = draft.delete()
        assertEquals(listOf("a1", "b1", "c"), draft.tokensText)
        draft = draft.delete()
        assertEquals(listOf("a1", "b1"), draft.tokensText)
        draft = draft.delete()
        assertEquals(listOf("a1"), draft.tokensText)
        assertEquals(listOf<String>(), draft.delete().delete().tokensText)
    }

    @Test
    fun `delete on a selected move removes it and leaves the cursor in its gap`() {
        val draft = draft("a1", "b1", "c1").select(1).delete()
        assertEquals(listOf("a1", "c1"), draft.tokensText)
        assertNull(draft.selectedMoveIdx)
        assertEquals("a1", draft.currentTokenText)
        assertEquals(listOf("a1", "b2", "c1"), draft.newToken("b").write("b2").moves())
    }

    @Test
    fun `places after a dropped token move back by one`() {
        val draft = draft("a1", "b1", "c1").toGap(1).newToken("c")
        assertEquals(listOf("a1", "c", "b1", "c1"), draft.tokensText)
        val selected = draft.select(3)
        assertEquals(2, selected.selectedMoveIdx)
        assertEquals("c1", selected.currentTokenText)
        val appended = draft.toGap(4).newToken("a").write("a2")
        assertEquals(listOf("a1", "b1", "c1", "a2"), appended.moves())
    }

    @Test
    fun `selecting the token being typed keeps the draft`() {
        val draft = draft("a1", "b1").select(0).editToken("a2")
        assertEquals(draft, draft.select(0))
    }

    @Test
    fun `cursor outside the moves is rejected`() {
        assertThrows<IllegalArgumentException> { draft("a1").toGap(2) }
        assertThrows<IllegalArgumentException> { draft("a1").select(1) }
    }
}
