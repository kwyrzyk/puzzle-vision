package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kwyrzyk.puzzlevision.puzzle.ScanSetup

/** [ScanScreen] with its view model and the camera. */
@Composable
fun ScanRoute(
    setup: ScanSetup<*>,
    scramble: String?,
    onScrambleClick: () -> Unit,
    onAddScramble: () -> Unit
) {
    val viewModel = viewModel { ScanViewModel(setup) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    ScanScreen(state, scramble, ScanEvents(onScrambleClick, onAddScramble, viewModel::reset)) {
        CameraPreview(viewModel.analyzer, viewModel.executor, Modifier.fillMaxSize())
    }
}
