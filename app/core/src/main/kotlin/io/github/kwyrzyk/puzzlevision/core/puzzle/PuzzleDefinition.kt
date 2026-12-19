package io.github.kwyrzyk.puzzlevision.core.puzzle

import io.github.kwyrzyk.puzzlevision.core.scramble.Notation

/** Identifier of a puzzle type, as `type` in the dataset metadata: "3x3", "clock". */
@JvmInline
value class PuzzleId(val value: String)

/**
 * Description of one puzzle type, with no state of its own: one object per puzzle.
 *
 * [S] is its state class, [F] its face enum, [M] one move of its notation and [V] the value of a
 * cell.
 */
interface PuzzleDefinition<S : PuzzleState<F, M, V>, F : Enum<F>, M, V> {
    val id: PuzzleId
    val notation: Notation<M>

    fun solved(): S

    fun fromScramble(moves: List<M>): S = solved().also { it.apply(moves) }

    /**
     * The same physical state as [state], as read with the puzzle held in each orientation the
     * puzzle allows; [state] itself first.
     */
    fun symmetries(state: S): List<S>

    /**
     * [state] with its values renamed as the puzzle would read in the standard scheme, so that
     * another scheme or the puzzle scrambled held otherwise compares equal; [state] itself for
     * puzzles without a scheme.
     */
    fun withoutScheme(state: S): S = state
}
