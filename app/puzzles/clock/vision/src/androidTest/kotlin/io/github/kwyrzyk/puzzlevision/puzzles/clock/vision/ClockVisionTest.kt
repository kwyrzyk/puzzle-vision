package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.kwyrzyk.puzzlevision.core.color.HsvConeColor
import io.github.kwyrzyk.puzzlevision.core.scan.DetectedCell
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import io.github.kwyrzyk.puzzlevision.vision.PixelSpace
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.OpenCVLoader
import org.opencv.core.Core
import org.opencv.core.Mat
import org.opencv.core.MatOfByte
import org.opencv.core.MatOfPoint2f
import org.opencv.core.Point as CvPoint
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc

/** An annotated dial, center in px of the cut. */
@Serializable
private data class Dial(val hour: Int, val x: Double, val y: Double)

private val SIDES = listOf("front", "back")

/** px of an image. */
private const val SIDE = 300

/**
 * Cuts of the dataset photos of cube_0001 at 300 px, around the annotated dials with a margin of
 * 15 % of their side; "cut" is the front cut by 15 % on each side.
 */
@RunWith(AndroidJUnit4::class)
class ClockVisionTest {
    private val vision = ClockVision()
    private val grid = ViewTemplate.grid(3)
    private val assets = InstrumentationRegistry.getInstrumentation().context.assets

    @Before
    fun loadOpenCv() {
        check(OpenCVLoader.initLocal())
    }

    private fun image(name: String): Mat {
        val bytes = assets.open("sides/$name.jpg").use { it.readBytes() }
        val image = Imgcodecs.imdecode(MatOfByte(*bytes), Imgcodecs.IMREAD_COLOR)
        return image.also { Imgproc.cvtColor(it, it, Imgproc.COLOR_BGR2RGB) }
    }

    /** In reading order. */
    private fun dials(name: String): List<Dial> =
        Json.decodeFromString(assets.open("sides/$name.json").use { it.reader().readText() })

    @Test
    fun cellsAreTheAnnotatedDialsInOrder() {
        for (name in SIDES) {
            val cells = vision.detector.detect(image(name), grid).cells
            cells.zip(dials(name)) { cell, dial ->
                val center = checkNotNull(cell) { "$name: no grid" }.center
                // px; a dial has a radius of about 25.
                assertEquals("$name: dial $dial", 0.0, center distanceTo Point(dial.x, dial.y), 5.0)
            }
        }
    }

    @Test
    fun gridWithADialOffItsPlaceIsRejected() {
        // px; 0.15 of the radius with hour marks is about 5.
        for ((shift, accepted) in listOf(3.0 to true, 8.0 to false)) {
            val detector = RegularGrid(
                { _, template ->
                    val cells = template.centers.mapIndexed { idx, at ->
                        val x = 60.0 + 70 * at.x + if (idx == 0) shift else 0.0
                        dial(Point(x, 60.0 + 70 * at.y))
                    }
                    ViewDetection(template, cells)
                },
                maxShift = 0.15,
                diskShare = 0.693
            )
            val cells = detector.detect(Mat(), grid).cells
            assertEquals("$shift px", accepted, cells.all { it != null })
        }
    }

    /** Round, with a radius of 23 px. */
    private fun dial(center: Point): DetectedCell {
        val outline = (0 until 360 step 10).map { Math.toRadians(it.toDouble()) }
            .map { Point(center.x + 23 * cos(it), center.y + 23 * sin(it)) }
        return DetectedCell(outline, center)
    }

    private fun hours(image: Mat, detection: ViewDetection): List<Int?> =
        vision.reader.read(image, detection).map { it?.hour?.value }

    @Test
    fun hoursAreTheAnnotatedOnes() {
        for (name in SIDES) {
            val image = image(name)
            val expected = dials(name).map { it.hour }
            assertEquals(name, expected, hours(image, vision.detector.detect(image, grid)))
        }
    }

    @Test
    fun handsAreReadInAnotherColorSpace() {
        val profile = HandProfile(HandParams(disk = 0.8, bandInner = 0.35, bandOuter = 0.85))
        val reader = HandReader(profile, diskShare = 0.693, PixelSpace(HsvConeColor::fromRgb))
        for (name in SIDES) {
            val image = image(name)
            val readings = reader.read(image, vision.detector.detect(image, grid))
            assertEquals(name, dials(name).map { it.hour }, readings.map { it?.hour?.value })
        }
    }

    /** The corners of the image moved to [corners], from the top left one clockwise. */
    private fun moved(corners: List<CvPoint>): Mat {
        val side = SIDE.toDouble()
        val from =
            listOf(CvPoint(), CvPoint(side, 0.0), CvPoint(side, side), CvPoint(0.0, side))
        return Imgproc.getPerspectiveTransform(
            MatOfPoint2f(*from.toTypedArray()),
            MatOfPoint2f(*corners.toTypedArray())
        )
    }

    private fun DetectedCell.moved(transform: Mat): DetectedCell {
        val points = MatOfPoint2f(*outline.map { CvPoint(it.x, it.y) }.toTypedArray())
        Core.perspectiveTransform(points, points, transform)
        val outline = points.toList().map { Point(it.x, it.y) }
        val center = Point(
            (outline.minOf { it.x } + outline.maxOf { it.x }) / 2,
            (outline.minOf { it.y } + outline.maxOf { it.y }) / 2
        )
        return DetectedCell(outline, center)
    }

    @Test
    fun hoursDoNotDependOnATurnOrATilt() {
        // Turned by 20 degrees; tilted back, the top edge 16 % shorter.
        val turned = listOf(58 to -42, 342 to 58, 242 to 342, -42 to 242)
        val tilted = listOf(24 to 15, 276 to 15, 300 to 300, 0 to 300)
        for (corners in listOf(turned, tilted)) {
            val move = moved(corners.map { (x, y) -> CvPoint(x.toDouble(), y.toDouble()) })
            for (name in SIDES) {
                val image = image(name)
                val cells = vision.detector.detect(image, grid).cells.map { it?.moved(move) }
                val seen = Mat()
                Imgproc.warpPerspective(image, seen, move, image.size())
                val expected = dials(name).map { it.hour }
                assertEquals("$name at $corners", expected, hours(seen, ViewDetection(grid, cells)))
            }
        }
    }

    @Test
    fun clockCutByTheBorderIsNotFound() {
        assertTrue(vision.detector.detect(image("cut"), grid).cells.all { it == null })
    }
}
