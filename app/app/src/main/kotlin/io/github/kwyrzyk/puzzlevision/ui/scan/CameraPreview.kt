package io.github.kwyrzyk.puzzlevision.ui.scan

import android.util.Size
import androidx.camera.core.CameraState
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.rememberLifecycleOwner
import java.util.concurrent.Executor
import kotlinx.coroutines.delay

/**
 * Back camera preview; [analyzer] gets RGBA frames of about 640 x 480, 1280 x 960 if
 * [largeFrames], the latest only. The analysis crop is the part shown in the preview. Exposure is
 * metered in the middle, where the puzzle is; a tap focuses and meters there for a while.
 */
@Composable
fun CameraPreview(
    analyzer: ImageAnalysis.Analyzer,
    executor: Executor,
    modifier: Modifier = Modifier,
    largeFrames: Boolean = false
) {
    val context = LocalContext.current
    // Its end releases this preview only; unbind() would also stop the one that replaces it.
    val lifecycleOwner = rememberLifecycleOwner()
    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            previewResolutionSelector = FOUR_THREE
            imageAnalysisResolutionSelector = if (largeFrames) ANALYSIS_LARGE else ANALYSIS
            // Taps are handled below: the controller's would clear the metering of the middle.
            isTapToFocusEnabled = false
            // Frames turned as the screen, fixed in portrait: the motion sensor flips them when
            // the phone points down at the puzzle.
            isAutoRotationEnabled = false
            imageAnalysisBackpressureStrategy = ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
            imageAnalysisOutputImageFormat = ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888
        }
    }
    DisposableEffect(lifecycleOwner, analyzer) {
        controller.setImageAnalysisAnalyzer(executor, analyzer)
        controller.bindToLifecycle(lifecycleOwner)
        onDispose { controller.clearImageAnalysisAnalyzer() }
    }
    LaunchedEffect(controller, largeFrames) {
        val selector = if (largeFrames) ANALYSIS_LARGE else ANALYSIS
        if (controller.imageAnalysisResolutionSelector !== selector) {
            controller.imageAnalysisResolutionSelector = selector
            // The camera binds again.
            delay(REBIND_MS)
        }
        controller.awaitOpen()
        controller.meterMiddle()
    }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var tapAt by remember { mutableStateOf<Offset?>(null) }
    LaunchedEffect(tapAt) {
        if (tapAt == null) return@LaunchedEffect
        delay(TAP_MS)
        controller.meterMiddle()
        tapAt = null
    }
    AndroidView(
        factory = {
            PreviewView(it).apply {
                // A surface view would draw past the bounds where the image is cropped.
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                this.controller = controller
                previewView = this
                // No touch while scanning: the screen would time out.
                keepScreenOn = true
            }
        },
        modifier = modifier
            .clipToBounds()
            .pointerInput(controller) {
                detectTapGestures { at ->
                    val view = previewView ?: return@detectTapGestures
                    val point = view.meteringPointFactory.createPoint(at.x, at.y)
                    // Focus locks until the middle is metered again.
                    controller.cameraControl?.startFocusAndMetering(
                        FocusMeteringAction.Builder(point).disableAutoCancel().build()
                    )
                    tapAt = at
                }
            }
    )
}

/** The camera opens once the preview is shown. */
private suspend fun LifecycleCameraController.awaitOpen() {
    while (cameraInfo?.cameraState?.value?.type != CameraState.Type.OPEN) delay(CAMERA_WAIT_MS)
}

/**
 * Exposure from the middle of the frame, kept; focus stays continuous. Without it, bright lamps
 * in view darken the puzzle.
 */
private fun LifecycleCameraController.meterMiddle() {
    val point = SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(0.5f, 0.5f, METERED)
    cameraControl?.startFocusAndMetering(
        FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AE).disableAutoCancel().build()
    )
}

/** Share of the frame's width and height metered in the middle. */
private const val METERED = 0.5f

private const val CAMERA_WAIT_MS = 100L

private const val REBIND_MS = 500L

/** ms a tap holds its focus and metering. */
private const val TAP_MS = 5_000L

/** Preview and analysis of one aspect ratio, so both see the same field of view. */
private val FOUR_THREE = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .build()

private val ANALYSIS = analysis(Size(640, 480))

private val ANALYSIS_LARGE = analysis(Size(1280, 960))

private fun analysis(size: Size) = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .setResolutionStrategy(
        ResolutionStrategy(
            size,
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
        )
    )
    .build()
