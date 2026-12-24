package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import io.github.kwyrzyk.puzzlevision.core.scramble.KeyGrid
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockDisplay
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Display
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

private val KeyHeight = 52.dp
private val KeyGap = 6.dp

/** Keys of [grid] over the full width; keys outside [enabledKeys] are dimmed and ignore taps. */
@Composable
fun MoveKeyboard(
    grid: KeyGrid,
    enabledKeys: Set<Key>,
    onKey: (Key) -> Unit,
    modifier: Modifier = Modifier
) {
    Layout(
        content = {
            for (placed in grid.keys) {
                KeyButton(placed.key, placed.key in enabledKeys, onClick = { onKey(placed.key) })
            }
        },
        modifier = modifier.fillMaxWidth()
    ) { measurables, constraints ->
        val gap = KeyGap.roundToPx()
        val cellWidth = (constraints.maxWidth - gap * (grid.columns - 1)) / grid.columns
        val cellHeight = KeyHeight.roundToPx()
        val placeables = measurables.zip(grid.keys) { measurable, placed ->
            val width = cellWidth * placed.columnSpan + gap * (placed.columnSpan - 1)
            val height = cellHeight * placed.rowSpan + gap * (placed.rowSpan - 1)
            measurable.measure(Constraints.fixed(width, height))
        }
        val height = cellHeight * grid.rows + gap * (grid.rows - 1)
        layout(constraints.maxWidth, height) {
            placeables.zip(grid.keys) { placeable, placed ->
                placeable.place(placed.column * (cellWidth + gap), placed.row * (cellHeight + gap))
            }
        }
    }
}

@Composable
private fun KeyButton(key: Key, enabled: Boolean, onClick: () -> Unit) {
    val contentColor = if (enabled) Palette.Text else Palette.LineStrong
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(2.dp))
            .background(if (enabled) Palette.SurfaceRaised else Palette.Surface)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(4.dp)
    ) {
        when (key) {
            is Key.Typed -> Text(label(key.text), color = contentColor, style = MonoStyles.Value)

            Key.Delete -> Icon(
                painterResource(R.drawable.ic_backspace),
                contentDescription = stringResource(R.string.cd_delete),
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** The minus sign looks right, the key text stays ASCII as in the notation. */
private fun label(text: String) = if (text == "-") "−" else text

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360)
@Composable
private fun Cube3x3KeyboardPreview() {
    val grid = Cube3x3Display.keyGrid
    DisMissTheme {
        MoveKeyboard(grid, setOf(Key.Typed("U"), Key.Typed("R"), Key.Delete), {})
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360)
@Composable
private fun ClockKeyboardPreview() {
    val grid = ClockDisplay.keyGrid
    DisMissTheme {
        MoveKeyboard(grid, grid.keys.map { it.key }.toSet(), {})
    }
}
