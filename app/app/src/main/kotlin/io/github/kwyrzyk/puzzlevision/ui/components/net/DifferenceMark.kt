package io.github.kwyrzyk.puzzlevision.ui.components.net

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import io.github.kwyrzyk.puzzlevision.ui.theme.PlexMono
import kotlin.math.sqrt

private val HatchColor = Palette.Background.copy(alpha = 0.6f)

/**
 * Marks a differing cell without color: outline [offset] outside the cell, hatching over the
 * cell's own color, and the number of the difference.
 */
internal fun Modifier.differenceOutline(shape: Shape, offset: Dp): Modifier = drawBehind {
    val stroke = 2.dp.toPx()
    val grow = offset.toPx() + stroke / 2
    val grown = shape.createOutline(
        size.copy(width = size.width + 2 * grow, height = size.height + 2 * grow),
        layoutDirection,
        this
    )
    val path = Path().apply {
        addOutline(grown)
        translate(Offset(-grow, -grow))
    }
    drawPath(path, Palette.Text, style = Stroke(stroke))
}

/** [numberSize] in dp: the number is part of the drawing, so it ignores the font scale setting. */
@Composable
internal fun DifferenceOverlay(number: Int, shape: Shape, numberSize: Dp) {
    val fontSize = with(LocalDensity.current) { numberSize.toSp() }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .drawWithContent {
                val outline = shape.createOutline(size, layoutDirection, this)
                clipPath(Path().apply { addOutline(outline) }) { hatch() }
                drawContent()
            }
    ) {
        Text(
            number.toString(),
            color = Color.White,
            style = TextStyle(
                fontFamily = PlexMono,
                fontWeight = FontWeight.SemiBold,
                fontSize = fontSize,
                shadow = Shadow(Color.Black, blurRadius = 6f)
            )
        )
    }
}

/** Stripes "/" 2 dp wide, 5 dp apart. */
private fun DrawScope.hatch() {
    // Lines x + y = c are 1 / sqrt(2) of the step in c apart.
    val step = 5.dp.toPx() * sqrt(2f)
    var c = 0f
    while (c < size.width + size.height) {
        drawLine(HatchColor, Offset(c, 0f), Offset(0f, c), strokeWidth = 2.dp.toPx())
        c += step
    }
}
