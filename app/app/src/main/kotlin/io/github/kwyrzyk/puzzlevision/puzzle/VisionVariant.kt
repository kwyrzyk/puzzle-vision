package io.github.kwyrzyk.puzzlevision.puzzle

import io.github.kwyrzyk.puzzlevision.BuildConfig
import io.github.kwyrzyk.puzzlevision.puzzles.clock.vision.ClockVision
import io.github.kwyrzyk.puzzlevision.puzzles.clock.vision.ClockVisionParams
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision.Cube3x3Vision
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision.Cube3x3VisionParams
import io.github.kwyrzyk.puzzlevision.vision.ViewDetector

/** Other segmentation settings on a square cut of [size] px; compared in the debug log. */
class VisionVariant(val name: String, val size: Int, val detector: ViewDetector)

/** Debug builds only. Named by dilation, Canny's lower threshold and `gamma` x 100. */
fun cube3x3Variants(): List<VisionVariant> {
    if (!BuildConfig.DEBUG) return emptyList()
    val params = Cube3x3VisionParams.default()
    fun variant(dilation: Int, cannyLow: Double, gamma: Double) = VisionVariant(
        "d${dilation}c${cannyLow.toInt()}g${(gamma * 100).toInt()}",
        300,
        Cube3x3Vision(params.copy(dilation = dilation, cannyLow = cannyLow, gamma = gamma)).detector
    )
    return listOf(
        variant(9, 22.424, 0.16518),
        variant(7, 22.424, 0.25),
        variant(7, 15.0, 0.25),
        variant(7, 10.0, 0.25),
        variant(5, 15.0, 0.25)
    )
}

/** Debug builds only. Named by Canny's lower threshold, dilation and `gamma` x 100. */
fun clockVariants(): List<VisionVariant> {
    if (!BuildConfig.DEBUG) return emptyList()
    val params = ClockVisionParams.default()
    fun variant(cannyLow: Double, dilation: Int, gamma: Double) = VisionVariant(
        "c${cannyLow.toInt()}d${dilation}g${(gamma * 100).toInt()}",
        300,
        ClockVision(params.copy(cannyLow = cannyLow, dilation = dilation, gamma = gamma)).detector
    )
    return listOf(
        variant(15.0, 3, 0.16625),
        variant(10.0, 3, 0.16625),
        variant(22.0, 3, 0.16625),
        variant(15.0, 5, 0.16625),
        variant(15.0, 3, 0.25),
        variant(10.0, 3, 0.25)
    )
}
