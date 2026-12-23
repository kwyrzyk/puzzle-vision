package io.github.kwyrzyk.puzzlevision.ui.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.kwyrzyk.puzzlevision.DebugLog
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.Session
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ScrambleChoiceState(
    val candidates: List<Candidate>,
    val sessions: List<Session>,
    /** The new session needs a name: [ScrambleChoiceViewModel.nameSession]. */
    val namingSession: Boolean = false,
    /** Stored; the screen can leave. */
    val added: Boolean = false,
    /** Index of the candidate whose state is shown, the last tapped. */
    val previewed: Int = 0
) {
    val pickedCount get() = candidates.count { it.picked }
}

/** E4: picks scrambles of [choice] and adds them to one place. */
class ScrambleChoiceViewModel<P>(
    private val puzzle: PuzzleId,
    private val choice: PhotoChoice<P>,
    private val repository: ScrambleRepository
) : ViewModel() {
    private val step = MutableStateFlow(Step.Picking)

    private val previewed = MutableStateFlow(0)

    private enum class Step { Picking, Naming, Added }

    /** From the first store on: further adds are ignored, e.g. a double tap. */
    private var adding = false

    val state: StateFlow<ScrambleChoiceState> =
        combine(choice.candidates, repository.sessions(puzzle), step, previewed) {
                candidates,
                sessions,
                step,
                previewed
            ->
            ScrambleChoiceState(
                candidates,
                sessions,
                step == Step.Naming,
                step == Step.Added,
                previewed
            )
        }.stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            ScrambleChoiceState(choice.candidates.value, emptyList())
        )

    /** Picks or drops the candidate at [index] and shows its state. */
    fun toggle(index: Int) {
        choice.toggle(index)
        previewed.value = index
    }

    /** The picked scrambles, from the top; a new session without a name is named first. */
    fun add(target: SaveTarget) {
        if (adding || choice.candidates.value.none { it.picked }) return
        if (target is SaveTarget.NewSession && target.name == null) {
            step.value = Step.Naming
        } else {
            store(target)
        }
    }

    fun nameSession(name: String) {
        if (step.value == Step.Naming) store(SaveTarget.NewSession(name))
    }

    fun dismissNaming() {
        if (step.value == Step.Naming) step.value = Step.Picking
    }

    private fun store(target: SaveTarget) {
        adding = true
        val texts = choice.candidates.value.filter { it.picked }.map { it.text }
        choice.candidates.value.forEachIndexed { index, candidate ->
            DebugLog.d("ocr") {
                DebugLog.fields(
                    "chosen" to puzzle.value,
                    "index" to index,
                    "picked" to candidate.picked,
                    "read" to choice.read[index],
                    "saved" to candidate.text
                )
            }
        }
        viewModelScope.launch {
            var next = target
            for (text in texts) {
                val saved = repository.add(puzzle, text, next)
                // The rest join the session made by the first one.
                next = saved.sessionId?.let(SaveTarget::ExistingSession) ?: SaveTarget.NoSession
            }
            step.value = Step.Added
        }
    }
}
