package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScanIssue
import io.github.kwyrzyk.puzzlevision.core.scramble.Notation

/** The 3x3 cube; it can be held in any of its 24 rotations. */
object Cube3x3 : PuzzleDefinition<Cube3x3State, Cube3x3Face, Cube3x3Move, Cube3x3Face> {
    override val id = PuzzleId("3x3")
    override val notation: Notation<Cube3x3Move> = Cube3x3Notation

    override fun solved() = Cube3x3State(FACELETS.map { it.face })

    override fun symmetries(state: Cube3x3State) = ROTATIONS.map(state::rotated)

    override fun views(state: Cube3x3State) = symmetries(state).map(::withoutScheme)

    override fun issues(scanned: Cube3x3State, expected: Cube3x3State) =
        if (expected in views(scanned)) {
            setOf(ScanIssue.COLOR_SCHEME_OR_ORIENTATION)
        } else {
            emptySet()
        }

    /**
     * Colors renamed by the centers, as in the standard scheme; unchanged if two centers have one
     * color.
     */
    internal fun withoutScheme(state: Cube3x3State): Cube3x3State {
        val centers = Cube3x3Face.entries.map { state[Cell(it, CENTER_INDEX)] }
        if (centers.toSet().size < centers.size) return state
        return Cube3x3State(FACELETS.map { Cube3x3Face.entries[centers.indexOf(state[it])] })
    }
}
