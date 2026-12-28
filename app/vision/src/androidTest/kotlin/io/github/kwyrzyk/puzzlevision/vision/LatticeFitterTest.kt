package io.github.kwyrzyk.puzzlevision.vision

import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.OpenCVLoader
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.core.Scalar
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/** Medians of the random folds of notebook 3.2, at 300 px. */
private val EDGES = EdgeParams(3, 22.424, 2.207, 9, 0.00625, 0.1598)
private val SHAPES = ShapeLimits(0.18683, 0.00318, 0.00132, 0.00317, 0.16518)

private const val SIDE = 300

// Seams of about 4 px, as on the photos of notebook 3.2 at 300 px.
private const val STICKER = 66
private const val PITCH = 70
private const val START = 50

private val COLORS = listOf(
    Scalar(255.0, 255.0, 255.0),
    Scalar(0.0, 155.0, 72.0),
    Scalar(255.0, 88.0, 0.0),
    Scalar(0.0, 70.0, 173.0),
    Scalar(183.0, 18.0, 52.0),
    Scalar(255.0, 213.0, 0.0)
)

@RunWith(AndroidJUnit4::class)
class LatticeFitterTest {
    private val detector = LatticeFitter(EdgeRegions(EDGES, SHAPES), 2.119, 0.272)
    private val grid = ViewTemplate.grid(3)

    @Before
    fun loadOpenCv() {
        check(OpenCVLoader.initLocal())
    }

    /** A dark face with 3 x 3 stickers on a gray background. */
    private fun face(): Mat {
        val image = Mat(SIDE, SIDE, CvType.CV_8UC3, Scalar(120.0, 120.0, 120.0))
        val faceEnd = START + 3 * PITCH
        Imgproc.rectangle(
            image,
            Point(START - 10.0, START - 10.0),
            Point(faceEnd.toDouble(), faceEnd.toDouble()),
            Scalar(20.0, 20.0, 20.0),
            -1
        )
        for (idx in 0 until 9) {
            val x = START + idx % 3 * PITCH
            val y = START + idx / 3 * PITCH
            Imgproc.rectangle(
                image,
                Point(x.toDouble(), y.toDouble()),
                Point(x + STICKER - 1.0, y + STICKER - 1.0),
                COLORS[idx % COLORS.size],
                -1
            )
        }
        return image
    }

    @Test
    fun cellsOfAFaceInReadingOrder() {
        val detection = detector.detect(face(), grid)
        val centers = detection.cells.map { checkNotNull(it).center }
        centers.forEachIndexed { idx, center ->
            assertEquals(START + idx % 3 * PITCH + STICKER / 2.0, center.x, 4.0)
            assertEquals(START + idx / 3 * PITCH + STICKER / 2.0, center.y, 4.0)
        }
    }

    @Test
    fun turnedFaceKeepsItsTopRow() {
        for (degrees in 0..40 step 5) {
            val turn = Imgproc.getRotationMatrix2D(
                Point(SIDE / 2.0, SIDE / 2.0),
                degrees.toDouble(),
                1.0
            )
            val image = Mat().also {
                Imgproc.warpAffine(face(), it, turn, Size(SIDE.toDouble(), SIDE.toDouble()))
            }
            val centers = detector.detect(image, grid).cells.map {
                checkNotNull(it) { "no grid at $degrees degrees" }.center
            }
            val rows = centers.chunked(3).map { row -> row.map { it.y }.average() }
            assertTrue("rows at $degrees degrees", rows[0] < rows[1] && rows[1] < rows[2])
        }
    }

    @Test
    fun faceCutByTheBorder() {
        val image = face()
        val corner = START + 2 * PITCH - 2.0
        Imgproc.rectangle(
            image,
            Point(corner, corner),
            Point(SIDE - 1.0, SIDE - 1.0),
            Scalar(120.0, 120.0, 120.0),
            -1
        )
        val detection = detector.detect(image, grid)
        assertTrue(detection.cells.all { it == null })
    }

    @Test
    fun emptyImage() {
        val image = Mat(SIDE, SIDE, CvType.CV_8UC3, Scalar(120.0, 120.0, 120.0))
        assertTrue(detector.detect(image, grid).cells.all { it == null })
    }
}
