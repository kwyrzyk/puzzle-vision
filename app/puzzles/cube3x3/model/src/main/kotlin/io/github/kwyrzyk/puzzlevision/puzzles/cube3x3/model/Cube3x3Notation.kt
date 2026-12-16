package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.scramble.Notation

/** WCA notation of face turns: a face letter, then nothing, `2` or `'`, e.g. `R`, `U2`, `F'`. */
object Cube3x3Notation : Notation<Cube3x3Move> {
    private val MOVE = Regex("([URFDLB])(2|')?")

    /** Suffix of 1, 2 and 3 quarter turns. */
    private val SUFFIXES = listOf("", "2", "'")

    override fun parseMove(token: String): Cube3x3Move? {
        val (face, suffix) = MOVE.matchEntire(token)?.destructured ?: return null
        return Cube3x3Move(Cube3x3Face.valueOf(face), SUFFIXES.indexOf(suffix) + 1)
    }

    override fun moveToken(move: Cube3x3Move) = move.face.name + SUFFIXES[move.quarterTurns - 1]
}
