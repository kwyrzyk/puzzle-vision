package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDisplay
import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import io.github.kwyrzyk.puzzlevision.core.scramble.Key.Typed
import io.github.kwyrzyk.puzzlevision.core.scramble.KeyGrid
import io.github.kwyrzyk.puzzlevision.core.scramble.PlacedKey

object Cube3x3Display : PuzzleDisplay {
    /**
     * Faces as on the net, suffixes on top, delete bottom right:
     * ```
     * '  U  2
     * L  F  R
     *    D  ⌫
     *    B  ⌫
     * ```
     */
    override val keyGrid = KeyGrid(
        rows = 4,
        columns = 3,
        keys = listOf(
            PlacedKey(Typed("'"), 0, 0),
            PlacedKey(Typed("U"), 0, 1),
            PlacedKey(Typed("2"), 0, 2),
            PlacedKey(Typed("L"), 1, 0),
            PlacedKey(Typed("F"), 1, 1),
            PlacedKey(Typed("R"), 1, 2),
            PlacedKey(Typed("D"), 2, 1),
            PlacedKey(Typed("B"), 3, 1),
            PlacedKey(Key.Delete, 2, 2, rowSpan = 2)
        )
    )
}
