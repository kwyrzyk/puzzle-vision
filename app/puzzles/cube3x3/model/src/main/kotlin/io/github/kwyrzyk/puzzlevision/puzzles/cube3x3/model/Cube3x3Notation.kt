package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Notation

/** WCA notation of face turns: a face letter, then nothing, `2` or `'`, e.g. `R`, `U2`, `F'`. */
object Cube3x3Notation : Notation<Cube3x3Move> {
    private val MOVE = Regex("([URFDLB])(2|')?")
    private val QUARTER_TURNS = mapOf("" to 1, "2" to 2, "'" to 3)

    override fun parseMove(token: String): Cube3x3Move? {
        val (face, suffix) = MOVE.matchEntire(token)?.destructured ?: return null
        return Cube3x3Move(Cube3x3Face.valueOf(face), QUARTER_TURNS.getValue(suffix))
    }
}
