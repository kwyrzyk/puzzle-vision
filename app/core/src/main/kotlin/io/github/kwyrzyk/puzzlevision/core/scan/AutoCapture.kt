package io.github.kwyrzyk.puzzlevision.core.scan

/** How a puzzle is scanned; trackers hold the frames of one hold, so each scan gets new ones. */
interface PuzzleScan<F : Enum<F>, R> {
    val plan: ScanPlan<F>
    val duplicateRule: DuplicateRule<R>

    /** The cells keep still this long before a capture. */
    val holdMs: Long

    /** Its result is the captured view. */
    fun readingTracker(): ReadingTracker<R>

    fun stabilityTrackers(): List<FrameTracker<R, *>>
}

sealed interface CaptureState {
    data object Searching : CaptureState

    /** [progress] from 0 to 1 of [PuzzleScan.holdMs]. */
    data class Holding(val progress: Float) : CaptureState

    data class Captured(val view: Int) : CaptureState

    /** The held view is [view], captured before; nothing is saved. */
    data class Duplicate(val view: Int) : CaptureState

    /** All views of the plan are captured. */
    data object Complete : CaptureState
}

/** Captures the views of [scan] from the readings of all frames, one hold at a time. */
class AutoCapture<R>(private val scan: PuzzleScan<*, R>) {
    private val readings = scan.readingTracker()
    private val trackers: List<FrameTracker<R, *>> = listOf(readings) + scan.stabilityTrackers()
    private val captured = mutableListOf<List<R>>()

    /** The first and the last complete frame of the hold. */
    private var first: FrameReading<R>? = null
    private var last: FrameReading<R>? = null

    /** What the last frame was judged by, besides its detection; for the time log. */
    var measures: List<Measure> = emptyList()
        private set

    /** Readings of the captured views, in the order of the plan. */
    val captures: List<List<R>> get() = captured

    fun onFrame(frame: FrameReading<R>): CaptureState {
        measures = emptyList()
        if (captured.size == scan.plan.views.size) return CaptureState.Complete
        val previous = last
        if (previous == null) {
            if (!frame.view.isComplete) return CaptureState.Searching
            add(frame)
        } else {
            val aligned = frame.alignedTo(previous)
            if (aligned == null) {
                clear()
                add(frame)
            } else {
                add(aligned)
                // Once per frame: the drift takes medians over the window.
                val measured = trackers.map { it.measure() }
                measures = measured.filterNotNull()
                if (trackers.zip(measured, FrameTracker<R, *>::isStable).any { !it }) {
                    clear()
                    if (!frame.view.isComplete) return CaptureState.Searching
                    add(frame)
                }
            }
        }
        val held = checkNotNull(last).timeMs - checkNotNull(first).timeMs
        measures += Measure("hold_ms", held.toDouble(), scan.holdMs.toDouble())
        val done = frame.view.isComplete && held >= scan.holdMs
        return if (done) capture(frame.view.template) else holding()
    }

    /** "Start over": drops the captures. */
    fun reset() {
        captured.clear()
        clear()
    }

    private fun capture(template: ViewTemplate): CaptureState {
        val view = readings.result()
        clear()
        captured.mapNotNull { scan.duplicateRule.measure(view, it, template) }
            .minByOrNull { it.value }
            ?.let { measures += it }
        val earlier = captured.indexOfFirst { scan.duplicateRule.isDuplicate(view, it, template) }
        if (earlier >= 0) return CaptureState.Duplicate(earlier)
        captured += view
        return CaptureState.Captured(captured.lastIndex)
    }

    private fun holding(): CaptureState {
        val held = checkNotNull(last).timeMs - checkNotNull(first).timeMs
        return CaptureState.Holding((held.toFloat() / scan.holdMs).coerceAtMost(1f))
    }

    private fun add(frame: FrameReading<R>) {
        if (frame.view.isComplete) {
            if (first == null) first = frame
            last = frame
        }
        trackers.forEach { it.add(frame) }
    }

    private fun clear() {
        first = null
        last = null
        trackers.forEach { it.clear() }
    }
}

/**
 * A complete frame with its cells reordered to the nearest cells of [previous], so a cell keeps
 * its index within a hold; an incomplete frame as it is. Null if the template changed or two
 * cells have the same nearest one.
 */
private fun <R> FrameReading<R>.alignedTo(previous: FrameReading<R>): FrameReading<R>? {
    if (!view.isComplete) return this
    if (view.template !== previous.view.template) return null
    val centers = view.centers
    val order = previous.view.centers.map { p ->
        centers.indices.minBy { centers[it] distanceTo p }
    }
    if (order.toSet().size != order.size) return null
    val detection =
        ViewDetection(
            view.template,
            order.map(view.detection.cells::get),
            view.detection.regions
        ) { view.detection.measures }
    return FrameReading(timeMs, ViewReading(detection, order.map(view.readings::get)))
}
