package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import io.github.kwyrzyk.puzzlevision.core.scan.AutoCapture
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState
import io.github.kwyrzyk.puzzlevision.core.scan.FrameReading
import io.github.kwyrzyk.puzzlevision.puzzle.ScanSetup
import io.github.kwyrzyk.puzzlevision.vision.SquareCut
import io.github.kwyrzyk.puzzlevision.vision.ViewScanner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Rect

data class ScanUiState(
    /** Centers of the regions that may be cells, 0..1 within the cut square. */
    val centers: List<Offset>,
    val capture: CaptureState,
    val notice: ScanNotice,
    /** With [ScanNotice.Turn]: [io.github.kwyrzyk.puzzlevision.core.scan.ViewSpec.arrival]. */
    val turn: Float? = null,
    /** Just after a capture, also the last one: the frame is green. */
    val confirming: Boolean = false,
    val captured: Int,
    val total: Int
)

/** What the preview tells, besides the dots. */
enum class ScanNotice { None, Turn, Duplicate, Complete }

/** Square cut of the frame and the frame shape, as shares of the preview width. */
object ScanFrame {
    const val CUT = 0.9
    const val SHAPE = 0.8

    /** px; the segmentation parameters are for this width. */
    const val CUT_SIZE = 300
}

class ScanViewModel<R>(setup: ScanSetup<R>) : ViewModel() {
    private val scanner = ViewScanner(setup.vision)
    private val autoCapture = AutoCapture(setup.scan)
    private val views = setup.scan.plan.views
    private val cut = SquareCut(ScanFrame.CUT, ScanFrame.CUT_SIZE)
    private val mutableState = MutableStateFlow(start())

    /** Held until the next capture: the duplicate is held again right after. */
    private var duplicate = false

    /** ms; the face just captured is still in view while the puzzle turns. */
    private var capturedAt: Long? = null

    val state: StateFlow<ScanUiState> = mutableState.asStateFlow()

    /** Frames and resets, one at a time off the main thread. */
    val executor: ExecutorService = Executors.newSingleThreadExecutor()

    val analyzer = ImageAnalysis.Analyzer { image -> image.use(::analyze) }

    fun reset() = executor.execute {
        autoCapture.reset()
        duplicate = false
        capturedAt = null
        mutableState.value = start()
    }

    override fun onCleared() = executor.shutdown()

    private fun start() = ScanUiState(
        emptyList(),
        CaptureState.Searching,
        ScanNotice.None,
        captured = 0,
        total = views.size
    )

    private fun analyze(image: ImageProxy) {
        val plane = image.planes.first()
        val rgba =
            Mat(image.height, image.width, CvType.CV_8UC4, plane.buffer, plane.rowStride.toLong())
        val crop = image.cropRect.run { Rect(left, top, width(), height()) }
        val upright = cut.cut(rgba, crop, image.imageInfo.rotationDegrees)
        rgba.release()
        val next = autoCapture.captures.size.coerceAtMost(views.lastIndex)
        // One pattern per view for grid puzzles.
        val template = views[next].patterns.first().template
        val view = scanner.read(upright, template)
        upright.release()
        val timeMs = image.imageInfo.timestamp / 1_000_000
        val capture = autoCapture.onFrame(FrameReading(timeMs, view))
        when (capture) {
            is CaptureState.Duplicate -> {
                if (!since(timeMs, QUIET_MS)) duplicate = true
            }

            is CaptureState.Captured -> {
                duplicate = false
                capturedAt = timeMs
            }

            else -> {}
        }
        val captured = autoCapture.captures.size
        val confirming = since(timeMs, TURN_MS)
        val notice = when {
            // Also on the frame of the last capture.
            captured == views.size -> ScanNotice.Complete

            confirming -> ScanNotice.Turn

            duplicate -> ScanNotice.Duplicate

            else -> ScanNotice.None
        }
        val size = ScanFrame.CUT_SIZE.toFloat()
        mutableState.value = ScanUiState(
            // The face just captured is still in view while the puzzle turns.
            centers = if (confirming) {
                emptyList()
            } else {
                view.detection.regions.map { Offset(it.x.toFloat() / size, it.y.toFloat() / size) }
            },
            capture = capture,
            notice = notice,
            turn = views.getOrNull(captured)?.arrival?.toFloat().takeIf {
                notice == ScanNotice.Turn
            },
            confirming = confirming,
            captured = captured,
            total = views.size
        )
    }

    /** Less than [ms] after the last capture. */
    private fun since(timeMs: Long, ms: Int) = capturedAt?.let { timeMs - it < ms } ?: false

    companion object {
        /** The frame is green this long after a capture; the chevrons sweep once in it. */
        const val TURN_MS = 900

        /** No duplicate notice this long after a capture. */
        private const val QUIET_MS = 2000
    }
}
