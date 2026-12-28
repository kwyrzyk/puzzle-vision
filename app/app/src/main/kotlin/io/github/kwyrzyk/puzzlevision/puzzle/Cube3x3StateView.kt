package io.github.kwyrzyk.puzzlevision.puzzle

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Face
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3State
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetCell
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetFace
import io.github.kwyrzyk.puzzlevision.ui.components.net.NetFill

/** Colors of the standard scheme on the cross net. */
object Cube3x3StateView : StateView<Cube3x3State, Cube3x3Face, Cube3x3Face> {
    private const val SIZE = 3

    /** Net units; the rest of a cell is the gap. */
    private const val STICKER = 0.92f

    private val shape = RoundedCornerShape(2.dp)

    /** Top-left corner of each face on the cross, in cells. */
    private val corners = mapOf(
        Cube3x3Face.U to (3 to 0),
        Cube3x3Face.L to (0 to 3),
        Cube3x3Face.F to (3 to 3),
        Cube3x3Face.R to (6 to 3),
        Cube3x3Face.B to (9 to 3),
        Cube3x3Face.D to (3 to 6)
    )

    override val impossibleDetail = R.string.cube_impossible_detail

    override fun net(state: Cube3x3State, marks: Map<Cell<Cube3x3Face>, Int>) =
        Cube3x3Face.entries.map { face ->
            val (x, y) = corners.getValue(face)
            val cells = (0 until SIZE * SIZE).map { idx ->
                val cell = Cell(face, idx)
                val left = (x + idx % SIZE).toFloat()
                val top = (y + idx / SIZE).toFloat()
                NetCell(
                    Rect(left, top, left + STICKER, top + STICKER),
                    shape,
                    look(state[cell]).style,
                    marks[cell]
                )
            }
            NetFace(cells)
        }

    override fun cellName(cell: Cell<Cube3x3Face>) = "${cell.face}${cell.index + 1}"

    override fun look(value: Cube3x3Face) = when (value) {
        Cube3x3Face.U -> ValueLook(NetFill(Color(0xFFF4F4F2)), R.string.color_white)
        Cube3x3Face.R -> ValueLook(NetFill(Color(0xFFC8102E)), R.string.color_red)
        Cube3x3Face.F -> ValueLook(NetFill(Color(0xFF009B48)), R.string.color_green)
        Cube3x3Face.D -> ValueLook(NetFill(Color(0xFFFFD500)), R.string.color_yellow)
        Cube3x3Face.L -> ValueLook(NetFill(Color(0xFFFF6A13)), R.string.color_orange)
        Cube3x3Face.B -> ValueLook(NetFill(Color(0xFF0046AD)), R.string.color_blue)
    }
}
