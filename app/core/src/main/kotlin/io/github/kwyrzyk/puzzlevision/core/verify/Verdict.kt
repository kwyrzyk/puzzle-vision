package io.github.kwyrzyk.puzzlevision.core.verify

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScanIssue

/** [Match], [Warning] and [Mismatch] carry the scanned state as it is shown. */
sealed interface Verdict<out S, out F> {
    data class Match<S>(val scanned: S) : Verdict<S, Nothing>

    /** Not exactly the expected state, but [issues] may be all that is wrong. */
    data class Warning<S>(val scanned: S, val issues: Set<ScanIssue>) : Verdict<S, Nothing>

    /** [issues] explain it, if known. */
    data class Mismatch<S, F : Enum<F>>(
        val scanned: S,
        val differences: List<Cell<F>>,
        val issues: Set<ScanIssue> = emptySet()
    ) : Verdict<S, F>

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
    val shown = puzzle.views(scanned)
        .map { PuzzleComparisonResult(it, it.differences(expected)) }
        .minBy { it.differences.size }
    val issues = puzzle.issues(scanned, expected)
    return when {
        // Before the defects: a scan error that still shows the right scramble explains them.
        issues.isNotEmpty() && issues.all { it.sameScramble } ->
            Verdict.Warning(shown.scanned, issues)

        scanned.defects().isNotEmpty() -> Verdict.Impossible

        else -> Verdict.Mismatch(shown.scanned, shown.differences, issues)
    }
}
