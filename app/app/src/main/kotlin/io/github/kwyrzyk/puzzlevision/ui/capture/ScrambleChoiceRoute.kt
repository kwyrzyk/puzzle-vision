package io.github.kwyrzyk.puzzlevision.ui.capture

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.puzzle.RegisteredPuzzle

/** [ScrambleChoiceScreen] with its view model; [onFix] opens a scramble with its text. */
@Composable
fun ScrambleChoiceRoute(
    puzzle: RegisteredPuzzle<*>,
    choice: PhotoChoice<Bitmap>,
    repository: ScrambleRepository,
    onBack: () -> Unit,
    onFix: (Int, String) -> Unit,
    onAdded: () -> Unit
) {
    val viewModel = viewModel { ScrambleChoiceViewModel(puzzle.id, choice, repository) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.added) { if (state.added) onAdded() }
    BackHandler(onBack = onBack)
    ScrambleChoiceScreen(
        state = state,
        photo = choice.photo,
        title = stringResource(R.string.new_scramble_title, stringResource(puzzle.name)),
        preview = puzzle.preview,
        events = ScrambleChoiceEvents(
            onBack = onBack,
            onToggle = viewModel::toggle,
            onFix = { onFix(it, state.candidates[it].text) },
            onAdd = viewModel::add,
            onNameSession = viewModel::nameSession,
            onDismissNaming = viewModel::dismissNaming
        )
    )
}
