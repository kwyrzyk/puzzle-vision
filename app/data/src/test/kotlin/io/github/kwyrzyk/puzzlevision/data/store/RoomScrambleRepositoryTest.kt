package io.github.kwyrzyk.puzzlevision.data.store

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget.ExistingSession
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget.NewSession
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget.NoSession
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private val CUBE = PuzzleId("3x3")
private val CLOCK = PuzzleId("clock")
private val NOW = Instant.parse("2026-12-17T10:00:00Z")

@RunWith(RobolectricTestRunner::class)
class RoomScrambleRepositoryTest {
    private val db = Room.inMemoryDatabaseBuilder(
        ApplicationProvider.getApplicationContext(),
        ScrambleDatabase::class.java
    ).allowMainThreadQueries().build()
    private val repository = RoomScrambleRepository(db.dao(), Clock.fixed(NOW, ZoneOffset.UTC))

    @After
    fun close() = db.close()

    private suspend fun texts() = repository.scrambles(CUBE).first().map { it.text }

    private suspend fun sessionNames() = repository.sessions(CUBE).first().map { it.name }

    @Test
    fun `scrambles come in the order of adding, with growing ids`() = runTest {
        val addedScrambles = listOf("R U", "F2", "L'").map { repository.add(CUBE, it, NoSession) }
        assertEquals(addedScrambles, repository.scrambles(CUBE).first())
        assertEquals(addedScrambles.map { it.id }.sorted(), addedScrambles.map { it.id })
        assertEquals(NOW, addedScrambles[0].addedAt)
        assertEquals(null, addedScrambles[0].sessionId)
    }

    @Test
    fun `new session is named by the date unless named`() = runTest {
        val first = repository.add(CUBE, "R", NewSession(null))
        repository.add(CUBE, "U", NewSession("Finał"))
        val sessions = repository.sessions(CUBE).first()
        assertEquals(listOf("10:00 17-12-2026", "Finał"), sessions.map { it.name })
        assertEquals(sessions[0].id, first.sessionId)
    }

    @Test
    fun `scramble joins an existing session`() = runTest {
        val sessionId = repository.add(CUBE, "R", NewSession(null)).sessionId!!
        val addedScramble = repository.add(CUBE, "U", ExistingSession(sessionId))
        assertEquals(sessionId, addedScramble.sessionId)
        assertEquals(1, repository.sessions(CUBE).first().size)
    }

    @Test
    fun `puzzles are kept apart`() = runTest {
        repository.add(CUBE, "R", NewSession(null))
        repository.add(CLOCK, "y2", NewSession(null))
        assertEquals(listOf("R"), texts())
        assertEquals(listOf("y2"), repository.scrambles(CLOCK).first().map { it.text })
        assertEquals(1, repository.sessions(CLOCK).first().size)
    }

    @Test
    fun `update text keeps id, time and session`() = runTest {
        val added = repository.add(CUBE, "R", NewSession(null))
        repository.updateText(added.id, "R U")
        assertEquals(listOf(added.copy(text = "R U")), repository.scrambles(CUBE).first())
    }

    @Test
    fun `numbers run from 1 in each session, without gaps after a deletion`() = runTest {
        suspend fun numbers() = repository.scrambles(CUBE).first().map { it.numberInSession }
        val a = repository.add(CUBE, "R", NewSession("A"))
        val b = repository.add(CUBE, "U", NewSession("B"))
        repository.add(CUBE, "F", NoSession)
        val a2 = repository.add(CUBE, "L", ExistingSession(a.sessionId!!))
        repository.add(CUBE, "D", ExistingSession(a.sessionId!!))
        assertEquals(listOf(1, 1, 2), listOf(a, b, a2).map { it.numberInSession })
        assertEquals(listOf(1, 1, null, 2, 3), numbers())
        repository.deleteScrambles(listOf(a2.id))
        assertEquals(listOf(1, 1, null, 2), numbers())
    }

    @Test
    fun `rename session`() = runTest {
        val sessionId = repository.add(CUBE, "R", NewSession(null)).sessionId!!
        repository.renameSession(sessionId, "Eliminacje")
        assertEquals(listOf("Eliminacje"), sessionNames())
    }

    @Test
    fun `session left without scrambles is deleted, others stay`() = runTest {
        val a = repository.add(CUBE, "R", NewSession("A"))
        val b = repository.add(CUBE, "U", NewSession("B"))
        repository.add(CUBE, "F", ExistingSession(b.sessionId!!))
        repository.add(CUBE, "L", NoSession)
        repository.deleteScrambles(listOf(a.id, b.id))
        assertEquals(listOf("F", "L"), texts())
        assertEquals(listOf("B"), sessionNames())
    }

    @Test
    fun `deleting a session deletes its scrambles only`() = runTest {
        val sessionId = repository.add(CUBE, "R", NewSession(null)).sessionId!!
        repository.add(CUBE, "U", ExistingSession(sessionId))
        repository.add(CUBE, "F", NoSession)
        repository.deleteSession(sessionId)
        assertEquals(listOf("F"), texts())
        assertEquals(emptyList<String>(), sessionNames())
    }

    @Test
    fun `delete all of one puzzle`() = runTest {
        repository.add(CUBE, "R", NewSession(null))
        repository.add(CUBE, "U", NoSession)
        repository.add(CLOCK, "y2", NewSession(null))
        repository.deleteAll(CUBE)
        assertEquals(emptyList<String>(), texts())
        assertEquals(emptyList<String>(), sessionNames())
        assertEquals(1, repository.scrambles(CLOCK).first().size)
        assertEquals(1, repository.sessions(CLOCK).first().size)
    }
}
