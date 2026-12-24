package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import java.time.Instant
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** A saved scramble; ids grow in the order of adding. */
data class SavedScramble(
    val id: Long,
    val puzzle: PuzzleId,
    val text: String,
    val addedAt: Instant,
    val sessionId: Long?,
    /** From 1 in the order of adding, without gaps after a deletion; null outside a session. */
    val numberInSession: Int?
)

data class Session(
    val id: Long,
    val puzzle: PuzzleId,
    /** Default: [defaultName] of the time of creation. */
    val name: String
) {
    companion object {
        /** E.g. 14:32 18-12-2026; the time tells apart sessions of one day. */
        fun defaultName(time: LocalDateTime): String =
            "${time.format(TIME_FORMAT)} ${time.format(DATE_FORMAT)}"
    }
}

/** Dates in the app, e.g. 18-12-2026; the same in every language. */
val DATE_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")

/** Times in the app, e.g. 14:32. */
val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

/** Where [ScrambleRepository.add] puts a scramble. */
sealed interface SaveTarget {
    data object NoSession : SaveTarget

    /** [name] null: [Session.defaultName] of now. */
    data class NewSession(val name: String?) : SaveTarget

    data class ExistingSession(val id: Long) : SaveTarget
}
