package io.github.kwyrzyk.puzzlevision.core.scan

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import kotlin.math.hypot

data class Point(val x: Double, val y: Double) {
    infix fun distanceTo(other: Point) = hypot(x - other.x, y - other.y)
}

/** Flat pattern of the cells of one view, in template units. */
class ViewTemplate(
    val centers: List<Point>,
    /**
     * Turns of the photo that leave the pattern the same, the identity first: after a turn, cell
     * `i` shows what cell `turns[k][i]` showed before.
     */
    val turns: List<List<Int>>,
    /** Pairs of neighbouring cells; their mean distance on a frame is the pitch. */
    val neighbours: List<Pair<Int, Int>>
) {
    val cellCount get() = centers.size

    init {
        val identity = centers.indices.toList()
        require(turns.first() == identity) { "the identity must be the first turn" }
        require(turns.all { it.sorted() == identity }) { "a turn is not a permutation" }
        require(neighbours.isNotEmpty()) { "no neighbours to measure the pitch" }
    }

    /** Mean distance of neighbouring [centers] of a frame, in the units of the frame. */
    fun pitch(centers: List<Point>): Double =
        neighbours.map { (a, b) -> centers[a] distanceTo centers[b] }.average()

    companion object {
        /** [size] x [size] cells read row by row, centers 1 apart; 4 quarter turns. */
        fun grid(size: Int): ViewTemplate {
            val cells = (0 until size * size).map {
                Point((it % size).toDouble(), (it / size).toDouble())
            }
            // Clockwise: the new row r, column c shows the old row size - 1 - c, column r.
            val quarter = cells.indices.map { (size - 1 - it % size) * size + it / size }
            val turns = (1 until 4).runningFold(cells.indices.toList()) { turn, _ ->
                quarter.map { turn[it] }
            }
            val neighbours = cells.indices.flatMap { idx ->
                listOfNotNull(
                    (idx to idx + 1).takeIf { idx % size < size - 1 },
                    (idx to idx + size).takeIf { idx / size < size - 1 }
                )
            }
            return ViewTemplate(cells, turns, neighbours)
        }
    }
}

/** A template a view may match, with the state cell shown by each template cell. */
class ViewPattern<F : Enum<F>>(val template: ViewTemplate, val cells: List<Cell<F>>) {
    init {
        require(cells.size == template.cellCount) { "a state cell for each template cell" }
    }
}

/** One view of a scan; several patterns if its shape may change, as on Square-1. */
class ViewSpec<F : Enum<F>>(
    val patterns: List<ViewPattern<F>>,
    /**
     * Where the front of the puzzle moves on screen to bring this view, in degrees clockwise from
     * the right (90 = down); null for the first view.
     */
    val arrival: Double? = null
)

/** Views in the order of the scan. */
class ScanPlan<F : Enum<F>>(val views: List<ViewSpec<F>>)
