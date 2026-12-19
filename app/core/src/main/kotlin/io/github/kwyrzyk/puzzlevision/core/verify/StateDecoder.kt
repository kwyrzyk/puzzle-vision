package io.github.kwyrzyk.puzzlevision.core.verify

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell

/** The readings of all cells of a scan to the state they show; the scramble is not used. */
fun interface StateDecoder<S, F : Enum<F>, R> {
    fun decode(readings: Map<Cell<F>, R>): Decoded<S, R>
}

sealed interface Decoded<out S, out R> {
    /** [values]: what each value code of [state] was read as (3x3: the color of each label). */
    data class Read<S, R>(val state: S, val values: List<R>) : Decoded<S, R>

    /** No legal state within the correction limit. */
    data object Impossible : Decoded<Nothing, Nothing>
}
