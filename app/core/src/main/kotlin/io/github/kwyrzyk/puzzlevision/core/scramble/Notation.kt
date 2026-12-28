package io.github.kwyrzyk.puzzlevision.core.scramble

/** How single moves of type [M] of a puzzle are written, e.g. `R'` or `UR3+`. */
interface Notation<M> {
    /** The move written as [token], null if it is not a move. */
    fun parseMove(token: String): M?

    /** The token of [move]; [parseMove] reads it back as the same turn. */
    fun moveToken(move: M): String
}
