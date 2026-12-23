package io.github.kwyrzyk.puzzlevision.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.kwyrzyk.puzzlevision.DebugLog
import io.github.kwyrzyk.puzzlevision.core.ocr.FoundScramble
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextDetector
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleBandPlaces
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScrambleCaptureState<P>(
    val band: ScrambleBand,
    val many: Boolean = false,
    val step: CaptureStep<P> = CaptureStep.Aiming,
    /** A picture of the gallery is shown or read instead of the camera. */
    val gallery: Boolean = false
)

/** From the preview to a read scramble; [P] is a photo of the band or of the whole view. */
sealed interface CaptureStep<out P> {
    data object Aiming : CaptureStep<Nothing>

    /** The shutter is pressed, the photo not there yet. */
    data object Taking : CaptureStep<Nothing>

    /** A picture of the gallery, shown until the user scans it, turns it or picks another. */
    data class Picked<P>(val photo: P) : CaptureStep<P>

    data class Reading<P>(val photo: P) : CaptureStep<P>

    data class Read(val scramble: String) : CaptureStep<Nothing>

    /** Several scrambles on [photo], from the top, to choose from. */
    data class Found<P>(val photo: P, val scrambles: List<FoundScramble>) : CaptureStep<P>

    /** [whole]: searched on the whole photo, not in the band; [picked]: of the gallery. */
    data class NoScramble(val whole: Boolean, val picked: Boolean = false) : CaptureStep<Nothing>

    data object NoPhoto : CaptureStep<Nothing>
}

class ScrambleCaptureViewModel<P>(
    private val puzzle: PuzzleId,
    private val detector: ScrambleTextDetector<P>,
    private val places: ScrambleBandPlaces
) : ViewModel() {
    private val mutableState =
        MutableStateFlow(ScrambleCaptureState<P>(ScrambleBand.start(places[puzzle])))
    val state: StateFlow<ScrambleCaptureState<P>> = mutableState.asStateFlow()

    private var reading: Job? = null

    /** The photo being taken is searched whole. */
    private var whole = false

    /** Of the gallery, kept while the user scans it, turns it or picks another. */
    private var picked: P? = null

    /** The gallery is open or its picture is shown. */
    private var gallery = false

    /** Quarter turns of the picture shown, for the test log. */
    private var turns = 0

    init {
        // While the user aims.
        viewModelScope.launch { detector.prepare() }
    }

    /** [by]: share of the preview height, as in [resizeBand]. */
    fun moveBand(by: Float) = mutableState.update { it.copy(band = it.band.moved(by)) }

    fun resizeBand(by: Float) = mutableState.update { it.copy(band = it.band.resized(by)) }

    /** [many]: scrambles on the whole view, else one in the band. */
    fun pickMode(many: Boolean) = mutableState.update { it.copy(many = many) }

    /** False if a photo is being taken or read already; [picked]: from the gallery, read whole. */
    fun startPhoto(picked: Boolean = false): Boolean {
        if (state.value.step != CaptureStep.Aiming) return false
        whole = picked || state.value.many
        gallery = picked
        if (!whole) places[puzzle] = state.value.band.place
        show(CaptureStep.Taking)
        return true
    }

    fun failPhoto() = show(CaptureStep.NoPhoto)

    /** [photo] of the gallery, shown before it is read; ignored after [restart]. */
    fun pick(photo: P) {
        if (state.value.step != CaptureStep.Taking) return
        picked = photo
        turns = 0
        show(CaptureStep.Picked(photo))
    }

    /** False unless a picture is shown; the gallery opens again. */
    fun pickAnother(): Boolean {
        if (state.value.step !is CaptureStep.Picked) return false
        show(CaptureStep.Taking)
        return true
    }

    /** The gallery closed without a picture: the one before, if any. */
    fun keepPicked() {
        if (state.value.step != CaptureStep.Taking) return
        picked?.let { show(CaptureStep.Picked(it)) } ?: restart()
    }

    /** The picture shown, e.g. turned, replaced by [photo]. */
    fun replacePicked(photo: P) {
        if (state.value.step !is CaptureStep.Picked) return
        picked = photo
        turns++
        show(CaptureStep.Picked(photo))
    }

    fun readPicked() {
        val step = state.value.step
        if (step is CaptureStep.Picked) start(step.photo)
    }

    /** [photo] of the band or of the whole view; ignored after [restart]. */
    fun read(photo: P) {
        if (state.value.step == CaptureStep.Taking) start(photo)
    }

    private fun start(photo: P) {
        val whole = whole
        show(CaptureStep.Reading(photo))
        reading = viewModelScope.launch {
            val start = System.nanoTime() / 1_000_000
            val found = if (whole) {
                detector.detect(
                    photo
                )
            } else {
                listOfNotNull(detector.detectOne(photo))
            }
            DebugLog.d("ocr") {
                DebugLog.fields(
                    "read" to puzzle.value,
                    "source" to when {
                        gallery -> "gallery"
                        whole -> "many"
                        else -> "band"
                    },
                    "turns" to turns,
                    "ms" to System.nanoTime() / 1_000_000 - start,
                    "found" to found.size,
                    "scrambles" to found.joinToString(" / ") { it.moves.joinToString(" ") }
                )
            }
            show(if (whole) choice(photo, found) else one(found.firstOrNull()))
        }
    }

    private fun one(found: FoundScramble?) = found?.let(::read) ?: CaptureStep.NoScramble(false)

    /** Even one scramble is shown on the photo: only the band leads straight to the edit. */
    private fun choice(photo: P, found: List<FoundScramble>): CaptureStep<P> =
        if (found.isEmpty()) {
            CaptureStep.NoScramble(true, picked != null)
        } else {
            CaptureStep.Found(photo, found)
        }

    private fun read(found: FoundScramble) = CaptureStep.Read(found.moves.joinToString(" "))

    /** Back to aiming, whatever goes on. */
    fun restart() {
        reading?.cancel()
        picked = null
        gallery = false
        show(CaptureStep.Aiming)
    }

    /** After a problem: the picture of the gallery again, else aiming. */
    fun dismissProblem() {
        picked?.let { show(CaptureStep.Picked(it)) } ?: restart()
    }

    /** From reading back to the picture of the gallery, else aiming. */
    fun stopReading() {
        val photo = picked ?: return restart()
        reading?.cancel()
        show(CaptureStep.Picked(photo))
    }

    private fun show(step: CaptureStep<P>) =
        mutableState.update { it.copy(step = step, gallery = gallery) }
}
