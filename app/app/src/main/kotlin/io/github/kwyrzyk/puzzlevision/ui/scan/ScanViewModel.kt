package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.kwyrzyk.puzzlevision.BuildConfig
import io.github.kwyrzyk.puzzlevision.DebugLog
import io.github.kwyrzyk.puzzlevision.DebugOptions
import io.github.kwyrzyk.puzzlevision.core.scan.AutoCapture
import io.github.kwyrzyk.puzzlevision.core.scan.CaptureState
import io.github.kwyrzyk.puzzlevision.core.scan.FrameLimit
import io.github.kwyrzyk.puzzlevision.core.scan.FrameReading
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import io.github.kwyrzyk.puzzlevision.puzzle.CheckedScan
import io.github.kwyrzyk.puzzlevision.puzzle.ScanSetup
import io.github.kwyrzyk.puzzlevision.ui.result.ResultUiState
import io.github.kwyrzyk.puzzlevision.vision.SquareCut
import io.github.kwyrzyk.puzzlevision.vision.ViewScanner
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

class ScanViewModel<R>(private val setup: ScanSetup<*, R>) : ViewModel() {
    private val scanner = ViewScanner(setup.vision)
    private val autoCapture = AutoCapture(setup.scan)
    private val views = setup.scan.plan.views
    private val frameLimit = FrameLimit(FRAME_MS)
    private val cut = SquareCut(ScanFrame.CUT, ScanFrame.CUT_SIZE)
    private val variantCuts = setup.variants.map { SquareCut(ScanFrame.CUT, it.size) }
    private val mutableState = MutableStateFlow(start())

    /** Held until the next capture: the duplicate is held again right after. */
    private var duplicate = false

    /** ms of the first frame of the scan, for the time log. */
    private var scanStart: Long? = null

    /** ms; the face just captured is still in view while the puzzle turns. */
    private var capturedAt: Long? = null

    // For the test log, on the frame thread.

    /** ms of entering the screen or of the last reset: the time to the result counts from it. */
    @Volatile
    private var openedAt = now()

    /** ms each frame took. */
    private val frameTimes = mutableListOf<Long>()

    /** ms from the first frame. */
    private val captureTimes = mutableListOf<Long>()

    /** Times a duplicate view was held. */
    private var duplicates = 0
    private var wasDuplicate = false

    /** Scans of this screen; main thread. */
    private var trial = 0
    private var resets = 0

    val state: StateFlow<ScanUiState> = mutableState.asStateFlow()

    private val mutableResult = MutableStateFlow<ResultUiState?>(null)

    /** Null until all views are captured. */
    val result: StateFlow<ResultUiState?> = mutableResult.asStateFlow()

    // Main thread only.
    private var scramble: String? = null
    private var checked: CheckedScan? = null

    /** Started on the frame thread, cancelled on the main thread. */
    @Volatile
    private var checking: Job? = null

    /** Frames and resets, one at a time off the main thread. */
    val executor: ExecutorService = Executors.newSingleThreadExecutor()

    val analyzer = ImageAnalysis.Analyzer { image -> image.use(::analyze) }

    /** Compares the scan with [scramble], again if it was decoded already; main thread. */
    fun pick(scramble: String?) {
        this.scramble = scramble
        checked?.let {
            mutableResult.value = it.against(scramble)
            // The same scan against another scramble.
            DebugLog.d("trial") {
                DebugLog.fields(
                    "n" to trial,
                    "picked" to scramble,
                    *it.describe(scramble).toTypedArray()
                )
            }
        }
    }

    /** The same frame through each variant: found cells (9: a capture is possible), regions, ms. */
    private fun logVariants(rgba: Mat, crop: Rect, rotation: Int, template: ViewTemplate) {
        if (setup.variants.isEmpty()) return
        val parts = setup.variants.mapIndexed { idx, variant ->
            val start = System.nanoTime()
            val image = variantCuts[idx].cut(rgba, crop, rotation)
            val detection = variant.detector.detect(image, template)
            image.release()
            val ms = (System.nanoTime() - start) / 1_000_000
            // Found cells: the Clock's grid may still drop a lattice, so not its measure.
            val cells = detection.cells.count { it != null }
            "${variant.name} cells=$cells shape=${detection.regions.size} ms=$ms"
        }
        // The view being looked for: 0 is the first face of the scan.
        val view = autoCapture.captures.size
        DebugLog.d("variants") { "view=$view | trial=${trial + 1} | " + parts.joinToString(" | ") }
    }

