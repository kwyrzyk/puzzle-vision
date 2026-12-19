package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState
import io.github.kwyrzyk.puzzlevision.ui.components.CameraPermissionGate
import io.github.kwyrzyk.puzzlevision.ui.components.bars.ChoiceTopBar
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

/** E1: the top bar and, once the camera is allowed, its [preview] with the frame and the cells. */
@Composable
fun ScanScreen(
    state: ScanUiState,
    onScrambleClick: () -> Unit,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        ChoiceTopBar(
            puzzle = "3x3",
            session = stringResource(R.string.no_session),
            scramble = stringResource(R.string.scramble_number, 1),
            onSettingsClick = {},
            onPuzzleClick = {},
            onInfoClick = {},
            onSessionClick = {},
            onScrambleClick = onScrambleClick
        )
        CameraPermissionGate(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Palette.Surface)
        ) {
            Box(Modifier.fillMaxSize()) {
                preview()
                ScanOverlay(state.cells, Modifier.fillMaxSize())
                Text(
                    stringResource(R.string.capture_count, state.captured, state.total),
                    color = Palette.Text,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                )
            }
        }
    }
}

/** The frame shape and the [cells] found; both centered, sized by the preview width. */
@Composable
private fun ScanOverlay(cells: List<List<Offset>>, modifier: Modifier) {
    Canvas(modifier) {
        val middle = Offset(size.width / 2, size.height / 2)
        val shape = size.width * ScanFrame.SHAPE.toFloat()
        drawRect(
            Palette.Text,
            topLeft = middle - Offset(shape / 2, shape / 2),
            size = Size(shape, shape),
            style = Stroke(1.dp.toPx())
        )
        val cut = size.width * ScanFrame.CUT.toFloat()
        val corner = middle - Offset(cut / 2, cut / 2)
        cells.forEach { outline ->
            val path = Path()
            outline.forEachIndexed { idx, point ->
                val at = corner + point * cut
                if (idx == 0) path.moveTo(at.x, at.y) else path.lineTo(at.x, at.y)
            }
            path.close()
            drawPath(path, Palette.Text, style = Stroke(1.dp.toPx()))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 720)
@Composable
private fun ScanScreenPreview() {
    DisMissTheme {
        ScanScreen(ScanUiState(emptyList(), CaptureState.Searching, 2, 6), onScrambleClick = {}) {}
    }
}
