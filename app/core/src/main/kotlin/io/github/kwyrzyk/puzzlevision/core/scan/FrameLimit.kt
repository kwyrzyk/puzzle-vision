package io.github.kwyrzyk.puzzlevision.core.scan

/** Lets frames through at least [intervalMs] apart, so a scan does not depend on the phone. */
class FrameLimit(private val intervalMs: Long) {
    private var last: Long? = null

    fun accepts(timeMs: Long): Boolean {
        val previous = last
        if (previous != null && timeMs - previous < intervalMs) return false
        last = timeMs
        return true
    }
}
