package io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Notation

/** WCA notation of face turns: a face letter, then nothing, `2` or `'`, e.g. `R`, `U2`, `F'`. */
object CubeNotation : Notation<FaceMove> {
    private val MOVE = Regex("([URFDLB])(2|')?")
    private val QUARTER_TURNS = mapOf("" to 1, "2" to 2, "'" to 3)

    override fun parseMove(token: String): FaceMove? {
        val (face, suffix) = MOVE.matchEntire(token)?.destructured ?: return null
        return FaceMove(CubeFace.valueOf(face), QUARTER_TURNS.getValue(suffix))
    }
}
