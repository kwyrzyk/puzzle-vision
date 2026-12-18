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

/** [ScrambleEditScreen] with its view model; [onLeave] after saving or discarding. */
@Composable
fun <M> ScrambleEditRoute(
    puzzle: RegisteredPuzzle<M>,
    repository: ScrambleRepository,
    initialText: String,
    onLeave: () -> Unit
) {
    val viewModel = viewModel {
        ScrambleEditViewModel(puzzle, repository, createSavedStateHandle(), initialText)
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var confirmingDiscard by rememberSaveable { mutableStateOf(false) }
    val back = { if (state.tiles.isEmpty()) onLeave() else confirmingDiscard = true }

    LaunchedEffect(state.saved) { if (state.saved) onLeave() }
    BackHandler(onBack = back)

    ScrambleEditScreen(
        state = state,
        title = stringResource(R.string.new_scramble_title, stringResource(puzzle.name)),
        keyGrid = puzzle.display.keyGrid,
        onBack = back,
        onTapGap = viewModel::tapGap,
        onTapTile = viewModel::tapTile,
        onKey = viewModel::pressKey,
        onSave = viewModel::save,
        onSaveAnyway = viewModel::saveAnyway,
        onDismissProblem = viewModel::dismissProblem,
        onNameSession = viewModel::nameSession
    )
    if (confirmingDiscard) {
        AppDialog(
            title = stringResource(R.string.discard_scramble),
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
