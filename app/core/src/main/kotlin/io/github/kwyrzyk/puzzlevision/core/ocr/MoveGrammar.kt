package io.github.kwyrzyk.puzzlevision.core.ocr

/**
 * Automaton of the texts that are one or more moves of [hints], spaces between them optional,
 * with any other text before the first move and after the last one; entering a state writes one
 * character, [OTHER] for a character of no move.
 */
internal class MoveGrammar(private val hints: OcrHints) {
    /**
     * After the last move, of [group], or before any; with [typed] of the next one. [other]: in
     * the text before the moves or, if [moved], after them.
     */
    private data class State(
        val moved: Boolean,
        val group: Any?,
        val typed: String,
        val other: Boolean = false
    )

    private val moves = hints.moves.toSet()
    private val prefixes = moves.flatMap { move -> move.indices.map { move.take(it + 1) } }.toSet()
    private val characters = moves.flatMap { it.toList() }.distinct().sorted() + SPACE + OTHER
    private val states = mutableListOf<State>()

    /** First incoming edge of each state in [sources], and the end of the last one. */
    val incoming: IntArray

    /** Source states of all edges, grouped by the state they enter. */
    val sources: IntArray

    val alphabet: String = characters.joinToString("")

    /** Index in [alphabet] of the character written on entering a state. */
    val written: IntArray

    /** The text may end here. */
    val accepting: BooleanArray

    /** The character written on entering is the first one of a move. */
    val startsMove: BooleanArray

    /** In the text before or after the moves. */
    val isOther: BooleanArray

    val size get() = states.size

    init {
        val index = mutableMapOf<State, Int>()
        val entering = mutableListOf<MutableList<Int>>()
        fun indexOf(state: State) = index.getOrPut(state) {
            states += state
            entering += mutableListOf<Int>()
            states.lastIndex
        }
        indexOf(State(false, null, ""))
        var next = 0
        while (next < states.size) {
            for (target in targets(states[next])) entering[indexOf(target)].add(next)
            next++
        }
        sources = entering.flatten().toIntArray()
        incoming = entering.runningFold(0) { sum, edges -> sum + edges.size }.toIntArray()
        written = IntArray(size) {
            val state = states[it]
            alphabet.indexOf(if (state.other) OTHER else state.typed.lastOrNull() ?: SPACE)
        }
        accepting = BooleanArray(size) { accepts(states[it]) }
        startsMove = BooleanArray(size) { states[it].typed.length == 1 }
        isOther = BooleanArray(size) { states[it].other }
    }

    private fun targets(state: State): List<State> {
        if (state.other) {
            // The text after the moves goes on to the end.
            if (state.moved) return listOf(state)
            return listOf(state, State(false, null, "")) +
                prefixes.filter { it.length == 1 }.map { State(false, null, it) }
        }
        val longer = prefixes.filter {
            state.typed.isNotEmpty() && it.dropLast(1) == state.typed
        }
        val ended = if (state.typed.isEmpty()) state else finished(state)
        val started = if (ended == null) emptyList() else prefixes.filter { it.length == 1 }
        val other = ended?.let { State(it.moved, null, "", other = true) }
        return longer.map { state.copy(typed = it) } +
            listOfNotNull(ended, other) +
            started.map { State(ended!!.moved, ended.group, it) }
    }

    /** [state] with its typed move counted, null if that is no move here. */
    private fun finished(state: State): State? {
        if (state.typed !in moves) return null
        val group = hints.group(state.typed)
        val repeated = group != null && group == state.group
        return if (repeated) null else State(true, group, "")
    }

    private fun accepts(state: State): Boolean {
        val ended = if (state.typed.isEmpty()) state else finished(state)
        return ended?.moved == true
    }

    companion object {
        private const val SPACE = ' '

        /** Any character of no move, a space too. */
        const val OTHER = '\u0000'
    }
}
