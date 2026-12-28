package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Test

class MedianTest {
    @Test
    fun `middle value, or the mean of the middle two`() {
        assertEquals(3.0, doubleArrayOf(5.0, 1.0, 3.0).median(), 0.0)
        assertEquals(2.5, doubleArrayOf(4.0, 1.0, 3.0, 2.0).median(), 0.0)
        assertEquals(1.5, doubleArrayOf(2.0, 1.0, 99.0).median(count = 2), 0.0)
    }

    @Test
    fun `weighted median is the median of the repeated values`() {
        val random = Random(7)
        repeat(2000) {
            val size = random.nextInt(1, 12)
            // Few different values, so that many are equal.
            val values = DoubleArray(size) { random.nextInt(6).toDouble() }
            val weights = IntArray(size) { random.nextInt(1, 5) }
            val repeated =
                values.indices.flatMap { idx -> List(weights[idx]) { values[idx] } }.toDoubleArray()
            assertEquals(repeated.median(), values.copyOf().median(weights.copyOf()), 0.0)
        }
    }
}
