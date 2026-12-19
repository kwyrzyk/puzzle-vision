package io.github.kwyrzyk.puzzlevision.core.math

import kotlin.math.sqrt

/** [groups] gives the group of each point; [centers] are the channel medians of the groups. */
class Grouping(val groups: IntArray, val centers: List<DoubleArray>)

/**
 * [count] groups of equal size: points assigned to the group slots by [cheapestAssignment],
 * centers moved to the medians, until no point moves (notebook 3.1, `balanced`).
 */
fun balancedGroups(
    points: List<DoubleArray>,
    start: List<DoubleArray>,
    maxIterations: Int = 20
): Grouping {
    val count = start.size
    require(points.size % count == 0) { "${points.size} points do not split into $count groups" }
    val slots = IntArray(points.size) { it / (points.size / count) }
    var centers = start
    var groups = IntArray(points.size) { -1 }
    repeat(maxIterations) {
        val cost =
            Array(points.size) { p ->
                DoubleArray(slots.size) { distance(points[p], centers[slots[it]]) }
            }
        val columns = cheapestAssignment(cost).columns
        val next = IntArray(points.size) { slots[columns[it]] }
        centers =
            (0 until count).map { g -> medians(points.filterIndexed { p, _ -> next[p] == g }) }
        if (next.contentEquals(groups)) return Grouping(groups, centers)
        groups = next
    }
    return Grouping(groups, centers)
}

/** Medians of the [count] groups of Ward's clustering (Ward 1963), in order of first point. */
fun wardCenters(points: List<DoubleArray>, count: Int): List<DoubleArray> {
    class Cluster(val members: List<Int>) {
        val mean = DoubleArray(points.first().size) { c -> members.sumOf { points[it][c] } }
            .map { it / members.size }
            .toDoubleArray()
    }

    val clusters = points.indices.map { Cluster(listOf(it)) }.toMutableList()
    while (clusters.size > count) {
        var best = Double.POSITIVE_INFINITY
        var pair = 0 to 1
        for (a in clusters.indices) {
            for (b in a + 1 until clusters.size) {
                val sizes = clusters[a].members.size * clusters[b].members.size.toDouble()
                val increase = sizes / (clusters[a].members.size + clusters[b].members.size) *
                    squared(clusters[a].mean, clusters[b].mean)
                if (increase < best) {
                    best = increase
                    pair = a to b
                }
            }
        }
        val merged = Cluster(clusters[pair.first].members + clusters[pair.second].members)
        clusters.removeAt(pair.second)
        clusters[pair.first] = merged
    }
    return clusters.sortedBy { it.members.min() }.map { medians(it.members.map(points::get)) }
}

fun distance(a: DoubleArray, b: DoubleArray) = sqrt(squared(a, b))

private fun squared(a: DoubleArray, b: DoubleArray) =
    a.indices.sumOf { (a[it] - b[it]).let { d -> d * d } }

/** As numpy: the mean of the two middle values for an even count. */
private fun medians(points: List<DoubleArray>) = DoubleArray(points.first().size) { c ->
    val sorted = points.map { it[c] }.sorted()
    val mid = sorted.size / 2
    if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
}
