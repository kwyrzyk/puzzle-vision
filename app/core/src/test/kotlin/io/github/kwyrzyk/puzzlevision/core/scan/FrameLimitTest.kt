package io.github.kwyrzyk.puzzlevision.core.scan

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class FrameLimitTest {
    private fun accepted(vararg timesMs: Long) =
        FrameLimit(100).let { limit -> timesMs.filter(limit::accepts) }

    @Test
    fun `frames closer than the interval to the last accepted one are skipped`() {
        assertEquals(listOf(0L, 100L, 233L), accepted(0, 33, 67, 100, 133, 199, 233))
    }

    @Test
    fun `a slow phone loses no frames`() {
        assertEquals(listOf(0L, 150L, 300L), accepted(0, 150, 300))
    }
}
