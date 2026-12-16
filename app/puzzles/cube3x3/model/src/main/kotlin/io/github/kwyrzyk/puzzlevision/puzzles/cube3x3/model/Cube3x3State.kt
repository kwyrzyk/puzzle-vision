package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Defect
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState

/** Colors of the 54 facelets in Kociemba's order, each given as the face whose center has it. */
class Cube3x3State private constructor(values: IntArray) :
    PuzzleState<Cube3x3Face, Cube3x3Move, Cube3x3Face>(
        Cube3x3Face.entries,
        { FACELETS_PER_FACE },
        values
    ) {
    constructor(colors: List<Cube3x3Face>) : this(IntArray(colors.size) { colors[it].ordinal })

    override fun defects(): List<Defect> = defects(values)

    override fun copy() = Cube3x3State(values.copyOf())

    override fun applyMove(move: Cube3x3Move) {
        applyMove(values, move).copyInto(values)
    }

    override fun encode(value: Cube3x3Face) = value.ordinal

    override fun decode(code: Int) = Cube3x3Face.entries[code]

    /** The cube turned by [rotation], one of [ROTATIONS]. */
    internal fun rotated(rotation: IntArray) = Cube3x3State(permute(values, rotation))
}
