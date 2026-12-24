package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.puzzle.RegisteredPuzzle
import io.github.kwyrzyk.puzzlevision.ui.components.ActionTone
import io.github.kwyrzyk.puzzlevision.ui.components.AppDialog
import io.github.kwyrzyk.puzzlevision.ui.components.DialogAction
import io.github.kwyrzyk.puzzlevision.ui.components.DialogTone
import io.github.kwyrzyk.puzzlevision.ui.components.LoadingScreen
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice

/** [ScrambleEditScreen] with its view model; [onLeave] without saving. */
@Composable
fun <M> ScrambleEditRoute(
    puzzle: RegisteredPuzzle<M>,
    repository: ScrambleRepository,
    initialText: String,
    /** A saved scramble with [initialText], or null for a new one. */
    editedId: Long?,
    onLeave: () -> Unit,
    onSaved: (String) -> Unit,
    /** Saving only gives the text back to [onSaved]. */
    fixesCandidate: Boolean = false,
    /** For a new scramble: the puzzle can change while nothing is typed. */
    puzzles: PuzzleChoice? = null,
    /** Of a scramble, set by the user or the puzzle's default. */
    lengths: IntRange = puzzle.editRules.defaultLengths
) {
    val viewModel = viewModel {
        ScrambleEditViewModel(
            puzzle,
            repository,
            createSavedStateHandle(),
            initialText,
            editedId,
            stores = !fixesCandidate,
            lengths = lengths
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!state.loaded) return LoadingScreen()
    var confirmingDiscard by rememberSaveable { mutableStateOf(false) }
    val back = { if (state.leavingDiscards) confirmingDiscard = true else onLeave() }
    val editing = editedId != null || fixesCandidate

    LaunchedEffect(state.savedText) { state.savedText?.let(onSaved) }
    BackHandler(onBack = back)

    ScrambleEditScreen(
        state = state,
        title = stringResource(
            if (editing) R.string.edit_scramble_title else R.string.new_scramble_title,
            stringResource(puzzle.name)
        ),
        keyGrid = puzzle.display.keyGrid,
        netIcon = puzzle.netIcon,
        preview = puzzle.preview,
        choosesTarget = !editing,
        onBack = back,
        onTapGap = viewModel::tapGap,
        onTapTile = viewModel::tapTile,
        onKey = viewModel::pressKey,
        onSave = viewModel::save,
        onSaveAnyway = viewModel::saveAnyway,
        onDismissProblem = viewModel::dismissProblem,
        onNameSession = viewModel::nameSession,
        puzzles = puzzles
    )
    if (confirmingDiscard) {
        AppDialog(
            title = stringResource(
                if (editing) R.string.discard_changes else R.string.discard_scramble
            ),
            actions = listOf(
                DialogAction(stringResource(R.string.cancel), { confirmingDiscard = false }),
                // Closed first: the entry stays composed while its exit animation runs.
                DialogAction(
                    stringResource(
                        R.string.discard
                    ),
                    tone = ActionTone.Destructive,
                    onClick = {
                        confirmingDiscard = false
                        onLeave()
                    }
                )
            ),
            onDismiss = { confirmingDiscard = false },
            tone = DialogTone.Error,
            icon = R.drawable.ic_delete
        )
    }
}
