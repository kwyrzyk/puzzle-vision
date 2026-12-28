package io.github.kwyrzyk.puzzlevision.core.color

import io.github.kwyrzyk.puzzlevision.core.scan.DetectedCell
import io.github.kwyrzyk.puzzlevision.core.scan.FrameReading
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.core.scan.ViewReading
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import kotlin.math.cos
import kotlin.math.sin
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ColorTest {
    private fun cone(vararg channels: Double) = HsvConeColor(channels.toList())

    private fun assertNear(expected: HsvConeColor, actual: HsvConeColor) =
        expected.channels.zip(actual.channels).forEach { (e, a) -> assertEquals(e, a, 1e-9) }

    @Test
    fun `rgb maps onto the cone`() {
        assertNear(cone(1.0, 0.0, 1.0), HsvConeColor.fromRgb(255, 0, 0))
        val green = Math.toRadians(120.0)
        assertNear(cone(cos(green), sin(green), 1.0), HsvConeColor.fromRgb(0, 255, 0))
        assertNear(cone(0.0, 0.0, 1.0), HsvConeColor.fromRgb(255, 255, 255))
        assertNear(cone(0.0, 0.0, 0.0), HsvConeColor.fromRgb(0, 0, 0))
    }

    @Test
    fun `lightness weight scales only the lightness`() {
        val black = cone(0.0, 0.0, 0.0)
        assertEquals(0.4, cone(0.0, 0.0, 1.0).distanceTo(black, lightnessWeight = 0.4), 1e-9)
        assertEquals(1.0, cone(1.0, 0.0, 0.0).distanceTo(black, lightnessWeight = 0.4), 1e-9)
        assertEquals(1.0, cone(0.0, 0.0, 1.0).distanceTo(black), 1e-9)
    }

    @Test
    fun `channel count is fixed by the space`() {
        assertThrows<IllegalArgumentException> { cone(0.0, 0.0) }
    }

    @Test
    fun `color of a hold is the median of each channel`() {
        val tracker = MedianColorTracker(LightnessDistance(0.4), driftLimit = 1.0, ::HsvConeColor)
        val grid = ViewTemplate.grid(3)
        val detection = ViewDetection(grid, grid.centers.map { DetectedCell(listOf(it), it) })
        val colors = listOf(cone(0.0, 0.0, 0.0), cone(0.2, 0.4, 0.1), cone(0.1, 0.2, 0.3))
        colors.forEachIndexed { time, color ->
            tracker.add(FrameReading(time.toLong(), ViewReading(detection, List(9) { color })))
        }
        assertEquals(cone(0.1, 0.2, 0.1), tracker.result().first())
    }
}
