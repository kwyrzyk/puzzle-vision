package io.github.kwyrzyk.puzzlevision.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import io.github.kwyrzyk.puzzlevision.ui.scan.ScanScreen
import io.github.kwyrzyk.puzzlevision.ui.splash.SplashScreen

/** The back stack is a list: the last screen is shown, adding goes forward, removing goes back. */
@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(Screen.Splash)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Screen.Splash> {
                // The splash leaves the history, so "back" on the scan screen closes the app.
                SplashScreen(onFinished = {
                    backStack.clear()
                    backStack.add(Screen.Scan)
                })
            }
            entry<Screen.Scan> { ScanScreen() }
        }
    )
}
