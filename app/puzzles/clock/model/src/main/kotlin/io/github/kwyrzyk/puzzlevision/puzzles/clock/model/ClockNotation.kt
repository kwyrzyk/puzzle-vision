package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.scramble.Notation
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockPin.DL
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockPin.DR
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockPin.UL
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockPin.UR

/** WCA notation: pins, hours and direction, e.g. `UR3+`, `ALL2-`, or `y2`; 0 and 6 only with +. */
object ClockNotation : Notation<ClockMove> {
    private const val FLIP = "y2"
    private val MOVE = Regex("(UR|DR|DL|UL|U|R|D|L|ALL)(?:([0-6])\\+|([1-5])-)")
    private val PINS = ClockPin.entries.associate { it.name to setOf(it) } + mapOf(
        "U" to setOf(UL, UR),
        "R" to setOf(UR, DR),
        "D" to setOf(DL, DR),
        "L" to setOf(UL, DL),
        "ALL" to ClockPin.entries.toSet()
    )
    internal val LETTERS = PINS.entries.associate { (letters, pins) -> pins to letters }

    override fun parseMove(token: String): ClockMove? {
        if (token == FLIP) return ClockMove.Flip
        val (letters, plus, minus) = MOVE.matchEntire(token)?.destructured ?: return null
        val hours = plus.toIntOrNull() ?: -minus.toInt()
        return ClockMove.PinTurn(PINS.getValue(letters), hours)
    }

    /** Pins as letters, then the turn as 0+ to 6+ or 1- to 5-; e.g. -6 hours is written 6+. */
    override fun moveToken(move: ClockMove): String = when (move) {
        ClockMove.Flip -> FLIP

        is ClockMove.PinTurn -> {
            val letters = LETTERS[move.pins]
            requireNotNull(letters) { "pins not in notation: ${move.pins}" }
            val hours = move.hours.mod(HOURS)
            letters + if (hours <= HOURS / 2) "$hours+" else "${HOURS - hours}-"
        }
    }
}
