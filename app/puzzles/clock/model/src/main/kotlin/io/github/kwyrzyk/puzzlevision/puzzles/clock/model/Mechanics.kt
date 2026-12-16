/*
 * Mechanics of the Rubik's Clock: moves and which states they reach.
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

/** Everything that makes the state of [values] unreachable; empty for a reachable state. */
internal fun defects(values: IntArray): List<ClockDefect> = buildList {
    val corners = ClockPin.entries.map { values[it.frontCorner] + values[it.backCorner] }
    if (corners.any { it % HOURS != 0 }) add(ClockDefect.CORNERS)
}
