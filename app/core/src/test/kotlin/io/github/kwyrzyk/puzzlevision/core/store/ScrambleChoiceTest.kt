package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val CUBE = PuzzleId("3x3")

private fun scramble(id: Long, sessionId: Long?) =
    SavedScramble(id, CUBE, "R", Instant.EPOCH, sessionId, null)

class ScrambleChoiceTest {
    private val sessions = listOf(1L, 2L, 3L).map { Session(it, CUBE, "S$it") }
    private val all = listOf(
        scramble(1, 1),
        scramble(2, null),
        scramble(3, 2),
        scramble(4, 1),
        scramble(5, null),
        scramble(6, 1),
        scramble(7, 3)
    )

    private fun choice(pickedId: Long?) =
        scrambleChoice(all, sessions, pickedId, maxSessions = 2, maxScrambles = 2)

    private fun ScrambleChoice.ids() = scrambles.map { it.id }

    @Test
    fun `offers the latest sessions and the first scrambles of the picked one`() {
        val choice = choice(6)
        assertEquals(6, choice.picked?.id)
        assertEquals("S1", choice.session?.name)
        assertEquals(listOf("S3", "S2"), choice.sessions.map { it.name })
        assertEquals(listOf(1L, 4L), choice.ids())
    }

    @Test
    fun `outside sessions offers the newest scrambles`() {
        assertNull(choice(2).session)
        assertEquals(listOf(5L, 2L), choice(2).ids())
    }

    @Test
    fun `tells whether any scramble is outside sessions`() {
        assertTrue(choice(6).anyOutside)
        val inSessions = all.filter { it.sessionId != null }
        assertFalse(scrambleChoice(inSessions, sessions, 6, 2, 2).anyOutside)
    }

    @Test
    fun `a deleted pick counts as none`() {
        assertNull(choice(99).picked)
        assertEquals(choice(null), choice(99))
    }

    @Test
    fun `first pick of a session is its first scramble, outside sessions the newest`() {
        assertEquals(1L, firstPick(all, 1)?.id)
        assertEquals(5L, firstPick(all, null)?.id)
        assertNull(firstPick(all.filter { it.sessionId != null }, null))
    }
}
