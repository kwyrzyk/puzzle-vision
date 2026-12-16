package io.github.kwyrzyk.puzzlevision.core.edit

import io.github.kwyrzyk.puzzlevision.core.puzzle.Notation

/** Moves are a letter a-c and a digit 1-3, e.g. "a1"; a letter alone is a token in progress. */
internal object TestNotation : Notation<String> {
    private val MOVE = Regex("[abc][123]")

    override fun parseMove(token: String) = token.takeIf { MOVE.matches(it) }

    override fun moveToken(move: String) = move
}
