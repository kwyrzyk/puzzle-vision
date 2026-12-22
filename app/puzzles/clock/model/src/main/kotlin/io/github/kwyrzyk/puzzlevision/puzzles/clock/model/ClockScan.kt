package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.math.median
import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.scan.CellTracker
import io.github.kwyrzyk.puzzlevision.core.scan.DuplicateRule
import io.github.kwyrzyk.puzzlevision.core.scan.GapTracker
import io.github.kwyrzyk.puzzlevision.core.scan.Measure
import io.github.kwyrzyk.puzzlevision.core.scan.PuzzleScan
import io.github.kwyrzyk.puzzlevision.core.scan.ReadingMetric
import io.github.kwyrzyk.puzzlevision.core.scan.ReadingTracker
import io.github.kwyrzyk.puzzlevision.core.scan.ScanPlan
import io.github.kwyrzyk.puzzlevision.core.scan.ViewPattern
import io.github.kwyrzyk.puzzlevision.core.scan.ViewSpec
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import kotlin.math.abs
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Keys as in `REPLAY` of notebook 3.5, so its values carry over. */
@Serializable
data class ClockScanParams(
    @SerialName("hold_ms") val holdMs: Long,
    @SerialName("max_gap_ms") val maxGapMs: Long,
    /** Shift of the cells within a hold, in pitches. */
    val motion: Double,
    /** Degrees. */
    val drift: Double
) {
    companion object {
        /** From `scan.json` next to this class. */
        fun default(): ClockScanParams {
            val file = checkNotNull(ClockScanParams::class.java.getResource("scan.json"))
            return Json.decodeFromString(file.readText())
        }
    }
}

class ClockScan(private val params: ClockScanParams = ClockScanParams.default()) :
    PuzzleScan<ClockFace, DialReading> {
    override val plan = PLAN

    override val duplicateRule: DuplicateRule<DialReading> = SameHours

    override val holdMs = params.holdMs

    override fun readingTracker(): ReadingTracker<DialReading> = DialTracker(params.drift)

    override fun stabilityTrackers() =
        listOf(CellTracker<DialReading>(params.motion), GapTracker(params.maxGapMs))
}

/** The front, then the back after y2: the front moves to the right. */
private val PLAN = ViewTemplate.grid(SIZE).let { template ->
    ScanPlan(
        ClockFace.entries.map { face ->
            val pattern = ViewPattern(template, (0 until DIALS_PER_FACE).map { Cell(face, it) })
            ViewSpec(listOf(pattern), arrival = if (face == ClockFace.FRONT) null else 0.0)
        }
    )
}

/** Every dial shows the same hour; a turn of the clock by 90 degrees also turns the hands. */
internal object SameHours : DuplicateRule<DialReading> {
    override fun isDuplicate(
        view: List<DialReading>,
        earlier: List<DialReading>,
        template: ViewTemplate
    ) = differing(view, earlier, template) == 0

    override fun measure(
        view: List<DialReading>,
        earlier: List<DialReading>,
        template: ViewTemplate
    ) = Measure("same_hours", differing(view, earlier, template).toDouble())

    /** Of the closest turn: the dials with another hour. */
    private fun differing(
        view: List<DialReading>,
        earlier: List<DialReading>,
        template: ViewTemplate
    ) = template.turns.withIndex().minOf { (quarters, turn) ->
        view.indices.count {
            view[it].hour.value !=
                (earlier[turn[it]].hour.value + quarters * QUARTER).mod(HOURS)
        }
    }
}

/** Medians over the hold: of the angles around the first one, and of the cost of each hour. */
internal class DialTracker(driftLimit: Double) :
    ReadingTracker<DialReading>(
        ReadingMetric { a, b -> abs(difference(a.angle, b.angle)) },
        driftLimit
    ) {
    override fun combine(values: List<DialReading>): DialReading {
        val first = values.first().angle
        val angle = (first + values.map { difference(it.angle, first) }.median()).mod(360.0)
        val costs = (0 until HOURS).map { hour -> values.map { it.costs[hour] }.median() }
        return DialReading(angle, costs.map { it - costs.min() })
    }
}

/** From [b] to [a], degrees in -180 until 180. */
private fun difference(a: Double, b: Double) = (a - b + 180).mod(360.0) - 180
