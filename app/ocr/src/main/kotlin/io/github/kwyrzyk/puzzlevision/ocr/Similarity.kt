package io.github.kwyrzyk.puzzlevision.ocr

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlin.math.cos
import kotlin.math.sin

/** Scaling, rotation and shift: (x, y) to (a x + b y + [dx], -b x + a y + [dy]). */
internal class Similarity(val a: Double, val b: Double, val dx: Double, val dy: Double) {
    operator fun invoke(point: Point) =
        Point(a * point.x + b * point.y + dx, -b * point.x + a * point.y + dy)

    fun inverse(): Similarity {
        val square = a * a + b * b
        val (backA, backB) = a / square to -b / square
        return Similarity(backA, backB, -backA * dx - backB * dy, backB * dx - backA * dy)
    }

    /** This, then a shift to ([left], [top]) as the origin, then scaling. */
    fun cut(left: Double, top: Double, scale: Double) =
        Similarity(a * scale, b * scale, (dx - left) * scale, (dy - top) * scale)

    companion object {
        /** Turns text running at [angle] (radians) level. */
        fun leveling(angle: Double) = Similarity(cos(angle), sin(angle), 0.0, 0.0)
    }
}
