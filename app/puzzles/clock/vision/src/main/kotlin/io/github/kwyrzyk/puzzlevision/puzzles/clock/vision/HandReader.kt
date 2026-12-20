package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import io.github.kwyrzyk.puzzlevision.core.scan.DetectedCell
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.DialReading
import io.github.kwyrzyk.puzzlevision.vision.CellReader
import io.github.kwyrzyk.puzzlevision.vision.ColorImage
import io.github.kwyrzyk.puzzlevision.vision.ColorSpace
import java.util.stream.Collectors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import org.opencv.calib3d.Calib3d
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point as CvPoint

private const val HOURS = 12
private const val DEGREES_PER_HOUR = 360.0 / HOURS

/**
 * Hands of the dials. Directions are measured against the grid of the dial centers, so the clock
 * may be held turned or tilted. [diskShare]: radius of a found dial to the one with hour marks.
 */
internal class HandReader(
    private val profile: HandProfile,
    private val diskShare: Double,
    private val colors: ColorSpace
) : CellReader<DialReading> {
    override fun read(image: Mat, detection: ViewDetection): List<DialReading?> {
        val dials = detection.cells.filterNotNull()
        // The grid needs all the centers.
        if (dials.size < detection.cells.size) return detection.cells.map { null }
        val converted = colors.convert(image)
        val grid = GridFrame(dials.map { it.center }, detection.template.centers)
        // In parallel: the slowest step of a frame.
        return dials.parallelStream().map { read(it, converted, grid) }.collect(Collectors.toList())
    }

    private fun read(dial: DetectedCell, image: ColorImage, grid: GridFrame): DialReading {
        val center = dial.center
        val scores = profile.of(image, center.x, center.y, dial.radius() / diskShare)
        return reading(scores) { grid.direction(center, it, dial.radius() / 2) }
    }
}

/** [direction] gives the angle against the grid of a degree of [scores]. */
internal fun reading(scores: DoubleArray, direction: (Int) -> Double): DialReading {
    val best = DoubleArray(HOURS) { Double.NEGATIVE_INFINITY }
    for (degree in scores.indices) {
        val hour = (direction(degree) / DEGREES_PER_HOUR).roundToInt() % HOURS
        best[hour] = maxOf(best[hour], scores[degree])
    }
    val peak = scores.indices.maxBy { scores[it] }
    return DialReading(direction(peak), best.map { scores[peak] - it })
}

/** Of a circle of the same area. */
private fun DetectedCell.radius(): Double {
    val doubled = outline.indices.sumOf {
        val a = outline[it]
        val b = outline[(it + 1) % outline.size]
        a.x * b.y - b.x * a.y
    }
    return sqrt(abs(doubled) / 2 / PI)
}

/** Homography from the image to the template. */
private class GridFrame(image: List<Point>, template: List<Point>) {
    private val h = DoubleArray(9)

    init {
        val from = MatOfPoint2f(*image.map { CvPoint(it.x, it.y) }.toTypedArray())
        val to = MatOfPoint2f(*template.map { CvPoint(it.x, it.y) }.toTypedArray())
        val homography = Calib3d.findHomography(from, to)
        homography.get(0, 0, h)
        listOf(from, to, homography).forEach(Mat::release)
    }

    /** Degrees 0..360 clockwise from up, of [degree] on the image seen from [center]. */
    fun direction(center: Point, degree: Int, distance: Double): Double {
        val angle = Math.toRadians(degree.toDouble())
        val from = map(center)
        val to = map(Point(center.x + distance * sin(angle), center.y - distance * cos(angle)))
        return Math.toDegrees(atan2(to.x - from.x, from.y - to.y)).mod(360.0)
    }

    private fun map(p: Point): Point {
        val w = h[6] * p.x + h[7] * p.y + h[8]
        return Point((h[0] * p.x + h[1] * p.y + h[2]) / w, (h[3] * p.x + h[4] * p.y + h[5]) / w)
    }
}
