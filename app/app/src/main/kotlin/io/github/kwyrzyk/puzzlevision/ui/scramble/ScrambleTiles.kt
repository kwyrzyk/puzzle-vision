package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

private val TileHeight = 40.dp

/** Wide enough to hit with a finger. */
private val GapWidth = 24.dp

/** Moves as tiles, wrapped like text; a gap before, between and after them holds the cursor. */
@Composable
fun ScrambleTiles(
    tiles: List<Tile>,
    cursorGap: Int?,
    onTapGap: (Int) -> Unit,
    onTapTile: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    FlowRow(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        // A gap and the tile after it wrap together: a line starts with a gap, ends with a tile.
        for ((idx, tile) in tiles.withIndex()) {
            Row {
                Gap(cursor = idx == cursorGap, onClick = { onTapGap(idx) })
                TileBox(tile, onClick = { onTapTile(idx) })
            }
        }
        Gap(cursor = tiles.size == cursorGap, onClick = { onTapGap(tiles.size) })
    }
}

@Composable
private fun Gap(cursor: Boolean, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .bringIntoViewRequester(rememberCursorRequester(cursor, text = null))
            .size(GapWidth, TileHeight)
            .clickable(onClick = onClick)
    ) {
        if (cursor) {
            Box(
                Modifier
                    .width(2.dp)
                    .height(TileHeight - 8.dp)
                    .background(Palette.Text)
            )
        } else {
            Text("+", color = Palette.LineStrong, style = MonoStyles.Value)
        }
    }
}

@Composable
private fun TileBox(tile: Tile, onClick: () -> Unit) {
    val shape = RoundedCornerShape(2.dp)
    val border = when {
        tile.selected -> Palette.Text
        tile.highlighted -> Palette.Warning
        else -> Color.Transparent
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .bringIntoViewRequester(rememberCursorRequester(tile.selected, tile.text))
            .height(TileHeight)
            .widthIn(min = TileHeight)
            .clip(shape)
            .background(Palette.SurfaceRaised)
            .border(2.dp, border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Text(
            tile.text,
            color = if (tile.highlighted) Palette.Warning else Palette.Text,
            style = MonoStyles.Value
        )
    }
}

/** Scrolls the item into view when it gets the cursor or, with it, a new text. */
@Composable
private fun rememberCursorRequester(cursor: Boolean, text: String?): BringIntoViewRequester {
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(cursor, text) {
        if (cursor) {
            withFrameNanos {} // after the layout of this change
            requester.bringIntoView()
        }
    }
    return requester
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360)
@Composable
private fun ScrambleTilesPreview() {
    val tiles = "R U' F2 B L2 D R R' U2 F' L B2".split(" ").mapIndexed { idx, text ->
        Tile(text, selected = idx == 3, highlighted = idx == 6 || idx == 7)
    }
    DisMissTheme {
        ScrambleTiles(tiles, cursorGap = null, onTapGap = {}, onTapTile = {})
    }
}
