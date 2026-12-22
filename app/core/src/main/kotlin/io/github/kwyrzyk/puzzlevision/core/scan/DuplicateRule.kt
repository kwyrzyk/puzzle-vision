package io.github.kwyrzyk.puzzlevision.core.scan

/** Whether a captured view shows the same face as an earlier capture. */
fun interface DuplicateRule<R> {
    fun isDuplicate(view: List<R>, earlier: List<R>, template: ViewTemplate): Boolean

    /** What [isDuplicate] judges, for the time log. */
    fun measure(view: List<R>, earlier: List<R>, template: ViewTemplate): Measure? = null
}

/** At some turn of the template, every cell is closer than [limit] to the earlier one. */
class MaxDistanceDuplicate<R>(private val metric: ReadingMetric<R>, private val limit: Double) :
    DuplicateRule<R> {
    override fun isDuplicate(view: List<R>, earlier: List<R>, template: ViewTemplate) =
        distance(view, earlier, template) < limit

    override fun measure(view: List<R>, earlier: List<R>, template: ViewTemplate) =
        Measure("dedup", distance(view, earlier, template), limit)

    /** Of the closest turn: the largest distance of a cell. */
    private fun distance(view: List<R>, earlier: List<R>, template: ViewTemplate) =
        template.turns.minOf { turn ->
            view.indices.maxOf { metric.distance(view[it], earlier[turn[it]]) }
        }
}
