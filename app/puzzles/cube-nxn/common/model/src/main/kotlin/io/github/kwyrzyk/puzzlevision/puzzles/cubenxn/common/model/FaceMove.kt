package io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model

/** Turn of the outer layer of [face], [quarterTurns] clockwise as seen on the face: 1, 2, 3 (= '). */
data class FaceMove(val face: CubeFace, val quarterTurns: Int) {
    init {
        require(quarterTurns in 1..3) { "quarter turns out of range: $quarterTurns" }
    }
}
