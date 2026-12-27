package io.github.kwyrzyk.puzzlevision.ui.capture

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kwyrzyk.puzzlevision.DebugLog
import io.github.kwyrzyk.puzzlevision.core.ocr.FoundScramble
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextDetector
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextReader
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleBandPlaces
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** [ScrambleCaptureScreen] with its view model and the camera; [onRead] with the scramble. */
@Composable
fun ScrambleCaptureRoute(
    puzzles: PuzzleChoice,
    reader: ScrambleTextReader<Bitmap>,
    places: ScrambleBandPlaces,
    /** Of a scramble, set by the user or the puzzle's default. */
    lengths: IntRange,
    onBack: () -> Unit,
    onKeyboard: () -> Unit,
    onRead: (String) -> Unit,
    /** Several scrambles on a photo. */
    onFound: (Bitmap, List<FoundScramble>) -> Unit
) {
    val puzzle = puzzles.picked
    val viewModel = viewModel {
        ScrambleCaptureViewModel(
            puzzle.id,
            ScrambleTextDetector(
                reader,
                puzzle.ocrHints,
                lengths,
                onLines = { lines ->
                    DebugLog.d("ocr") {
                        DebugLog.fields(
                            *lines.mapIndexed { idx, (text, isMoves) ->
                                "line$idx" to (if (isMoves) "moves:" else "other:") + text
                            }.toTypedArray()
                        )
                    }
                }
            ),
            places
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val camera = remember { PhotoCamera(context) }
    val executor = remember { Executors.newSingleThreadExecutor() }
    DisposableEffect(Unit) { onDispose(executor::shutdown) }

    val step = state.step
    LaunchedEffect(step) {
        when (step) {
            is CaptureStep.Read -> {
                viewModel.restart()
                onRead(step.scramble)
            }

            is CaptureStep.Found -> {
                viewModel.restart()
                onFound(step.photo, step.scrambles)
            }

            else -> {}
        }
    }
    val back = {
        when (step) {
            is CaptureStep.Reading -> viewModel.stopReading()
            is CaptureStep.Picked -> viewModel.restart()
            else -> onBack()
        }
    }
    BackHandler(onBack = back)

    val takePhoto = {
        if (viewModel.startPhoto()) {
            val band = if (state.many) ScrambleBand.WHOLE else state.band
            camera.takePhoto(
                executor,
                onPhoto = {
                    val photo = it.cut(band)
                    context.mainExecutor.execute { viewModel.read(photo) }
                },
                onFailure = viewModel::failPhoto
            )
        }
    }
    val scope = rememberCoroutineScope()
    val gallery = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri == null) {
            viewModel.keepPicked()
        } else {
            scope.launch {
                val photo = runCatching { withContext(Dispatchers.IO) { context.loadPhoto(uri) } }
                photo.fold(viewModel::pick) { viewModel.failPhoto() }
            }
        }
    }
    val openGallery = { gallery.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) }
    val pickPhoto = {
        if (viewModel.startPhoto(picked = true) || viewModel.pickAnother()) openGallery()
    }
    val turnPhoto = {
        (step as? CaptureStep.Picked)?.let {
            scope.launch {
                viewModel.replacePicked(withContext(Dispatchers.Default) { it.photo.turned() })
            }
        }
        Unit
    }
    ScrambleCaptureScreen(
        state = state,
        puzzles = puzzles,
        events = ScrambleCaptureEvents(
            onBack = back,
            onKeyboard = onKeyboard,
            onGallery = pickPhoto,
            onCamera = viewModel::restart,
            onTurn = turnPhoto,
            onScan = viewModel::readPicked,
            onMoveBand = viewModel::moveBand,
            onResizeBand = viewModel::resizeBand,
            onFocus = camera::focus,
            onShutter = takePhoto,
            onPickMode = viewModel::pickMode,
            onDismissProblem = viewModel::dismissProblem
        )
    ) {
        PhotoPreview(camera, state.band.takeUnless { state.many }, Modifier.fillMaxSize())
    }
}
