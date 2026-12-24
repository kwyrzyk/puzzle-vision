package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Defect

/** Why a 3x3 state cannot be reached by moves. */
enum class Cube3x3Defect : Defect {
    /** Centers are not in WCA orientation (white up, green front). */
    CENTERS,

    /** Some corner has impossible colors or appears twice. */
    CORNERS,

    /** Some edge has impossible colors or appears twice. */
    EDGES,

    /** One corner is twisted. */
    CORNER_TWIST,

    /** One edge is flipped. */
    EDGE_FLIP,

    /** Two pieces are swapped. */
    PARITY
}
