/*
 * Mechanics of the Rubik's Clock: moves, turns of the whole clock and which states moves reach.
 *
 * Values are hours of the dials by id, 0 until 12 (12 shows as 0). A pin turn turns the front
 * block of each pin out, and the back corners of these pins the other way: the same wheel seen
 * from the other side. y2 turns the whole clock over, so it only swaps the faces.
 *
 * A state is reachable iff each corner wheel shows hours adding up to 0 mod 12 on both faces.
 */
package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

internal const val HOURS = 12

/** Hours of all dials after [move]. */
internal fun applyMove(values: IntArray, move: ClockMove): IntArray = when (move) {
    is ClockMove.PinTurn -> turn(values, move)
    ClockMove.Flip -> IntArray(values.size) { values[(it + DIALS_PER_FACE) % values.size] }
}

private fun turn(values: IntArray, move: ClockMove.PinTurn): IntArray {
    val after = values.copyOf()
    for (id in move.pins.flatMap { it.block }.toSet()) {
        after[id] = (values[id] + move.hours).mod(HOURS)
    }
    for (id in move.pins.map { it.backCorner }) after[id] = (values[id] - move.hours).mod(HOURS)
    return after
}

/**
 * Hours seen with the whole clock rotated by 90 degrees clockwise in its plane, as seen on the
 * front; not a move, only another way of holding it. Hours are read against the top of the
 * image, so the hands turn with the clock: +3 on the front, -3 on the back, where the same
 * rotation is counterclockwise.
 */
internal fun rotateInPlane(values: IntArray): IntArray {
    val after = IntArray(values.size)
    for (row in 0 until SIZE) {
        for (column in 0 until SIZE) {
            val front = dial(row, column)
            val back = DIALS_PER_FACE + front
            after[dial(column, SIZE - 1 - row)] = (values[front] + QUARTER).mod(HOURS)
            after[DIALS_PER_FACE + dial(SIZE - 1 - column, row)] =
                (values[back] - QUARTER).mod(HOURS)
        }
    }
    return after
}

private const val QUARTER = HOURS / 4

/** Everything that makes the state of [values] unreachable; empty for a reachable state. */
internal fun defects(values: IntArray): List<ClockDefect> = buildList {
    val corners = ClockPin.entries.map { values[it.frontCorner] + values[it.backCorner] }
    if (corners.any { it % HOURS != 0 }) add(ClockDefect.CORNERS)
}
