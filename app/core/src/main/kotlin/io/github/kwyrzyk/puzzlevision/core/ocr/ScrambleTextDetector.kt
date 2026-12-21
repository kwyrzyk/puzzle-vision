package io.github.kwyrzyk.puzzlevision.core.ocr

import io.github.kwyrzyk.puzzlevision.core.math.median
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Detects the scrambles of a puzzle in the lines of text of a photo of type [P]. */
class ScrambleTextDetector<in P>(
    private val reader: ScrambleTextReader<P>,
    private val hints: OcrHints,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default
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
    suspend fun detect(photo: P): List<List<String>> = withContext(dispatcher) {
        scrambles(photo).map { it.moves }
    }

    /**
     * Of the scrambles on [photo] the one closest to [OcrHints.lengths], then the surest;
     * null if none. Slow.
     */
    suspend fun detectOne(photo: P): List<String>? = withContext(dispatcher) {
        scrambles(photo).minWithOrNull(
            compareBy<Scramble> { offLengths(it.moves.size) }.thenByDescending { it.lossPerFrame }
        )?.moves
    }

    private fun offLengths(count: Int) =
        maxOf(hints.lengths.first - count, count - hints.lengths.last, 0)

    private suspend fun scrambles(photo: P) = scrambles(
        reader.read(photo) {
            isMoves(it, plainMoves)
        }
    )

    private fun scrambles(lines: List<TextLine>): List<Scramble> {
        val ofMoves = lines.filter { isMoves(it.text, moves) }
        if (ofMoves.isEmpty()) return emptyList()
        val height = ofMoves.map { it.height }.median()
        return lineGroups(ofMoves.map { it.y }, height, SCRAMBLE_GAP).flatMap { group ->
            split(group.map { ofMoves[it].text })
        }
    }

    private fun isMoves(text: TextProbabilities, decoder: MoveDecoder): Boolean {
        val loss = decoder.decode(text)?.loss ?: return false
        return loss / text.frames.size > MIN_LOSS_PER_FRAME
    }

    /**
     * The scrambles that consecutive [lines] consist of: of the divisions into scrambles of
     * [OcrHints.lengths] the one with the smallest loss; without such a division, one scramble.
     */
    private fun split(lines: List<TextProbabilities>): List<Scramble> {
        val counts = lines.map { moves.decode(it)?.moves?.size ?: 0 }
        // Of the lines up to each one, null if they cannot be divided into scrambles.
        val best = arrayOfNulls<Division>(lines.size + 1)
        best[0] = Division(0.0, emptyList())
        for (end in 1..lines.size) {
            for (start in end - 1 downTo 0) {
                if (counts.subList(start, end).sum() > MOST_MOVES * hints.lengths.last) break
                val before = best[start] ?: continue
                val whole = scramble(lines.subList(start, end)) ?: continue
                if (whole.moves.size !in hints.lengths) continue
                val loss = before.loss + whole.loss
                if (loss > (best[end]?.loss ?: Double.NEGATIVE_INFINITY)) {
                    best[end] = Division(loss, before.scrambles + whole)
                }
            }
        }
        return best.last()?.scrambles ?: listOfNotNull(scramble(lines))
    }

    private fun scramble(lines: List<TextProbabilities>): Scramble? {
        val text = join(lines)
        val decoded = moves.decode(text) ?: return null
        return Scramble(decoded.moves, decoded.loss, decoded.loss / text.frames.size)
    }

    private class Scramble(val moves: List<String>, val loss: Double, val lossPerFrame: Double)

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
