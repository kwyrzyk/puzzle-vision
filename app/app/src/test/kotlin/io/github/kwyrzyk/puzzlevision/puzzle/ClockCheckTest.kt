package io.github.kwyrzyk.puzzlevision.puzzle

import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.Clock
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockDecoder
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockNotation
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockScan
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.DialReading
import io.github.kwyrzyk.puzzlevision.ui.components.verdict.VerdictKind
import io.github.kwyrzyk.puzzlevision.ui.result.Observation
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SCRAMBLE = "UR4+ DR2- DL1+ UL5- U3+ R0+ D6+ L2- ALL4- y2 U1+ R3- D5+ L0+ ALL2+"

class ClockCheckTest {
    private val plan = ClockScan().plan
    private val check = PuzzleCheck(Clock, ClockDecoder(), ClockStateView)

    /** The front and the back of the clock after [scramble]. */
    private fun captures(scramble: String) = Clock.fromScramble(
        scramble.split(" ").map { checkNotNull(ClockNotation.parseMove(it)) }
    ).let { clock ->
        plan.views.map { view ->
            view.patterns.first().cells.map { cell ->
                val hour = clock[cell].value
                DialReading(30.0 * hour, List(12) { if (it == hour) 0.0 else 1.0 })
            }
        }
    }

    private fun result(captures: List<List<DialReading>>) =
        check.decode(plan, captures).against(SCRAMBLE)

    @Test
    fun `captures of the plan decode to the scrambled clock`() {
        val done = result(captures(SCRAMBLE))
        assertEquals(VerdictKind.Match, done.verdict?.kind)
        assertEquals(listOf(9, 9), done.faces.map { it.cells.size })
    }

    @Test
    fun `scanned from the back warns about it`() {
        val done = result(captures(SCRAMBLE).reversed())
        assertEquals(VerdictKind.Warning, done.verdict?.kind)
        assertEquals(
            Observation(R.string.verdict_warning, listOf(R.string.issue_scan_from_back)),
            done.verdict?.observation
        )
    }

    @Test
    fun `the back scanned turned warns, or is impossible without the right scramble`() {
        val (front, back) = captures(SCRAMBLE)
        // Turned by 90 degrees clockwise: the dials move, the hands turn by 3 hours.
        val turned = listOf(6, 3, 0, 7, 4, 1, 8, 5, 2).map { idx ->
            val hour = (back[idx].hour.value + 3) % 12
            DialReading(30.0 * hour, List(12) { if (it == hour) 0.0 else 1.0 })
        }
        val decoded = check.decode(plan, listOf(front, turned))
        val right = decoded.against(SCRAMBLE)
        assertEquals(VerdictKind.Warning, right.verdict?.kind)
        assertEquals(
            Observation(R.string.verdict_probable_match, listOf(R.string.issue_scan_turned)),
            right.verdict?.observation
        )
        for (scramble in listOf(SCRAMBLE.replace("UL5-", "UL4-"), null)) {
            val done = decoded.against(scramble)
            assertEquals(VerdictKind.Impossible, done.verdict?.kind)
            assertEquals(
                listOf(R.string.clock_impossible_detail),
                done.verdict?.observation?.details
            )
        }
    }

    @Test
    fun `scrambled turned is a mismatch explained by it`() {
        // The scramble with the clock held turned by 90 degrees.
        val turned = "DR4+ DL2- UL1+ UR5- R3+ D0+ L6+ U2- ALL4- y2 L1+ U3- R5+ D0+ ALL2+"
        val done = result(captures(turned))
        assertEquals(VerdictKind.Mismatch, done.verdict?.kind)
        assertEquals(
            Observation(R.string.verdict_mismatch, listOf(R.string.issue_wrong_orientation)),
            done.verdict?.observation
        )
    }

    @Test
    fun `a wrong move lists its dials by face and number`() {
        val done = result(captures(SCRAMBLE.replace("UL5-", "UL4-")))
        assertEquals(VerdictKind.Mismatch, done.verdict?.kind)
        assertEquals(Observation(R.string.verdict_mismatch), done.verdict?.observation)
        // The block of UL and its corner on the other face; y2 comes later and swaps the faces.
        assertEquals(listOf("F3", "B1", "B2", "B4", "B5"), done.differences.map { it.cell })
    }
}
