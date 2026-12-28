package io.github.kwyrzyk.puzzlevision.vision

import io.github.kwyrzyk.puzzlevision.core.scan.Measure
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.scan.ViewDetection
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import org.opencv.core.Mat

/* Images are RGB 8-bit square cuts of the frame inside the frame shape on screen. */

/** Outlines of regions that may be cells. */
fun interface RegionSegmenter {
    fun segment(image: Mat): List<List<Point>>

    /** [segment] with what the regions were judged by, for the time log. */
    fun segmentMeasured(image: Mat): Segmented = Segmented(segment(image)) { emptyList() }
}

/** [measure] is computed only if read, as by the time log. */
class Segmented(val regions: List<List<Point>>, measure: () -> List<Measure>) {
    val measures by lazy(measure)
}

/** Where the cells of [template] are on an image. */
fun interface ViewDetector {
    fun detect(image: Mat, template: ViewTemplate): ViewDetection
}

/** A reading of each found cell, null for a cell not found. */
fun interface CellReader<R> {
    fun read(image: Mat, detection: ViewDetection): List<R?>
}
