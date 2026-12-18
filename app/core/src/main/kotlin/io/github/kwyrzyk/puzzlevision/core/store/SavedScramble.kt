package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** A saved scramble; ids grow in the order of adding. */
data class SavedScramble(
    val id: Long,
    val puzzle: PuzzleId,
    val text: String,
    val addedAt: Instant,
    val sessionId: Long?
)

data class Session(
    val id: Long,
    val puzzle: PuzzleId,
    /** Default: [defaultName] of the date of creation. */
    val name: String
) {
    companion object {
        private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy")

        /** E.g. 18-12-2026, the same in every language. */
        fun defaultName(date: LocalDate): String = date.format(DATE_FORMAT)
    }
}

/** Where [ScrambleRepository.add] puts a scramble. */
sealed interface SaveTarget {
    data object NoSession : SaveTarget

    /** [name] null: [Session.defaultName] of today. */
    data class NewSession(val name: String?) : SaveTarget

    data class ExistingSession(val id: Long) : SaveTarget
}
