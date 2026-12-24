package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import io.github.kwyrzyk.puzzlevision.core.scan.Measure
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import io.github.kwyrzyk.puzzlevision.vision.ViewDetector
import org.opencv.core.Mat

/**
 * [detector] without the grids where a dial is off the place the others give it, by more than
 * [maxShift] of its radius (the one with hour marks): a shadow cut the dial, and a hand seen from
 * a wrong center gives a wrong hour.
 */
internal class RegularGrid(
    private val detector: ViewDetector,
    private val maxShift: Double,
    private val diskShare: Double
) : ViewDetector {
    override fun detect(image: Mat, template: ViewTemplate): ViewDetection {
        val detection = detector.detect(image, template)
        val shift = detection.shift() ?: return detection
        val cells = if (shift <= maxShift) detection.cells else template.centers.map { null }
        return ViewDetection(template, cells, detection.regions) {
            detection.measures + Measure("max_shift", shift, maxShift)
        }
    }

    /** The largest distance of a dial from its place, in radii; null if a dial is missing. */
    private fun ViewDetection.shift(): Double? {
        val dials = cells.filterNotNull()
        if (dials.size < cells.size) return null
        return dials.indices.maxOf { idx ->
            val others = dials.indices - idx
            val place = Homography(
                others.map { template.centers[it] },
                others.map { dials[it].center }
            ).map(template.centers[idx])
            (place distanceTo dials[idx].center) * diskShare / dials[idx].radius()
        }
    }
}
