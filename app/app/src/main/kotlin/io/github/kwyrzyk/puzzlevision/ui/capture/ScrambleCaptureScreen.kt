package io.github.kwyrzyk.puzzlevision.ui.capture

import android.graphics.Bitmap
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.ui.components.AppDialog
import io.github.kwyrzyk.puzzlevision.ui.components.CameraPermissionGate
import io.github.kwyrzyk.puzzlevision.ui.components.DialogAction
import io.github.kwyrzyk.puzzlevision.ui.components.DialogText
import io.github.kwyrzyk.puzzlevision.ui.components.DialogTone
import io.github.kwyrzyk.puzzlevision.ui.components.OutlineButton
import io.github.kwyrzyk.puzzlevision.ui.components.bars.BarButtonSize
import io.github.kwyrzyk.puzzlevision.ui.components.bars.HeaderTopBar
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PREVIEW_PUZZLES
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleMenu
import io.github.kwyrzyk.puzzlevision.ui.components.rememberScreenInfo
import io.github.kwyrzyk.puzzlevision.ui.theme.DisMissTheme
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette

class ScrambleCaptureEvents(
    val onBack: () -> Unit,
    val onKeyboard: () -> Unit,
    val onGallery: () -> Unit,
    /** Back from a picture of the gallery to the camera. */
    val onCamera: () -> Unit,
    /** A quarter clockwise. */
    val onTurn: () -> Unit,
    val onScan: () -> Unit,
    /** By a share of the preview height. */
    val onMoveBand: (Float) -> Unit,
    val onResizeBand: (Float) -> Unit,
    /** On a point of the preview, px. */
    val onFocus: (Offset) -> Unit,
    val onShutter: () -> Unit,
    /** True: many scrambles on the whole view. */
    val onPickMode: (Boolean) -> Unit,
    val onDismissProblem: () -> Unit
)

/** E3, one scramble; [preview] is the camera. */
@Composable
fun ScrambleCaptureScreen(
    state: ScrambleCaptureState<Bitmap>,
    puzzles: PuzzleChoice,
    events: ScrambleCaptureEvents,
    modifier: Modifier = Modifier,
    preview: @Composable () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        val info =
            rememberScreenInfo(
                stringResource(R.string.new_scramble),
                stringResource(R.string.info_capture)
            )
        HeaderTopBar(stringResource(R.string.new_scramble), events.onBack, onInfoClick = info)
        PuzzleMenu(puzzles, Modifier.fillMaxWidth())
        SourceTabs(state.gallery, events)
        val area = Modifier
            .fillMaxWidth()
            .weight(1f)
            .background(Palette.Surface)
        val step = state.step
        if (step is CaptureStep.Reading) {
            ReadingPhoto(step.photo, area)
        } else if (step is CaptureStep.Picked) {
            Photo(step.photo, area)
        } else if (state.gallery) {
            // The gallery is open: no camera behind it.
            Box(area)
        } else {
            CameraPermissionGate(area) {
                preview()
                if (state.many) FocusOverlay(events) else BandOverlay(state.band, events)
            }
        }
        if (state.gallery) {
            PickedControls(events)
        } else {
            CaptureControls(state.many, enabled = step == CaptureStep.Aiming, events)
        }
    }
    when (val step = state.step) {
        is CaptureStep.NoScramble -> Problem(
            R.string.no_scramble_found,
            when {
                step.picked -> R.string.no_scramble_found_picked_detail
                step.whole -> R.string.no_scramble_found_view_detail
                else -> R.string.no_scramble_found_detail
            },
            events.onDismissProblem
        )

        CaptureStep.NoPhoto ->
            Problem(R.string.no_photo, R.string.no_photo_detail, events.onDismissProblem)

        else -> {}
    }
}

@Composable
private fun Problem(@StringRes title: Int, @StringRes detail: Int, onDismiss: () -> Unit) {
    AppDialog(
        title = stringResource(title),
        actions = listOf(DialogAction(stringResource(R.string.ok), onDismiss)),
        onDismiss = onDismiss,
        tone = DialogTone.Warning,
        icon = R.drawable.ic_verdict_warning
    ) { DialogText(stringResource(detail)) }
}

/** Ways to add a scramble; this screen is the camera or a picture of the gallery. */
@Composable
private fun SourceTabs(gallery: Boolean, events: ScrambleCaptureEvents) {
    Row(Modifier.fillMaxWidth().border(1.dp, Palette.Line)) {
        SourceTab(R.string.source_camera, picked = !gallery, Modifier.weight(1f), events.onCamera)
        SourceTab(R.string.source_gallery, picked = gallery, Modifier.weight(1f), events.onGallery)
        SourceTab(R.string.source_keyboard, picked = false, Modifier.weight(1f), events.onKeyboard)
    }
}

@Composable
private fun SourceTab(
    @StringRes name: Int,
    picked: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(BarButtonSize)
            .background(if (picked) Palette.Text else Palette.Background)
            .clickable(enabled = !picked, role = Role.Tab, onClick = onClick)
    ) {
        Text(
            stringResource(name),
            color = if (picked) Palette.Background else Palette.Text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/** A picture of the gallery before it is read. */
@Composable
private fun Photo(photo: Bitmap, modifier: Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Image(
            photo.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier.aspectRatio(photo.width.toFloat() / photo.height)
        )
    }
}

/** Pick another | turn | scan. */
@Composable
private fun PickedControls(events: ScrambleCaptureEvents) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlineButton(
            stringResource(R.string.pick_another),
            events.onGallery,
            Modifier.weight(1f),
            emphasized = false
        )
        TurnButton(events.onTurn)
        Button(
            onClick = events.onScan,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = Palette.Match,
                contentColor = Palette.Background
            ),
            modifier = Modifier.weight(1f).height(48.dp)
        ) {
            Text(stringResource(R.string.scan_picked))
        }
    }
}

