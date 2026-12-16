package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

/** A move of the Rubik's Clock. */
sealed interface ClockMove {
    /** [pins] out on the front, the dials joined with them turned [hours], clockwise if > 0. */
    data class PinTurn(val pins: Set<ClockPin>, val hours: Int) : ClockMove {
        init {
            require(pins.isNotEmpty()) { "no pins" }
            require(hours in -6..6) { "hours out of range: $hours" }
        }
    }

    /** y2: the clock turned over with 12 at the top; the back becomes the front. */
    data object Flip : ClockMove
}
