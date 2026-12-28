package io.github.kwyrzyk.puzzlevision.ocr

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** A box of text; [corners] from the top left one, clockwise. */
internal class Quad(val corners: List<Point>) {
    private val top get() = corners[1] - corners[0]
    private val bottom get() = corners[2] - corners[3]
    private val left get() = corners[3] - corners[0]
    private val right get() = corners[2] - corners[1]

    val width get() = (top.length + bottom.length) / 2
    val height get() = (left.length + right.length) / 2

    /** Longer ones of the two pairs of sides. */
    val fullWidth get() = maxOf(top.length, bottom.length)
    val fullHeight get() = maxOf(left.length, right.length)

    /** Of the text, radians. */
    val angle get() = (top + bottom).let { atan2(it.y, it.x) }

    val minX get() = corners.minOf { it.x }
    val maxX get() = corners.maxOf { it.x }
    val minY get() = corners.minOf { it.y }
    val maxY get() = corners.maxOf { it.y }

    fun map(transform: (Point) -> Point) = Quad(corners.map(transform))

    companion object {
        /** From [corners] in any order; the top left one is the nearest to the image corner. */
        fun of(corners: List<Point>): Quad {
            val middle = Point(corners.sumOf { it.x } / 4, corners.sumOf { it.y } / 4)
            val around = corners.sortedBy { atan2(it.y - middle.y, it.x - middle.x) }
            val first = around.indices.minBy { around[it].x + around[it].y }
            return Quad(around.drop(first) + around.take(first))
        }

        fun rectangle(left: Double, top: Double, right: Double, bottom: Double) = Quad(
            listOf(Point(left, top), Point(right, top), Point(right, bottom), Point(left, bottom))
        )
    }
}

private operator fun Point.plus(other: Point) = Point(x + other.x, y + other.y)

private operator fun Point.minus(other: Point) = Point(x - other.x, y - other.y)

private val Point.length get() = hypot(x, y)

/** Mean angle of the text in [quads], radians; a half turn makes no difference, wide ones count. */
internal fun textAngle(quads: List<Quad>): Double {
    val wide = quads.filter { it.width > 1.5 * it.height }
    val x = wide.sumOf { it.width * cos(2 * it.angle) }
    val y = wide.sumOf { it.width * sin(2 * it.angle) }
    return atan2(y, x) / 2
}
