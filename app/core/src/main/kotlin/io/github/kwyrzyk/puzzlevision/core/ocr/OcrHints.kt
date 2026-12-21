package io.github.kwyrzyk.puzzlevision.core.ocr

/** What the moves of a puzzle look like as text; one object per puzzle. */
interface OcrHints {
    /** Every move as written in a scramble. */
    val moves: List<String>

    /** Usual numbers of moves of a scramble; only to tell scrambles without a gap apart. */
    val lengths: IntRange

    /** Moves of one group never stand next to each other; null: no such rule. */
    fun group(move: String): Any?
}
