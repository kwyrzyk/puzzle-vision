package io.github.kwyrzyk.puzzlevision.ui.scan

import android.util.Size
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.rememberLifecycleOwner
import java.util.concurrent.Executor

/**
 * Back camera preview; [analyzer] gets RGBA frames of about 640 x 480, the latest only. The
 * analysis crop is the part shown in the preview.
 */
@Composable
fun CameraPreview(
    analyzer: ImageAnalysis.Analyzer,
    executor: Executor,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Its end releases this preview only; unbind() would also stop the one that replaces it.
    val lifecycleOwner = rememberLifecycleOwner()
    val controller = remember {
        LifecycleCameraController(context).apply {
            setEnabledUseCases(CameraController.IMAGE_ANALYSIS)
            previewResolutionSelector = FOUR_THREE
            imageAnalysisResolutionSelector = ANALYSIS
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
    AndroidView(
        factory = {
            PreviewView(it).apply {
                // A surface view would draw past the bounds where the image is cropped.
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                this.controller = controller
                // No touch while scanning: the screen would time out.
                keepScreenOn = true
            }
        },
        modifier = modifier.clipToBounds()
    )
}

/** Preview and analysis of one aspect ratio, so both see the same field of view. */
private val FOUR_THREE = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .build()

private val ANALYSIS = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .setResolutionStrategy(
        ResolutionStrategy(
            Size(640, 480),
            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
        )
    )
    .build()
