package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.kwyrzyk.puzzlevision.core.color.HsvConeColor
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3ScanParams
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

/** An annotated sticker, center in px of the cut. */
@Serializable
private data class Sticker(val color: String, val x: Double, val y: Double)

private val LIGHTNESS_WEIGHT = Cube3x3ScanParams.default().lightnessWeight

/** The palette of notebook 3.1. */
private val PALETTE = mapOf(
    "white" to HsvConeColor(listOf(0.004, 0.033, 0.888)),
    "red" to HsvConeColor(listOf(0.856, 0.034, 0.753)),
    "green" to HsvConeColor(listOf(-0.600, 0.567, 0.720)),
    "yellow" to HsvConeColor(listOf(0.419, 0.697, 0.882)),
    "orange" to HsvConeColor(listOf(0.806, 0.279, 0.941)),
    "blue" to HsvConeColor(listOf(-0.794, -0.459, 0.694))
)

/**
 * Cuts of the dataset photos at 300 px, around the annotated face outline with a margin of 15 %
 * of its side: a stickerless cube (cube_0001, green), a stickered one (cube_0026, white); the face cut by
 * 15 % on each side (cube_0002, orange).
 */
@RunWith(AndroidJUnit4::class)
class Cube3x3VisionTest {
    private val vision = Cube3x3Vision()
    private val grid = ViewTemplate.grid(3)
    private val assets = InstrumentationRegistry.getInstrumentation().context.assets

    @Before
    fun loadOpenCv() {
        check(OpenCVLoader.initLocal())
    }

    private fun image(name: String): Mat {
        val bytes = assets.open("faces/$name.jpg").use { it.readBytes() }
        val image = Imgcodecs.imdecode(MatOfByte(*bytes), Imgcodecs.IMREAD_COLOR)
        return image.also { Imgproc.cvtColor(it, it, Imgproc.COLOR_BGR2RGB) }
    }

    private fun stickers(name: String): List<Sticker> =
        Json.decodeFromString(assets.open("faces/$name.json").use { it.reader().readText() })

    @Test
    fun cellsAreTheAnnotatedStickers() {
        for (name in listOf("stickerless", "stickered")) {
            val annotated = stickers(name).map { Point(it.x, it.y) }
            val cells = vision.detector.detect(image(name), grid).cells
            val matched = cells.map { cell ->
                val center = checkNotNull(cell) { "$name: no grid" }.center
                annotated.indices.minBy { annotated[it] distanceTo center }.also {
                    assertTrue("$name: cell off its sticker", annotated[it] distanceTo center < 20)
                }
            }
            assertEquals("$name: two cells on one sticker", 9, matched.toSet().size)
        }
    }

    @Test
    fun colorsAreTheAnnotatedOnes() {
        for (name in listOf("stickerless", "stickered")) {
            val image = image(name)
            val annotated = stickers(name)
            val detection = vision.detector.detect(image, grid)
            val colors = vision.reader.read(image, detection)
            detection.cells.zip(colors) { cell, color ->
                val center = checkNotNull(cell).center
                val sticker = annotated.minBy { Point(it.x, it.y) distanceTo center }
                val nearest = PALETTE.minBy {
                    it.value.distanceTo(checkNotNull(color), LIGHTNESS_WEIGHT)
                }.key
                assertEquals("$name: color at ${sticker.x}, ${sticker.y}", sticker.color, nearest)
            }
        }
    }

    @Test
    fun faceCutBelowItsSideIsNotFound() {
        assertTrue(vision.detector.detect(image("cut"), grid).cells.all { it == null })
    }
}
