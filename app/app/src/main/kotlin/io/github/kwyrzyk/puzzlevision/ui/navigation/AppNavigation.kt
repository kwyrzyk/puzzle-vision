package io.github.kwyrzyk.puzzlevision.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.kwyrzyk.puzzlevision.DisMissApplication
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.ui.scan.ScanRoute
import io.github.kwyrzyk.puzzlevision.ui.scramble.ScrambleEditRoute
import io.github.kwyrzyk.puzzlevision.ui.scramble.ScrambleListRoute
import io.github.kwyrzyk.puzzlevision.ui.splash.SplashScreen

/** The back stack is a list: the last screen is shown, adding goes forward, removing goes back. */
@Composable
fun AppNavigation() {
    val app = LocalContext.current.applicationContext as DisMissApplication
    val backStack = rememberNavBackStack(Screen.Splash)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        // View models live as long as their entry on the back stack.
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        entryProvider = entryProvider {
            entry<Screen.Splash> {
                // The splash leaves the history, so "back" on the scan screen closes the app.
                SplashScreen(onFinished = {
                    backStack.clear()
                    backStack.add(Screen.Scan)
                })
            }
            entry<Screen.Scan> {
                ScanRoute(
                    setup = checkNotNull(app.registry.byId(PuzzleId("3x3")).scanSetup),
                    onScrambleClick = { backStack.add(Screen.Scrambles("3x3")) }
                )
            }
            entry<Screen.Scrambles> { key ->
                ScrambleListRoute(
                    puzzle = app.registry.byId(PuzzleId(key.puzzle)),
                    repository = app.repository,
                    onBack = { backStack.removeLastOrNull() },
                    onAdd = { backStack.add(Screen.ScrambleEdit(key.puzzle)) },
                    onEdit = { backStack.add(Screen.ScrambleEdit(key.puzzle, it.text, it.id)) },
                    // Until the scan takes a scramble, picking only goes back.
                    onPick = { backStack.removeLastOrNull() }
                )
            }
            entry<Screen.ScrambleEdit> { key ->
                ScrambleEditRoute(
                    puzzle = app.registry.byId(PuzzleId(key.puzzle)),
                    repository = app.repository,
                    initialText = key.initialText,
                    editedId = key.scrambleId,
                    onLeave = { backStack.removeLastOrNull() }
                )
            }
        }
    )
}