@Composable
private fun TurnButton(onClick: () -> Unit) {
    val description = stringResource(R.string.cd_turn_photo)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(48.dp)
            .border(1.dp, Palette.LineStrong)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Icon(painterResource(R.drawable.ic_turn), contentDescription = null, tint = Palette.Text)
    }
}

/** The photo being read, as wide as the preview was. */
@Composable
private fun ReadingPhoto(photo: Bitmap, modifier: Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Image(
            photo.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .weight(1f, fill = false)
                .aspectRatio(photo.width.toFloat() / photo.height)
        )
        CircularProgressIndicator(
            color = Palette.Text,
            modifier = Modifier.padding(bottom = 24.dp).size(36.dp)
        )
    }
}

/**
 * The band clear, the rest of the preview dimmed. Dragging the band moves it, dragging its bottom
 * edge changes the height, a tap focuses.
 */
@Composable
private fun BandOverlay(band: ScrambleBand, events: ScrambleCaptureEvents) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = events.onFocus) }
    ) {
        val height = constraints.maxHeight.toFloat()
        val top = maxHeight * band.top
        val bottom = maxHeight * band.bottom
        val moving = rememberDraggableState { events.onMoveBand(it / height) }
        val resizing = rememberDraggableState { events.onResizeBand(it / height) }
        Box(Modifier.fillMaxWidth().height(top).background(Dimmed))
        Box(
            Modifier
                .offset(y = bottom)
                .fillMaxWidth()
                .height(maxHeight - bottom)
                .background(Dimmed)
        )
        Box(
            Modifier
                .offset(y = top)
                .fillMaxWidth()
                .height(bottom - top)
                .draggable(moving, Orientation.Vertical)
        ) {
            HorizontalDivider(thickness = 2.dp, color = Palette.Text)
            HorizontalDivider(
                Modifier.align(Alignment.BottomCenter),
                thickness = 2.dp,
                color = Palette.Text
            )
        }
        BandHandle(
            Modifier
                .align(Alignment.TopCenter)
                .offset(y = bottom - BarButtonSize / 2)
                .draggable(resizing, Orientation.Vertical)
        )
        Text(
            stringResource(R.string.band_hint),
            color = Palette.Text,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodySmall,
            // Whole above the band, under it when there is no room above.
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .layout { measurable, constraints ->
                    val hint = measurable.measure(constraints)
                    val above = (top - HintGap).roundToPx() - hint.height
                    val y = if (above >= 0) above else (bottom + 16.dp).roundToPx()
                    layout(hint.width, hint.height) { hint.place(0, y) }
                }
        )
    }
}

/** The whole preview is read; a tap focuses. */
@Composable
private fun FocusOverlay(events: ScrambleCaptureEvents) {
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onTap = events.onFocus) }
    )
}

/** One scramble | shutter | many. */
@Composable
private fun CaptureControls(many: Boolean, enabled: Boolean, events: ScrambleCaptureEvents) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeButton(R.string.mode_one, picked = !many, Modifier.weight(1f)) {
            events.onPickMode(false)
        }
        ShutterButton(enabled, events.onShutter, Modifier)
        ModeButton(R.string.mode_many, picked = many, Modifier.weight(1f)) {
            events.onPickMode(true)
        }
    }
}

@Composable
private fun ModeButton(
    @StringRes name: Int,
    picked: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(BarButtonSize)
            .border(1.dp, if (picked) Palette.Text else Palette.Line)
            .background(if (picked) Palette.Text else Palette.Background)
            .selectable(picked, role = Role.RadioButton, onClick = onClick)
    ) {
        Text(
            stringResource(name),
            color = if (picked) Palette.Background else Palette.Text,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

/** On the middle of the bottom edge; the touch area is larger than the mark. */
@Composable
private fun BandHandle(modifier: Modifier) {
    Box(contentAlignment = Alignment.Center, modifier = modifier.size(96.dp, BarButtonSize)) {
        Column(
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.size(56.dp, 20.dp).background(Palette.Text)
        ) {
            repeat(2) { Box(Modifier.width(28.dp).height(2.dp).background(Palette.Background)) }
        }
    }
}

@Composable
private fun ShutterButton(enabled: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val description = stringResource(R.string.cd_take_photo)
    val color = if (enabled) Palette.Text else Palette.LineStrong
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(72.dp)
            .clip(CircleShape)
            .border(2.dp, color, CircleShape)
            .clickable(enabled, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = description }
    ) {
        Box(Modifier.size(56.dp).background(color, CircleShape))
    }
}

private val Dimmed = Palette.Background.copy(alpha = 0.62f)

/** Between the hint and the top of the band. */
private val HintGap = 12.dp

private val PREVIEW_EVENTS = ScrambleCaptureEvents({}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, {})

@Preview(showBackground = true, backgroundColor = 0xFF0E0F11, widthDp = 360, heightDp = 760)
@Composable
private fun ScrambleCaptureScreenPreview() {
    DisMissTheme {
        val state = ScrambleCaptureState<Bitmap>(ScrambleBand.start(null))
        ScrambleCaptureScreen(state, PREVIEW_PUZZLES, PREVIEW_EVENTS) {}
    }
}
