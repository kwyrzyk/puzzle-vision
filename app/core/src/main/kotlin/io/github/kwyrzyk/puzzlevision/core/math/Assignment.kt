package io.github.kwyrzyk.puzzlevision.core.math

import java.util.PriorityQueue

/** Row r goes to column [columns] of r; [cost] is the sum of the chosen entries. */
class Assignment(val cost: Double, val columns: IntArray)

/** The cheapest assignment of the rows of a square [cost] table to its columns (Kuhn 1955). */
fun cheapestAssignment(cost: Array<DoubleArray>): Assignment {
    val n = cost.size
    require(cost.all { it.size == n }) { "square table expected" }
    // Shortest augmenting paths with potentials; index 0 is a dummy row and column.
    val rowPotential = DoubleArray(n + 1)
    val columnPotential = DoubleArray(n + 1)
    val rowOf = IntArray(n + 1)
    val previous = IntArray(n + 1)
    for (row in 1..n) {
        rowOf[0] = row
        var column = 0
        val slack = DoubleArray(n + 1) { Double.POSITIVE_INFINITY }
        val used = BooleanArray(n + 1)
        do {
            used[column] = true
            val r = rowOf[column]
            var delta = Double.POSITIVE_INFINITY
            var next = 0
            for (c in 1..n) {
                if (used[c]) continue
                val reduced = cost[r - 1][c - 1] - rowPotential[r] - columnPotential[c]
                if (reduced < slack[c]) {
                    slack[c] = reduced
                    previous[c] = column
                }
                if (slack[c] < delta) {
                    delta = slack[c]
                    next = c
                }
            }
            for (c in 0..n) {
                if (used[c]) {
                    rowPotential[rowOf[c]] += delta
                    columnPotential[c] -= delta
                } else {
                    slack[c] -= delta
                }
            }
            column = next
        } while (rowOf[column] != 0)
        do {
            val back = previous[column]
            rowOf[column] = rowOf[back]
            column = back
        } while (column != 0)
    }
    val columns = IntArray(n)
    for (c in 1..n) columns[rowOf[c] - 1] = c - 1
    return Assignment(columns.indices.sumOf { cost[it][columns[it]] }, columns)
}

/** All assignments of [cost] from the cheapest up (Murty 1968). */
fun rankedAssignments(cost: Array<DoubleArray>): Sequence<Assignment> = sequence {
    class Node(
        val assignment: Assignment,
        val order: Int,
        val forced: List<Pair<Int, Int>>,
        val banned: List<Pair<Int, Int>>
    )

    fun solve(forced: List<Pair<Int, Int>>, banned: List<Pair<Int, Int>>): Assignment? {
        val table = Array(cost.size) { cost[it].copyOf() }
        for ((row, column) in banned) table[row][column] = FORBIDDEN
        for ((row, column) in forced) {
            table[row].fill(FORBIDDEN)
            table.forEach { it[column] = FORBIDDEN }
            table[row][column] = cost[row][column]
        }
        return cheapestAssignment(table).takeIf { it.cost < FORBIDDEN }
    }

    var count = 0
    val queue = PriorityQueue(compareBy<Node>({ it.assignment.cost }, { it.order }))
    solve(emptyList(), emptyList())?.let { queue += Node(it, count++, emptyList(), emptyList()) }
    while (queue.isNotEmpty()) {
        val node = queue.poll()
        val columns = node.assignment.columns
        yield(node.assignment)
        val forcedRows = node.forced.map { it.first }.toSet()
        val free = cost.indices.filter { it !in forcedRows }
        for ((k, row) in free.withIndex()) {
            val forced = node.forced + free.take(k).map { it to columns[it] }
            val banned = node.banned + (row to columns[row])
            solve(forced, banned)?.let { queue += Node(it, count++, forced, banned) }
        }
    }
}

private const val FORBIDDEN = 1e12
