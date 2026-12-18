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
    /** At start the first session on the list. */
    val expandedSessions: Set<Long>,
    /** What the open delete confirmation removes. */
    val deleting: Deletion?,
    /** Session of the open name dialog. */
    val renaming: Session?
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
    zone: ZoneId
) : ViewModel() {
    /** Null until the first toggle. */
    private val expanded = savedState.getStateFlow<LongArray?>(SAVED_EXPANDED, null)
    private val deleting = MutableStateFlow<Deletion?>(null)
    private val renaming = MutableStateFlow<Session?>(null)

    val state: StateFlow<ScrambleListState> =
        combine(
            repository.scrambles(puzzle),
            repository.sessions(puzzle),
            expanded,
            deleting,
            renaming
        ) { scrambles, sessions, expandedIds, deletion, renamed ->
            val days = scrambleHistory(scrambles, sessions, zone)
            val firstSession = days.firstNotNullOfOrNull { day ->
                day.entries.filterIsInstance<HistoryEntry.InSession>().firstOrNull()
            }
            ScrambleListState(
                days,
                expandedIds?.toSet() ?: setOfNotNull(firstSession?.session?.id),
                deletion,
                renamed
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ScrambleListState(emptyList(), emptySet(), null, null)
        )

    fun toggleSession(id: Long) {
        val ids = state.value.expandedSessions
        savedState[SAVED_EXPANDED] = (if (id in ids) ids - id else ids + id).toLongArray()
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

private const val SAVED_EXPANDED = "expanded"

private fun HistoryEntry.scrambles() = when (this) {
    is HistoryEntry.Single -> listOf(scramble)
    is HistoryEntry.InSession -> scrambles
}
