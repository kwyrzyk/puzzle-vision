package io.github.kwyrzyk.puzzlevision.core.math

/** As numpy: the mean of the middle two for an even number of values. */
fun List<Double>.median(): Double = sorted().let { (it[(size - 1) / 2] + it[size / 2]) / 2 }
