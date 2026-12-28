package io.github.kwyrzyk.puzzlevision.puzzle

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Rect
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockFace
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockState
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.Hour
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetCell
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetDial
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetFace

/** The front and the back side by side, each seen from its own side with 12 at the top. */
object ClockStateView : StateView<ClockState, ClockFace, Hour> {
    private const val SIZE = 3

    /** Net units, a dial is 1 wide. */
    private const val PITCH = 1.2f
    private const val PADDING = 0.25f
    private const val GAP = 0.33f
    private const val FACE_WIDTH = 2 * PITCH + 1 + 2 * PADDING

    override val impossibleDetail = R.string.clock_impossible_detail

    override fun net(state: ClockState, marks: Map<Cell<ClockFace>, Int>) =
        ClockFace.entries.map { face ->
            val cells = (0 until SIZE * SIZE).map { idx ->
                val cell = Cell(face, idx)
                val left = face.ordinal * (FACE_WIDTH + GAP) + idx % SIZE * PITCH
                val top = idx / SIZE * PITCH
                NetCell(
                    Rect(left, top, left + 1, top + 1),
                    CircleShape,
                    look(state[cell]).style,
                    marks[cell]
                )
            }
            val label = when (face) {
                ClockFace.FRONT -> R.string.face_front
                ClockFace.BACK -> R.string.face_back
            }
            NetFace(cells, label, framePadding = PADDING)
        }

    override fun cellName(cell: Cell<ClockFace>) = "${cell.face.name.first()}${cell.index + 1}"

    override fun look(value: Hour) = ValueLook(
        NetDial(value.value),
        R.string.hour_value,
        listOf(if (value.value == 0) 12 else value.value)
    )
}
