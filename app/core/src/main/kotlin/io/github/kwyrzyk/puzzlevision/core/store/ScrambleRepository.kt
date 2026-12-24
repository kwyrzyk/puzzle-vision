package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import kotlinx.coroutines.flow.Flow

interface ScrambleRepository {
    suspend fun add(puzzle: PuzzleId, text: String, target: SaveTarget): SavedScramble

    /** Ascending id, i.e. in the order of adding. */
    fun scrambles(puzzle: PuzzleId): Flow<List<SavedScramble>>

    fun sessions(puzzle: PuzzleId): Flow<List<Session>>

    /** New text of a scramble; its id, time and session stay. */
    suspend fun updateText(id: Long, text: String)

    suspend fun renameSession(id: Long, name: String)

    /** A session left without scrambles is deleted too. */
    suspend fun deleteScrambles(ids: Collection<Long>)

    /** With its scrambles. */
    suspend fun deleteSession(id: Long)

    /** Scrambles and sessions of [puzzle]. */
    suspend fun deleteAll(puzzle: PuzzleId)
}
