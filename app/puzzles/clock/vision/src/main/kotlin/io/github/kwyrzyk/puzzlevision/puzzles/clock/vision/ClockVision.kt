package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.DialReading
import io.github.kwyrzyk.puzzlevision.vision.CellReader
import io.github.kwyrzyk.puzzlevision.vision.EdgeParams
import io.github.kwyrzyk.puzzlevision.vision.EdgeRegions
import io.github.kwyrzyk.puzzlevision.vision.GridDirection
import io.github.kwyrzyk.puzzlevision.vision.LabSpace
import io.github.kwyrzyk.puzzlevision.vision.LatticeFitter
import io.github.kwyrzyk.puzzlevision.vision.PuzzleVision
import io.github.kwyrzyk.puzzlevision.vision.ShapeLimits
import io.github.kwyrzyk.puzzlevision.vision.ViewDetector
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Keys as in notebooks 3.2 and 3.7. Sizes at 300 px; the medians of the 3 random folds of 3.2,
 * kernels halved from the 600 px of the search.
 */
@Serializable
data class ClockVisionParams(
    val blur: Int,
    @SerialName("canny_low") val cannyLow: Double,
    @SerialName("canny_ratio") val cannyRatio: Double,
    val dilation: Int,
    @SerialName("min_area") val minArea: Double,
    @SerialName("max_area") val maxArea: Double,
    @SerialName("M1") val m1: Double,
    @SerialName("M2") val m2: Double,
    @SerialName("M3") val m3: Double,
    @SerialName("M7") val m7: Double,
    val gamma: Double,
    @SerialName("size_ratio") val sizeRatio: Double,
    val tolerance: Double,
    /** Not from the notebooks, see [RegularGrid]; by their measure W2 reads 0.96 at 0.15. */
    @SerialName("max_shift") val maxShift: Double,
    @SerialName("dial_disk") val dialDisk: Double,
    val disk: Double,
    @SerialName("band_inner") val bandInner: Double,
    @SerialName("band_outer") val bandOuter: Double
) {
    companion object {
        /** From `vision.json` next to this class. */
        fun default(): ClockVisionParams {
            val file = checkNotNull(ClockVisionParams::class.java.getResource("vision.json"))
            return Json.decodeFromString(file.readText())
        }
    }
}

/** Dials: H1.2, hulls of the edge regions, and a strict 3 x 3 lattice; hands by W2 with E2. */
class ClockVision(params: ClockVisionParams = ClockVisionParams.default()) :
    PuzzleVision<DialReading> {
    override val detector: ViewDetector = with(params) {
        val lattice = LatticeFitter(
            EdgeRegions(
                EdgeParams(blur, cannyLow, cannyRatio, dilation, minArea, maxArea),
                ShapeLimits(m1, m2, m3, m7, gamma),
                convex = true
            ),
            sizeRatio,
            tolerance,
            GridDirection.NEIGHBOURS
        )
        RegularGrid(lattice, maxShift, dialDisk)
    }

    override val reader: CellReader<DialReading> = with(params) {
        HandReader(HandProfile(HandParams(disk, bandInner, bandOuter)), dialDisk, LabSpace)
    }
}
