package io.github.kwyrzyk.puzzlevision.ocr

import io.github.kwyrzyk.puzzlevision.core.math.median
import kotlin.math.abs
import kotlin.math.roundToInt
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point
import org.opencv.core.Rect
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/** The part of [image] within [quad], level and [TextRecognizer.HEIGHT] px high. */
internal fun strip(image: Mat, quad: Quad): Mat {
    val height = TextRecognizer.HEIGHT
    val textHeight = quad.fullHeight.coerceAtLeast(1.0)
    val width = (quad.fullWidth * height / textHeight).roundToInt().coerceAtLeast(MIN_WIDTH)
    val right = width.toDouble()
    val bottom = height.toDouble()
    val from = MatOfPoint2f(*quad.corners.map { Point(it.x, it.y) }.toTypedArray())
    val to =
        MatOfPoint2f(Point(0.0, 0.0), Point(right, 0.0), Point(right, bottom), Point(0.0, bottom))
    val transform = Imgproc.getPerspectiveTransform(from, to)
    val method = if (textHeight > height) Imgproc.INTER_AREA else Imgproc.INTER_CUBIC
    val strip = Mat()
    Imgproc.warpPerspective(
        image,
        strip,
        transform,
        Size(right, bottom),
        method,
        Core.BORDER_REPLICATE
    )
    return strip
}

/** [strip] without the ends where nothing stands out from the background. */
internal fun trimmed(strip: Mat): Mat {
    val gray = Mat()
    Imgproc.cvtColor(strip, gray, Imgproc.COLOR_BGR2GRAY)
    gray.convertTo(gray, CvType.CV_32F)
    val (rows, columns) = gray.rows() to gray.cols()
    val values = FloatArray(rows * columns)
    gray.get(0, 0, values)
    gray.release()
    val background = values.map { it.toDouble() }.median()
    val contrast = values.map { abs(it - background) }
    val strongest = contrast.sorted()[(0.99 * (contrast.size - 1)).roundToInt()]
    val limit = maxOf(MIN_CONTRAST, 0.25 * strongest)
    val inked = (0 until columns).filter { column ->
        (0 until rows).count { contrast[it * columns + column] > limit } >= 2
    }
    if (inked.isEmpty()) return strip
    val left = (inked.first() - rows / 2).coerceAtLeast(0)
    val right = (inked.last() + 1 + rows / 2).coerceAtMost(columns)
    return if (right - left >= rows) strip.submat(Rect(left, 0, right - left, rows)) else strip
}

/** px */
private const val MIN_WIDTH = 16

/** Gray levels. */
private const val MIN_CONTRAST = 25.0
