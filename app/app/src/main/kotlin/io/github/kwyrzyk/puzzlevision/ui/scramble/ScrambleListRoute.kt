package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kwyrzyk.puzzlevision.core.store.SavedScramble
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleRepository
import io.github.kwyrzyk.puzzlevision.ui.components.LoadingScreen
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import java.time.ZoneId

/** [ScrambleListScreen] with its view model. */
@Composable
fun ScrambleListRoute(
    /** The list is of the picked one. */
    puzzles: PuzzleChoice,
    repository: ScrambleRepository,
    /** Expanded at start, with its day. */
    openedSession: Long?,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (SavedScramble) -> Unit,
    onPick: (SavedScramble) -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    val viewModel = viewModel {
        ScrambleListViewModel(
            puzzles.picked.id,
            repository,
            createSavedStateHandle(),
            zone,
            openedSession
        )
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    if (!state.loaded) return LoadingScreen()
    ScrambleListScreen(
        state,
        puzzles,
        zone,
        ScrambleListEvents(
            onBack = onBack,
            onAdd = onAdd,
            onEdit = onEdit,
            onPick = onPick,
            onToggleDay = viewModel::toggleDay,
            onToggleSession = viewModel::toggleSession,
            onAskRename = viewModel::askRename,
            onRename = viewModel::rename,
            onDismissRename = viewModel::dismissRename,
            onAskDeleteScramble = viewModel::askDeleteScramble,
            onAskDeleteSession = viewModel::askDeleteSession,
            onAskDeleteDay = viewModel::askDeleteDay,
            onAskDeleteAll = viewModel::askDeleteAll,
            onConfirmDelete = viewModel::confirmDelete,
            onDismissDelete = viewModel::dismissDelete
        )
    )
}
