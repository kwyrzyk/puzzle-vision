package io.github.kwyrzyk.puzzlevision.core.ocr

import kotlin.math.ln

/** [loss]: log probability of the moves less that of the freely read text, 0 at best. */
internal class DecodedMoves(val moves: List<String>, val loss: Double)

/** Finds the most probable moves of a [grammar] in a read text (Viterbi over CTC frames). */
internal class MoveDecoder(
    private val grammar: MoveGrammar,
    private val habits: ReaderHabits = ReaderHabits()
) {
    /** Null if no moves of the grammar fit into [text]. */
    fun decode(text: TextProbabilities): DecodedMoves? {
        val frames = logProbabilities(text)
        val size = grammar.size
        // The best path to each state, ending with its character or with a blank after it.
        var inCharacter = DoubleArray(size) { Double.NEGATIVE_INFINITY }
        var inBlank = DoubleArray(size) { if (it == 0) 0.0 else Double.NEGATIVE_INFINITY }
        val steps = frames.map { IntArray(size) }
        val fromBlank = frames.map { BooleanArray(size) }
        for ((time, frame) in frames.withIndex()) {
            val nextCharacter = DoubleArray(size)
            for (state in 0 until size) {
                var best = inCharacter[state]
                var step = STAY
                for (edge in grammar.incoming[state] until grammar.incoming[state + 1]) {
                    val source = grammar.sources[edge]
                    // The same character twice needs a blank in between.
                    val repeated = grammar.written[source] == grammar.written[state]
                    val afterCharacter = !repeated && inCharacter[source] > inBlank[source]
                    val score = if (afterCharacter) inCharacter[source] else inBlank[source]
                    if (score > best) {
                        best = score
                        step = 2 * source + if (afterCharacter) 1 else 0
                    }
                }
                steps[time][state] = step
                nextCharacter[state] = best + frame[grammar.written[state] + 1]
            }
            inBlank = DoubleArray(size) { state ->
                fromBlank[time][state] = inBlank[state] > inCharacter[state]
                maxOf(inBlank[state], inCharacter[state]) + frame[0]
            }
            inCharacter = nextCharacter
        }
        val end = (0 until size).filter(grammar.accepting::get)
            .maxBy { maxOf(inCharacter[it], inBlank[it]) }
        val score = maxOf(inCharacter[end], inBlank[end])
        if (score == Double.NEGATIVE_INFINITY) return null
        val states = path(end, inCharacter[end] >= inBlank[end], steps, fromBlank)
        return DecodedMoves(moves(states), score - text.frames.sumOf { logOf(it.max().toDouble()) })
    }

    /** States entered on the way to [end]. */
    private fun path(
        end: Int,
        endsInCharacter: Boolean,
        steps: List<IntArray>,
        fromBlank: List<BooleanArray>
    ): List<Int> {
        val entered = ArrayDeque<Int>()
        var state = end
        var inCharacter = endsInCharacter
        for (time in steps.indices.reversed()) {
            val step = steps[time][state]
            if (!inCharacter) {
                inCharacter = !fromBlank[time][state]
            } else if (step != STAY) {
                entered.addFirst(state)
                state = step / 2
                inCharacter = step % 2 == 1
            }
        }
        return entered
    }

    private fun moves(states: List<Int>): List<String> {
        val moves = mutableListOf<StringBuilder>()
        for (state in states) {
            val character = grammar.alphabet[grammar.written[state]]
            if (character == ' ') continue
            if (grammar.startsMove[state]) moves += StringBuilder()
            moves.last().append(character)
        }
        return moves.map { it.toString() }
    }

    /** Per frame: the blank, then the characters of the grammar with their look-alikes. */
    private fun logProbabilities(text: TextProbabilities): List<DoubleArray> {
        val alphabet = grammar.alphabet
        val columns = alphabet.map { character ->
            val alike = habits.lookalikes.filter { (read, meant) ->
                meant == character && read !in alphabet
            }.keys
            (alike + character).map(text.labels::indexOf).filter { it >= 0 }.map { it + 1 }
        }
        val bias = alphabet.map { habits.bias[it] ?: 0.0 }
        return text.frames.map { frame ->
            DoubleArray(alphabet.length + 1) { idx ->
                if (idx == 0) {
                    logOf(frame[0].toDouble())
                } else {
                    logOf(columns[idx - 1].sumOf { frame[it].toDouble() }) + bias[idx - 1]
                }
            }
        }
    }

    private fun logOf(probability: Double) = ln(maxOf(probability, LEAST_PROBABILITY))

    private companion object {
        /** Step: the character goes on. */
        const val STAY = -1
        const val LEAST_PROBABILITY = 1e-12
    }
}
