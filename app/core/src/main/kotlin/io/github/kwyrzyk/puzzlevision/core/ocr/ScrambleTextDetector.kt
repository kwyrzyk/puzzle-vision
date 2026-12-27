package io.github.kwyrzyk.puzzlevision.core.ocr

import io.github.kwyrzyk.puzzlevision.core.math.median
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A scramble on a photo; [outline] as of [TextLine]. */
class FoundScramble(val moves: List<String>, val outline: List<Point>)

/**
 * Detects the scrambles of a puzzle in the lines of text of a photo of type [P]; [lengths]: usual
 * numbers of moves of a scramble, only to tell scrambles without a gap apart.
 */
class ScrambleTextDetector<in P>(
    private val reader: ScrambleTextReader<P>,
    private val hints: OcrHints,
    private val lengths: IntRange,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    /** Each line read, freely, and whether it is moves; for the debug log. */
    private val onLines: (List<Pair<String, Boolean>>) -> Unit = {}
) {
    private val grammar by lazy { MoveGrammar(hints) }
    private val moves by lazy { MoveDecoder(grammar, reader.habits) }

    /** Boxes are judged before the habits: those are learned on whole lines. */
    private val plainMoves by lazy { MoveDecoder(grammar) }

    /** Loads what [detect] needs, so that it does not wait for it. */
    suspend fun prepare(): Unit = withContext(dispatcher) {
        reader.prepare()
        moves
        plainMoves
    }

    /** Scrambles on [photo] from the top, each as a list of moves. Slow. */
    suspend fun detect(photo: P): List<FoundScramble> = withContext(dispatcher) {
        scrambles(photo).map { it.found }
    }

    /**
     * Of the scrambles on [photo] the one closest to [lengths], then the surest;
     * null if none. Slow.
     */
    suspend fun detectOne(photo: P): FoundScramble? = withContext(dispatcher) {
        scrambles(photo).minWithOrNull(
            compareBy<Scramble> { offLengths(it.found.moves.size) }
                .thenByDescending { it.lossPerFrame }
        )?.found
    }

    private fun offLengths(count: Int) = maxOf(lengths.first - count, count - lengths.last, 0)

    private suspend fun scrambles(photo: P) = scrambles(
        reader.read(photo) {
            isMoves(it, plainMoves)
        }
    )

    private fun scrambles(lines: List<TextLine>): List<Scramble> {
        val kept = lines.map { isMoves(it.text, moves) }
        onLines(lines.zip(kept) { line, isKept -> line.text.freeText to isKept })
        val ofMoves = lines.filterIndexed { idx, _ -> kept[idx] }
        if (ofMoves.isEmpty()) return emptyList()
        val height = ofMoves.map { it.height }.median()
        return lineGroups(ofMoves.map { it.y }, height, SCRAMBLE_GAP).flatMap { group ->
            split(group.map(ofMoves::get))
        }
    }

    /** Mostly moves, read with few errors. */
    private fun isMoves(text: TextProbabilities, decoder: MoveDecoder): Boolean {
        val decoded = decoder.decode(text) ?: return false
        return decoded.loss / text.frames.size > MIN_LOSS_PER_FRAME &&
            2 * decoded.otherFrames < text.frames.size
    }

    /**
     * The scrambles that consecutive [lines] consist of: of the divisions into scrambles of
     * [lengths] the one with the smallest loss; without such a division, one scramble.
     */
    private fun split(lines: List<TextLine>): List<Scramble> {
        val counts = lines.map { moves.decode(it.text)?.moves?.size ?: 0 }
        // Of the lines up to each one, null if they cannot be divided into scrambles.
        val best = arrayOfNulls<Division>(lines.size + 1)
        best[0] = Division(0.0, emptyList())
        for (end in 1..lines.size) {
            for (start in end - 1 downTo 0) {
                if (counts.subList(start, end).sum() > MOST_MOVES * lengths.last) break
                val before = best[start] ?: continue
                val whole = scramble(lines.subList(start, end)) ?: continue
                if (whole.found.moves.size !in lengths) continue
                val loss = before.loss + whole.loss
                if (loss > (best[end]?.loss ?: Double.NEGATIVE_INFINITY)) {
                    best[end] = Division(loss, before.scrambles + whole)
                }
            }
        }
        return best.last()?.scrambles ?: listOfNotNull(scramble(lines))
    }

    private fun scramble(lines: List<TextLine>): Scramble? {
        val text = join(lines.map { it.text })
        val decoded = moves.decode(text) ?: return null
        // From the top edge of the first line to the bottom one of the last.
        val (first, last) = lines.first().outline to lines.last().outline
        val outline = listOf(first[0], first[1], last[2], last[3])
        return Scramble(
            FoundScramble(decoded.moves, outline),
            decoded.loss,
            decoded.loss / text.frames.size
        )
    }

    private class Scramble(val found: FoundScramble, val loss: Double, val lossPerFrame: Double)

    private class Division(val loss: Double, val scrambles: List<Scramble>)

    private companion object {
        /** Values chosen in 3.4. */
        const val MIN_LOSS_PER_FRAME = -0.5
        const val SCRAMBLE_GAP = 1.5

        /** Lines are not tried as one scramble when their moves read alone are more. */
        const val MOST_MOVES = 1.5
    }
}

/** One text of consecutive [pieces] with two frames of space between them. */
private fun join(pieces: List<TextProbabilities>): TextProbabilities {
    val labels = pieces.first().labels
    val space = FloatArray(labels.length + 1).also { it[labels.indexOf(' ') + 1] = 1f }
    val frames = pieces.flatMapIndexed { idx, piece ->
        if (idx == 0) piece.frames else listOf(space, space) + piece.frames
    }
    return TextProbabilities(labels, frames)
}
