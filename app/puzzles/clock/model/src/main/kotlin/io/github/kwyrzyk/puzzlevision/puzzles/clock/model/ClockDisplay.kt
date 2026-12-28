package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDisplay
import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import io.github.kwyrzyk.puzzlevision.core.scramble.Key.Typed
import io.github.kwyrzyk.puzzlevision.core.scramble.KeyGrid
import io.github.kwyrzyk.puzzlevision.core.scramble.PlacedKey

object ClockDisplay : PuzzleDisplay {
    /**
     * Pins as on the puzzle, then digits and signs; `y2` and delete wide at the bottom:
     * ```
     * UL U   UR | 0 1 2
     * L  ALL R  | 3 4 5
     * DL D   DR | 6 + -
     * y2 y2 y2  | ⌫ ⌫ ⌫
     * ```
     */
    override val keyGrid = KeyGrid(
        rows = 4,
        columns = 6,
        keys = listOf(
            listOf("UL", "U", "UR", "0", "1", "2"),
            listOf("L", "ALL", "R", "3", "4", "5"),
            listOf("DL", "D", "DR", "6", "+", "-")
        ).flatMapIndexed { row, texts ->
            texts.mapIndexed { column, text -> PlacedKey(Typed(text), row, column) }
        } + listOf(
            PlacedKey(Typed("y2"), 3, 0, columnSpan = 3),
            PlacedKey(Key.Delete, 3, 3, columnSpan = 3)
        )
    )
}
