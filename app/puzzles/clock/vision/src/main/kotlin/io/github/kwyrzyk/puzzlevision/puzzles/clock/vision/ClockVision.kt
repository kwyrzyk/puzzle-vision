package io.github.kwyrzyk.puzzlevision.puzzles.clock.vision

import io.github.kwyrzyk.puzzlevision.vision.EdgeParams
import io.github.kwyrzyk.puzzlevision.vision.EdgeRegions
import io.github.kwyrzyk.puzzlevision.vision.GridDirection
import io.github.kwyrzyk.puzzlevision.vision.LatticeFitter
import io.github.kwyrzyk.puzzlevision.vision.ShapeLimits
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Keys as in notebook 3.2. Sizes at 300 px; the medians of its 3 random folds, kernels halved
 * from the 600 px of the search.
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
    val tolerance: Double
) {
    companion object {
        /** From `vision.json` next to this class. */
        fun default(): ClockVisionParams {
            val file = checkNotNull(ClockVisionParams::class.java.getResource("vision.json"))
            return Json.decodeFromString(file.readText())
        }
    }
}

/** Dials: H1.2, hulls of the edge regions, and a strict 3 x 3 lattice. */
class ClockVision(params: ClockVisionParams = ClockVisionParams.default()) {
    val detector = with(params) {
        LatticeFitter(
            EdgeRegions(
                EdgeParams(blur, cannyLow, cannyRatio, dilation, minArea, maxArea),
                ShapeLimits(m1, m2, m3, m7, gamma),
                convex = true
            ),
            sizeRatio,
            tolerance,
            GridDirection.NEIGHBOURS
        )
    }
}
