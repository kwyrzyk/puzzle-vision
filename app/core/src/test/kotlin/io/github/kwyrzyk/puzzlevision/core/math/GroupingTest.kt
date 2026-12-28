package io.github.kwyrzyk.puzzlevision.core.math

import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GroupingTest {
    /** 3 points near each of [around], in turn. */
    private fun points(around: List<Double>) = (0 until 3).flatMap { k ->
        around.map { doubleArrayOf(it + 0.01 * k) }
    }

    @Test
    fun `ward finds separated clusters, in order of their first point`() {
        val centers = wardCenters(points(listOf(5.0, 0.0, 9.0)), 3)
        assertEquals(listOf(5.01, 0.01, 9.01), centers.map { it.single() })
    }

    @Test
    fun `balanced groups have equal sizes`() {
        // 4 points near 0 and 2 near 10: one of those near 0 has to join the other group.
        val points = listOf(0.0, 0.1, 0.2, 0.3, 10.0, 10.1).map { doubleArrayOf(it) }
        val grouping = balancedGroups(points, listOf(doubleArrayOf(0.0), doubleArrayOf(10.0)))
        assertArrayEquals(intArrayOf(0, 0, 0, 1, 1, 1), grouping.groups)
        assertEquals(10.0, grouping.centers[1].single())
    }
}
