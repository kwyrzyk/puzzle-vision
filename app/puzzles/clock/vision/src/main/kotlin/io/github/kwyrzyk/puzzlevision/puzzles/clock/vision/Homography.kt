package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import org.opencv.calib3d.Calib3d
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point as CvPoint

/** Maps the plane of [from] to that of [to], at least 4 points in the same order. */
internal class Homography(from: List<Point>, to: List<Point>) {
    private val h = DoubleArray(9)

    init {
        val source = MatOfPoint2f(*from.map { CvPoint(it.x, it.y) }.toTypedArray())
        val target = MatOfPoint2f(*to.map { CvPoint(it.x, it.y) }.toTypedArray())
        val homography = Calib3d.findHomography(source, target)
        homography.get(0, 0, h)
        listOf(source, target, homography).forEach(Mat::release)
    }

    fun map(p: Point): Point {
        val w = h[6] * p.x + h[7] * p.y + h[8]
        return Point((h[0] * p.x + h[1] * p.y + h[2]) / w, (h[3] * p.x + h[4] * p.y + h[5]) / w)
    }
}
