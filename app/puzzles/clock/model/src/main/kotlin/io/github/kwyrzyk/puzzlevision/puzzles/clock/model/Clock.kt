package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScanIssue
import io.github.kwyrzyk.puzzlevision.core.scramble.Notation

/** The Rubik's Clock, scrambled and scanned with 12 at the top, the front first. */
object Clock : PuzzleDefinition<ClockState, ClockFace, ClockMove, Hour> {
    override val id = PuzzleId("clock")
    override val notation: Notation<ClockMove> = ClockNotation

    override fun solved() = ClockState(List(DIALS) { SOLVED_HOUR })

    /** Only as read: the hands point to 12 from the start, so another orientation may be an error. */
    override fun symmetries(state: ClockState) = listOf(state.copy())

    override fun issues(scanned: ClockState, expected: ClockState): Set<ScanIssue> {
        val turns = 0 until QUARTERS
        // Without a wrong scramble first, so the simplest reason wins.
        for (scramble in turns) {
            for ((sides, fromBack) in listOf(scanned to false, scanned.flipped() to true)) {
                for (front in turns) {
                    for (back in turns) {
                        val state = sides.scannedTurned(front, back).scrambledTurned(scramble)
                        if (state != expected) continue
                        return setOfNotNull(
                            ScanIssue.SCAN_TURNED.takeIf { front > 0 || back > 0 },
                            ScanIssue.SCAN_FROM_BACK.takeIf { fromBack },
                            ScanIssue.WRONG_ORIENTATION.takeIf { scramble > 0 }
                        )
                    }
                }
            }
        }
        return emptySet()
    }
}
