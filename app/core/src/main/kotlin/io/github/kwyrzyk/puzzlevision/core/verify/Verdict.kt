package io.github.kwyrzyk.puzzlevision.core.verify

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState

/** [Match], [Warning] and [Mismatch] carry the scanned state turned to the expected one. */
sealed interface Verdict<out S, out F> {
    data class Match<S>(val scanned: S) : Verdict<S, Nothing>

    /** A match only with another color scheme or the puzzle scrambled held otherwise. */
    data class Warning<S>(val scanned: S) : Verdict<S, Nothing>

    data class Mismatch<S, F : Enum<F>>(val scanned: S, val differences: List<Cell<F>>) :
        Verdict<S, F>

    data object Impossible : Verdict<Nothing, Nothing>
}

/** The verdict on [decoded] against the state [expected] after the scramble. */
fun <S : PuzzleState<F, M, V>, F : Enum<F>, M, V> verdict(
    puzzle: PuzzleDefinition<S, F, M, V>,
    decoded: Decoded<S>,
    expected: S
): Verdict<S, F> {
    val scanned = when (decoded) {
        is Decoded.Impossible -> return Verdict.Impossible
        is Decoded.Read -> decoded.state
    }
    val exact = compare(puzzle, scanned, expected)
    if (exact.differences.isEmpty()) return Verdict.Match(exact.scanned)
    val loose = puzzle.symmetries(scanned)
        .map { puzzle.withoutScheme(it) }
        .map { PuzzleComparisonResult(it, it.differences(expected)) }
        .minBy { it.differences.size }
    return if (loose.differences.isEmpty()) {
        Verdict.Warning(loose.scanned)
    } else {
        Verdict.Mismatch(loose.scanned, loose.differences)
    }
}
