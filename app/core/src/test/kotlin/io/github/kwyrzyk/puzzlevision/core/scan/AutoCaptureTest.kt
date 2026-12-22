package io.github.kwyrzyk.puzzlevision.core.scan

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState.Captured
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState.Complete
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState.Duplicate
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState.Holding
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState.Searching
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

private enum class Side { A, B }

/** Five cells on a circle, as a pentagon face: not a grid, 5 turns. */
private val PENTAGON = ViewTemplate(
    centers = (0 until 5).map { Point(cos(2 * PI * it / 5), sin(2 * PI * it / 5)) },
    turns = (0 until 5).map { k -> (0 until 5).map { (it + k) % 5 } },
    neighbours = (0 until 5).map { it to (it + 1) % 5 }
)
private val PITCH = PENTAGON.pitch(PENTAGON.centers)

private val distance = ReadingMetric<Double> { a, b -> abs(a - b) }

private class MedianTracker : ReadingTracker<Double>(distance, driftLimit = 0.1) {
    override fun combine(values: List<Double>) = values.sorted()[values.size / 2]
}

private object PentagonScan : PuzzleScan<Side, Double> {
    override val plan = ScanPlan(
        Side.entries.map { side ->
            ViewSpec(listOf(ViewPattern(PENTAGON, (0 until 5).map { Cell(side, it) })))
        }
    )
    override val duplicateRule = MaxDistanceDuplicate(distance, limit = 0.2)
    override val holdMs = 300L

    override fun readingTracker() = MedianTracker()

    override fun stabilityTrackers() =
        listOf(CellTracker<Double>(motionLimit = 0.2), GapTracker(maxGapMs = 200))
}

private val FACE_A = listOf(1.0, 2.0, 3.0, 4.0, 5.0)
private val FACE_B = listOf(6.0, 7.0, 8.0, 9.0, 10.0)

private fun cell(center: Point) = DetectedCell(listOf(center), center)

/** Cells in the order of [order]; [shift]: in pitches, to the right. */
private fun frame(
    timeMs: Long,
    readings: List<Double>,
    shift: Double = 0.0,
    order: List<Int> = readings.indices.toList()
): FrameReading<Double> {
    val cells = order.map { PENTAGON.centers[it] }.map { cell(Point(it.x + shift * PITCH, it.y)) }
    val view = ViewReading(ViewDetection(PENTAGON, cells), order.map(readings::get))
    return FrameReading(timeMs, view)
}

/** The first cell not found. */
private fun incomplete(timeMs: Long): FrameReading<Double> {
    val cells = listOf(null) + PENTAGON.centers.drop(1).map(::cell)
    return FrameReading(
        timeMs,
        ViewReading(
            ViewDetection(PENTAGON, cells),
            listOf(null) + FACE_A.drop(1)
        )
    )
}

class AutoCaptureTest {
    private val capture = AutoCapture(PentagonScan)

    private fun hold(fromMs: Long, readings: List<Double>): List<CaptureState> =
        (0..3).map { capture.onFrame(frame(fromMs + 100L * it, readings)) }

    @Test
    fun `grid turns clockwise and has a unit pitch`() {
        val grid = ViewTemplate.grid(3)
        assertEquals(listOf(6, 3, 0, 7, 4, 1, 8, 5, 2), grid.turns[1])
        assertEquals(4, grid.turns.size)
        assertEquals(1.0, grid.pitch(grid.centers))
    }

    @Test
    fun `view held still is captured after the hold`() {
        val states = hold(0, FACE_A)
        assertEquals(listOf(Holding(0f), Holding(1 / 3f), Holding(2 / 3f), Captured(0)), states)
        assertEquals(listOf(FACE_A), capture.captures)
    }

    @Test
    fun `incomplete frame does not start a hold`() {
        assertEquals(Searching, capture.onFrame(incomplete(0)))
        assertEquals(Holding(0f), capture.onFrame(frame(100, FACE_A)))
    }

    @Test
    fun `motion over the limit starts the hold again`() {
        capture.onFrame(frame(0, FACE_A))
        capture.onFrame(frame(100, FACE_A))
        assertEquals(Holding(0f), capture.onFrame(frame(200, FACE_A, shift = 0.3)))
        assertEquals(Holding(1 / 3f), capture.onFrame(frame(300, FACE_A, shift = 0.4)))
    }

    @Test
    fun `slow motion adds up over the hold at any frame rate`() {
        for (stepMs in listOf(33L, 100L)) {
            val capture = AutoCapture(PentagonScan)
            // 1 pitch per second.
            val states = (0L..1000L step stepMs).map {
                capture.onFrame(frame(it, FACE_A, shift = it / 1000.0))
            }
            assertEquals(emptyList<CaptureState>(), states.filterIsInstance<Captured>())
        }
    }

    @Test
    fun `drift of a reading starts the hold again`() {
        capture.onFrame(frame(0, FACE_A))
        val drifted = listOf(1.5) + FACE_A.drop(1)
        assertEquals(Holding(0f), capture.onFrame(frame(100, drifted)))
    }

    @Test
    fun `cells keep their index when the segmentation reorders them`() {
        capture.onFrame(frame(0, FACE_A))
        assertEquals(
            Holding(1 / 3f),
            capture.onFrame(frame(100, FACE_A, order = listOf(2, 0, 4, 1, 3)))
        )
        capture.onFrame(frame(200, FACE_A))
        capture.onFrame(frame(300, FACE_A))
        assertEquals(listOf(FACE_A), capture.captures)
    }

    @Test
    fun `short gap keeps the hold, a long one ends it`() {
        capture.onFrame(frame(0, FACE_A))
        capture.onFrame(frame(100, FACE_A))
        assertEquals(Holding(1 / 3f), capture.onFrame(incomplete(250)))
        assertEquals(Searching, capture.onFrame(incomplete(301)))
    }

    @Test
    fun `each frame tells the values it is judged by, with their limits`() {
        capture.onFrame(frame(0, FACE_A))
        capture.onFrame(frame(100, FACE_A, shift = 0.3))
        val measures = capture.measures.associateBy { it.name }
        assertEquals(setOf("drift", "motion", "max_gap_ms", "hold_ms"), measures.keys)
        assertEquals(0.3, measures.getValue("motion").value, 1e-9)
        assertEquals(0.2, measures.getValue("motion").limit)
        assertEquals("motion=0.300/0.200", measures.getValue("motion").toString())
        hold(1000, FACE_A)
        hold(2000, FACE_A)
        assertEquals(0.0, capture.measures.single { it.name == "dedup" }.value)
    }

    @Test
    fun `turned view captured before is a duplicate`() {
        hold(0, FACE_A)
        val turned = PENTAGON.turns[2].map { FACE_A[it] }
        assertEquals(Duplicate(0), hold(1000, turned).last())
        assertEquals(listOf(FACE_A), capture.captures)
    }

    @Test
    fun `complete after every view of the plan, until reset`() {
        hold(0, FACE_A)
        assertEquals(Captured(1), hold(1000, FACE_B).last())
        assertEquals(Complete, capture.onFrame(frame(2000, FACE_A)))
        capture.reset()
        assertEquals(emptyList<List<Double>>(), capture.captures)
        assertEquals(Holding(0f), capture.onFrame(frame(3000, FACE_A)))
    }
}
