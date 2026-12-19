package io.github.kwyrzyk.puzzlevision.ui.result

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import io.github.kwyrzyk.puzzlevision.core.verify.Verdict
import io.github.kwyrzyk.puzzlevision.core.verify.verdict
import io.github.kwyrzyk.puzzlevision.puzzle.StateView
import io.github.kwyrzyk.puzzlevision.puzzle.ValueLook
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetFace
import io.github.kwyrzyk.puzzlevision.ui.components.verdict.VerdictKind

sealed interface ResultUiState {
    data object Checking : ResultUiState

    /** [verdict] is null for a scan without a scramble; [faces] empty if nothing was read. */
    data class Done(
        val verdict: VerdictKind?,
        val faces: List<NetFace>,
        val differences: List<DifferenceRow> = emptyList()
    ) : ResultUiState
}

data class DifferenceRow(
    val number: Int,
    val cell: String,
    val read: ValueLook,
    val expected: ValueLook
)

/** E6 for [decoded], against [expected] if a scramble was picked. */
fun <S : PuzzleState<F, M, V>, F : Enum<F>, M, V> StateView<S, F, V>.result(
    puzzle: PuzzleDefinition<S, F, M, V>,
    decoded: Decoded<S>,
    expected: S?
): ResultUiState.Done {
    if (expected == null) {
        return when (decoded) {
            is Decoded.Read -> ResultUiState.Done(null, net(decoded.state))
            Decoded.Impossible -> ResultUiState.Done(VerdictKind.Impossible, emptyList())
        }
    }
    return when (val verdict = verdict(puzzle, decoded, expected)) {
        is Verdict.Match -> ResultUiState.Done(VerdictKind.Match, net(verdict.scanned))

        is Verdict.Warning -> ResultUiState.Done(VerdictKind.Warning, net(verdict.scanned))

        is Verdict.Mismatch -> {
            val marks = verdict.differences.withIndex().associate { (idx, cell) -> cell to idx + 1 }
            val rows = verdict.differences.mapIndexed { idx, cell ->
                DifferenceRow(
                    idx + 1,
                    cellName(cell),
                    look(verdict.scanned[cell]),
                    look(expected[cell])
                )
            }
            ResultUiState.Done(VerdictKind.Mismatch, net(verdict.scanned, marks), rows)
        }

        Verdict.Impossible -> ResultUiState.Done(VerdictKind.Impossible, emptyList())
    }
}
