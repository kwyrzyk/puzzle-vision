package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

/** Pins named by their corner as seen on the front; [row] and [column] of the pin grid, 0 or 1. */
enum class ClockPin(internal val row: Int, internal val column: Int) {
    UL(0, 0),
    UR(0, 1),
    DL(1, 0),
    DR(1, 1)
}
