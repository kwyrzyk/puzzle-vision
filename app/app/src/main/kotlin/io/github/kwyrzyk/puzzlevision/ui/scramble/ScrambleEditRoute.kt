package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.activity.compose.BackHandler
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.puzzle.RegisteredPuzzle

/** [ScrambleEditScreen] with its view model; [onLeave] after saving or discarding. */
@Composable
fun <M> ScrambleEditRoute(
    puzzle: RegisteredPuzzle<M>,
    repository: ScrambleRepository,
    initialText: String,
    onLeave: () -> Unit
) {
    val viewModel = viewModel { ScrambleEditViewModel(puzzle, repository, initialText) }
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
        onDismissProblem = viewModel::dismissProblem
    )
    if (confirmingDiscard) {
        AlertDialog(
            onDismissRequest = { confirmingDiscard = false },
            title = { Text(stringResource(R.string.discard_scramble)) },
            confirmButton = {
                // Closed first: the entry stays composed while its exit animation runs.
                TextButton(onClick = {
                    confirmingDiscard = false
                    onLeave()
                }) { Text(stringResource(R.string.discard)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDiscard = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}
