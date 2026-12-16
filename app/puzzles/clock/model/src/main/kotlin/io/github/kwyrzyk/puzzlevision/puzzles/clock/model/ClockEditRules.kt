package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.scramble.MoveEditRules
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleDraft

/**
 * Keyboard of the Clock, typing forward only: a pin key starts a move (on a selected move:
 * overwrites it), then only a digit and then only a sign can follow, e.g. `U`, `U4`, `U4+`.
 * A whole move, `y2` included, takes no more keys: the next pin key or `y2` starts a new move.
 * 0 and 6 go only with `+`.
 */
class ClockEditRules(override val scrambleLengthRange: IntRange = DEFAULT_LENGTH_RANGE) :
    MoveEditRules<ClockMove> {
    override val keys = PINS + FLIP + DIGITS + SIGNS

    override fun enabled(key: String, draft: ScrambleDraft<ClockMove>): Boolean {
        val typed = halfTyped(draft) ?: return key in PINS || key == FLIP
        return when {
            typed.digit == null -> key in DIGITS
            key == "+" -> true
            key == "-" -> typed.digit.toInt() !in ONLY_PLUS_DIGITS
            else -> false
        }
    }

    override fun typeKey(key: String, draft: ScrambleDraft<ClockMove>): ScrambleDraft<ClockMove> {
        require(enabled(key, draft)) { "key not enabled: $key" }
        val typed = draft.token
        return when {
            halfTyped(draft) != null -> draft.write(typed + key)
            draft.selectedMoveIdx != null -> draft.editToken(key)
            typed != null -> draft.commit().newToken(key)
            else -> draft.newToken(key)
        }
    }

    /** `+` and `-` swapped; 0, 6 and `y2` stay as they are. */
    override fun nextVariant(draft: ScrambleDraft<ClockMove>): ScrambleDraft<ClockMove> {
        val token = draft.currentTokenText?.let(::split) ?: return draft
        val digit = token.digit?.toInt()
        if (digit == null || token.sign == null || digit in ONLY_PLUS_DIGITS) return draft
        val text = token.pins + token.digit + if (token.sign == "+") "-" else "+"
        return if (draft.token != null) draft.write(text) else draft.editToken(text)
    }

    override fun mergeable(first: ClockMove, second: ClockMove) = when (first) {
        ClockMove.Flip -> second == ClockMove.Flip
        is ClockMove.PinTurn -> second is ClockMove.PinTurn && first.pins == second.pins
    }

    /** Parts of the token being typed if it is not a whole move yet, else null. */
    private fun halfTyped(draft: ScrambleDraft<ClockMove>): Parts? {
        val typed = draft.token ?: return null
        return split(typed)?.takeIf { ClockNotation.parseMove(typed) == null }
    }

    /** A pin turn token in parts: `U4+` is U, 4, +. */
    private data class Parts(val pins: String, val digit: String?, val sign: String?)

    /** Parts of [text], null for `y2`. */
    private fun split(text: String): Parts? {
        val (pins, digit, sign) = TOKEN.matchEntire(text)?.destructured ?: return null
        return Parts(pins, digit.ifEmpty { null }, sign.ifEmpty { null })
    }

    companion object {
        private val PINS = listOf("UR", "DR", "DL", "UL", "U", "R", "D", "L", "ALL")
        private const val FLIP = "y2"
        private val DIGITS = (0..6).map { it.toString() }
        private val SIGNS = listOf("+", "-")
        private val ONLY_PLUS_DIGITS = setOf(0, 6)
        private val TOKEN = Regex("(UR|DR|DL|UL|U|R|D|L|ALL)([0-6]?)([+-]?)")

        /** All 21 scrambles drawn by TNoodle have 15 moves, `y2` included. */
        val DEFAULT_LENGTH_RANGE = 15..15
    }
}
