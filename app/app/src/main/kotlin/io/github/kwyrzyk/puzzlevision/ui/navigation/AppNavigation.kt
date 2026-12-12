package io.github.kwyrzyk.puzzlevision.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import io.github.kwyrzyk.puzzlevision.ui.scan.ScanScreen

/** The back stack is a list: the last screen is shown, adding goes forward, removing goes back. */
@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(Screen.Scan)
    NavDisplay(
        backStack = backStack,
        onBack = { backStack.removeLastOrNull() },
        entryProvider = entryProvider {
            entry<Screen.Scan> { ScanScreen() }
        }
    )
}
