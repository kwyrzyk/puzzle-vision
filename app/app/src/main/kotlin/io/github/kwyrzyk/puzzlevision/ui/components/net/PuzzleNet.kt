package io.github.kwyrzyk.puzzlevision.ui.components.net

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.zIndex
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** A cell of a 2D net; [bounds] in net units, [mark] numbers a difference. */
data class NetCell(
    val bounds: Rect,
    val shape: Shape,
    val style: NetCellStyle,
    val mark: Int? = null
)

/**
 * A face of the net. [label] is shown above it; [framePadding] (net units) draws a background
 * around its cells, none if null.
 */
data class NetFace(
    val cells: List<NetCell>,
    val label: String? = null,
    val framePadding: Float? = null
)

/** Cells of the face, grown by the frame padding. */
private fun NetFace.frame(): Rect {
    val cells = Rect(
        left = cells.minOf { it.bounds.left },
        top = cells.minOf { it.bounds.top },
        right = cells.maxOf { it.bounds.right },
        bottom = cells.maxOf { it.bounds.bottom }
    )
    return if (framePadding != null) cells.inflate(framePadding) else cells
}

/**
 * 2D net of any puzzle, scaled to the available width. Labels sit above their faces in one line
 * of text reserved at the top, so labelled faces belong to the top row.
 */
@Composable
fun PuzzleNet(faces: List<NetFace>, modifier: Modifier = Modifier, maxNetWidth: Dp = 420.dp) {
    val frames = faces.map { it.frame() }
    val left = frames.minOf { it.left }
    val top = frames.minOf { it.top }
    val width = frames.maxOf { it.right } - left
    val height = frames.maxOf { it.bottom } - top
    val labelStyle = MaterialTheme.typography.bodySmall
    // In dp from the font size, so the line grows with the font scale setting.
    val labelSpace = if (faces.any { it.label != null }) {
        with(LocalDensity.current) { (labelStyle.fontSize * 1.6f).toDp() }
    } else {
        0.dp
    }
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val unit = min(maxWidth, maxNetWidth) / width
        val place = { r: Rect ->
            Modifier
                .offset(unit * (r.left - left), labelSpace + unit * (r.top - top))
                .size(unit * r.width, unit * r.height)
        }
        Box(Modifier.size(unit * width, labelSpace + unit * height)) {
            faces.zip(frames).forEach { (face, frame) ->
                if (face.framePadding != null) {
                    Box(place(frame).background(Palette.Surface, RoundedCornerShape(unit * 0.3f)))
                }
                if (face.label != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset(unit * (frame.left - left), unit * (frame.top - top))
                            .size(unit * frame.width, labelSpace)
                    ) {
                        Text(face.label, color = Palette.TextSecondary, style = labelStyle)
                    }
                }
                for (cell in face.cells) NetCellView(cell, unit, modifier = place(cell.bounds))
            }
        }
    }
}

@Composable
private fun NetCellView(cell: NetCell, unit: Dp, modifier: Modifier = Modifier) {
    val side = unit * minOf(cell.bounds.width, cell.bounds.height)
    val marked = if (cell.mark != null) {
        // Above the neighbors, which would cover the outline.
        Modifier.zIndex(1f).differenceOutline(cell.shape, offset = side * 0.05f)
    } else {
        Modifier
    }
    Box(modifier.then(marked)) {
        cell.style.Draw(cell.shape, Modifier.fillMaxSize())
        if (cell.mark != null) {
            DifferenceOverlay(cell.mark, cell.shape, numberSize = side * 0.5f)
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360)
@Composable
private fun PuzzleNetPreview() {
    DisMissTheme {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            PuzzleNet(sampleCube())
            PuzzleNet(sampleClock())
        }
    }
}

private fun sampleCube(): List<NetFace> {
    val colors = mapOf(
        'W' to Color(0xFFF4F4F2),
        'Y' to Color(0xFFFFD500),
        'R' to Color(0xFFC8102E),
        'O' to Color(0xFFFF6A13),
        'B' to Color(0xFF0046AD),
        'G' to Color(0xFF009B48)
    )
    // Stickers of a face and its top-left corner on the cross.
    val faces = listOf(
        Triple("BWORWGYOG", 3, 0),
        Triple("YRBWOGOBW", 0, 3),
        Triple("ORWYGBGWR", 3, 3),
        Triple("WGYBRORYB", 6, 3),
        Triple("RYGOBYWRO", 9, 3),
        Triple("GBROYWBGY", 3, 6)
    )
    val marks = mapOf(5 to 1, 25 to 2, 29 to 3)
    val sticker = RoundedCornerShape(2.dp)
    return faces.mapIndexed { face, (letters, x, y) ->
        val cells = letters.mapIndexed { i, letter ->
            val left = (x + i % 3).toFloat()
            val top = (y + i / 3).toFloat()
            NetCell(
                Rect(left, top, left + 0.92f, top + 0.92f),
                sticker,
                NetFill(colors.getValue(letter)),
                marks[face * 9 + i]
            )
        }
        NetFace(cells)
    }
}

private fun sampleClock(): List<NetFace> {
    val hours = listOf(listOf(3, 0, 9, 6, 3, 11, 0, 6, 2), listOf(3, 5, 9, 1, 7, 4, 10, 8, 0))
    val labels = listOf("front", "back")
    val padding = 0.25f
    val pitch = 1.2f
    val faceWidth = 2 * pitch + 1f + 2 * padding
    return hours.mapIndexed { side, sideHours ->
        val left = side * (faceWidth + 0.33f)
        val cells = sideHours.mapIndexed { i, hour ->
            val x = left + i % 3 * pitch
            val y = i / 3 * pitch
            val mark = if (side == 0 && i == 4) 1 else null
            NetCell(Rect(x, y, x + 1f, y + 1f), CircleShape, NetDial(hour), mark)
        }
        NetFace(cells, labels[side], framePadding = padding)
    }
}
