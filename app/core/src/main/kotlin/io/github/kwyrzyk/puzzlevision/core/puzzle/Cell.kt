package io.github.kwyrzyk.puzzlevision.core.puzzle

/** A place on a face of a puzzle; [index] runs from 0 on each face, in the puzzle's numbering. */
data class Cell<F : Enum<F>>(val face: F, val index: Int)
