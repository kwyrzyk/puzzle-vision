package io.github.kwyrzyk.puzzlevision.core.verify

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell

/** The readings of all cells of a scan to the state they show; the scramble is not used. */
fun interface StateDecoder<S, F : Enum<F>, R> {
    fun decode(readings: Map<Cell<F>, R>): Decoded<S>
}

sealed interface Decoded<out S> {
    /** [state] may have defects, if the puzzle corrects nothing. */
    data class Read<S>(val state: S) : Decoded<S>

    /** No legal state within the correction limit. */
    data object Impossible : Decoded<Nothing>
}
