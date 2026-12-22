package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.ocr.RecordedReader
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextDetector
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test

class ClockOcrHintsTest {
    @Test
    fun `every move is in the notation, once`() {
        for (move in ClockOcrHints.moves) assertNotNull(ClockNotation.parseMove(move), move)
        assertEquals(ClockOcrHints.moves.size, ClockOcrHints.moves.toSet().size)
    }

    @Test
    fun `a photographed scramble is read whole`() = runTest {
        val recording = javaClass.getResource("/recorded_lines.txt")!!.readText()
        val reader = RecordedReader(recording)
        val found = ScrambleTextDetector(
            reader,
            ClockOcrHints,
            ClockEditRules.DEFAULT_LENGTH_RANGE
        ).detect(Unit)
        assertEquals(listOf(reader.scramble), found.map { it.moves.joinToString(" ") })
    }
}
