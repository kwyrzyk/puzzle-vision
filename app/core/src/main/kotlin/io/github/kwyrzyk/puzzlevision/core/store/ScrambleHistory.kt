package io.github.kwyrzyk.puzzlevision.core.store

import java.time.LocalDate
import java.time.ZoneId

/** Entries of a day, newest first. */
data class HistoryDay(val date: LocalDate, val entries: List<HistoryEntry>)

sealed interface HistoryEntry {
    data class Single(val scramble: SavedScramble) : HistoryEntry

    /** [scrambles] in the order of adding. */
    data class InSession(val session: Session, val scrambles: List<SavedScramble>) : HistoryEntry
}

/**
 * Days of [scrambles], newest first; a session belongs to the day of its first scramble.
 * A scramble whose session is not in [sessions] (yet) is shown on its own.
 */
fun scrambleHistory(
    scrambles: List<SavedScramble>,
    sessions: List<Session>,
    zone: ZoneId
): List<HistoryDay> {
    val sessionsById = sessions.associateBy { it.id }
    val (inSession, single) = scrambles
        .sortedBy { it.id }
        .partition { scramble -> scramble.sessionId?.let(sessionsById::containsKey) == true }
    val sessionEntries = inSession
        .groupBy { it.sessionId!! }
        .map { (id, sessionScrambles) ->
            HistoryEntry.InSession(sessionsById.getValue(id), sessionScrambles)
        }
    return (single.map(HistoryEntry::Single) + sessionEntries)
        .sortedByDescending { it.firstScramble.id }
        .groupBy { it.firstScramble.addedAt.atZone(zone).toLocalDate() }
        .map { (date, entries) -> HistoryDay(date, entries) }
}

private val HistoryEntry.firstScramble
    get() = when (this) {
        is HistoryEntry.Single -> scramble
        is HistoryEntry.InSession -> scrambles.first()
    }
