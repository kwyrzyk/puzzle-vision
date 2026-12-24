package io.github.kwyrzyk.puzzlevision.ui.capture

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
import io.github.kwyrzyk.puzzlevision.core.store.Session
import io.github.kwyrzyk.puzzlevision.puzzle.ScramblePreview
import io.github.kwyrzyk.puzzlevision.ui.components.bars.HeaderTopBar
import io.github.kwyrzyk.puzzlevision.ui.components.net.PuzzleNet
import io.github.kwyrzyk.puzzlevision.ui.components.rememberScreenInfo
import io.github.kwyrzyk.puzzlevision.ui.scramble.SaveTargetPicker
import io.github.kwyrzyk.puzzlevision.ui.scramble.SaveTargetSaver
import io.github.kwyrzyk.puzzlevision.ui.scramble.SessionNameDialog
import io.github.kwyrzyk.puzzlevision.ui.theme.MonoStyles
import io.github.kwyrzyk.puzzlevision.ui.theme.Palette
import java.time.LocalDateTime

class ScrambleChoiceEvents(
    val onBack: () -> Unit,
    /** By the index of a candidate. */
    val onToggle: (Int) -> Unit,
    val onFix: (Int) -> Unit,
    val onAdd: (SaveTarget) -> Unit,
    val onNameSession: (String) -> Unit,
    val onDismissNaming: () -> Unit
)

/** E4: [photo] with the scrambles outlined and numbered, and their list; a tap picks or drops. */
@Composable
fun ScrambleChoiceScreen(
    state: ScrambleChoiceState,
    photo: Bitmap,
    title: String,
    /** The state of the previewed scramble. */
    preview: ScramblePreview,
    events: ScrambleChoiceEvents,
    modifier: Modifier = Modifier
) {
    var target by rememberSaveable(stateSaver = SaveTargetSaver) {
        mutableStateOf<SaveTarget>(SaveTarget.NoSession)
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(16.dp)
    ) {
        val info = rememberScreenInfo(title, stringResource(R.string.info_choice))
        HeaderTopBar(title, events.onBack, onInfoClick = info)
        Text(
            stringResource(R.string.choose_scramble),
            color = Palette.TextSecondary,
            style = MaterialTheme.typography.labelMedium
        )
        PhotoAndNet(
            photo,
            state,
            preview,
            events.onToggle,
            Modifier.weight(1f).fillMaxWidth()
        )
        CandidateList(state.candidates, events, Modifier.weight(1f).fillMaxWidth())
        SaveTargetPicker(target, state.sessions, onTargetChange = { target = it })
        Button(
            onClick = { events.onAdd(target) },
            enabled = state.pickedCount > 0,
            shape = MaterialTheme.shapes.small,
            colors = ButtonDefaults.buttonColors(
                containerColor = Palette.Match,
                contentColor = Palette.Background
            ),
            modifier = Modifier.fillMaxWidth().height(48.dp)
        ) {
            Text(stringResource(R.string.add_picked, state.pickedCount))
        }
    }
    if (state.namingSession) {
        SessionNameDialog(
            stringResource(R.string.new_session),
            Session.defaultName(LocalDateTime.now()),
            events.onNameSession,
            onDismiss = events.onDismissNaming
        )
    }
}

@Composable
private fun CandidateList(
    candidates: List<Candidate>,
    events: ScrambleChoiceEvents,
    modifier: Modifier
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        itemsIndexed(candidates) { index, candidate ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(if (candidate.picked) 2.dp else 1.dp, lineOf(candidate))
                    .clickable(role = Role.Checkbox) { events.onToggle(index) }
                    .padding(start = 12.dp)
            ) {
                Text("${index + 1}", style = MonoStyles.Value, modifier = Modifier.width(28.dp))
                Text(
                    candidate.text,
                    style = MonoStyles.Scramble,
                    modifier = Modifier.weight(1f).padding(vertical = 12.dp)
                )
                IconButton(onClick = { events.onFix(index) }) {
                    Icon(
                        painterResource(R.drawable.ic_edit),
                        contentDescription = stringResource(R.string.cd_edit),
                        tint = Palette.TextSecondary
                    )
                }
            }
        }
    }
}

/**
 * The photo and the state of the previewed scramble side by side, the large one 2/3 of the width;
 * the small one swaps them.
 */
