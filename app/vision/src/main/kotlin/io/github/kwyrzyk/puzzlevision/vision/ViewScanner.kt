package io.github.kwyrzyk.puzzlevision.vision

import io.github.kwyrzyk.puzzlevision.core.scan.ViewReading
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import kotlin.math.min
import kotlin.math.roundToInt
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.Rect
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/** Detection and reading of one image. */
class ViewScanner<R>(private val vision: PuzzleVision<R>) {
    fun read(image: Mat, template: ViewTemplate): ViewReading<R> {
        val detection = vision.detector.detect(image, template)
        return ViewReading(detection, vision.reader.read(image, detection))
    }
}

/** The middle square of a camera frame, [share] of the shown width, upright RGB of [size] px. */
class SquareCut(private val share: Double, private val size: Int) {
    /**
     * [rgba] is the frame as the sensor gives it, [crop] the part shown on screen in its pixels,
     * [rotation] the clockwise degrees that make it upright.
     */
    fun cut(rgba: Mat, crop: Rect, rotation: Int): Mat {
        val shownWidth = if (rotation % 180 == 0) crop.width else crop.height
        val side = (share * shownWidth).roundToInt().coerceAtMost(min(crop.width, crop.height))
        val square =
            Rect(crop.x + (crop.width - side) / 2, crop.y + (crop.height - side) / 2, side, side)
        // Scaled before turning: the turn is then on the small image.
        val part = rgba.submat(square)
        val small = Mat()
        Imgproc.resize(
            part,
            small,
            Size(size.toDouble(), size.toDouble()),
            0.0,
            0.0,
            Imgproc.INTER_AREA
        )
        val upright = Mat()
        when (rotation) {
            90 -> Core.rotate(small, upright, Core.ROTATE_90_CLOCKWISE)
            180 -> Core.rotate(small, upright, Core.ROTATE_180)
            270 -> Core.rotate(small, upright, Core.ROTATE_90_COUNTERCLOCKWISE)
            else -> small.copyTo(upright)
        }
        Imgproc.cvtColor(upright, upright, Imgproc.COLOR_RGBA2RGB)
        listOf(part, small).forEach(Mat::release)
        return upright
    }
}
