package io.github.kwyrzyk.puzzlevision.puzzle

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetFace

/** The state a scramble gives, as a net; hides the state type. */
fun interface ScramblePreview {
    /** Without a move still being typed, wherever it is. */
    fun net(scramble: String): List<NetFace>
}

class PuzzlePreview<S : PuzzleState<F, M, V>, F : Enum<F>, M, V>(
    private val puzzle: PuzzleDefinition<S, F, M, V>,
    private val view: StateView<S, F, V>
) : ScramblePreview {
    override fun net(scramble: String) =
        view.net(puzzle.fromScramble(ScrambleText.completeMoves(scramble, puzzle.notation)))
}
