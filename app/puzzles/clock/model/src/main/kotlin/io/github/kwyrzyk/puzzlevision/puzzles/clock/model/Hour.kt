package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

/** Hour shown by a dial, 0 until 12; 12 is 0. */
@JvmInline
value class Hour(val value: Int) {
    init {
        require(value in 0 until HOURS) { "hour out of range: $value" }
    }
}

/** Hour of every dial of a solved clock: 12. */
internal val SOLVED_HOUR = Hour(0)
