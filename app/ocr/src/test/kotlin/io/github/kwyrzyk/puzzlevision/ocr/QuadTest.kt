package io.github.kwyrzyk.puzzlevision.ocr

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlin.math.PI
import org.junit.Assert.assertEquals
import org.junit.Test

class QuadTest {
    private val quad = Quad.rectangle(10.0, 20.0, 110.0, 40.0)

    @Test
    fun cornersInAnyOrderGiveTheSameQuad() {
        val shuffled = listOf(2, 0, 3, 1).map(quad.corners::get)
        assertEquals(quad.corners, Quad.of(shuffled).corners)
        assertEquals(100.0, quad.width, 1e-9)
        assertEquals(20.0, quad.height, 1e-9)
    }

    @Test
    fun levelingTurnsTiltedTextBack() {
        val tilt = Similarity.leveling(-0.3)
        val tilted = quad.map(tilt::invoke)
        assertEquals(0.3, textAngle(listOf(tilted)), 1e-9)
        val level = tilted.map(Similarity.leveling(0.3)::invoke)
        assertEquals(level.minY, level.corners[1].y, 1e-9)
    }

    @Test
    fun textUpsideDownCountsAsLevel() {
        val turned = Quad(quad.corners.drop(2) + quad.corners.take(2))
        assertEquals(PI, turned.angle, 1e-9)
        assertEquals(0.0, textAngle(listOf(turned)), 1e-9)
    }

    @Test
    fun theInverseLeadsBack() {
        val cut = Similarity.leveling(0.2).cut(left = 5.0, top = -3.0, scale = 1.7)
        val back = cut.inverse()(cut(Point(12.0, 34.0)))
        assertEquals(12.0, back.x, 1e-9)
        assertEquals(34.0, back.y, 1e-9)
    }
}
