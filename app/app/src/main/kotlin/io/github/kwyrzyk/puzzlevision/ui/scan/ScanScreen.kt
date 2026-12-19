package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState
import io.github.kwyrzyk.puzzlevision.ui.components.CameraPermissionGate
import io.github.kwyrzyk.puzzlevision.ui.components.OutlineButton
import io.github.kwyrzyk.puzzlevision.ui.components.bars.ChoiceTopBar
import io.github.kwyrzyk.puzzlevision.ui.components.cornerMarks
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

class ScanEvents(
    val onScrambleClick: () -> Unit,
    val onAddScramble: () -> Unit,
    val onStartOver: () -> Unit
)

/** E1; [scramble] is null for a scan without one. [preview] is the camera. */
@Composable
fun ScanScreen(
    state: ScanUiState,
    scramble: String?,
    events: ScanEvents,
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
            onScrambleClick = events.onScrambleClick
        )
        scramble?.let { Text(it, color = Palette.TextSecondary, style = MonoStyles.Scramble) }
        CameraPermissionGate(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Palette.Surface)
        ) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                preview()
                ScanOverlay(state.centers, Modifier.fillMaxSize())
                // Above the frame shape, so the puzzle in it stays visible.
                val aboveFrame = (maxHeight - maxWidth * ScanFrame.SHAPE.toFloat()) / 2
                when (state.notice) {
                    ScanNotice.Duplicate ->
                        DuplicateNotice(Modifier.align(Alignment.TopCenter).height(aboveFrame))

                    ScanNotice.Complete -> CompleteBar(Modifier.align(Alignment.BottomCenter))

                    ScanNotice.None -> {}
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            ViewSquares(state.captured, state.total)
            Text(
                stringResource(R.string.capture_count, state.captured, state.total),
                color = Palette.Text,
                style = MonoStyles.Value,
                modifier = Modifier.padding(start = 14.dp)
            )
            Spacer(Modifier.weight(1f))
            OutlineButton(
                stringResource(R.string.start_over),
                events.onStartOver,
                icon = R.drawable.ic_restart,
                emphasized = false
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(
                stringResource(R.string.add_scramble_short),
                events.onAddScramble,
                Modifier.weight(1f)
            )
            OutlineButton(
                stringResource(R.string.scramble_list),
                events.onScrambleClick,
                Modifier.weight(1f),
                emphasized = false
            )
        }
    }
}

@Composable
private fun CompleteBar(modifier: Modifier) {
    Text(
        stringResource(R.string.scan_complete),
        color = Palette.Text,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium,
        modifier = modifier
            .padding(16.dp)
            .fillMaxWidth()
            .background(Palette.Background.copy(alpha = 0.85f))
            .padding(12.dp)
    )
}

/** The frame shape and a dot on each cell found; centered, sized by the preview width. */
@Composable
private fun ScanOverlay(centers: List<Offset>, modifier: Modifier) {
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
        centers.forEach { drawCircle(Palette.Match, 5.dp.toPx(), corner + it * cut) }
    }
}

/** A warning over the preview, which stays visible behind it. */
@Composable
private fun DuplicateNotice(modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .background(Palette.Surface.copy(alpha = 0.85f))
                .border(1.dp, Palette.Line)
                .cornerMarks(Palette.Warning)
                .padding(16.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_verdict_warning),
                contentDescription = null,
                tint = Palette.Warning,
                modifier = Modifier.size(28.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    stringResource(R.string.scan_duplicate),
                    color = Palette.Text,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    stringResource(R.string.scan_duplicate_detail),
                    color = Palette.TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}

/** Captured views filled, the next one outlined 2 dp, the rest dark. */
@Composable
private fun ViewSquares(captured: Int, total: Int) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { idx ->
            val look = when {
                idx < captured -> Modifier.background(Palette.Text)
                idx == captured -> Modifier.border(2.dp, Palette.Text)
                else -> Modifier.border(1.dp, Palette.Line)
            }
            Box(Modifier.size(20.dp).then(look))
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 760)
@Composable
private fun ScanScreenPreview() {
    DisMissTheme {
        ScanScreen(
            ScanUiState(emptyList(), CaptureState.Holding(0.6f), ScanNotice.None, 3, 6),
            "R2 U' F B2 L D2 R' U2 F' D L2 B U2 R2 F2 D' B2 L' U F2",
            ScanEvents({}, {}, {})
        ) {}
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 760)
@Composable
private fun ScanScreenDuplicatePreview() {
    DisMissTheme {
        ScanScreen(
            ScanUiState(emptyList(), CaptureState.Searching, ScanNotice.Duplicate, 3, 6),
            null,
            ScanEvents({}, {}, {})
        ) {}
    }
}
