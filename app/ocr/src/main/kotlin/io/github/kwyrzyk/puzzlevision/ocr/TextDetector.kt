package io.github.kwyrzyk.puzzlevision.ocr

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Rect
import org.opencv.core.RotatedRect
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/** Finds text: the network marks pixels, [boxes] puts rectangles around them (DB, PaddleOCR). */
internal class TextDetector(private val model: OnnxModel) {
    /** Boxes on [image], read with its longer side scaled to [longSide] px. */
    fun detect(image: Mat, longSide: Int = LONG_SIDE): List<Quad> {
        val scale = longSide.toDouble() / maxOf(image.rows(), image.cols())
        val input = Mat()
        val size = Size(networkSide(image.cols() * scale), networkSide(image.rows() * scale))
        val method = if (scale < 1) Imgproc.INTER_AREA else Imgproc.INTER_LINEAR
        Imgproc.resize(image, input, size, 0.0, 0.0, method)
        val output = model.run(input)
        val marks = Mat(input.rows(), input.cols(), CvType.CV_32F)
        marks.put(0, 0, output.values)
        val scaleX = image.cols().toDouble() / input.cols()
        val scaleY = image.rows().toDouble() / input.rows()
        input.release()
        val quads = boxes(marks).mapNotNull { box ->
            val corners = box.map {
                Point(
                    (it.x * scaleX).roundToInt().coerceIn(0, image.cols() - 1).toDouble(),
                    (it.y * scaleY).roundToInt().coerceIn(0, image.rows() - 1).toDouble()
                )
            }
            Quad.of(corners).takeIf { it.fullWidth > MIN_BOX && it.fullHeight > MIN_BOX }
        }
        marks.release()
        return quads
    }

    /** The network takes sides that are multiples of 32. */
    private fun networkSide(side: Double) =
        ((side / 32).roundToInt() * 32).coerceAtLeast(32).toDouble()

    private fun boxes(marks: Mat): List<List<Point>> {
        val mask = Mat()
        Core.compare(marks, Scalar(TEXT), mask, Core.CMP_GT)
        Imgproc.dilate(mask, mask, Mat.ones(2, 2, CvType.CV_8U))
        val contours = mutableListOf<MatOfPoint>()
        Imgproc.findContours(
            mask,
            contours,
            Mat(),
            Imgproc.RETR_LIST,
            Imgproc.CHAIN_APPROX_SIMPLE
        )
        mask.release()
        return contours.mapNotNull { contour ->
            val around = Imgproc.minAreaRect(MatOfPoint2f(*contour.toArray()))
            contour.release()
            around.takeIf { it.shorterSide >= MIN_BOX && mean(marks, it) >= TEXT_BOX }
                ?.let(::widened)
                ?.takeIf { it.shorterSide >= MIN_BOX + 2 }
                ?.corners()
        }
    }

    private fun mean(marks: Mat, box: RotatedRect): Double {
        val corners = box.corners()
        val left = floor(corners.minOf { it.x }).toInt().coerceIn(0, marks.cols() - 1)
        val right = ceil(corners.maxOf { it.x }).toInt().coerceIn(0, marks.cols() - 1)
        val top = floor(corners.minOf { it.y }).toInt().coerceIn(0, marks.rows() - 1)
        val bottom = ceil(corners.maxOf { it.y }).toInt().coerceIn(0, marks.rows() - 1)
        val mask = Mat.zeros(bottom - top + 1, right - left + 1, CvType.CV_8U)
        val shape = corners.map { org.opencv.core.Point(it.x - left, it.y - top) }
        Imgproc.fillPoly(mask, listOf(MatOfPoint(*shape.toTypedArray())), Scalar(1.0))
        val part = marks.submat(Rect(left, top, mask.cols(), mask.rows()))
        val mean = Core.mean(part, mask).`val`[0]
        part.release()
        mask.release()
        return mean
    }

    /** The network marks the middle of a line only: grown to the whole height of the text. */
    private fun widened(box: RotatedRect): RotatedRect {
        val (width, height) = box.size.run { width to height }
        val by = width * height * GROWTH / (2 * (width + height))
        return RotatedRect(box.center, Size(width + 2 * by, height + 2 * by), box.angle)
    }

    private val RotatedRect.shorterSide get() = minOf(size.width, size.height)

    private fun RotatedRect.corners(): List<Point> {
        val corners = arrayOfNulls<org.opencv.core.Point>(4)
        points(corners)
        return corners.map { Point(it!!.x, it.y) }
    }

    private companion object {
        /** Values of 3.4. */
        const val LONG_SIDE = 1504
        const val TEXT = 0.3
        const val TEXT_BOX = 0.5
        const val GROWTH = 1.6

        /** px */
        const val MIN_BOX = 3.0
    }
}
