package io.github.kwyrzyk.puzzlevision.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.integerResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import io.github.kwyrzyk.puzzlevision.DisMissApplication
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.store.firstPick
import io.github.kwyrzyk.puzzlevision.core.store.scrambleChoice
import io.github.kwyrzyk.puzzlevision.ui.scan.ScanRoute
import io.github.kwyrzyk.puzzlevision.ui.scan.ScrambleMenuEvents
import io.github.kwyrzyk.puzzlevision.ui.scramble.ScrambleEditRoute
import io.github.kwyrzyk.puzzlevision.ui.scramble.ScrambleListRoute
import io.github.kwyrzyk.puzzlevision.ui.splash.SplashScreen

/** The back stack is a list: the last screen is shown, adding goes forward, removing goes back. */
@Composable
fun AppNavigation() {
    val app = LocalContext.current.applicationContext as DisMissApplication
    val backStack = rememberNavBackStack(Screen.Splash)
    val cube = PuzzleId("3x3")
    // The scramble picked for the scan; outside the entries so picking keeps the scan.
    var pickedId by remember { mutableStateOf(app.picks.picked(cube)) }
    val pick = { id: Long? ->
        pickedId = id
        app.picks.pick(cube, id)
    }
    val scrambles by remember { app.repository.scrambles(cube) }
        .collectAsStateWithLifecycle(emptyList())
    val sessions by remember { app.repository.sessions(cube) }
        .collectAsStateWithLifecycle(emptyList())
    // By id: an edit on the list shows, a deleted scramble is gone.
    val choice = scrambleChoice(
        scrambles,
        sessions,
        pickedId,
        maxSessions = integerResource(R.integer.menu_sessions),
        maxScrambles = integerResource(R.integer.menu_scrambles)
    )
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        // A new screen replaces the old one at once.
        transitionSpec = { NO_TRANSITION },
        popTransitionSpec = { NO_TRANSITION },
        predictivePopTransitionSpec = { NO_TRANSITION },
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
                    setup = checkNotNull(app.registry.byId(cube).scanSetup),
                    choice = choice,
                    menus = ScrambleMenuEvents(
                        onPickSession = { pick(firstPick(scrambles, it)?.id) },
                        onPickScramble = pick,
                        onOpenList = { backStack.add(Screen.Scrambles("3x3", it)) }
                    ),
                    onAddScramble = { backStack.add(Screen.ScrambleEdit("3x3", pick = true)) }
                )
            }
            entry<Screen.Scrambles> { key ->
                ScrambleListRoute(
                    puzzle = app.registry.byId(PuzzleId(key.puzzle)),
                    repository = app.repository,
                    openedSession = key.session,
                    onBack = { backStack.removeLastOrNull() },
                    onAdd = { backStack.add(Screen.ScrambleEdit(key.puzzle)) },
                    onEdit = { backStack.add(Screen.ScrambleEdit(key.puzzle, it.text, it.id)) },
                    onPick = {
                        pick(it.id)
                        backStack.removeLastOrNull()
                    }
                )
            }
            entry<Screen.ScrambleEdit> { key ->
                ScrambleEditRoute(
                    puzzle = app.registry.byId(PuzzleId(key.puzzle)),
                    repository = app.repository,
                    initialText = key.initialText,
                    editedId = key.scrambleId,
                    onLeave = { added ->
                        if (key.pick && added != null) pick(added.id)
                        backStack.removeLastOrNull()
                    }
                )
            }
        }
    )
}

private val NO_TRANSITION = EnterTransition.None togetherWith ExitTransition.None
