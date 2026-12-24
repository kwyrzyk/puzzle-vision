package io.github.kwyrzyk.puzzlevision.core.scan

import java.util.Locale

/**
 * A value a frame or a hold is judged by, named as the parameter of the notebooks it is held to,
 * with that parameter's [limit] if it has one; for the time log, to calibrate the parameters.
 */
class Measure(val name: String, val value: Double, val limit: Double? = null) {
    override fun toString() = "$name=${format(value)}" + limit?.let { "/${format(it)}" }.orEmpty()
}

private fun format(value: Double) = String.format(Locale.ROOT, "%.3g", value)
