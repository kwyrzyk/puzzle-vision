package io.github.kwyrzyk.puzzlevision.puzzle

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState
import io.github.kwyrzyk.puzzlevision.core.scan.ScanPlan
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.verify.StateDecoder
import io.github.kwyrzyk.puzzlevision.ui.result.ResultUiState
import io.github.kwyrzyk.puzzlevision.ui.result.result

/** A decoded scan: its result against any scramble without decoding again (WF-26). */
fun interface CheckedScan {
    /** [scramble] null or not valid: the read state only. */
    fun against(scramble: String?): ResultUiState.Done
}

/** From the captures of a full scan to its result; hides the state type. */
fun interface ScanCheck<F : Enum<F>, R> {
    /** [captures]: readings of the views of [plan] in order; slow (C-720 for the 3x3). */
    fun decode(plan: ScanPlan<F>, captures: List<List<R>>): CheckedScan
}

class PuzzleCheck<S : PuzzleState<F, M, V>, F : Enum<F>, M, V, R>(
    private val puzzle: PuzzleDefinition<S, F, M, V>,
    private val decoder: StateDecoder<S, F, R>,
    private val view: StateView<S, F, V>
) : ScanCheck<F, R> {
    override fun decode(plan: ScanPlan<F>, captures: List<List<R>>): CheckedScan {
        // One pattern per view for grid puzzles.
        val readings = plan.views.zip(captures).flatMap { (spec, values) ->
            spec.patterns.first().cells.zip(values)
        }.toMap()
        val decoded = decoder.decode(readings)
        return CheckedScan { scramble ->
            val parsed = scramble?.let { ScrambleText.parse(it, puzzle.notation) }
            val expected = (parsed as? ParseResult.Valid)?.let { puzzle.fromScramble(it.moves) }
            view.result(puzzle, decoded, expected)
        }
    }
}
