package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.kwyrzyk.puzzlevision.DebugLog
import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import io.github.kwyrzyk.puzzlevision.core.scramble.Notation
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleDraft
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.scramble.warnings
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.Session
import io.github.kwyrzyk.puzzlevision.puzzle.RegisteredPuzzle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A move, or the token being typed. */
data class Tile(
    val text: String,
    /** The cursor is on this tile. */
    val selected: Boolean,
    /** Mergeable with a neighbour; shown live. */
    val highlighted: Boolean
)

data class ScrambleEditState(
    val tiles: List<Tile>,
    /** Gap of the cursor, null if it is on a tile. */
    val cursorGap: Int?,
    val enabledKeys: Set<Key>,
    val moveCount: Int,
    /** [moveCount] out of [expectedLength]; shown live. */
    val lengthOutOfRange: Boolean,
    val expectedLength: IntRange,
    val sessions: List<Session>,
    val saveProblem: SaveProblem?,
    /** Checks passed, the new session needs a name: [ScrambleEditViewModel.nameSession]. */
    val namingSession: Boolean,
    /** Stored, or only given back: the screen can leave with it. */
    val savedText: String?,
    /** The text is not the one the screen started with. */
    val leavingDiscards: Boolean,
    /** False until the sessions are read; the screen waits for it. */
    val loaded: Boolean = true
)

/** Why a save attempt stopped. */
sealed interface SaveProblem {
    /** A token that is not a move yet; cannot be saved. */
    data object HalfTypedMove : SaveProblem

    data object Empty : SaveProblem

    /** Can be saved anyway. */
    data class Warnings(val mergeable: List<Int>, val lengthOutOfRange: Boolean) : SaveProblem
}

