package io.github.kwyrzyk.puzzlevision.core.ocr

/**
 * Automaton of the texts that are one or more moves of [hints], spaces between them optional;
 * entering a state writes one character.
 */
internal class MoveGrammar(private val hints: OcrHints) {
    /** After the last move, of [group], or before any; with [typed] of the next one. */
    private data class State(val moved: Boolean, val group: Any?, val typed: String)

    private val moves = hints.moves.toSet()
    private val prefixes = moves.flatMap { move -> move.indices.map { move.take(it + 1) } }.toSet()
    private val characters = moves.flatMap { it.toList() }.distinct().sorted() + SPACE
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
        written = IntArray(size) { alphabet.indexOf(states[it].typed.lastOrNull() ?: SPACE) }
        accepting = BooleanArray(size) { accepts(states[it]) }
        startsMove = BooleanArray(size) { states[it].typed.length == 1 }
    }

    private fun targets(state: State): List<State> {
        val longer = prefixes.filter {
            state.typed.isNotEmpty() && it.dropLast(1) == state.typed
        }
        val ended = if (state.typed.isEmpty()) state else finished(state)
        val started = if (ended == null) emptyList() else prefixes.filter { it.length == 1 }
        return longer.map { state.copy(typed = it) } +
            listOfNotNull(ended) +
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

    private companion object {
        const val SPACE = ' '
    }
}
