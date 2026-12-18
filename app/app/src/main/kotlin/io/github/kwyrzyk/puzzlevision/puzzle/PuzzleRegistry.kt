package io.github.kwyrzyk.puzzlevision.puzzle

import androidx.annotation.StringRes
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDisplay
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.scramble.MoveEditRules
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.Clock
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockDisplay
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockEditRules
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Display
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3EditRules

/** Parts of one puzzle; [M] ties the notation to the edit rules. */
class RegisteredPuzzle<M>(
    val definition: PuzzleDefinition<*, *, M, *>,
    val editRules: MoveEditRules<M>,
    val display: PuzzleDisplay,
    /** Shown to the user, e.g. "Clock"; the id stays internal. */
    @StringRes val name: Int
) {
    val id get() = definition.id
}

class PuzzleRegistry(val all: List<RegisteredPuzzle<*>>) {
    init {
        val ids = all.map { it.id }
        require(ids.size == ids.toSet().size) { "puzzle ids not unique: $ids" }
    }

    fun byId(id: PuzzleId): RegisteredPuzzle<*> =
        requireNotNull(all.find { it.id == id }) { "unknown puzzle: ${id.value}" }

    companion object {
        /** The only place where puzzles are registered. */
        val DEFAULT = PuzzleRegistry(
            listOf(
                RegisteredPuzzle(
                    Cube3x3,
                    Cube3x3EditRules(),
                    Cube3x3Display,
                    R.string.puzzle_name_3x3
                ),
                RegisteredPuzzle(Clock, ClockEditRules(), ClockDisplay, R.string.puzzle_name_clock)
            )
        )
    }
}
