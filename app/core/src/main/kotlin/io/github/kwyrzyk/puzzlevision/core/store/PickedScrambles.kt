package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId

/** What is picked for the scan; kept across launches. */
interface PickedScrambles {
    /** Null before the first pick. */
    var puzzle: PuzzleId?

    /** [SavedScramble.id], for each puzzle its own. */
    fun picked(puzzle: PuzzleId): Long?

    /** Null: none picked. */
    fun pick(puzzle: PuzzleId, id: Long?)
}
