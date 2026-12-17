package io.github.kwyrzyk.puzzlevision.core.puzzle

import io.github.kwyrzyk.puzzlevision.core.scramble.KeyGrid

/** How a puzzle is shown, with no Android: later also the net and the frame. */
interface PuzzleDisplay {
    val keyGrid: KeyGrid
}
