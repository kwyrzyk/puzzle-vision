package io.github.kwyrzyk.puzzlevision.vision

import io.github.kwyrzyk.puzzlevision.core.math.median
import io.github.kwyrzyk.puzzlevision.core.scan.DetectedCell
import io.github.kwyrzyk.puzzlevision.core.scan.Measure
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import org.opencv.core.Mat
import org.opencv.core.MatOfPoint
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point as CvPoint
import org.opencv.imgproc.Imgproc

/** What gives the direction of the grid, modulo 90 degrees. */
enum class GridDirection {
    /** Rectangles around the cells. */
    SIDES,

    /** Steps between neighbouring cells: round cells have no sides. */
    NEIGHBOURS
}

/**
 * Strict mode: every cell of an n x n grid template must be a region. Regions of a similar
 * size give the direction and the pitch of the grid; those at its nodes are the cells.
 */
class LatticeFitter(
    private val regions: RegionSegmenter,
    /** Largest area ratio of two cells. */
    private val sizeRatio: Double,
    /** Largest distance of a cell from its node, in pitches. */
    private val tolerance: Double,
    private val direction: GridDirection = GridDirection.SIDES
) : ViewDetector {
    override fun detect(image: Mat, template: ViewTemplate): ViewDetection {
        val size = sqrt(template.cellCount.toDouble()).roundToInt()
        require(template.centers == ViewTemplate.grid(size).centers) { "not a grid template" }
        val segmented = regions.segmentMeasured(image)
        val found = segmented.regions.map(::Region)
        val best = lattice(found, size)
        val nodes = best?.nodes?.takeIf { it.size == size * size }
        val cells = (0 until template.cellCount).map { idx ->
            nodes?.get(idx % size to idx / size)?.let { DetectedCell(it.outline, it.boxCenter) }
        }
        return ViewDetection(template, cells, found.map { it.boxCenter }) {
            segmented.measures + Measure("cells", (best?.nodes?.size ?: 0).toDouble()) +
                best?.measures().orEmpty()
        }
    }

    private inner class Lattice(
        /** Regions at the nodes (column, row). */
        val nodes: Map<Pair<Int, Int>, Region>,
        val anchor: Region,
        /** In pitches from the anchor. */
        val coords: Map<Region, Point>,
        val pitch: Double,
        val angle: Double
    ) {
        fun measures(): List<Measure> {
            val areas = nodes.values.map { it.area / anchor.area }
            return listOf(
                Measure("size_ratio", areas.maxOf { maxOf(it, 1 / it) }, sizeRatio),
                Measure(
                    "tolerance",
                    nodes.values.maxOf {
                        coords.getValue(it).offNode()
                    },
                    tolerance
                ),
                Measure("pitch_px", pitch),
                Measure("angle_deg", Math.toDegrees(angle))
            )
        }
    }

    /** The lattice with the most regions at its nodes, then the largest; null if none. */
    private fun lattice(found: List<Region>, size: Int): Lattice? {
        val need = size * size
        if (found.size < need) return null
        var best: Lattice? = null
        var bestScore = 0 to 0.0
        for (anchor in found) {
            val similar = found.filter { abs(ln(it.area / anchor.area)) < ln(sizeRatio) }
            if (similar.size < need) continue
            val angles = when (direction) {
                GridDirection.SIDES -> similar.map { it.angle }
                GridDirection.NEIGHBOURS -> similar.map { it.angleToNearest(similar) }
            }
            // The angles repeat every 90 degrees: the mean of 4 x angle.
            val angle = atan2(angles.sumOf { sin(4 * it) }, angles.sumOf { cos(4 * it) }) / 4
            val local = similar.associateWith { it.rotated(angle) }
            val pitch = similar.map { a ->
                similar.filter {
                    it !== a
                }.minOf { local.getValue(a) distanceTo local.getValue(it) }
            }.median()
            // Nested outlines of one region share a center.
            if (pitch <= 0) continue
            val origin = local.getValue(anchor)
            val coords = similar.associateWith { c ->
                val p = local.getValue(c)
                Point((p.x - origin.x) / pitch, (p.y - origin.y) / pitch)
            }
            val near = similar.filter { coords.getValue(it).offNode() < tolerance }
            for (dx in -(size - 1)..0) {
                for (dy in -(size - 1)..0) {
                    // Of two regions at a node, the one nearer to it.
                    val nodes = near.groupBy { coords.getValue(it).node(dx, dy) }
                        .filterKeys { (col, row) -> col in 0 until size && row in 0 until size }
                        .mapValues { (_, at) -> at.minBy { coords.getValue(it).offNode() } }
                    val score = nodes.size to nodes.values.sumOf { it.area }
                    if (compareValuesBy(score, bestScore, { it.first }, { it.second }) > 0) {
                        bestScore = score
                        best = Lattice(nodes, anchor, coords, pitch, angle)
                    }
                }
            }
        }
        return best
    }
}

private class Region(val outline: List<Point>) {
    val area: Double
    val center: Point

    /** Of the smallest rectangle around the outline, radians. */
    val angle: Double

    /** Center of the bounding box, as the cell's position between frames. */
    val boxCenter = Point(
        (outline.minOf { it.x } + outline.maxOf { it.x }) / 2,
        (outline.minOf { it.y } + outline.maxOf { it.y }) / 2
    )

    init {
        val points = outline.map { CvPoint(it.x, it.y) }.toTypedArray()
        val contour = MatOfPoint(*points)
        val curve = MatOfPoint2f(*points)
        val rect = Imgproc.minAreaRect(curve)
        area = Imgproc.contourArea(contour)
        center = Point(rect.center.x, rect.center.y)
        angle = Math.toRadians(rect.angle)
        contour.release()
        curve.release()
    }

    fun angleToNearest(others: List<Region>): Double {
        val nearest = others.filter { it !== this }.minBy { it.center distanceTo center }.center
        return atan2(nearest.y - center.y, nearest.x - center.x)
    }

    fun rotated(angle: Double) = Point(
        cos(angle) * center.x + sin(angle) * center.y,
        -sin(angle) * center.x + cos(angle) * center.y
    )
}

private fun Point.offNode() = hypot(x - x.roundToInt(), y - y.roundToInt())

private fun Point.node(dx: Int, dy: Int) = x.roundToInt() - dx to y.roundToInt() - dy
