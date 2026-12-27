package io.github.kwyrzyk.puzzlevision.ui.capture

import android.content.Context
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.view.CameraController
import androidx.camera.view.LifecycleCameraController
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.rememberLifecycleOwner
import io.github.kwyrzyk.puzzlevision.ui.components.TAP_MS
import io.github.kwyrzyk.puzzlevision.ui.components.awaitOpen
import io.github.kwyrzyk.puzzlevision.ui.components.focusAndMeter
import io.github.kwyrzyk.puzzlevision.ui.components.meterExposure
import java.util.concurrent.Executor
import kotlinx.coroutines.delay

/** The back camera for photos of the best quality. */
class PhotoCamera(private val context: Context) {
    internal val controller = LifecycleCameraController(context).apply {
        setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        previewResolutionSelector = FOUR_THREE
        imageCaptureResolutionSelector = FOUR_THREE
        imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
        // Photos turned as the screen, fixed in portrait: the motion sensor turns them when the
        // phone points down at a sheet.
        isAutoRotationEnabled = false
    }

    internal var view: PreviewView? = null

    /** The last tap, until the band is metered again. */
    internal var tapped by mutableStateOf<Offset?>(null)

    /** Focuses and meters on [point] of the preview, px, for a while. */
    fun focus(point: Offset) {
        val target = view?.meteringPointFactory?.createPoint(point.x, point.y) ?: return
        controller.focusAndMeter(target)
        tapped = point
    }

    /** Exposure from [band], or from the middle of the preview if null. */
    internal fun meter(band: ScrambleBand?) {
        val view = view
        if (band == null || view == null || view.height == 0) return controller.meterExposure()
        val middle = view.height * (band.top + band.height / 2)
        controller.meterExposure(
            view.meteringPointFactory.createPoint(view.width / 2f, middle, band.height)
        )
    }

    /** [onPhoto] runs on [executor] with the photo open, [onFailure] on the main thread. */
    fun takePhoto(executor: Executor, onPhoto: (ImageProxy) -> Unit, onFailure: () -> Unit) =
        controller.takePicture(
            executor,
            object : ImageCapture.OnImageCapturedCallback() {
                override fun onCaptureSuccess(image: ImageProxy) = image.use(onPhoto)

                override fun onError(exception: ImageCaptureException) =
                    context.mainExecutor.execute(onFailure)
            }
        )
}

/** Exposure is metered in [band], in the middle without one; a tap holds for a while. */
@Composable
fun PhotoPreview(camera: PhotoCamera, band: ScrambleBand?, modifier: Modifier = Modifier) {
    val lifecycleOwner = rememberLifecycleOwner()
    DisposableEffect(lifecycleOwner, camera) {
        camera.controller.bindToLifecycle(lifecycleOwner)
        onDispose { camera.view = null }
    }
    LaunchedEffect(camera, band, camera.tapped) {
        if (camera.tapped != null) {
            delay(TAP_MS)
            camera.tapped = null
            return@LaunchedEffect
        }
        // Once the band stops moving.
        delay(SETTLE_MS)
        camera.controller.awaitOpen()
        camera.meter(band)
    }
    AndroidView(
        factory = {
            PreviewView(it).apply {
                implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                scaleType = PreviewView.ScaleType.FILL_CENTER
                controller = camera.controller
                camera.view = this
            }
        },
        modifier = modifier.clipToBounds()
    )
}

private const val SETTLE_MS = 300L

/** Preview and photo of one aspect ratio, so both see the same field of view. */
private val FOUR_THREE = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .build()
