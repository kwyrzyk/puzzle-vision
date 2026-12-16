package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.scramble.Notation

private const val ROTATIONS = 4

/** The Rubik's Clock; it can be held turned in its plane, but not turned over. */
object Clock : PuzzleDefinition<ClockState, ClockFace, ClockMove, Hour> {
    override val id = PuzzleId("clock")
    override val notation: Notation<ClockMove> = ClockNotation

    override fun solved() = ClockState(List(DIALS) { SOLVED_HOUR })

    override fun symmetries(state: ClockState) =
        generateSequence(state.copy(), ClockState::rotated).take(ROTATIONS).toList()
}
