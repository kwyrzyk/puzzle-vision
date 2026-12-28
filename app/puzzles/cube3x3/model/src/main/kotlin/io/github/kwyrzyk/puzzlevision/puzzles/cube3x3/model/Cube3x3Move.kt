package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

/** Turn of the outer layer of [face], [quarterTurns] clockwise as seen on the face: 1, 2, 3 (= '). */
data class Cube3x3Move(val face: Cube3x3Face, val quarterTurns: Int) {
    init {
        require(quarterTurns in 1..3) { "quarter turns out of range: $quarterTurns" }
    }
}