    /** Main thread. */
    fun reset() {
        checking?.cancel()
        checked = null
        mutableResult.value = null
        resets++
        executor.execute {
            autoCapture.reset()
            scanStart = null
            duplicate = false
            capturedAt = null
            openedAt = now()
            frameTimes.clear()
            captureTimes.clear()
            duplicates = 0
            wasDuplicate = false
            mutableState.value = start()
        }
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
        val timeMs = image.imageInfo.timestamp / 1_000_000
        if (!frameLimit.accepts(timeMs)) return
        val frameStart = System.nanoTime() / 1_000_000
        if (scanStart == null) scanStart = frameStart
        val plane = image.planes.first()
        val rgba =
            Mat(image.height, image.width, CvType.CV_8UC4, plane.buffer, plane.rowStride.toLong())
        val crop = image.cropRect.run { Rect(left, top, width(), height()) }
        val upright = cut.cut(rgba, crop, image.imageInfo.rotationDegrees)
        val next = autoCapture.captures.size.coerceAtMost(views.lastIndex)
        // One pattern per view for grid puzzles.
        val template = views[next].patterns.first().template
        val view = scanner.read(upright, template)
        upright.release()
        val capture = autoCapture.onFrame(FrameReading(timeMs, view))
        val isDuplicate = capture is CaptureState.Duplicate
        if (isDuplicate && !wasDuplicate) duplicates++
        wasDuplicate = isDuplicate
        when (capture) {
            is CaptureState.Duplicate -> {
                if (!since(timeMs, QUIET_MS)) duplicate = true
            }

            is CaptureState.Captured -> {
                duplicate = false
                capturedAt = timeMs
                captureTimes += frameStart - (scanStart ?: frameStart)
                DebugLog.d("scan") {
                    val count = "${autoCapture.captures.size}/${views.size}"
                    "capture $count at ${captureTimes.last()} ms, " +
                        autoCapture.measures.joinToString(" ")
                }
                if (autoCapture.captures.size == views.size) decode(autoCapture.captures.toList())
            }

            else -> {}
        }
        frameTimes += now() - frameStart
        DebugLog.d("frame") {
            val measures = view.detection.measures + autoCapture.measures
            val shape = "frame=${image.width}x${image.height} " +
                "crop=${crop.x},${crop.y},${crop.width}x${crop.height} " +
                "rotation=${image.imageInfo.rotationDegrees}"
            val judged = measures.joinToString(" ")
            "${frameTimes.last()} ms, ${capture::class.simpleName}, $shape $judged"
        }
        // After the frame time: the variants do not count in it.
        if (BuildConfig.DEBUG && DebugOptions.parameterGrids) {
            logVariants(rgba, crop, image.imageInfo.rotationDegrees, template)
        }
        rgba.release()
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

    private fun decode(captures: List<List<R>>) {
        mutableResult.value = ResultUiState.Checking
        // Frame thread: copied before the next frame or reset.
        val times = Times(
            openedAt,
            scanStart ?: now(),
            captureTimes.toList(),
            frameTimes.sorted(),
            duplicates
        )
        checking = viewModelScope.launch(Dispatchers.Default) {
            val decodeStart = now()
            val scan = setup.decode(captures)
            val end = now()
            DebugLog.d("scan") {
                "decoded in ${end - decodeStart} ms, scan ${end - times.scanStart} ms"
            }
            // On the main thread, as pick and reset: a reset cancels it before or clears it after.
            withContext(Dispatchers.Main) {
                checked = scan
                mutableResult.value = scan.against(scramble)
                logTrial(scan, captures, times, decodeMs = end - decodeStart, end = end)
            }
        }
    }

    private class Times(
        val openedAt: Long,
        val scanStart: Long,
        val captures: List<Long>,
        val sortedFrames: List<Long>,
        val duplicates: Int
    )

    /** One scan for the test analysis: the result, its times and the readings of each view. */
    private fun logTrial(
        scan: CheckedScan,
        captures: List<List<R>>,
        times: Times,
        decodeMs: Long,
        end: Long
    ) {
        trial++
        DebugLog.d("trial") {
            val frames = times.sortedFrames
            val lastCapture = times.scanStart + (times.captures.lastOrNull() ?: 0)
            DebugLog.fields(
                "n" to trial,
                // 6 for the 3x3, 2 for the Clock.
                "views" to views.size,
                "scramble" to scramble,
                "resets" to resets,
                "to_result_ms" to end - times.openedAt,
                "scan_ms" to end - times.scanStart,
                "verdict_ms" to end - lastCapture,
                "decode_ms" to decodeMs,
                "captures_ms" to times.captures.joinToString(","),
                "frames" to frames.size,
                "frame_ms_median" to frames.getOrNull(frames.size / 2),
                "frame_ms_p90" to frames.getOrNull(frames.size * 9 / 10),
                "duplicates" to times.duplicates,
                *scan.describe(scramble).toTypedArray()
            )
        }
        captures.forEachIndexed { index, values ->
            DebugLog.d("trial") {
                DebugLog.fields(
                    "n" to trial,
                    "view" to index,
                    "readings" to values
                )
            }
        }
    }

    private fun now() = System.nanoTime() / 1_000_000

    /** Less than [ms] after the last capture. */
    private fun since(timeMs: Long, ms: Int) = capturedAt?.let { timeMs - it < ms } ?: false

    companion object {
        /** 10 frames per second, as in notebook 3.5, where the scan parameters come from. */
        private const val FRAME_MS = 100L

        /** The frame is green this long after a capture; the chevrons sweep once in it. */
        const val TURN_MS = 900

        /** No duplicate notice this long after a capture. */
        private const val QUIET_MS = 2000
    }
}
