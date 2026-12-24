package io.github.kwyrzyk.puzzlevision.core.scramble

sealed interface Key {
    /** A key of [MoveEditRules.keys]. */
    data class Typed(val text: String) : Key

    data object Delete : Key
}

data class PlacedKey(
    val key: Key,
    val row: Int,
    val column: Int,
    val rowSpan: Int = 1,
    val columnSpan: Int = 1
) {
    /** (row, column) of every cell the key covers. */
    val cells get() = (row until row + rowSpan).flatMap { cellRow ->
        (column until column + columnSpan).map { cellColumn -> cellRow to cellColumn }
    }
}

/** Keys on a grid of [rows] x [columns], placed as on the puzzle; cells without a key stay empty. */
data class KeyGrid(val rows: Int, val columns: Int, val keys: List<PlacedKey>) {
    init {
        for (key in keys) {
            require(key.rowSpan >= 1 && key.columnSpan >= 1) { "empty key: $key" }
            require(key.cells.all(::contains)) { "key outside the grid: $key" }
        }
        val cells = keys.flatMap { it.cells }
        require(cells.size == cells.toSet().size) { "keys overlap" }
    }

    private fun contains(cell: Pair<Int, Int>) =
        cell.first in 0 until rows && cell.second in 0 until columns
}
