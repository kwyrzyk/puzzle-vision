package io.github.kwyrzyk.puzzlevision.core.verify

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState

/** [scanned] turned to match the expected state best, and the cells where it still differs. */
data class PuzzleComparisonResult<S, F : Enum<F>>(val scanned: S, val differences: List<Cell<F>>)

/**
 * Compares a scanned state with the expected one over all symmetries of the scanned state, as
 * the puzzle may be scanned in any orientation; on a tie the first symmetry wins.
 */
fun <S : PuzzleState<F, M, V>, F : Enum<F>, M, V> compare(
    puzzle: PuzzleDefinition<S, F, M, V>,
    scanned: S,
    expected: S
): PuzzleComparisonResult<S, F> = puzzle.symmetries(scanned)
    .map { PuzzleComparisonResult(it, it.differences(expected)) }
    .minBy { it.differences.size }
