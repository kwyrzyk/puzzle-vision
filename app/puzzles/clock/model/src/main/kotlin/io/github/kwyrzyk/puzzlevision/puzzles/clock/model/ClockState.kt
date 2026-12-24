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

    /** As scanned with each side turned by quarter turns, clockwise as seen from it. */
    internal fun scannedTurned(front: Int, back: Int) =
        ClockState(held(values, front, back, QUARTER))

    /**
     * After the same scramble with the whole clock held turned by [quarters], clockwise as seen
     * from the front: other dials turn, each from 12 of the clock.
     */
    internal fun scrambledTurned(quarters: Int) =
        ClockState(held(values, quarters, (-quarters).mod(QUARTERS), hours = 0))

    internal fun flipped() = copy().also { it.apply(listOf(ClockMove.Flip)) }
}

/** Quarter turns of a full turn. */
internal const val QUARTERS = 4
