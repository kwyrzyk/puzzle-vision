package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.ocr.OcrHints

object Cube3x3OcrHints : OcrHints {
    override val moves = Cube3x3Face.entries.flatMap { face ->
        (1..3).map { Cube3x3Notation.moveToken(Cube3x3Move(face, it)) }
    }

    override val lengths = Cube3x3EditRules.DEFAULT_LENGTH_RANGE

    /** The face: two turns of one in a row would be written as one. */
    override fun group(move: String) = move.first()
}
