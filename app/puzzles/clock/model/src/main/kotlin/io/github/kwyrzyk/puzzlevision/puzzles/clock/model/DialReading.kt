package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

/** A dial read from an image. */
data class DialReading(
    /** Direction of the hand, degrees clockwise from the top of the face. */
    val angle: Double,
    /** By hour: how much worse it fits than the best one, which has 0. */
    val costs: List<Double>
) {
    init {
        require(costs.size == HOURS) { "a cost for each hour" }
    }

    val hour get() = Hour(costs.indices.minBy(costs::get))
}
