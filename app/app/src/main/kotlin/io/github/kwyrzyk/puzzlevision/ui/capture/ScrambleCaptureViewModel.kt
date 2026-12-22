package io.github.kwyrzyk.puzzlevision.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    val step: CaptureStep<P> = CaptureStep.Aiming
)

/** From the preview to a read scramble; [P] is a photo of the band. */
sealed interface CaptureStep<out P> {
    data object Aiming : CaptureStep<Nothing>

    /** The shutter is pressed, the photo not there yet. */
    data object Taking : CaptureStep<Nothing>

    data class Reading<P>(val photo: P) : CaptureStep<P>

    data class Read(val scramble: String) : CaptureStep<Nothing>

    data object NoScramble : CaptureStep<Nothing>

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

    init {
        // While the user aims.
        viewModelScope.launch { detector.prepare() }
    }

    /** [by]: share of the preview height, as in [resizeBand]. */
    fun moveBand(by: Float) = mutableState.update { it.copy(band = it.band.moved(by)) }

    fun resizeBand(by: Float) = mutableState.update { it.copy(band = it.band.resized(by)) }

    /** False if a photo is being taken or read already. */
    fun startPhoto(): Boolean {
        if (state.value.step != CaptureStep.Aiming) return false
        places[puzzle] = state.value.band.place
        show(CaptureStep.Taking)
        return true
    }

    fun failPhoto() = show(CaptureStep.NoPhoto)

    /** [photo] of the band; ignored after [restart]. */
    fun read(photo: P) {
        if (state.value.step != CaptureStep.Taking) return
        show(CaptureStep.Reading(photo))
        reading = viewModelScope.launch {
            val scramble = detector.detectOne(photo)
            show(
                scramble?.let { CaptureStep.Read(it.moves.joinToString(" ")) }
                    ?: CaptureStep.NoScramble
            )
        }
    }

    /** Back to aiming, whatever goes on. */
    fun restart() {
        reading?.cancel()
        show(CaptureStep.Aiming)
    }

    private fun show(step: CaptureStep<P>) = mutableState.update { it.copy(step = step) }
}
