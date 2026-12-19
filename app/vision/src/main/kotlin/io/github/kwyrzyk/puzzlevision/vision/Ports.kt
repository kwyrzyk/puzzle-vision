package io.github.kwyrzyk.puzzlevision.vision

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import org.opencv.core.Mat

/* Images are RGB 8-bit square cuts of the frame inside the frame shape on screen. */

/** Outlines of regions that may be cells. */
fun interface RegionSegmenter {
    fun segment(image: Mat): List<List<Point>>
}

/** Where the cells of [template] are on an image. */
fun interface ViewDetector {
    fun detect(image: Mat, template: ViewTemplate): ViewDetection
}

/** A reading of each found cell, null for a cell not found. */
fun interface CellReader<R> {
    fun read(image: Mat, detection: ViewDetection): List<R?>
}
