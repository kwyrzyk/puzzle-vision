package io.github.kwyrzyk.puzzlevision.vision

import io.github.kwyrzyk.puzzlevision.core.scan.Measure
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.MatOfInt
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/** Sizes in px of the image; areas as fractions of its shorter side squared. */
data class EdgeParams(
    val blur: Int,
    val cannyLow: Double,
    val cannyRatio: Double,
    val dilation: Int,
    val minArea: Double,
    val maxArea: Double
)

/** Shape filter K: upper limits of the moment features and the compactness, lower of M7. */
data class ShapeLimits(
    val m1: Double,
    val m2: Double,
    val m3: Double,
    val m7: Double,
    val gamma: Double
)

/**
 * Regions enclosed by Canny edges, off the border, of a cell's size and shape. [convex]: each
 * region is replaced by its convex hull, as the hand of a dial cuts a notch into it.
 */
class EdgeRegions(
    private val params: EdgeParams,
    private val limits: ShapeLimits,
    private val convex: Boolean = false
) : RegionSegmenter {
    override fun segment(image: Mat) = segmentMeasured(image).regions

    /** Counts of the outlines left after each filter and of those each feature of K rejects. */
    override fun segmentMeasured(image: Mat): Segmented {
        val regions = Mat()
        Imgproc.cvtColor(image, regions, Imgproc.COLOR_RGB2GRAY)
        Imgproc.GaussianBlur(
            regions,
            regions,
            Size(params.blur.toDouble(), params.blur.toDouble()),
            0.0
        )
        Imgproc.Canny(regions, regions, params.cannyLow, params.cannyLow * params.cannyRatio)
        val kernel = Mat.ones(params.dilation, params.dilation, CvType.CV_8U)
        Imgproc.dilate(regions, regions, kernel)
        Core.bitwise_not(regions, regions)
        val contours = mutableListOf<MatOfPoint>()
        val hierarchy = Mat()
        Imgproc.findContours(
            regions,
            contours,
            hierarchy,
            Imgproc.RETR_LIST,
            Imgproc.CHAIN_APPROX_SIMPLE
        )
        listOf(regions, kernel, hierarchy).forEach(Mat::release)
        if (convex) contours.replaceAll { it.hull() }

        val side = min(image.width(), image.height()).toDouble()
        val areas = params.minArea * side * side..params.maxArea * side * side
        val inside = contours.filter { it.offBorder(image) }
        val sized = inside.filter { Imgproc.contourArea(it) in areas }
        val features = sized.map { it.shapeFeatures() }
        val failures = features.map(::failuresOf)
        val found = sized.filterIndexed { idx, _ -> failures[idx].isEmpty() }
            .map { contour -> contour.toList().map { Point(it.x, it.y) } }
        // Of the regions of a cell's size that K rejects: how far off its limits they are.
        val rejected = sized.indices.filter { failures[it].isNotEmpty() }
            .map { Imgproc.contourArea(sized[it]) / (side * side) to features[it] }
        contours.forEach(Mat::release)
        val outlines = contours.size
        return Segmented(found) {
            val counts = listOf(
                Measure("outlines", outlines.toDouble()),
                Measure("off_border", inside.size.toDouble()),
                Measure("area", sized.size.toDouble())
            )
            val rejectedCounts = SHAPE_FEATURES.map { feature ->
                Measure("rejected_$feature", failures.count { feature in it }.toDouble())
            }
            val values = rejected.flatMapIndexed { n, (area, shape) ->
                val prefix = "k${n + 1}_"
                listOf(Measure("${prefix}area", area)) + SHAPE_FEATURES.map {
                    Measure(prefix + it, shape.getValue(it), limitOf(it))
                }
            }
            counts + rejectedCounts + Measure("shape", found.size.toDouble()) + values
        }
    }

    private fun MatOfPoint.hull(): MatOfPoint {
        val indices = MatOfInt()
        Imgproc.convexHull(this, indices)
        val points = toArray()
        val hull = MatOfPoint(*indices.toArray().map(points::get).toTypedArray())
        indices.release()
        release()
        return hull
    }

    private fun MatOfPoint.offBorder(image: Mat): Boolean {
        val box = Imgproc.boundingRect(this)
        return box.x >= BORDER && box.y >= BORDER &&
            box.x + box.width <= image.width() - BORDER &&
            box.y + box.height <= image.height() - BORDER
    }

    /** Features of K: moments M1, M2, M3, M7 and compactness `gamma`, Kasprzak 2006. */
    private fun MatOfPoint.shapeFeatures(): Map<String, Double> {
        val m = Imgproc.moments(this)
        val m00 = m.m00.takeIf { it != 0.0 } ?: 1e-9
        // Pixel steps of a slanted edge lengthen the outline; the simplified one has none.
        val curve = MatOfPoint2f(*toArray())
        val simplified = MatOfPoint2f()
        Imgproc.approxPolyDP(curve, simplified, SIMPLIFY * Imgproc.arcLength(curve, true), true)
        val perimeter = Imgproc.arcLength(simplified, true)
        curve.release()
        simplified.release()
        val m1 = (m.mu20 + m.mu02) / m00.pow(2)
        val m2 = ((m.mu20 - m.mu02).pow(2) + 4 * m.mu11.pow(2)) / m00.pow(4)
        val m3 = ((m.mu30 - 3 * m.mu12).pow(2) + (3 * m.mu21 - m.mu03).pow(2)) / m00.pow(5)
        val m7 = (m.mu20 * m.mu02 - m.mu11.pow(2)) / m00.pow(4)
        val gamma = perimeter / (2 * sqrt(PI * m00)) - 1
        return mapOf("M1" to m1, "M2" to m2, "M3" to m3, "M7" to m7, "gamma" to gamma)
    }

    /** Features out of their limits; M7 is a lower limit. */
    private fun failuresOf(features: Map<String, Double>) = SHAPE_FEATURES.filter {
        val value = features.getValue(it)
        if (it == "M7") value < limitOf(it) else value > limitOf(it)
    }

    private fun limitOf(feature: String) = when (feature) {
        "M1" -> limits.m1
        "M2" -> limits.m2
        "M3" -> limits.m3
        "M7" -> limits.m7
        else -> limits.gamma
    }

    private companion object {
        val SHAPE_FEATURES = listOf("M1", "M2", "M3", "M7", "gamma")

        /** px; regions closer to the border may be cut. */
        const val BORDER = 3

        /** Largest distance of the simplified outline, as a share of the perimeter. */
        const val SIMPLIFY = 0.02
    }
}
