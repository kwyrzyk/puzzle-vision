package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Defect

/** Why a Clock state cannot be reached by moves. */
enum class ClockDefect : Defect {
    /** A corner wheel shows hours on the front and the back that do not add up to 12. */
    CORNERS
}
