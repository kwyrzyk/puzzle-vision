package io.github.kwyrzyk.puzzlevision.core.puzzle

import kotlin.enums.EnumEntries

/**
 * Values of all cells of a puzzle (a sticker color, a dial hour); one subclass per puzzle type.
 *
 * [F] is the puzzle's face enum, [M] one parsed move of its notation, [V] the value of one cell.
 * Values are kept as Int codes ([encode], [decode]), face by face in [faces] order, the cells of
 * a face by index.
 */
abstract class PuzzleState<F : Enum<F>, M, V>(
    private val faces: EnumEntries<F>,
    private val cellCount: (F) -> Int,
    protected val values: IntArray
) {
    /** Position of the first cell of each face; the last one is the number of all cells. */
    private val offsets = faces.runningFold(0) { offset, face -> offset + cellCount(face) }

    init {
        val count = offsets.last()
        require(values.size == count) { "expected $count values, got ${values.size}" }
    }

    operator fun get(cell: Cell<F>): V = decode(values[position(cell)])

    operator fun set(cell: Cell<F>, value: V) {
        values[position(cell)] = encode(value)
    }

    fun apply(moves: List<M>) {
        moves.forEach(::applyMove)
    }

    /** Cells whose values differ, in state order. */
    fun differences(other: PuzzleState<F, M, V>): List<Cell<F>> {
        require(other.javaClass == javaClass) { "states of different puzzles" }
        return values.indices.filter { values[it] != other.values[it] }.map(::cellAt)
    }

    /** Everything that makes the state unreachable; empty for a reachable state. */
    abstract fun defects(): List<Defect>

    /** An independent state with the same values; subclasses return their own type. */
    abstract fun copy(): PuzzleState<F, M, V>

    protected abstract fun applyMove(move: M)

    protected abstract fun encode(value: V): Int

    protected abstract fun decode(code: Int): V

    override fun equals(other: Any?): Boolean = other is PuzzleState<*, *, *> &&
        other.javaClass == javaClass &&
        values.contentEquals(other.values)

    override fun hashCode(): Int = values.contentHashCode()

    override fun toString(): String = "${javaClass.simpleName}(${values.joinToString(" ")})"

    private fun position(cell: Cell<F>): Int {
        require(cell.index in 0 until cellCount(cell.face)) { "cell index out of range: $cell" }
        return offsets[cell.face.ordinal] + cell.index
    }

    private fun cellAt(position: Int): Cell<F> {
        val face = faces.last { offsets[it.ordinal] <= position }
        return Cell(face, position - offsets[face.ordinal])
    }
}
