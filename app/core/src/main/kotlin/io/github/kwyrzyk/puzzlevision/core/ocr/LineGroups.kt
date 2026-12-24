package io.github.kwyrzyk.puzzlevision.core.ocr

import io.github.kwyrzyk.puzzlevision.core.math.median

/**
 * Indices of lines at [ys] (sorted) with text of [height], split where the distance to the next
 * line is above [gap] usual distances.
 */
fun lineGroups(ys: List<Double>, height: Double, gap: Double): List<List<Int>> {
    if (ys.isEmpty()) return emptyList()
    val limit = gap * linePitch(ys, height)
    val groups = mutableListOf(mutableListOf(0))
    for (idx in 1..ys.lastIndex) {
        if (ys[idx] - ys[idx - 1] > limit) groups += mutableListOf(idx) else groups.last() += idx
    }
    return groups
}

/** Usual distance of a line to the nearest one, 1 to 2 text heights. */
private fun linePitch(ys: List<Double>, height: Double): Double {
    if (ys.size < 2) return height
    val distances = ys.zipWithNext { upper, lower -> lower - upper }
    val nearest = ys.indices.map { idx ->
        listOfNotNull(distances.getOrNull(idx - 1), distances.getOrNull(idx)).min()
    }
    return nearest.median().coerceIn(height, 2 * height)
}
