package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.HistoryDay
import io.github.kwyrzyk.puzzlevision.core.store.HistoryEntry
import io.github.kwyrzyk.puzzlevision.core.store.SavedScramble
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.Session
import io.github.kwyrzyk.puzzlevision.core.store.scrambleHistory
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScrambleListState(
    val days: List<HistoryDay>,
    /** At start the first day, or the day of the opened session. */
    val expandedDays: Set<LocalDate>,
    /** At start the opened session, if any. */
    val expandedSessions: Set<Long>,
    /** What the open delete confirmation removes. */
    val deleting: Deletion?,
    /** Session of the open name dialog. */
    val renaming: Session?,
    /** False until the stored scrambles are read; the screen waits for it. */
    val loaded: Boolean = true
)

/** Ids are taken when asked, so the confirmed scrambles are the deleted ones. */
sealed interface Deletion {
    data class Scramble(val scramble: SavedScramble) : Deletion

    data class SessionWith(val session: Session, val scrambleCount: Int) : Deletion

    data class Day(val date: LocalDate, val scrambleIds: List<Long>) : Deletion

    data class All(val scrambleCount: Int) : Deletion
}

class ScrambleListViewModel(
    private val puzzle: PuzzleId,
    private val repository: ScrambleRepository,
    private val savedState: SavedStateHandle,
    zone: ZoneId,
    private val openedSession: Long? = null
) : ViewModel() {
    /** Epoch days; null until the first toggle. */
    private val expandedDays = savedState.getStateFlow<LongArray?>(SAVED_DAYS, null)
    private val expandedSessions = savedState.getStateFlow(
        SAVED_SESSIONS,
        listOfNotNull(openedSession).toLongArray()
    )
    private val deleting = MutableStateFlow<Deletion?>(null)
    private val renaming = MutableStateFlow<Session?>(null)

    private val days = combine(repository.scrambles(puzzle), repository.sessions(puzzle)) {
            scrambles,
            sessions
        ->
        scrambleHistory(scrambles, sessions, zone)
    }

    val state: StateFlow<ScrambleListState> =
        combine(
            days,
            expandedDays,
            expandedSessions,
            deleting,
            renaming
        ) { days, dayIds, sessionIds, deletion, renamed ->
            ScrambleListState(
                days,
                dayIds?.map(LocalDate::ofEpochDay)?.toSet()
                    ?: setOfNotNull(startDay(days)?.date),
                sessionIds.toSet(),
                deletion,
                renamed
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ScrambleListState(emptyList(), emptySet(), emptySet(), null, null, loaded = false)
        )

    private fun startDay(days: List<HistoryDay>) = days.find { day ->
        day.entries.any { it is HistoryEntry.InSession && it.session.id == openedSession }
    } ?: days.firstOrNull()

    fun toggleDay(date: LocalDate) {
        val dates = state.value.expandedDays
        val toggled = if (date in dates) dates - date else dates + date
        savedState[SAVED_DAYS] = toggled.map { it.toEpochDay() }.toLongArray()
    }

    fun toggleSession(id: Long) {
        val ids = expandedSessions.value.toSet()
        savedState[SAVED_SESSIONS] = (if (id in ids) ids - id else ids + id).toLongArray()
    }

    fun askDeleteScramble(scramble: SavedScramble) {
        deleting.value = Deletion.Scramble(scramble)
    }

    fun askDeleteSession(entry: HistoryEntry.InSession) {
        deleting.value = Deletion.SessionWith(entry.session, entry.scrambles.size)
    }

    fun askDeleteDay(day: HistoryDay) {
        deleting.value =
            Deletion.Day(day.date, day.entries.flatMap { it.scrambles() }.map { it.id })
    }

    fun askDeleteAll() {
        val count = state.value.days.sumOf { day -> day.entries.sumOf { it.scrambles().size } }
        deleting.value = Deletion.All(count)
    }

    fun confirmDelete() {
        val deletion = deleting.value ?: return // a double tap
        deleting.value = null
        viewModelScope.launch {
            when (deletion) {
                is Deletion.Scramble -> repository.deleteScrambles(listOf(deletion.scramble.id))
                is Deletion.SessionWith -> repository.deleteSession(deletion.session.id)
                is Deletion.Day -> repository.deleteScrambles(deletion.scrambleIds)
                is Deletion.All -> repository.deleteAll(puzzle)
            }
        }
    }

    fun dismissDelete() {
        deleting.value = null
    }

    fun askRename(session: Session) {
        renaming.value = session
    }

    fun rename(name: String) {
        val session = renaming.value ?: return // a double tap
        renaming.value = null
        viewModelScope.launch { repository.renameSession(session.id, name) }
    }

    fun dismissRename() {
        renaming.value = null
    }
}

private const val SAVED_DAYS = "expanded days"
private const val SAVED_SESSIONS = "expanded sessions"

private fun HistoryEntry.scrambles() = when (this) {
    is HistoryEntry.Single -> listOf(scramble)
    is HistoryEntry.InSession -> scrambles
}
