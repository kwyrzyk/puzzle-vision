package io.github.kwyrzyk.puzzlevision.ui.scan

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.kwyrzyk.puzzlevision.DebugOptions
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleChoice
import io.github.kwyrzyk.puzzlevision.core.store.SeenInfo
import io.github.kwyrzyk.puzzlevision.puzzle.ScanSetup
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import io.github.kwyrzyk.puzzlevision.ui.result.ResultEvents
import io.github.kwyrzyk.puzzlevision.ui.result.ResultScreen

/** [ScanScreen] with its view model and the camera; E6 once all views are captured. */
@Composable
fun ScanRoute(
    setup: ScanSetup<*, *>,
    puzzles: PuzzleChoice,
    choice: ScrambleChoice,
    menus: ScrambleMenuEvents,
    seenInfo: SeenInfo
) {
    val viewModel = viewModel { ScanViewModel(setup) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    LaunchedEffect(choice.picked?.text) { viewModel.pick(choice.picked?.text) }
    result?.let {
        // Back from the result starts a new scan rather than leaving the app.
        BackHandler(onBack = viewModel::reset)
        ResultScreen(it, puzzles, choice, ResultEvents(menus, viewModel::reset))
        return
    }
    val infoFirst = remember { SCAN_INFO !in seenInfo }
    ScanScreen(
        state,
        setup.guide,
        puzzles,
        choice,
        ScanEvents(menus, viewModel::reset) { seenInfo.add(SCAN_INFO) },
        infoFirst = infoFirst
    ) {
        CameraPreview(
            viewModel.analyzer,
            viewModel.executor,
            Modifier.fillMaxSize(),
            // Details for variants larger than the app's cut.
            largeFrames = DebugOptions.parameterGrids &&
                setup.variants.any { it.size > ScanFrame.CUT_SIZE }
        )
    }
}

private const val SCAN_INFO = "scan"
