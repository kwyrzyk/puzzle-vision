package io.github.kwyrzyk.puzzlevision.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** Corner marks ⌜ ⌝ ⌞ ⌟ around a measured thing: scan frame, result grid, verdict. */
fun Modifier.cornerMarks(color: Color, length: Dp = 14.dp, stroke: Dp = 2.dp): Modifier =
    drawBehind {
        val len = length.toPx()
        val width = stroke.toPx()
        // Square caps reach back by width / 2, so lines start inset to end flush with the corner.
        val inset = width / 2
        val corners = listOf(
            Offset(inset, inset) to Offset(1f, 1f),
            Offset(size.width - inset, inset) to Offset(-1f, 1f),
            Offset(inset, size.height - inset) to Offset(1f, -1f),
            Offset(size.width - inset, size.height - inset) to Offset(-1f, -1f)
        )
        for ((corner, direction) in corners) {
            drawLine(color, corner, corner + Offset(direction.x * len, 0f), width, StrokeCap.Square)
            drawLine(color, corner, corner + Offset(0f, direction.y * len), width, StrokeCap.Square)
        }
    }

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11)
@Composable
private fun CornerMarksPreview() {
    DisMissTheme {
        Box(Modifier.size(160.dp, 100.dp).cornerMarks(Palette.Text))
    }
}
