package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScanIssue
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import io.github.kwyrzyk.puzzlevision.core.verify.Verdict
import io.github.kwyrzyk.puzzlevision.core.verify.verdict
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The pins of each letter group after a quarter turn of the clock clockwise. */
private val QUARTER_TURN = mapOf(
    "UL" to "UR", "UR" to "DR", "DR" to "DL", "DL" to "UL",
    "U" to "R", "R" to "D", "D" to "L", "L" to "U", "ALL" to "ALL"
)

/** The moves done with the clock held turned by [quarters]; after y2 the other way. */
private fun heldTurned(scramble: String, quarters: Int): String {
    var turns = quarters
    return scramble.split(" ").joinToString(" ") { move ->
        if (move == "y2") {
            turns = -turns
            return@joinToString move
        }
        val letters = move.takeWhile { it.isLetter() }
        val turned = (0 until turns.mod(4)).fold(letters) { pins, _ -> QUARTER_TURN.getValue(pins) }
        turned + move.removePrefix(letters)
    }
}

class ClockVerdictTest {
    private val expected = scrambled()

    private fun verdictOf(scanned: ClockState) = verdict(Clock, Decoded.Read(scanned), expected)

    private fun issuesOf(scanned: ClockState) = (verdictOf(scanned) as Verdict.Mismatch).issues

    @Test
    fun `only the scan as the scramble says is a match`() {
        assertEquals(Verdict.Match(expected), verdictOf(expected))
    }

    @Test
    fun `scanned turned or from the back is a warning, shown as read`() {
        val turned = setOf(ScanIssue.SCAN_TURNED)
        val back = setOf(ScanIssue.SCAN_FROM_BACK)
        for (scanned in rotations(expected).drop(1)) {
            assertEquals(Verdict.Warning(scanned, turned), verdictOf(scanned))
            val flipped = scanned.flipped()
            assertEquals(Verdict.Warning(flipped, turned + back), verdictOf(flipped))
        }
        val flipped = expected.flipped()
        assertEquals(Verdict.Warning(flipped, back), verdictOf(flipped))
    }

    @Test
    fun `each side scanned at its own angle is a warning`() {
        for (front in 0..3) {
            for (back in 0..3) {
                if (front == 0 && back == 0) continue
                val scanned = expected.scannedTurned(front, back)
                val warning = Verdict.Warning(scanned, setOf(ScanIssue.SCAN_TURNED))
                assertEquals(warning, verdictOf(scanned))
            }
        }
    }

    @Test
    fun `corners that disagree are impossible`() {
        val corner = Cell(ClockFace.FRONT, 0)
        val misread = expected.copy().also { it[corner] = Hour((it[corner].value + 1) % HOURS) }
        assertEquals(Verdict.Impossible, verdictOf(misread))
        val wrongMove = scrambled(SCRAMBLE.replace("DR4-", "DR5-"))
        assertEquals(Verdict.Impossible, verdictOf(wrongMove.scannedTurned(0, 1)))
    }

    @Test
    fun `scrambled held turned is a mismatch, recognized also scanned turned or from the back`() {
        val wrong = ScanIssue.WRONG_ORIENTATION
        for (quarters in 1..3) {
            val scrambled = scrambled(heldTurned(SCRAMBLE, quarters))
            assertEquals(setOf(wrong), issuesOf(scrambled))
            assertEquals(setOf(ScanIssue.SCAN_FROM_BACK, wrong), issuesOf(scrambled.flipped()))
            for (scanned in rotations(scrambled).drop(1)) {
                assertEquals(setOf(ScanIssue.SCAN_TURNED, wrong), issuesOf(scanned))
            }
        }
    }

    @Test
    fun `a mismatch is shown as read`() {
        val wrongMove = scrambled(SCRAMBLE.replace("DR4-", "DR5-"))
        for (scanned in rotations(wrongMove) + wrongMove.flipped()) {
            assertEquals(scanned, (verdictOf(scanned) as Verdict.Mismatch).scanned)
        }
    }

    @Test
    fun `a move by one hour too much is a mismatch with its dials`() {
        val scanned = scrambled(SCRAMBLE.replace("DR4-", "DR5-"))
        val mismatch = verdictOf(scanned) as Verdict.Mismatch
        assertEquals(scanned, mismatch.scanned)
        assertEquals(emptySet<ScanIssue>(), mismatch.issues)
        // The block of the pin and the back of its corner.
        assertEquals(5, mismatch.differences.size)
    }
}
