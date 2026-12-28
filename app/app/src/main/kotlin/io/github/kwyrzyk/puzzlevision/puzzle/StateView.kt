package io.github.kwyrzyk.puzzlevision.puzzle

import androidx.annotation.StringRes
import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleState
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetCellStyle
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetFace

/** A value as drawn and named: [name] formatted with [args]. */
class ValueLook(
    val style: NetCellStyle,
    @StringRes val name: Int,
    val args: List<Any> = emptyList()
)

/** How the states of one puzzle are shown on the result screen. */
interface StateView<S : PuzzleState<F, *, V>, F : Enum<F>, V> {
    /** What to do about an impossible state. */
    @get:StringRes
    val impossibleDetail: Int

    /** The net of [state]; [marks] number the differing cells. */
    fun net(state: S, marks: Map<Cell<F>, Int> = emptyMap()): List<NetFace>

    /** As the difference table names it, e.g. "U6". */
    fun cellName(cell: Cell<F>): String

    fun look(value: V): ValueLook
}
