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
 * Hours seen with the clock held turned by [front] and [back] quarter turns, clockwise as seen
 * from each side; not a move. Hours are read against the top of the image, so a quarter turn
 * also turns the hands, by [hours].
 */
internal fun held(values: IntArray, front: Int, back: Int, hours: Int): IntArray {
    val after = IntArray(values.size)
    for ((face, turns) in listOf(front, back).withIndex()) {
        for (row in 0 until SIZE) {
            for (column in 0 until SIZE) {
                var at = row to column
                repeat(turns) { at = at.second to SIZE - 1 - at.first }
                val first = face * DIALS_PER_FACE
                after[first + dial(at.first, at.second)] =
                    (values[first + dial(row, column)] + turns * hours).mod(HOURS)
            }
        }
    }
    return after
}

/** Hours of a turn by 90 degrees. */
internal const val QUARTER = HOURS / 4

/** Everything that makes the state of [values] unreachable; empty for a reachable state. */
internal fun defects(values: IntArray): List<ClockDefect> = buildList {
    val corners = ClockPin.entries.map { values[it.frontCorner] + values[it.backCorner] }
    if (corners.any { it % HOURS != 0 }) add(ClockDefect.CORNERS)
}
