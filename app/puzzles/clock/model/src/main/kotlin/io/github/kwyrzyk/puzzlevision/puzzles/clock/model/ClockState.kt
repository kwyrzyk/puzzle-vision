package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState

/** Hours of the 18 dials, front then back, each face row by row as seen from its side. */
class ClockState private constructor(values: IntArray) :
    PuzzleState<ClockFace, ClockMove, Hour>(ClockFace.entries, { DIALS_PER_FACE }, values) {
    constructor(hours: List<Hour>) : this(IntArray(hours.size) { hours[it].value })

    override fun defects(): List<ClockDefect> = defects(values)

    override fun copy() = ClockState(values.copyOf())

    override fun applyMove(move: ClockMove) {
        applyMove(values, move).copyInto(values)
    }

    override fun encode(value: Hour) = value.value

    override fun decode(code: Int) = Hour(code)

    /** The clock rotated by 90 degrees clockwise in its plane, as seen on the front. */
    internal fun rotated() = ClockState(rotateInPlane(values))
}
