package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision

import io.github.kwyrzyk.puzzlevision.core.color.HsvConeColor
import io.github.kwyrzyk.puzzlevision.vision.CellColorReader
import io.github.kwyrzyk.puzzlevision.vision.EdgeParams
import io.github.kwyrzyk.puzzlevision.vision.EdgeRegions
import io.github.kwyrzyk.puzzlevision.vision.LatticeFitter
import io.github.kwyrzyk.puzzlevision.vision.PuzzleVision
import io.github.kwyrzyk.puzzlevision.vision.ShapeLimits
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Keys as in notebooks 3.1 and 3.2. Sizes at 300 px; the medians of the 3 random folds of 3.2,
 * kernels halved from the 600 px of the search. Changed after phone scans: `gamma` from 0.165, it
 * rejected stickers with a ragged outline (red ones most), `dilation` from 9, it merged a logo
 * with the edge of its sticker, `canny_low` from 22.4, it missed the seams of stickerless
 * pieces of one colour.
 */
@Serializable
data class Cube3x3VisionParams(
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
    @SerialName("color_cut") val colorCut: Double,
    @SerialName("upper_q") val upperQ: Double
) {
    companion object {
        /** From `vision.json` next to this class. */
        fun default(): Cube3x3VisionParams {
            val file = checkNotNull(Cube3x3VisionParams::class.java.getResource("vision.json"))
            return Json.decodeFromString(file.readText())
        }
    }
}

/** Stickers: D1.2 edge regions and a strict 3 x 3 lattice; colors in the HSV cone. */
class Cube3x3Vision(params: Cube3x3VisionParams = Cube3x3VisionParams.default()) :
    PuzzleVision<HsvConeColor> {
    override val detector = with(params) {
        LatticeFitter(
            EdgeRegions(
                EdgeParams(blur, cannyLow, cannyRatio, dilation, minArea, maxArea),
                ShapeLimits(m1, m2, m3, m7, gamma)
            ),
            sizeRatio,
            tolerance
        )
    }

    override val reader =
        CellColorReader(HsvConeColor::fromRgb, ::HsvConeColor, params.colorCut, params.upperQ)
}
