package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import io.github.kwyrzyk.puzzlevision.vision.ColorImage
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val RADIUS = 40.0
private const val CENTER = 50.0

private const val SIDE = 100

/** A light dial with a dark hand of 14 degrees; [shadow] darkens a wide part of it. */
private fun dial(hand: Double, shadow: ClosedRange<Double>? = null): ColorImage {
    val values = FloatArray(SIDE * SIDE * 3)
    for (y in 0 until SIDE) {
        for (x in 0 until SIDE) {
            val angle = Math.toDegrees(atan2(x - CENTER, CENTER - y)).mod(360.0)
            val off = abs((angle - hand + 180).mod(360.0) - 180)
            val light = if (shadow != null && angle in shadow) 55f else 90f
            val onHand = off < 7 && hypot(x - CENTER, y - CENTER) < 0.6 * RADIUS
            values[3 * (y * SIDE + x)] = if (onHand) light - 40 else light
        }
    }
    return ColorImage(SIDE, SIDE, 3, values)
}

class HandProfileTest {
    private val profile = HandProfile(HandParams(0.8, 0.35, 0.85))

    private fun read(dial: ColorImage) =
        reading(profile.of(dial, CENTER, CENTER, RADIUS)) { it.toDouble() }

    @Test
    fun `every hour is read`() {
        for (hour in 0 until 12) {
            val reading = read(dial(30.0 * hour))
            assertEquals(hour, reading.hour.value)
            assertEquals(0.0, reading.costs[hour], 0.0)
            assertEquals(1, reading.costs.count { it == 0.0 })
        }
    }

    @Test
    fun `the angle is the direction of the hand`() {
        assertEquals(98.0, read(dial(98.0)).angle, 2.0)
    }

    @Test
    fun `a wide shadow is not a hand`() {
        for (hand in listOf(60.0, 150.0, 270.0)) {
            val reading = read(dial(hand, shadow = 90.0..220.0))
            assertEquals(hand / 30, reading.hour.value.toDouble(), 0.0)
        }
    }

    @Test
    fun `a neighbouring hour costs less than a far one for a hand off its hour`() {
        val costs = read(dial(70.0)).costs
        assertTrue(costs[3] < costs[7])
    }
}
