package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.ocr.RecordedReader
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextDetector
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class Cube3x3OcrHintsTest {
    @Test
    fun `every move is in the notation, once`() {
        for (move in Cube3x3OcrHints.moves) assertNotNull(Cube3x3Notation.parseMove(move), move)
        assertEquals(Cube3x3OcrHints.moves.size, Cube3x3OcrHints.moves.toSet().size)
    }

    @Test
    fun `a photographed scramble is read whole`() = runTest {
        val recording = javaClass.getResource("/recorded_lines.txt")!!.readText()
        val reader = RecordedReader(recording)
        val found = ScrambleTextDetector(
            reader,
            Cube3x3OcrHints,
            Cube3x3EditRules.DEFAULT_LENGTH_RANGE
        ).detect(Unit)
        assertEquals(listOf(reader.scramble), found.map { it.moves.joinToString(" ") })
    }
}
