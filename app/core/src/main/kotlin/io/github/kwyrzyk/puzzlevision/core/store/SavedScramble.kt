package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import java.time.Instant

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
    /** Default: the date of creation. */
    val name: String
)

/** Where [ScrambleRepository.add] puts a scramble. */
sealed interface SaveTarget {
    data object NoSession : SaveTarget

    /** [name] null: the date is the name. */
    data class NewSession(val name: String?) : SaveTarget

    data class ExistingSession(val id: Long) : SaveTarget
}
