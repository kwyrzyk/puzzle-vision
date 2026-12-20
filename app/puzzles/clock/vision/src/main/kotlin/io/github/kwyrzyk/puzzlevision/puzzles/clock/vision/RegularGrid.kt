package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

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
        return if (detection.isRegular()) {
            detection
        } else {
            ViewDetection(template, template.centers.map { null }, detection.regions)
        }
    }

    private fun ViewDetection.isRegular(): Boolean {
        val dials = cells.filterNotNull()
        if (dials.size < cells.size) return false
        return dials.indices.all { idx ->
            val others = dials.indices - idx
            val place = Homography(
                others.map { template.centers[it] },
                others.map { dials[it].center }
            ).map(template.centers[idx])
            place distanceTo dials[idx].center <= maxShift * dials[idx].radius() / diskShare
        }
    }
}
