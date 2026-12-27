package io.github.kwyrzyk.puzzlevision.ui.components

import androidx.camera.core.CameraState
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.MeteringPoint
import androidx.camera.core.SurfaceOrientedMeteringPointFactory
import androidx.camera.view.CameraController
import kotlinx.coroutines.delay

/** The camera opens once the preview is shown. */
suspend fun CameraController.awaitOpen() {
    while (cameraInfo?.cameraState?.value?.type != CameraState.Type.OPEN) delay(CAMERA_WAIT_MS)
}

/**
 * Exposure from [point], kept; focus stays continuous. Without it, bright lamps or a lit screen
 * in view change the brightness of what is read.
 */
fun CameraController.meterExposure(point: MeteringPoint = middle()) {
    cameraControl?.startFocusAndMetering(
        FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AE).disableAutoCancel().build()
    )
}

/** Focus and exposure at [point], kept until metered again. */
fun CameraController.focusAndMeter(point: MeteringPoint) {
    cameraControl?.startFocusAndMetering(
        FocusMeteringAction.Builder(point).disableAutoCancel().build()
    )
}

/** Half of the frame's width and height in its middle. */
private fun middle() = SurfaceOrientedMeteringPointFactory(1f, 1f).createPoint(0.5f, 0.5f, 0.5f)

private const val CAMERA_WAIT_MS = 100L

/** ms a tap holds its focus and metering. */
const val TAP_MS = 5_000L
