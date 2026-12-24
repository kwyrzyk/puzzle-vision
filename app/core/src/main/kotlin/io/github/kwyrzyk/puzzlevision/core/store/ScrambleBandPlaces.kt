package io.github.kwyrzyk.puzzlevision.core.store

import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId

/** Shares of the preview height. */
data class BandPlace(val top: Float, val height: Float)

/** Last used place of the photo band of each puzzle. */
interface ScrambleBandPlaces {
    /** Null before the first photo. */
    operator fun get(puzzle: PuzzleId): BandPlace?

    operator fun set(puzzle: PuzzleId, place: BandPlace)
}
