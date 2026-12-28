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
     * [state] as read with the puzzle held in each orientation that does not matter, so that any
     * of them may match; [state] itself first.
     */
    fun symmetries(state: S): List<S>

    /** What a scan that does not match may be shown as, the closest to the expected state. */
    fun views(state: S): List<S> = symmetries(state)

    /** Whether [state] can be reached, held as scanned: one of its [views] has no defects. */
    fun reachable(state: S): Boolean = views(state).any { it.defects().isEmpty() }

    /** Why [scanned], not one of the [symmetries] of [expected], is like it; empty if it is not. */
    fun issues(scanned: S, expected: S): Set<ScanIssue> = emptySet()
}
