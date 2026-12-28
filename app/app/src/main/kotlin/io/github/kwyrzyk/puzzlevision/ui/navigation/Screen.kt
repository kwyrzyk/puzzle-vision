package io.github.kwyrzyk.puzzlevision.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** Screens of the app; serializable so the back stack survives activity recreation. */
@Serializable
sealed interface Screen : NavKey {
    @Serializable
    data object Splash : Screen

    /** [puzzle]: a [io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId] value. */
    @Serializable
    data class Scan(val puzzle: String) : Screen

    /** [puzzle]: a [io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId] value. */
    @Serializable
    data class Scrambles(
        val puzzle: String,
        /** Expanded at start. */
        val session: Long? = null
    ) : Screen

    /** [puzzle]: a [io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId] value. */
    @Serializable
    data class ScrambleCapture(val puzzle: String) : Screen

    /** [puzzle]: a [io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId] value. */
    @Serializable
    data class ScrambleEdit(
        val puzzle: String,
        val initialText: String = "",
        /** A saved scramble with [initialText], or null for a new one. */
        val scrambleId: Long? = null,
        /** Index of a scramble read on a photo, fixed for [ScrambleChoice]; not stored. */
        val candidate: Int? = null
    ) : Screen {
        /** Neither saved nor read on a photo with others. */
        val isNew get() = scrambleId == null && candidate == null

        /** Typed from the start: the only case where the puzzle may change, OCR depends on it. */
        val isTyped get() = isNew && initialText.isEmpty()
    }

    @Serializable
    data object Settings : Screen

    @Serializable
    data object Licenses : Screen

    /** Several scrambles read on a photo; the photo is in the app, not in the key. */
    @Serializable
    data class ScrambleChoice(val puzzle: String) : Screen
}
