package io.github.kwyrzyk.puzzlevision.ocr

import io.github.kwyrzyk.puzzlevision.core.math.median
import kotlin.math.abs
import kotlin.math.roundToInt

/** An upright box of text. */
internal data class Box(val left: Double, val right: Double, val top: Double, val bottom: Double) {
    val height get() = bottom - top
    val middle get() = (top + bottom) / 2
}

/** Boxes of one line of text. */
internal class BoxLine(boxes: List<Box>) {
    val left = boxes.minOf { it.left }
    val right = boxes.maxOf { it.right }
    val y = boxes.map { it.middle }.median()
}

/** Lines from the top, and their usual height. */
internal class BoxLines(val lines: List<BoxLine>, val height: Double)

/** Puts [boxes] into lines; a box over several lines is divided among them. Null if none. */
internal fun boxLines(boxes: List<Box>): BoxLines? {
    if (boxes.isEmpty()) return null
    val height = boxes.map { it.height }.median()
    val (tall, single) = boxes.partition { it.height > TALL * height }
    val distances = rows(single, height).map(::middle).zipWithNext { upper, lower -> lower - upper }
    val pitch = if (distances.isEmpty()) USUAL_PITCH * height else distances.median()
    val divided = tall.flatMap { divide(it, pitch.coerceIn(height, 2 * height), height) }
    return BoxLines(rows(single + divided, height).map(::BoxLine), height)
}

private fun divide(box: Box, pitch: Double, height: Double): List<Box> {
    val count = (box.height / pitch).roundToInt().coerceAtLeast(1)
    return List(count) { idx ->
        val middle = box.top + (idx + 0.5) * box.height / count
        box.copy(top = middle - height / 2, bottom = middle + height / 2)
    }
}

private fun rows(boxes: List<Box>, height: Double): List<List<Box>> {
    val rows = mutableListOf<MutableList<Box>>()
    for (box in boxes.sortedBy { it.middle }) {
        val near = rows.find { abs(box.middle - middle(it)) < SAME_LINE * height }
        if (near != null) near += box else rows += mutableListOf(box)
    }
    return rows.sortedBy(::middle)
}

private fun middle(row: List<Box>) = row.sumOf { it.middle } / row.size

/** Values of 3.4, in text heights. */
private const val TALL = 1.7
private const val USUAL_PITCH = 1.2
private const val SAME_LINE = 0.5
