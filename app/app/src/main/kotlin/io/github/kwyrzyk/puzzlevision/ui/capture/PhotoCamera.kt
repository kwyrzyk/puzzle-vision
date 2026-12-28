package io.github.kwyrzyk.puzzlevision.ui.capture

import android.content.Context
import androidx.camera.core.FocusMeteringAction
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.rememberLifecycleOwner
import java.util.concurrent.Executor

/** The back camera for photos of the best quality. */
class PhotoCamera(private val context: Context) {
    internal val controller = LifecycleCameraController(context).apply {
        setEnabledUseCases(CameraController.IMAGE_CAPTURE)
        previewResolutionSelector = FOUR_THREE
        imageCaptureResolutionSelector = FOUR_THREE
        imageCaptureMode = ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
    }

    internal var view: PreviewView? = null

    /** Focuses on [point] of the preview, px. */
    fun focus(point: Offset) {
        val target = view?.meteringPointFactory?.createPoint(point.x, point.y) ?: return
        controller.cameraControl
            ?.startFocusAndMetering(FocusMeteringAction.Builder(target).build())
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

@Composable
fun PhotoPreview(camera: PhotoCamera, modifier: Modifier = Modifier) {
    val lifecycleOwner = rememberLifecycleOwner()
    DisposableEffect(lifecycleOwner, camera) {
        camera.controller.bindToLifecycle(lifecycleOwner)
        onDispose { camera.view = null }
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

/** Preview and photo of one aspect ratio, so both see the same field of view. */
private val FOUR_THREE = ResolutionSelector.Builder()
    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
    .build()
