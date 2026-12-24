package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.scan.DetectedCell
import io.github.kwyrzyk.puzzlevision.core.scan.FrameReading
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.core.scan.ViewReading
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private val GRID = ViewTemplate.grid(3)

/** Hours of one face of [state]. */
private fun face(state: ClockState, face: ClockFace) =
    (0 until DIALS_PER_FACE).map { reading(state[Cell(face, it)].value) }

private fun frame(timeMs: Long, readings: List<DialReading>): FrameReading<DialReading> {
    val cells = GRID.centers.map { DetectedCell(listOf(it), it) }
    return FrameReading(timeMs, ViewReading(ViewDetection(GRID, cells), readings))
}

class ClockScanTest {
    private val state = scrambled()
    private val front = face(state, ClockFace.FRONT)

    @Test
    fun `plan shows the front, then the back after a turn to the right`() {
        val views = ClockScan().plan.views
        assertEquals(listOf(null, 0.0), views.map { it.arrival })
        val cells = views.flatMap { it.patterns.single().cells }
        val all = ClockFace.entries.flatMap { face ->
            (0 until DIALS_PER_FACE).map { Cell(face, it) }
        }
        assertEquals(all, cells)
    }

    @Test
    fun `the same face held turned is a duplicate`() {
        for (turned in rotations(state)) {
            assertTrue(SameHours.isDuplicate(face(turned, ClockFace.FRONT), front, GRID))
        }
    }

    @Test
    fun `the other face or one other hour is not a duplicate`() {
        assertFalse(SameHours.isDuplicate(face(state, ClockFace.BACK), front, GRID))
        val changed = front.dropLast(1) + reading((front.last().hour.value + 1) % HOURS)
        assertFalse(SameHours.isDuplicate(changed, front, GRID))
    }

    @Test
    fun `hands at 12 do not drift between 359 and 1 degrees`() {
        val tracker = DialTracker(driftLimit = 5.0)
        val angles = listOf(359.0, 1.0, 358.0)
        angles.forEachIndexed { idx, angle ->
            tracker.add(frame(100L * idx, List(9) { reading(0).copy(angle = angle) }))
        }
        assertTrue(tracker.isStable())
        assertEquals(359.0, tracker.result().first().angle, 1e-9)
        assertEquals(Hour(0), tracker.result().first().hour)
    }

    @Test
    fun `a hand turned over the limit is not stable`() {
        val tracker = DialTracker(driftLimit = 5.0)
        tracker.add(frame(0, front))
        tracker.add(frame(100, front.map { it.copy(angle = it.angle + 6) }))
        assertFalse(tracker.isStable())
    }

    @Test
    fun `default params are read from the file`() {
        assertEquals(ClockScanParams(300, 200, 0.2, 5.0), ClockScanParams.default())
    }
}
