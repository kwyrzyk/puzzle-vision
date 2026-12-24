package io.github.kwyrzyk.puzzlevision.vision

/** How to read one puzzle from images. */
interface PuzzleVision<R> {
    val detector: ViewDetector
    val reader: CellReader<R>
}
