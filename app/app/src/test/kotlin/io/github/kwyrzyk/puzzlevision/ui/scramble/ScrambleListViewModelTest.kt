package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.lifecycle.SavedStateHandle
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.HistoryEntry
import io.github.kwyrzyk.puzzlevision.core.store.InMemoryScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget.ExistingSession
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget.NewSession
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget.NoSession
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

private val CUBE = PuzzleId("3x3")
private val CLOCK = PuzzleId("clock")
private val NOW = Instant.parse("2026-12-18T10:00:00Z")

private class SettableClock(var now: Instant) : Clock() {
    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId?): Clock = this

    override fun instant(): Instant = now
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScrambleListViewModelTest {
    private val clock = SettableClock(NOW)
    private val repository = InMemoryScrambleRepository(clock)

    @Before
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun list(savedState: SavedStateHandle = SavedStateHandle()) =
        ScrambleListViewModel(CUBE, repository, savedState, ZoneOffset.UTC)

    private suspend fun texts() = repository.scrambles(CUBE).first().map { it.text }

    @Test
    fun `scrambles of the puzzle grouped by day`() = runTest {
        val single = repository.add(CUBE, "R", NoSession)
        val inSession = repository.add(CUBE, "U", NewSession("Finał"))
        repository.add(CLOCK, "y2", NoSession)
        val day = list().state.value.days.single()
        assertEquals(LocalDate.of(2026, 12, 18), day.date)
        val session = repository.sessions(CUBE).first().single()
        val expected = listOf(
            HistoryEntry.InSession(session, listOf(inSession)),
            HistoryEntry.Single(single)
        )
        assertEquals(expected, day.entries)
    }

    @Test
    fun `sessions collapsed at start, toggled, kept in the saved state`() = runTest {
        val sessionId = repository.add(CUBE, "R", NewSession(null)).sessionId!!
        val savedState = SavedStateHandle()
        val list = list(savedState)
        assertEquals(emptySet<Long>(), list.state.value.expandedSessions)
        list.toggleSession(sessionId)
        assertEquals(setOf(sessionId), list(savedState).state.value.expandedSessions)
        list.toggleSession(sessionId)
        assertEquals(emptySet<Long>(), list.state.value.expandedSessions)
    }

    @Test
    fun `first day expanded at start, toggled, kept in the saved state`() = runTest {
        clock.now = Instant.parse("2026-12-17T10:00:00Z")
        repository.add(CUBE, "R", NoSession)
        clock.now = NOW
        repository.add(CUBE, "U", NoSession)
        val today = LocalDate.of(2026, 12, 18)
        val yesterday = LocalDate.of(2026, 12, 17)
        val savedState = SavedStateHandle()
        val list = list(savedState)
        assertEquals(setOf(today), list.state.value.expandedDays)
        list.toggleDay(today)
        assertEquals(emptySet<LocalDate>(), list(savedState).state.value.expandedDays)
        list.toggleDay(yesterday)
        assertEquals(setOf(yesterday), list(savedState).state.value.expandedDays)
    }

    @Test
    fun `opened session is expanded with its day`() = runTest {
        clock.now = Instant.parse("2026-12-17T10:00:00Z")
        val sessionId = repository.add(CUBE, "R", NewSession(null)).sessionId!!
        clock.now = NOW
        repository.add(CUBE, "U", NoSession)
        val state =
            ScrambleListViewModel(CUBE, repository, SavedStateHandle(), ZoneOffset.UTC, sessionId)
                .state.value
        assertEquals(setOf(LocalDate.of(2026, 12, 17)), state.expandedDays)
        assertEquals(setOf(sessionId), state.expandedSessions)
    }

    @Test
    fun `second confirmation is ignored`() = runTest {
        val scramble = repository.add(CUBE, "R", NoSession)
        repository.add(CUBE, "U", NoSession)
        val list = list()
        list.askDeleteScramble(scramble)
        list.confirmDelete()
        list.confirmDelete()
        assertEquals(listOf("U"), texts())
    }

    @Test
    fun `scramble is deleted only after the confirmation`() = runTest {
        val scramble = repository.add(CUBE, "R", NoSession)
        repository.add(CUBE, "U", NoSession)
        val list = list()
        list.askDeleteScramble(scramble)
        assertEquals(Deletion.Scramble(scramble), list.state.value.deleting)
        list.dismissDelete()
        assertEquals(listOf("R", "U"), texts())
        list.askDeleteScramble(scramble)
        list.confirmDelete()
        assertNull(list.state.value.deleting)
        assertEquals(listOf("U"), texts())
    }

    @Test
    fun `session is deleted with its scrambles`() = runTest {
        val sessionId = repository.add(CUBE, "R", NewSession(null)).sessionId!!
        repository.add(CUBE, "U", ExistingSession(sessionId))
        repository.add(CUBE, "F", NoSession)
        val list = list()
        val entry = list.state.value.days.single().entries
            .filterIsInstance<HistoryEntry.InSession>().single()
        list.askDeleteSession(entry)
        assertEquals(Deletion.SessionWith(entry.session, 2), list.state.value.deleting)
        list.confirmDelete()
        assertEquals(listOf("F"), texts())
        assertEquals(emptyList<Any>(), repository.sessions(CUBE).first())
    }

    @Test
    fun `day and all are deleted`() = runTest {
        repository.add(CUBE, "R", NewSession(null))
        repository.add(CUBE, "U", NoSession)
        repository.add(CLOCK, "y2", NoSession)
        val list = list()
        list.askDeleteDay(list.state.value.days.single())
        assertEquals(2, (list.state.value.deleting as Deletion.Day).scrambleIds.size)
        list.confirmDelete()
        assertEquals(emptyList<String>(), texts())

        repository.add(CUBE, "F", NoSession)
        list.askDeleteAll()
        assertEquals(Deletion.All(1), list.state.value.deleting)
        list.confirmDelete()
        assertEquals(emptyList<String>(), texts())
        assertEquals(1, repository.scrambles(CLOCK).first().size)
    }

    @Test
    fun `session is renamed`() = runTest {
        repository.add(CUBE, "R", NewSession(null))
        val list = list()
        val session = repository.sessions(CUBE).first().single()
        list.askRename(session)
        assertEquals(session, list.state.value.renaming)
        list.rename("Finał")
        assertNull(list.state.value.renaming)
        assertEquals(listOf("Finał"), repository.sessions(CUBE).first().map { it.name })
    }
}
