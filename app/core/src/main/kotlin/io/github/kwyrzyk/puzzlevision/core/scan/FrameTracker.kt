package io.github.kwyrzyk.puzzlevision.core.scan

class DetectedCell(val outline: List<Point>, val center: Point)

/** Where each cell of [template] is on a frame; made by the segmentation. */
class ViewDetection(
    val template: ViewTemplate,
    /** By template cell; null if not found. */
    val cells: List<DetectedCell?>,
    /** Centers of all regions that may be cells, also those off the template; for feedback. */
    val regions: List<Point> = emptyList()
) {
    init {
        require(cells.size == template.cellCount) { "an entry for each template cell" }
    }
}

/** A detection with the reading of each found cell. */
class ViewReading<R>(val detection: ViewDetection, val readings: List<R?>) {
    init {
        require(readings.indices.all { (readings[it] == null) == (detection.cells[it] == null) }) {
            "a reading for each found cell"
        }
    }

    val isComplete get() = detection.cells.all { it != null }

    val template get() = detection.template

    /** Of a complete reading. */
    val centers: List<Point> get() = detection.cells.map { checkNotNull(it).center }
}

/** Every analysed frame, whatever was found on it. */
class FrameReading<R>(val timeMs: Long, val view: ViewReading<R>)

/** Distance of two readings of a cell. */
fun interface ReadingMetric<R> {
    fun distance(a: R, b: R): Double
}

/** Collects the frames of one hold, says whether they keep still and what they give. */
abstract class FrameTracker<R, T> {
    private val window = mutableListOf<FrameReading<R>>()
    protected val frames: List<FrameReading<R>> get() = window
    protected val completeViews get() = window.map { it.view }.filter { it.isComplete }

    fun add(frame: FrameReading<R>) {
        window += frame
    }

    fun clear() = window.clear()

    abstract fun isStable(): Boolean

    /** Value of the hold. */
    abstract fun result(): T
}

/** Stable while incomplete frames last at most [maxGapMs] after the last complete one. */
class GapTracker<R>(private val maxGapMs: Long) : FrameTracker<R, Unit>() {
    override fun isStable(): Boolean {
        val lastComplete = frames.lastOrNull { it.view.isComplete } ?: return true
        return frames.last().timeMs - lastComplete.timeMs <= maxGapMs
    }

    override fun result() = Unit
}

/**
 * Stable while the cells stay within [motionLimit] pitches of where the hold started; a limit
 * between frames would let a slow motion add up.
 */
class CellTracker<R>(private val motionLimit: Double) : FrameTracker<R, List<Point>>() {
    override fun isStable(): Boolean {
        if (!frames.last().view.isComplete) return true
        val views = completeViews
        if (views.size < 2) return true
        val start = views.first().centers
        val current = views.last().centers
        val pitch = views.last().template.pitch(current)
        return current.zip(start) { a, b -> a distanceTo b }.max() / pitch <= motionLimit
    }

    /** Centers on the last complete frame. */
    override fun result() = completeViews.last().centers
}

/** Stable while each reading stays within [driftLimit] of the [combine] of the earlier ones. */
abstract class ReadingTracker<R>(
    private val metric: ReadingMetric<R>,
    private val driftLimit: Double
) : FrameTracker<R, List<R>>() {
    /** One value from the readings of a cell in the window, e.g. their median. */
    protected abstract fun combine(values: List<R>): R

    override fun isStable(): Boolean {
        if (!frames.last().view.isComplete) return true
        val views = completeViews.map { it.readings.requireNoNulls() }
        if (views.size < 2) return true
        val reference = combined(views.dropLast(1))
        return views.last().zip(reference, metric::distance).max() <= driftLimit
    }

    override fun result() = combined(completeViews.map { it.readings.requireNoNulls() })

    private fun combined(views: List<List<R>>): List<R> =
        views.first().indices.map { idx -> combine(views.map { it[idx] }) }
}
