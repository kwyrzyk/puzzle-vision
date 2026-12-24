package io.github.kwyrzyk.puzzlevision.puzzle

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/** The outline over the preview to hold a puzzle in. */
interface ScanGuide {
    /** Of a view in the scan progress. */
    val viewMark: Shape

    /** Fills the square [bounds]. */
    fun DrawScope.draw(bounds: Rect, color: Color)
}

private val LINE = 1.dp

object SquareGuide : ScanGuide {
    override val viewMark = RectangleShape

    override fun DrawScope.draw(bounds: Rect, color: Color) =
        drawRect(color, bounds.topLeft, bounds.size, style = Stroke(LINE.toPx()))
}

/** The round body with the 4 corner wheels and a mark at 12. */
object ClockGuide : ScanGuide {
    override val viewMark = CircleShape

    override fun DrawScope.draw(bounds: Rect, color: Color) {
        val line = Stroke(LINE.toPx())
        val side = bounds.width
        drawCircle(color, side / 2, bounds.center, style = line)
        val corners = bounds.deflate(side * 0.033f)
        for (corner in with(corners) { listOf(topLeft, topRight, bottomLeft, bottomRight) }) {
            drawCircle(color, side * 0.055f, corner, style = line)
        }
        val top = bounds.topCenter
        val mark = Offset(0f, side * 0.03f)
        drawLine(color, top - mark, top + mark, strokeWidth = 2 * LINE.toPx())
    }
}
