package io.github.kwyrzyk.puzzlevision.core.ocr

/**
 * Output of a text recognizer for one line of text: for each frame, left to right, the
 * probabilities of "no new character" and then of each of [labels] (CTC).
 */
class TextProbabilities(val labels: String, val frames: List<FloatArray>)

/** A line of text on a photo; [y] of its middle and [height] in units common to the photo. */
class TextLine(val text: TextProbabilities, val y: Double, val height: Double)

/** How a reader misreads characters, learned on training photos. */
class ReaderHabits(
    /** Character read -> the character meant, used where the moves do not contain the first one. */
    val lookalikes: Map<Char, Char> = emptyMap(),
    /** Added to the log probability of characters read too rarely. */
    val bias: Map<Char, Double> = emptyMap()
)

/** Finds and reads lines of moves on photos of type [P]. */
interface ScrambleTextReader<in P> {
    val habits: ReaderHabits

    /** Loads what [read] needs, so that it does not wait for it. */
    suspend fun prepare() {}

    /** Lines of [photo] from the top; text that is not moves by [isMoves] is skipped. Slow. */
    suspend fun read(photo: P, isMoves: (TextProbabilities) -> Boolean): List<TextLine>
}
