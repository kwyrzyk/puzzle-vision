package io.github.kwyrzyk.puzzlevision.ui.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import io.github.kwyrzyk.puzzlevision.ui.capture.PhotoChoice
import io.github.kwyrzyk.puzzlevision.ui.capture.ScrambleCaptureRoute
import io.github.kwyrzyk.puzzlevision.ui.capture.ScrambleChoiceRoute
import io.github.kwyrzyk.puzzlevision.ui.components.bars.PuzzleChoice
import io.github.kwyrzyk.puzzlevision.ui.scan.ScanRoute
import io.github.kwyrzyk.puzzlevision.ui.scan.ScrambleMenuEvents
import io.github.kwyrzyk.puzzlevision.ui.scramble.ScrambleEditRoute
import io.github.kwyrzyk.puzzlevision.ui.scramble.ScrambleListRoute
import io.github.kwyrzyk.puzzlevision.ui.settings.LicensesScreen
import io.github.kwyrzyk.puzzlevision.ui.settings.SettingsRoute
import io.github.kwyrzyk.puzzlevision.ui.splash.SplashScreen

/** The back stack is a list: the last screen is shown, adding goes forward, removing goes back. */
@Composable
fun AppNavigation() {
    val app = LocalContext.current.applicationContext as DisMissApplication
    val backStack = rememberNavBackStack(Screen.Splash)
    val puzzles = app.registry.all.filter { it.scanSetup != null }
    var puzzle by remember {
        val last = app.picks.puzzle
        mutableStateOf((puzzles.find { it.id == last } ?: puzzles.first()).id)
    }
    // The scramble picked for the scan; outside the entries so picking keeps the scan.
    var pickedId by remember(puzzle) { mutableStateOf(app.picks.picked(puzzle)) }
    val pick = { id: Long? ->
        pickedId = id
        app.picks.pick(puzzle, id)
    }
    // The same choice on every screen; other keys, so their view models start anew.
    val puzzleChoice = PuzzleChoice(app.registry.byId(puzzle), puzzles) { id ->
        if (id != puzzle) {
            app.picks.puzzle = id
            puzzle = id
            backStack.replaceAll {
                when (it) {
                    is Screen.Scan -> Screen.Scan(id.value)
                    is Screen.Scrambles -> Screen.Scrambles(id.value)
                    is Screen.ScrambleCapture -> Screen.ScrambleCapture(id.value)
                    is Screen.ScrambleEdit -> if (it.isNew) Screen.ScrambleEdit(id.value) else it
                    else -> it
                }
            }
        }
    }
    val scrambles by remember(puzzle) { app.repository.scrambles(puzzle) }
        .collectAsStateWithLifecycle(emptyList())
    val sessions by remember(puzzle) { app.repository.sessions(puzzle) }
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
                    backStack.add(Screen.Scan(puzzle.value))
                })
            }
            entry<Screen.Scan> { key ->
                ScanRoute(
                    setup = checkNotNull(app.registry.byId(PuzzleId(key.puzzle)).scanSetup),
                    puzzles = puzzleChoice,
                    choice = choice,
                    menus = ScrambleMenuEvents(
                        onPickSession = { pick(firstPick(scrambles, it)?.id) },
                        onPickScramble = pick,
                        onOpenList = { backStack.add(Screen.Scrambles(key.puzzle, it)) },
                        onOpenSettings = { backStack.add(Screen.Settings) }
                    ),
                    seenInfo = app.seenInfo
                )
            }
            entry<Screen.Settings> {
                SettingsRoute(
                    registry = app.registry,
                    store = app.scrambleLengths,
                    onBack = { backStack.removeLastOrNull() },
                    onLicenses = { backStack.add(Screen.Licenses) }
                )
            }
            entry<Screen.Licenses> { LicensesScreen(onBack = { backStack.removeLastOrNull() }) }
            entry<Screen.Scrambles> { key ->
                ScrambleListRoute(
                    puzzles = puzzleChoice,
                    repository = app.repository,
                    openedSession = key.session,
                    onBack = { backStack.removeLastOrNull() },
                    onAdd = { backStack.add(Screen.ScrambleCapture(key.puzzle)) },
                    onEdit = { backStack.add(Screen.ScrambleEdit(key.puzzle, it.text, it.id)) },
                    onPick = {
                        pick(it.id)
                        backStack.removeLastOrNull()
                    }
                )
            }
            entry<Screen.ScrambleCapture> { key ->
                ScrambleCaptureRoute(
                    puzzles = puzzleChoice,
                    reader = app.scrambleReader,
                    places = app.bandPlaces,
                    lengths = app.lengthsOf(PuzzleId(key.puzzle)),
                    onBack = { backStack.removeLastOrNull() },
                    onKeyboard = { backStack.add(Screen.ScrambleEdit(key.puzzle)) },
                    onRead = { backStack.add(Screen.ScrambleEdit(key.puzzle, it)) },
                    onFound = { photo, found ->
                        app.photoChoice = PhotoChoice(photo, found)
                        backStack.add(Screen.ScrambleChoice(key.puzzle))
                    }
                )
            }
            entry<Screen.ScrambleChoice> { key ->
                // Gone with the process: back to the camera.
                val photoChoice = app.photoChoice
                if (photoChoice == null) {
                    LaunchedEffect(Unit) { backStack.removeLastOrNull() }
                } else {
                    ScrambleChoiceRoute(
                        puzzle = app.registry.byId(PuzzleId(key.puzzle)),
                        choice = photoChoice,
                        repository = app.repository,
                        onBack = { backStack.removeLastOrNull() },
                        onFix = { index, text ->
                            backStack.add(Screen.ScrambleEdit(key.puzzle, text, candidate = index))
                        },
                        onAdded = {
                            backStack.removeAll {
                                it is Screen.ScrambleChoice || it is Screen.ScrambleCapture
                            }
                        }
                    )
                }
            }
            entry<Screen.ScrambleEdit> { key ->
                ScrambleEditRoute(
                    puzzle = app.registry.byId(PuzzleId(key.puzzle)),
                    repository = app.repository,
                    initialText = key.initialText,
                    editedId = key.scrambleId,
                    // Without saving: back to the camera for another photo, or to the choice.
                    onLeave = { backStack.removeLastOrNull() },
                    onSaved = { text ->
                        val candidate = key.candidate
                        if (candidate == null) {
                            backStack.removeAll {
                                it is Screen.ScrambleEdit || it is Screen.ScrambleCapture
                            }
                        } else {
                            app.photoChoice?.fix(candidate, text)
                            backStack.removeLastOrNull()
                        }
                    },
                    fixesCandidate = key.candidate != null,
                    puzzles = puzzleChoice.takeIf { key.isTyped },
                    lengths = app.lengthsOf(PuzzleId(key.puzzle))
                )
            }
        }
    )
}

private val NO_TRANSITION = EnterTransition.None togetherWith ExitTransition.None
