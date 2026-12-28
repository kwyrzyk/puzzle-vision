package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId

/** Numbers of moves of a scramble of each puzzle, as set by the user. */
interface ScrambleLengths {
    /** Null: the puzzle's default. */
    operator fun get(puzzle: PuzzleId): IntRange?

    /** Null: back to the default. */
    operator fun set(puzzle: PuzzleId, lengths: IntRange?)
}
