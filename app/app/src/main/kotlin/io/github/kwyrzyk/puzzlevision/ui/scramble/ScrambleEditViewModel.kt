package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
    /** Mergeable with a neighbour, shown with the warnings and after "Fix". */
    val highlighted: Boolean
)

data class ScrambleEditState(
    val tiles: List<Tile>,
    /** Gap of the cursor, null if it is on a tile. */
    val cursorGap: Int?,
    val enabledKeys: Set<Key>,
    val moveCount: Int,
    val sessions: List<Session>,
    val saveProblem: SaveProblem?,
    /** Stored; the screen can leave. */
    val saved: Boolean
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
    initialText: String = ""
) : ViewModel() {
    private val notation = puzzle.definition.notation
    private val rules = puzzle.editRules
    private val draft = MutableStateFlow(ScrambleDraft.of(notation, parse(initialText, notation)))
    private val saveProblem = MutableStateFlow<SaveProblem?>(null)

    /** After "Fix"; tiles stay highlighted until merged. */
    private val showMergeable = MutableStateFlow(false)
    private var pendingTarget: SaveTarget? = null

    /** From the first store on: further saves are ignored, e.g. a double tap. */
    private var saving = false
    private val saved = MutableStateFlow(false)

    val state: StateFlow<ScrambleEditState> =
        combine(
            draft,
            saveProblem,
            showMergeable,
            saved,
            repository.sessions(puzzle.id),
            ::stateOf
        ).stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            stateOf(draft.value, null, false, false, emptyList())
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

            Key.Delete -> current.delete()
        }
    }

    fun save(target: SaveTarget) {
        if (saving) return
        val current = draft.value
        val warnings = warnings(current, rules)
        val problem = when {
            null in current.tokenMoves -> SaveProblem.HalfTypedMove

            current.moves().isEmpty() -> SaveProblem.Empty

            warnings.mergeable.isNotEmpty() || warnings.lengthOutOfRange ->
                SaveProblem.Warnings(warnings.mergeable, warnings.lengthOutOfRange)

            else -> null
        }
        if (problem == null) {
            store(target)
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
        store(target)
    }

    /** "Fix": warnings highlight the mergeable tiles. */
    fun dismissProblem() {
        if (saveProblem.value is SaveProblem.Warnings) showMergeable.value = true
        clearProblem()
    }

    private fun clearProblem() {
        saveProblem.value = null
        pendingTarget = null
    }

    private fun store(target: SaveTarget) {
        saving = true
        val text = ScrambleText.format(draft.value.moves(), notation)
        viewModelScope.launch {
            repository.add(puzzle.id, text, target)
            saved.value = true
        }
    }

    private fun stateOf(
        draft: ScrambleDraft<M>,
        problem: SaveProblem?,
        showMergeable: Boolean,
        saved: Boolean,
        sessions: List<Session>
    ): ScrambleEditState {
        val highlighted = if (showMergeable || problem is SaveProblem.Warnings) {
            warnings(draft, rules).mergeable.flatMap { listOf(it, it + 1) }.toSet()
        } else {
            emptySet()
        }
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
            sessions = sessions,
            saveProblem = problem,
            saved = saved
        )
    }
}

private fun <M> parse(text: String, notation: Notation<M>): List<M> {
    val parsed = ScrambleText.parse(text, notation)
    require(parsed is ParseResult.Valid) { "not a scramble: $text" }
    return parsed.moves
}
