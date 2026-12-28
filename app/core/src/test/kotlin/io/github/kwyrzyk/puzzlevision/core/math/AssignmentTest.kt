package io.github.kwyrzyk.puzzlevision.core.math

import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AssignmentTest {
    private fun table(n: Int, seed: Int) = Random(seed).let { random ->
        Array(n) { DoubleArray(n) { random.nextDouble() } }
    }

    private fun permutations(n: Int): List<IntArray> = if (n == 0) {
        listOf(intArrayOf())
    } else {
        permutations(n - 1).flatMap { rest ->
            (0..rest.size).map { at -> (rest.take(at) + (n - 1) + rest.drop(at)).toIntArray() }
        }
    }

    private fun costOf(cost: Array<DoubleArray>, columns: IntArray) =
        columns.indices.sumOf { cost[it][columns[it]] }

    @Test
    fun `cheapest assignment is the cheapest permutation`() {
        repeat(20) { seed ->
            val cost = table(6, seed)
            val best = permutations(6).minOf { costOf(cost, it) }
            val found = cheapestAssignment(cost)
            assertEquals(best, found.cost, 1e-9)
            assertEquals(found.cost, costOf(cost, found.columns), 1e-9)
        }
    }

    @Test
    fun `ranked assignments are all permutations in increasing cost`() {
        val cost = table(5, seed = 7)
        val ranked = rankedAssignments(cost).toList()
        val expected = permutations(5).map { costOf(cost, it) }.sorted()
        assertEquals(expected.size, ranked.size)
        expected.zip(ranked).forEach { (want, got) -> assertEquals(want, got.cost, 1e-9) }
        assertEquals(expected.size, ranked.map { it.columns.toList() }.toSet().size)
    }

    @Test
    fun `ties keep a valid permutation`() {
        val cost = Array(4) { DoubleArray(4) { 1.0 } }
        val found = cheapestAssignment(cost)
        assertArrayEquals(intArrayOf(0, 1, 2, 3), found.columns.sortedArray())
    }
}
