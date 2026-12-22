package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScanIssue
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import io.github.kwyrzyk.puzzlevision.core.verify.Verdict
import io.github.kwyrzyk.puzzlevision.core.verify.verdict
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val SCRAMBLE = "B' L' U2 F R2 F2 L2 U' L' U' D' F R U' B' F R2 F' L' F' U D' F' B2 R"

class Cube3x3VerdictTest {
    private fun scrambled(text: String = SCRAMBLE) =
        Cube3x3.fromScramble((ScrambleText.parse(text, Cube3x3Notation) as ParseResult.Valid).moves)

    private val expected = scrambled()

    private fun verdictOf(scanned: Cube3x3State) = verdict(Cube3x3, Decoded.Read(scanned), expected)

    /** [state] with colors [a] and [b] exchanged on every sticker. */
    private fun swapped(state: Cube3x3State, a: Cube3x3Face, b: Cube3x3Face) = Cube3x3State(
        FACELETS.map {
            state[it].let { c ->
                if (c ==
                    a
                ) {
                    b
                } else if (c == b) {
                    a
                } else {
                    c
                }
            }
        }
    )

    @Test
    fun `the expected state held in any rotation is a match`() {
        for (scanned in Cube3x3.symmetries(expected)) {
            assertEquals(Verdict.Match(expected), verdictOf(scanned))
        }
    }

    @Test
    fun `another color scheme is a warning`() {
        val japanese = swapped(Cube3x3.symmetries(expected)[7], Cube3x3Face.D, Cube3x3Face.B)
        assertEquals(
            Verdict.Warning(expected, setOf(ScanIssue.COLOR_SCHEME_OR_ORIENTATION)),
            verdictOf(japanese)
        )
    }

    @Test
    fun `scrambled held otherwise is a warning`() {
        // The scramble done with the cube held turned by y: F of the notation is turned as R.
        val held = SCRAMBLE.map { mapOf('F' to 'R', 'R' to 'B', 'B' to 'L', 'L' to 'F')[it] ?: it }
        val scanned = scrambled(held.joinToString(""))
        assertTrue(scanned != expected)
        assertTrue(verdictOf(scanned) is Verdict.Warning)
    }

    @Test
    fun `a wrong scramble is a mismatch with its differences`() {
        val scanned = scrambled("$SCRAMBLE U")
        val mismatch = verdictOf(scanned) as Verdict.Mismatch
        assertEquals(scanned, mismatch.scanned)
        assertEquals(scanned.differences(expected), mismatch.differences)
        assertTrue(mismatch.differences.none { it.index == 4 })
        assertTrue(mismatch.differences.all { it.face == Cube3x3Face.U || it.index < 3 })
    }

    @Test
    fun `a wrong scramble held in another rotation is a mismatch`() {
        val scanned = Cube3x3.symmetries(scrambled("$SCRAMBLE U"))[7]
        assertTrue(scanned.defects().isNotEmpty())
        assertTrue(verdictOf(scanned) is Verdict.Mismatch)
    }

    @Test
    fun `an impossible decoding stays impossible`() {
        assertEquals(Verdict.Impossible, verdict(Cube3x3, Decoded.Impossible, expected))
    }

    @Test
    fun `colors are renamed by the centers`() {
        val renamed = swapped(expected, Cube3x3Face.U, Cube3x3Face.R)
        assertEquals(Cube3x3Face.R, renamed[Cell(Cube3x3Face.U, 4)])
        assertEquals(expected, Cube3x3.withoutScheme(renamed))
    }
}
