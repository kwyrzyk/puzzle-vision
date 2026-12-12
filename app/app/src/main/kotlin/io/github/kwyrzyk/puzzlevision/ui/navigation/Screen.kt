package io.github.kwyrzyk.puzzlevision.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Screens of the app; serializable so the back stack survives activity recreation. */
@Serializable
sealed interface Screen : NavKey {
    @Serializable
    data object Splash : Screen

    @Serializable
    data object Scan : Screen
}
