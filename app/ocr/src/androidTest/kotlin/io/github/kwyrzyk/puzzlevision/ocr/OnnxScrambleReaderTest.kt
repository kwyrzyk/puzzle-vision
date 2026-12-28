package io.github.kwyrzyk.puzzlevision.ocr

import android.graphics.BitmapFactory
import androidx.test.platform.app.InstrumentationRegistry
import io.github.kwyrzyk.puzzlevision.core.ocr.OcrHints
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextDetector
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockEditRules
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockOcrHints
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3EditRules
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3OcrHints
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.opencv.android.OpenCVLoader

/** Reads parts of photos of the dataset, as the band of the camera screen cuts them. */
class OnnxScrambleReaderTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()

    @Before
    fun loadOpenCv() = check(OpenCVLoader.initLocal())

    private fun find(file: String, hints: OcrHints, lengths: IntRange) = runBlocking {
        val photo = instrumentation.context.assets.open(file).use(BitmapFactory::decodeStream)
        val reader = OnnxScrambleReader(instrumentation.targetContext)
        ScrambleTextDetector(reader, hints, lengths).detect(photo).map {
            it.moves.joinToString(" ")
        }
    }

    @Test
    fun aPrintedCubeScrambleIsRead() = assertEquals(
        listOf("U2 B U2 B2 F2 R2 B2 D U2 F2 D2 U' L F' L R B' U F' D"),
        find("band_cube3x3.jpg", Cube3x3OcrHints, Cube3x3EditRules.DEFAULT_LENGTH_RANGE)
    )

    @Test
    fun aPrintedClockScrambleIsRead() = assertEquals(
        listOf("UR6+ DR1- DL1+ UL1+ U1+ R3- D0+ L2+ ALL4+ y2 U1- R0+ D5+ L2+ ALL4-"),
        find("band_clock.jpg", ClockOcrHints, ClockEditRules.DEFAULT_LENGTH_RANGE)
    )

    @Test
    fun scramblesOfAnotherPuzzleAreNotFound() = assertEquals(
        emptyList<String>(),
        find("band_cube3x3.jpg", ClockOcrHints, ClockEditRules.DEFAULT_LENGTH_RANGE)
    )
}