class ScrambleEditViewModel<M>(
    private val puzzle: RegisteredPuzzle<M>,
    private val repository: ScrambleRepository,
    /** Keeps the moves when the system kills the app in the background. */
    private val savedState: SavedStateHandle,
    initialText: String = "",
    /** A saved scramble with [initialText]: saving updates its text. */
    private val editedId: Long? = null,
    /** False: saving only gives the text back, e.g. a fix of a scramble read on a photo. */
    private val stores: Boolean = true,
    /** Of a scramble, set by the user or the puzzle's default. */
    private val lengths: IntRange = puzzle.editRules.defaultLengths
) : ViewModel() {
    private val notation = puzzle.definition.notation

    /** A reading of OCR, if not empty and not a saved scramble; for the test log. */
    private val readText = initialText.takeIf { editedId == null }.orEmpty()
    private val rules = puzzle.editRules
    private val draft = MutableStateFlow(
        ScrambleDraft.of(notation, parse(savedState[SAVED_MOVES] ?: initialText, notation))
    )
    private val initialTokens = ScrambleDraft.of(notation, parse(initialText, notation)).tokensText
    private val saveProblem = MutableStateFlow<SaveProblem?>(null)

    private var pendingTarget: SaveTarget? = null

    init {
        // A token not typed to the end is not kept.
        viewModelScope.launch {
            draft.collect { savedState[SAVED_MOVES] = ScrambleText.format(it.moves(), notation) }
        }
    }

    /** From the first store on: further saves are ignored, e.g. a double tap. */
    private var saving = false
    private val step = MutableStateFlow(Step.Editing)

    private enum class Step { Editing, Naming, Saved }

    val state: StateFlow<ScrambleEditState> =
        combine(
            draft,
            saveProblem,
            step,
            repository.sessions(puzzle.id),
            ::stateOf
        ).stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            stateOf(draft.value, null, Step.Editing, emptyList()).copy(loaded = false)
        )

    fun tapGap(gap: Int) = draft.update { it.toGap(gap) }

    /** The first tap puts the cursor on the tile, the next one changes the variant. */
    fun tapTile(idx: Int) = draft.update { current ->
        val onTile = idx == current.selectedMoveIdx || idx == current.editingTokenIdx
        if (onTile) rules.nextVariant(current) else current.select(idx)
    }

    fun pressKey(key: Key) = draft.update { current ->
        when (key) {
            is Key.Typed ->
                if (rules.enabled(key.text, current)) rules.typeKey(key.text, current) else current

            Key.Delete -> rules.delete(current)
        }
    }

    fun save(target: SaveTarget) {
        if (saving) return
        val current = draft.value
        val warnings = warnings(current, rules, lengths)
        val problem = when {
            null in current.tokenMoves -> SaveProblem.HalfTypedMove

            current.moves().isEmpty() -> SaveProblem.Empty

            warnings.mergeable.isNotEmpty() || warnings.lengthOutOfRange ->
                SaveProblem.Warnings(warnings.mergeable, warnings.lengthOutOfRange)

            else -> null
        }
        if (problem == null) {
            proceed(target)
        } else {
            pendingTarget = target
            saveProblem.value = problem
        }
    }

    /** "Save anyway". */
    fun saveAnyway() {
        if (saving) return
        check(saveProblem.value is SaveProblem.Warnings) { "nothing to save anyway" }
        val target = checkNotNull(pendingTarget)
        clearProblem()
        proceed(target)
    }

    /** Stores into a new session named [name], after [ScrambleEditState.namingSession]. */
    fun nameSession(name: String) {
        if (saving) return
        check(step.value == Step.Naming) { "no session to name" }
        pendingTarget = null
        store(SaveTarget.NewSession(name))
    }

    /** "Fix", "OK" or "Cancel": back to editing; naming is dropped. */
    fun dismissProblem() {
        if (step.value == Step.Naming) step.value = Step.Editing
        clearProblem()
    }

    /** A new session without a name is named first; an edited scramble keeps its session. */
    private fun proceed(target: SaveTarget) {
        if (editedId == null && target is SaveTarget.NewSession && target.name == null) {
            pendingTarget = target
            step.value = Step.Naming
        } else {
            store(target)
        }
    }

    private fun clearProblem() {
        saveProblem.value = null
        pendingTarget = null
    }

    private fun store(target: SaveTarget) {
        saving = true
        val text = ScrambleText.format(draft.value.moves(), notation)
        if (readText.isNotEmpty()) {
            DebugLog.d("ocr") {
                DebugLog.fields(
                    "saved" to puzzle.id.value,
                    // A fix of a scramble of the choice, saved there.
                    "fix" to !stores,
                    "read" to readText,
                    "text" to text
                )
            }
        }
        viewModelScope.launch {
            when {
                !stores -> {}
                editedId == null -> repository.add(puzzle.id, text, target)
                else -> repository.updateText(editedId, text)
            }
            step.value = Step.Saved
        }
    }

    private fun stateOf(
        draft: ScrambleDraft<M>,
        problem: SaveProblem?,
        step: Step,
        sessions: List<Session>
    ): ScrambleEditState {
        val warnings = warnings(draft, rules, lengths)
        val highlighted = warnings.mergeable.flatMap { listOf(it, it + 1) }.toSet()
        val tiles = draft.tokensText.mapIndexed { idx, text ->
            val selected = idx == draft.editingTokenIdx || idx == draft.selectedMoveIdx
            Tile(text, selected, idx in highlighted)
        }
        val typedKeys = rules.keys.filter { rules.enabled(it, draft) }.map(Key::Typed)
        return ScrambleEditState(
            tiles = tiles,
            cursorGap = draft.cursorGap,
            enabledKeys = (typedKeys + Key.Delete).toSet(),
            moveCount = draft.moves().size,
            lengthOutOfRange = warnings.lengthOutOfRange,
            expectedLength = lengths,
            sessions = sessions,
            saveProblem = problem,
            namingSession = step == Step.Naming,
            savedText = if (step ==
                Step.Saved
            ) {
                ScrambleText.format(draft.moves(), notation)
            } else {
                null
            },
            leavingDiscards = draft.tokensText != initialTokens
        )
    }
}

private const val SAVED_MOVES = "moves"

private fun <M> parse(text: String, notation: Notation<M>): List<M> {
    val parsed = ScrambleText.parse(text, notation)
    require(parsed is ParseResult.Valid) { "not a scramble: $text" }
    return parsed.moves
}