@Composable
private fun PhotoAndNet(
    photo: Bitmap,
    state: ScrambleChoiceState,
    preview: ScramblePreview,
    onToggle: (Int) -> Unit,
    modifier: Modifier
) {
    var netLarge by rememberSaveable { mutableStateOf(false) }
    val scramble = state.candidates.getOrNull(state.previewed)?.text.orEmpty()
    val faces = remember(scramble, preview) { preview.net(scramble) }
    val net = @Composable { inner: Modifier ->
        Box(inner, contentAlignment = Alignment.Center) { PuzzleNet(faces, Modifier.fillMaxSize()) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        val large = Modifier.weight(2f).fillMaxHeight()
        if (netLarge) {
            net(large)
        } else {
            OutlinedPhoto(photo, state.candidates, onToggle, large)
        }
        val description = stringResource(R.string.cd_swap_preview)
        val swap = { netLarge = !netLarge }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(SMALL_ASPECT)
                    .background(Palette.Surface)
                    .border(1.dp, Palette.Text)
            ) {
                if (netLarge) {
                    OutlinedPhoto(
                        photo,
                        state.candidates,
                        {},
                        Modifier.fillMaxSize().padding(2.dp),
                        compact = true
                    )
                } else {
                    net(Modifier.fillMaxSize().padding(2.dp))
                }
                // Over the small view, so that a tap swaps and does not pick.
                Box(Modifier.matchParentSize().clickable(role = Role.Button, onClick = swap))
            }
            // Under the small view, so that it covers nothing.
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .border(1.dp, Palette.LineStrong)
                    .clickable(role = Role.Button, onClick = swap)
                    .semantics { contentDescription = description }
            ) {
                Icon(
                    painterResource(R.drawable.ic_swap),
                    contentDescription = null,
                    tint = Palette.Text
                )
            }
        }
    }
}

private const val SMALL_ASPECT = 3f / 4f

private fun lineOf(candidate: Candidate) = if (candidate.picked) Palette.Match else Palette.Line

@Composable
private fun OutlinedPhoto(
    photo: Bitmap,
    candidates: List<Candidate>,
    onToggle: (Int) -> Unit,
    modifier: Modifier,
    /** In the small view: thinner outlines, smaller numbers. */
    compact: Boolean = false
) {
    BoxWithConstraints(contentAlignment = Alignment.Center, modifier = modifier) {
        val scale = minOf(
            constraints.maxWidth.toFloat() / photo.width,
            constraints.maxHeight.toFloat() / photo.height
        )
        val fit = with(LocalDensity.current) {
            Modifier.size((photo.width * scale).toDp(), (photo.height * scale).toDp())
        }
        val measurer = rememberTextMeasurer()
        Box(fit) {
            Image(photo.asImageBitmap(), contentDescription = null, Modifier.fillMaxSize())
            Canvas(
                Modifier
                    .fillMaxSize()
                    .pointerInput(candidates, scale) {
                        detectTapGestures { tap ->
                            val at = Point(tap.x / scale.toDouble(), tap.y / scale.toDouble())
                            val index = candidates.indexOfFirst { inside(it.outline, at) }
                            if (index >= 0) onToggle(index)
                        }
                    }
            ) {
                for ((index, candidate) in candidates.withIndex()) {
                    val color = if (candidate.picked) Palette.Match else Palette.Text
                    val corners = candidate.outline.map {
                        Offset(it.x.toFloat() * scale, it.y.toFloat() * scale)
                    }
                    val outline = Path().apply {
                        moveTo(corners[0].x, corners[0].y)
                        for (corner in corners.drop(1)) lineTo(corner.x, corner.y)
                        close()
                    }
                    if (candidate.picked) drawPath(outline, color.copy(alpha = 0.25f), style = Fill)
                    drawPath(outline, color, style = Stroke((if (compact) 1 else 2).dp.toPx()))
                    val style = MonoStyles.Value.copy(color = Palette.Background)
                    val number = measurer.measure(
                        "${index + 1}",
                        if (compact) style.copy(fontSize = style.fontSize * 0.6f) else style
                    )
                    val pad = (if (compact) 1.5f else 3f).dp.toPx()
                    val box = Size(number.size.width + 2 * pad, number.size.height.toFloat())
                    // Outside the outline: left of its top left corner, hanging down from it.
                    val corner = Offset(
                        (corners[0].x - box.width).coerceIn(0f, size.width - box.width),
                        corners[0].y.coerceIn(0f, size.height - box.height)
                    )
                    drawRect(color, corner, box)
                    drawText(number, topLeft = corner + Offset(pad, 0f))
                }
            }
        }
    }
}

/** [point] in the polygon of [corners] (ray casting). */
internal fun inside(corners: List<Point>, point: Point): Boolean {
    var inside = false
    for (idx in corners.indices) {
        val a = corners[idx]
        val b = corners[(idx + 1) % corners.size]
        if ((a.y > point.y) != (b.y > point.y) &&
            point.x < a.x + (point.y - a.y) * (b.x - a.x) / (b.y - a.y)
        ) {
            inside = !inside
        }
    }
    return inside
}
