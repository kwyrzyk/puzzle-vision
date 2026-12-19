package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId

/** The scramble picked for the scan of each puzzle, by [SavedScramble.id]; kept across launches. */
interface PickedScrambles {
    fun picked(puzzle: PuzzleId): Long?

    /** Null: none picked. */
    fun pick(puzzle: PuzzleId, id: Long?)
}
