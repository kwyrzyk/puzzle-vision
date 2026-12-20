package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.HistoryEntry.InSession
import io.github.kwyrzyk.puzzlevision.core.store.HistoryEntry.Single
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private val CUBE = PuzzleId("3x3")
private val FINAL = Session(1, CUBE, "Finał")

private fun scramble(id: Long, at: String, sessionId: Long? = null) =
    SavedScramble(id, CUBE, "R", Instant.parse(at), sessionId, null)

class ScrambleHistoryTest {
    @Test
    fun `days and their entries newest first, session on the day of its first scramble`() {
        val single1 = scramble(1, "2026-12-17T10:00:00Z")
        val final1 = scramble(2, "2026-12-17T11:00:00Z", FINAL.id)
        val final2 = scramble(3, "2026-12-18T09:00:00Z", FINAL.id)
        val single2 = scramble(4, "2026-12-18T10:00:00Z")
        val history = scrambleHistory(
            listOf(single1, final1, final2, single2),
            listOf(FINAL),
            ZoneOffset.UTC
        )
        val expected = listOf(
            HistoryDay(LocalDate.of(2026, 12, 18), listOf(Single(single2))),
            HistoryDay(
                LocalDate.of(2026, 12, 17),
                listOf(InSession(FINAL, listOf(final1, final2)), Single(single1))
            )
        )
        assertEquals(expected, history)
    }

    @Test
    fun `day is taken in the given zone`() {
        val lateEvening = scramble(1, "2026-12-17T23:30:00Z")
        val history = scrambleHistory(listOf(lateEvening), emptyList(), ZoneId.of("Europe/Warsaw"))
        assertEquals(LocalDate.of(2026, 12, 18), history.single().date)
    }

    @Test
    fun `scramble of an unknown session is shown on its own`() {
        val orphan = scramble(1, "2026-12-17T10:00:00Z", sessionId = 9)
        val history = scrambleHistory(listOf(orphan), emptyList(), ZoneOffset.UTC)
        assertEquals(listOf(Single(orphan)), history.single().entries)
    }

    @Test
    fun `no scrambles, no days`() {
        assertEquals(
            emptyList<HistoryDay>(),
            scrambleHistory(emptyList(), listOf(FINAL), ZoneOffset.UTC)
        )
    }
}
