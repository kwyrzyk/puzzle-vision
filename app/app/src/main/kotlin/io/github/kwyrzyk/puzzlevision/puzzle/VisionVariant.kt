package io.github.kwyrzyk.puzzlevision.puzzle

import io.github.kwyrzyk.puzzlevision.vision.ViewDetector

/**
 * Other segmentation settings on a square cut of [size] px; compared in the debug log. Grids of
 * the 3x3 and the Clock were removed once their parameters were set.
 */
class VisionVariant(val name: String, val size: Int, val detector: ViewDetector)
