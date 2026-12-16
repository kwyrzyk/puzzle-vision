package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.scramble.MoveEditRules
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleDraft

/**
 * Keyboard of the 3x3, typing forward only: a face key starts a move with no suffix (on a
 * selected move: overwrites it), then `'` or `2` may follow and end the move. Face keys are always
 * enabled; the next one starts a new move.
 */
class Cube3x3EditRules(override val scrambleLengthRange: IntRange = DEFAULT_LENGTH_RANGE) :
    MoveEditRules<Cube3x3Move> {
    override val keys = FACES + MODIFIERS

    /** A modifier only right after a face key. */
    override fun enabled(key: String, draft: ScrambleDraft<Cube3x3Move>) =
        key in FACES || draft.token in FACES

    override fun typeKey(
        key: String,
        draft: ScrambleDraft<Cube3x3Move>
    ): ScrambleDraft<Cube3x3Move> {
        require(enabled(key, draft)) { "key not enabled: $key" }
        if (key in MODIFIERS) return draft.write(draft.token + key)
        return when {
            draft.selectedMoveIdx != null -> draft.editToken(key)
            draft.token != null -> draft.commit().newToken(key)
            else -> draft.newToken(key)
        }
    }

    /** X, X', X2, X again. */
    override fun nextVariant(draft: ScrambleDraft<Cube3x3Move>): ScrambleDraft<Cube3x3Move> {
        val move = Cube3x3Notation.parseMove(requireNotNull(draft.currentTokenText))!!
        val next = VARIANTS[(VARIANTS.indexOf(move.quarterTurns) + 1) % VARIANTS.size]
        val text = Cube3x3Notation.moveToken(Cube3x3Move(move.face, next))
        return if (draft.token != null) draft.write(text) else draft.editToken(text)
    }

    override fun mergeable(first: Cube3x3Move, second: Cube3x3Move) = first.face == second.face

    companion object {
        private val FACES = Cube3x3Face.entries.map { it.name }
        private val MODIFIERS = listOf("'", "2")

        /** Quarter turns in the order of variants. */
        private val VARIANTS = listOf(1, 3, 2)

        /** Lengths of the scrambles of the dataset: 17-22 (random state), 25 (random moves). */
        val DEFAULT_LENGTH_RANGE = 17..25
    }
}
