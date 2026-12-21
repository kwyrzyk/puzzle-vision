package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.ocr.OcrHints

object ClockOcrHints : OcrHints {
    override val moves = ClockNotation.LETTERS.keys
        .flatMap { pins -> (-HOURS / 2 + 1..HOURS / 2).map { ClockMove.PinTurn(pins, it) } }
        .plus(ClockMove.Flip)
        .map(ClockNotation::moveToken)

    override val lengths = ClockEditRules.DEFAULT_LENGTH_RANGE

    /** Any move may follow any other. */
    override fun group(move: String) = null
}
