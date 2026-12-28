package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import io.github.kwyrzyk.puzzlevision.vision.ColorImage
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Radii as shares of the dial with its hour marks, those of the band as shares of [disk]. */
internal class HandParams(val disk: Double, val bandInner: Double, val bandOuter: Double)

/**
 * How much a hand stands out in each direction (notebook 3.7, W2 with E2): the mean distance to
 * the color of the disk along the ray. A shadow is removed as the background of its ring.
 * Loops over plain arrays: it runs on every frame.
 */
internal class HandProfile(private val params: HandParams) {
    private val radii = (0 until RADII).map { it / (RADII - 1.0) }.filter { it <= params.disk }
    private val band = radii.indices.filter {
        radii[it] in params.disk * params.bandInner..params.disk * params.bandOuter
    }

    /** An outer ring covers more pixels, so its samples count more times. */
    private val weights = IntArray(radii.size * DEGREES) {
        max(1, (10 * radii[it / DEGREES]).roundToInt())
    }

    private val sines = DoubleArray(DEGREES) { sin(Math.toRadians(it.toDouble())) }
    private val cosines = DoubleArray(DEGREES) { cos(Math.toRadians(it.toDouble())) }

    /** By degree, clockwise from up; [radius] of the dial with its hour marks. */
    fun of(image: ColorImage, x: Double, y: Double, radius: Double): DoubleArray {
        // Ring by ring, each by degree: the squared distance to the disk over the channels.
        val distances = DoubleArray(radii.size * DEGREES)
        for (channel in 0 until image.channelCount) {
            val values = unwrap(image, x, y, radius, channel)
            for (ring in radii.indices) subtractBackground(values, ring * DEGREES)
            val disk = median(values)
            for (idx in values.indices) {
                val off = values[idx] - disk
                distances[idx] += off * off
            }
        }
        for (idx in distances.indices) distances[idx] = sqrt(distances[idx])
        val spread = deviation(distances) + 1e-6
        val median = median(distances)
        val scores = DoubleArray(DEGREES) { degree ->
            var sum = 0.0
            for (ring in band) sum += distances[ring * DEGREES + degree]
            (sum / band.size - median) / spread
        }
        return prominence(smooth(scores))
    }

    private fun unwrap(image: ColorImage, x: Double, y: Double, radius: Double, channel: Int) =
        DoubleArray(radii.size * DEGREES) {
            val degree = it % DEGREES
            val r = radii[it / DEGREES] * radius
            image.at(x + sines[degree] * r, y - cosines[degree] * r, channel)
        }

    /** The running median of the ring over [WINDOW]: keeps a hand, takes a wide shadow. */
    private fun subtractBackground(values: DoubleArray, start: Int) {
        val window = DoubleArray(BIN)
        val bins = DoubleArray(DEGREES / BIN) { bin ->
            values.copyInto(window, 0, start + bin * BIN, start + (bin + 1) * BIN)
            window.median()
        }
        val half = WINDOW / BIN / 2
        val running = DoubleArray(bins.size) { bin ->
            for (step in -half..half) window[step + half] = bins[(bin + step).mod(bins.size)]
            window.median(2 * half + 1)
        }
        for (degree in 0 until DEGREES) {
            // Between the middles of the bins.
            val position = (degree - BIN / 2.0) / BIN
            val below = floor(position).toInt()
            val share = position - below
            values[start + degree] -= (1 - share) * running[below.mod(bins.size)] +
                share * running[(below + 1).mod(bins.size)]
        }
    }

    private fun median(values: DoubleArray) = values.copyOf().median(weights.copyOf())

    private fun deviation(values: DoubleArray): Double {
        var sum = 0.0
        var squares = 0.0
        for (idx in values.indices) {
            sum += weights[idx] * values[idx]
            squares += weights[idx] * values[idx] * values[idx]
        }
        val samples = weights.sum()
        val mean = sum / samples
        return sqrt(max(0.0, squares / samples - mean * mean))
    }

    private fun smooth(scores: DoubleArray) = DoubleArray(DEGREES) { degree ->
        var sum = 0.0
        for (step in -SMOOTH / 2..SMOOTH / 2) sum += scores[(degree + step).mod(DEGREES)]
        sum / SMOOTH
    }

    /** Height over the running median, so a narrow peak wins with a wide plateau. */
    private fun prominence(scores: DoubleArray): DoubleArray {
        val window = DoubleArray(WINDOW / STEP + 1)
        return DoubleArray(DEGREES) { degree ->
            for (idx in window.indices) {
                window[idx] = scores[(degree - WINDOW / 2 + idx * STEP).mod(DEGREES)]
            }
            scores[degree] - window.median()
        }
    }

    private companion object {
        const val DEGREES = 360

        /** Samples along a ray, up to the radius of the dial. */
        const val RADII = 48

        /** Degrees. */
        const val BIN = 10
        const val SMOOTH = 5
        const val WINDOW = 90
        const val STEP = 3
    }
}
