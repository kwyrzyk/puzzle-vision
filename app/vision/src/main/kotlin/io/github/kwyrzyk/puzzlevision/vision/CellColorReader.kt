package io.github.kwyrzyk.puzzlevision.vision

import io.github.kwyrzyk.puzzlevision.core.color.LightnessColor
import io.github.kwyrzyk.puzzlevision.core.color.channelMedian
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import org.opencv.core.Mat
import org.opencv.core.Rect

/**
 * Color of a cell (notebook 3.1): the middle [cut] of its bounding box, pixels from the
 * [upperQuantile] of lightness up dropped as glare, the median of each channel.
 */
class CellColorReader<C : LightnessColor>(
    private val fromRgb: (r: Int, g: Int, b: Int) -> C,
    private val create: (List<Double>) -> C,
    private val cut: Double,
    private val upperQuantile: Double
) : CellReader<C> {
    override fun read(image: Mat, detection: ViewDetection): List<C?> =
        detection.cells.map { cell -> cell?.let { color(image, it.outline) } }

    private fun color(image: Mat, outline: List<Point>): C {
        val byLightness = pixels(image, box(image, outline)).sortedBy { it.lightness }
        val limit = byLightness.map { it.lightness }.quantile(upperQuantile)
        // All pixels at one clipped lightness: none is below the limit.
        val kept = byLightness.filter { it.lightness < limit }.ifEmpty {
            byLightness.take(ceil(upperQuantile * byLightness.size).toInt().coerceAtLeast(1))
        }
        return kept.channelMedian(create)
    }

    private fun box(image: Mat, outline: List<Point>): Rect {
        val left = outline.minOf { it.x }
        val right = outline.maxOf { it.x }
        val top = outline.minOf { it.y }
        val bottom = outline.maxOf { it.y }
        val margin = (1 - cut) / 2
        val x0 = (left + margin * (right - left)).roundToInt().coerceIn(0, image.width() - 1)
        val y0 = (top + margin * (bottom - top)).roundToInt().coerceIn(0, image.height() - 1)
        val x1 = (right - margin * (right - left)).roundToInt().coerceIn(x0 + 1, image.width())
        val y1 = (bottom - margin * (bottom - top)).roundToInt().coerceIn(y0 + 1, image.height())
        return Rect(x0, y0, x1 - x0, y1 - y0)
    }

    private fun pixels(image: Mat, box: Rect): List<C> {
        val part = image.submat(box)
        val copy = part.clone()
        val bytes = ByteArray(box.width * box.height * 3)
        copy.get(0, 0, bytes)
        listOf(part, copy).forEach(Mat::release)
        fun channel(idx: Int) = bytes[idx].toUByte().toInt()
        return (0 until bytes.size / 3).map {
            fromRgb(channel(3 * it), channel(3 * it + 1), channel(3 * it + 2))
        }
    }
}

/** Linear between the nearest ranks, as numpy's default. */
private fun List<Double>.quantile(q: Double): Double {
    val sorted = sorted()
    val position = q * (size - 1)
    val below = floor(position).toInt()
    val above = ceil(position).toInt()
    return sorted[below] + (position - below) * (sorted[above] - sorted[below])
}
