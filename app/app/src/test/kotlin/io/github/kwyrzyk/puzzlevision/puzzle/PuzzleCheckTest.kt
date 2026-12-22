package io.github.kwyrzyk.puzzlevision.puzzle

import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Decoder
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Notation
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Scan
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision.Cube3x3Vision
import io.github.kwyrzyk.puzzlevision.ui.components.verdict.VerdictKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val SCRAMBLE = "R2 U' F B2 L D2 R' U2 F' D L2 B U2 R2 F2 D' B2 L' U F2"

class PuzzleCheckTest {
    private val scan = Cube3x3Scan()
    private val setup = ScanSetup(
        scan,
        Cube3x3Vision(),
        SquareGuide,
        PuzzleCheck(Cube3x3, Cube3x3Decoder(), Cube3x3StateView),
        R.string.info_scan_3x3
    )

    /** Readings of every view of the plan for the cube after [scramble]. */
    private fun captures(scramble: String) = Cube3x3.fromScramble(
        scramble.split(" ").map { checkNotNull(Cube3x3Notation.parseMove(it)) }
    ).let { cube ->
        scan.plan.views.map { view ->
            view.patterns.first().cells.map { Cube3x3Decoder.STANDARD_PALETTE[cube[it].ordinal] }
        }
    }

    @Test
    fun `captures of the plan decode to the scrambled cube`() {
        val checked = setup.decode(captures(SCRAMBLE))
        assertEquals(VerdictKind.Match, checked.against(SCRAMBLE).verdict?.kind)
    }

    @Test
    fun `another scramble is compared without scanning again`() {
        val checked = setup.decode(captures(SCRAMBLE))
        assertEquals(VerdictKind.Mismatch, checked.against("$SCRAMBLE R").verdict?.kind)
        assertEquals(VerdictKind.Match, checked.against(SCRAMBLE).verdict?.kind)
    }

    @Test
    fun `no or an invalid scramble shows the read state only`() {
        val checked = setup.decode(captures(SCRAMBLE))
        assertNull(checked.against(null).verdict)
        assertNull(checked.against("R Q").verdict)
    }
}
