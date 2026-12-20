package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.OpenCVLoader
import org.opencv.core.Mat
import org.opencv.core.MatOfByte
import org.opencv.imgcodecs.Imgcodecs
import org.opencv.imgproc.Imgproc

/** An annotated dial, center in px of the cut. */
@Serializable
private data class Dial(val hour: Int, val x: Double, val y: Double)

private val SIDES = listOf("front", "back")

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
    fun clockCutByTheBorderIsNotFound() {
        assertTrue(vision.detector.detect(image("cut"), grid).cells.all { it == null })
    }
}
