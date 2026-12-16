package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.scramble.Notation

/** The 3x3 cube; it can be held in any of its 24 rotations. */
object Cube3x3 : PuzzleDefinition<Cube3x3State, Cube3x3Face, Cube3x3Move, Cube3x3Face> {
    override val id = PuzzleId("3x3")
    override val notation: Notation<Cube3x3Move> = Cube3x3Notation

    override fun solved() = Cube3x3State(FACELETS.map { it.face })

    override fun symmetries(state: Cube3x3State) = ROTATIONS.map(state::rotated)
}
