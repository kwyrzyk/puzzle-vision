package io.github.kwyrzyk.puzzlevision.ui.components.net

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What a net cell shows; a new kind of cell is a new implementation, not a change here. */
interface NetCellStyle {
    @Composable
    fun Draw(shape: Shape, modifier: Modifier)
}

private val CellEdge = Color.Black.copy(alpha = 0.28f)

/** A sticker: the cell filled with its color. */
data class NetFill(val color: Color) : NetCellStyle {
    @Composable
    override fun Draw(shape: Shape, modifier: Modifier) {
        Box(modifier.background(color, shape).border(1.dp, CellEdge, shape))
    }
}

/** A dial with the hand at [hour] 0..11; sizes are fractions of the radius. */
data class NetDial(val hour: Int) : NetCellStyle {
    @Composable
    override fun Draw(shape: Shape, modifier: Modifier) {
        Canvas(modifier) {
            val r = size.minDimension / 2
            drawCircle(Palette.Text, r)
            val rim = r * 0.08f
            drawCircle(Palette.TextSecondary, r - rim / 2, style = Stroke(rim))
            for (h in 0 until 12) {
                val twelve = h == 0
                drawLine(
                    color = if (twelve) Palette.Background else Palette.TextSecondary,
                    start = pointAt(h, r * 0.86f),
                    end = pointAt(h, r * if (twelve) 0.66f else 0.74f),
                    strokeWidth = r * if (twelve) 0.09f else 0.05f
                )
            }
            drawLine(
                Palette.Background,
                center,
                pointAt(hour, r * 0.79f),
                strokeWidth = r * 0.17f,
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.pointAt(hour: Int, distance: Float): Offset {
    // Hour 0 points up; screen y grows downward.
    val angle = hour * PI / 6 - PI / 2
    return center + Offset(cos(angle).toFloat(), sin(angle).toFloat()) * distance
}
