package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.DebugLog
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleChoice
import io.github.kwyrzyk.puzzlevision.puzzle.ClockGuide
import io.github.kwyrzyk.puzzlevision.puzzle.ScanGuide
import io.github.kwyrzyk.puzzlevision.puzzle.SquareGuide
import io.github.kwyrzyk.puzzlevision.ui.components.CameraPermissionGate
import io.github.kwyrzyk.puzzlevision.ui.components.OutlineButton
import io.github.kwyrzyk.puzzlevision.ui.components.bars.BarButtonSize
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PREVIEW_PUZZLES
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import io.github.kwyrzyk.puzzlevision.ui.components.cornerMarks
import io.github.kwyrzyk.puzzlevision.ui.components.rememberScreenInfo
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

class ScanEvents(
    val menus: ScrambleMenuEvents,
    val onStartOver: () -> Unit,
    val onInfoClosed: () -> Unit = {}
)

/** E1; [preview] is the camera. */
@Composable
fun ScanScreen(
    state: ScanUiState,
    guide: ScanGuide,
    puzzles: PuzzleChoice,
    choice: ScrambleChoice,
    events: ScanEvents,
    modifier: Modifier = Modifier,
    /** The info opens by itself, as on the first scan. */
    infoFirst: Boolean = false,
    preview: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        val puzzleInfo = puzzles.picked.scanSetup?.info?.let { stringResource(it) }
        val info = rememberScreenInfo(
            stringResource(R.string.info_title_scan),
            listOfNotNull(stringResource(R.string.info_scan), puzzleInfo).joinToString("\n\n"),
            infoFirst,
            events.onInfoClosed
        )
        PickedHeader(puzzles, choice, events.menus, info)
        CameraPermissionGate(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Palette.Surface)
        ) {
            BoxWithConstraints(
                Modifier
                    .fillMaxSize()
                    .onSizeChanged { DebugLog.d("scan") { "preview ${it.width}x${it.height} px" } }
            ) {
                preview()
                ScanOverlay(state, guide, Modifier.fillMaxSize())
                state.turn?.let { TurnChevrons(it, Modifier.fillMaxSize()) }
                // Above the frame shape, so the puzzle in it stays visible.
                val aboveFrame = (maxHeight - maxWidth * ScanFrame.SHAPE.toFloat()) / 2
                if (state.notice == ScanNotice.Duplicate) {
                    DuplicateNotice(Modifier.align(Alignment.TopCenter).height(aboveFrame))
                }
                Column(Modifier.align(Alignment.BottomCenter)) {
                    when (state.notice) {
                        ScanNotice.Turn -> PreviewBar(R.string.scan_turn)
                        ScanNotice.Complete -> PreviewBar(R.string.scan_complete)
                        ScanNotice.Duplicate, ScanNotice.None -> {}
                    }
                    ScanProgress(state, guide.viewMark, events.onStartOver)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlineButton(
                stringResource(R.string.scrambles_title),
                { events.menus.onOpenList(choice.session?.id) },
                emphasized = false
            )
            SessionMenu(choice, events.menus, Modifier.weight(1f))
            ScrambleMenu(choice, events.menus)
        }
    }
}

/** Captured views and the restart over the preview, on a see-through dark ground to stay visible. */
@Composable
private fun ScanProgress(state: ScanUiState, viewMark: Shape, onStartOver: () -> Unit) {
    val ground = Palette.Background.copy(alpha = 0.5f)
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(8.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(BarButtonSize).background(ground).padding(horizontal = 12.dp)
        ) {
            ViewMarks(state.captured, state.total, viewMark)
            Text(
                stringResource(R.string.capture_count, state.captured, state.total),
                color = Palette.Text,
                style = MonoStyles.Value
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(BarButtonSize)
                .background(ground)
                .clickable(role = Role.Button, onClick = onStartOver)
        ) {
            Icon(
                painterResource(R.drawable.ic_restart),
                contentDescription = stringResource(R.string.start_over),
                tint = Palette.Text,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

@Composable
private fun PreviewBar(@StringRes text: Int) {
    Text(
        stringResource(text),
        color = Palette.Text,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .fillMaxWidth()
            .background(Palette.Background.copy(alpha = 0.85f))
            .padding(12.dp)
    )
}

/**
 * The [guide], green just after a capture, and a dot on each region found; centered, sized by the
 * preview width.
 */
@Composable
private fun ScanOverlay(state: ScanUiState, guide: ScanGuide, modifier: Modifier) {
    Canvas(modifier) {
        val middle = Offset(size.width / 2, size.height / 2)
        val shape = size.width * ScanFrame.SHAPE.toFloat()
        val bounds = Rect(middle, shape / 2)
        with(guide) { draw(bounds, if (state.confirming) Palette.Match else Palette.Text) }
        val cut = size.width * ScanFrame.CUT.toFloat()
        val corner = middle - Offset(cut / 2, cut / 2)
        state.centers.forEach { drawCircle(Palette.Match, 5.dp.toPx(), corner + it * cut) }
    }
}

/**
 * E1b, P4: still chevrons over the frame shape pointing to [degrees] (as `ViewSpec.arrival`);
 * their columns light up once, one after another in the direction of the turn.
 */
@Composable
private fun TurnChevrons(degrees: Float, modifier: Modifier) {
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        sweep.animateTo(
            COLUMNS.toFloat(),
            tween(ScanViewModel.TURN_MS, easing = LinearEasing)
        )
    }
    val lit = sweep.value.toInt()
    Canvas(modifier) {
        val middle = Offset(size.width / 2, size.height / 2)
        val cell = size.width * ScanFrame.SHAPE.toFloat() / COLUMNS
        val arm = cell * 0.25f
        val line = Stroke(cell * 0.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        rotate(degrees, middle) {
            for (row in 0 until COLUMNS) {
                for (column in 0 until COLUMNS) {
                    val at = middle + Offset(column - 1f, row - 1f) * cell
                    val chevron = Path().apply {
                        moveTo(at.x - arm / 2, at.y - arm)
                        lineTo(at.x + arm / 2, at.y)
                        lineTo(at.x - arm / 2, at.y + arm)
                    }
                    val alpha = if (column == lit) 0.9f else 0.25f
                    drawPath(chevron, Palette.Match.copy(alpha = alpha), style = line)
                }
            }
        }
    }
}

private const val COLUMNS = 3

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
private fun ViewMarks(captured: Int, total: Int, shape: Shape) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        repeat(total) { idx ->
            val look = when {
                idx < captured -> Modifier.background(Palette.Text, shape)
                idx == captured -> Modifier.border(2.dp, Palette.Text, shape)
                else -> Modifier.border(1.dp, Palette.TextSecondary, shape)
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
            ScanUiState(
                emptyList(),
                CaptureState.Searching,
                ScanNotice.Turn,
                turn = 0f,
                captured = 3,
                total = 6
            ),
            SquareGuide,
            PREVIEW_PUZZLES,
            PREVIEW_CHOICE,
            ScanEvents(NO_MENU_EVENTS, {})
        ) {}
    }
}

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 760)
@Composable
private fun ScanScreenDuplicatePreview() {
    DisMissTheme {
        ScanScreen(
            ScanUiState(
                emptyList(),
                CaptureState.Searching,
                ScanNotice.Duplicate,
                captured = 1,
                total = 2
            ),
            ClockGuide,
            PREVIEW_PUZZLES,
            ScrambleChoice(),
            ScanEvents(NO_MENU_EVENTS, {})
        ) {}
    }
}
