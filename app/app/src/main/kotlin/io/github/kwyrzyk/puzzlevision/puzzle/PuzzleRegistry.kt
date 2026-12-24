package io.github.kwyrzyk.puzzlevision.puzzle

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.ocr.OcrHints
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDefinition
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleDisplay
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.scan.PuzzleScan
import io.github.kwyrzyk.puzzlevision.core.scramble.MoveEditRules
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.Clock
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockDecoder
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockDisplay
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockEditRules
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockOcrHints
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockScan
import io.github.kwyrzyk.puzzlevision.puzzles.clock.vision.ClockVision
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Decoder
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Display
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3EditRules
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3OcrHints
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Scan
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.vision.Cube3x3Vision
import io.github.kwyrzyk.puzzlevision.vision.PuzzleVision

/** What a live scan of a puzzle needs; [F] and [R] tie the faces and readings of all three. */
class ScanSetup<F : Enum<F>, R>(
    val scan: PuzzleScan<F, R>,
    val vision: PuzzleVision<R>,
    val guide: ScanGuide,
    private val check: ScanCheck<F, R>,
    /** How to hold this puzzle, after the common info of the scan. */
    @param:StringRes val info: Int,
    val variants: List<VisionVariant> = emptyList()
) {
    /** [captures] of the views of [scan] in order; slow. */
    fun decode(captures: List<List<R>>) = check.decode(scan.plan, captures)
}

/** Parts of one puzzle; [M] ties the notation to the edit rules. */
class RegisteredPuzzle<M>(
    val definition: PuzzleDefinition<*, *, M, *>,
    val editRules: MoveEditRules<M>,
    val display: PuzzleDisplay,
    val ocrHints: OcrHints,
    /** Shown to the user, e.g. "Clock"; the id stays internal. */
    @StringRes val name: Int,
    @DrawableRes val icon: Int,
    /** Of the state preview: the puzzle's net. */
    @param:DrawableRes val netIcon: Int,
    val preview: ScramblePreview,
    /** Null while the puzzle has no live scan. */
    val scanSetup: ScanSetup<*, *>? = null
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
                    Cube3x3OcrHints,
                    R.string.puzzle_name_3x3,
                    R.drawable.ic_puzzle_3x3,
                    R.drawable.ic_net_3x3,
                    PuzzlePreview(Cube3x3, Cube3x3StateView),
                    ScanSetup(
                        Cube3x3Scan(),
                        Cube3x3Vision(),
                        SquareGuide,
                        PuzzleCheck(Cube3x3, Cube3x3Decoder(), Cube3x3StateView),
                        R.string.info_scan_3x3,
                        cube3x3Variants()
                    )
                ),
                RegisteredPuzzle(
                    Clock,
                    ClockEditRules(),
                    ClockDisplay,
                    ClockOcrHints,
                    R.string.puzzle_name_clock,
                    R.drawable.ic_puzzle_clock,
                    R.drawable.ic_net_clock,
                    PuzzlePreview(Clock, ClockStateView),
                    ScanSetup(
                        ClockScan(),
                        ClockVision(),
                        ClockGuide,
                        PuzzleCheck(Clock, ClockDecoder(), ClockStateView),
                        R.string.info_scan_clock,
                        clockVariants()
                    )
                )
            )
        )
    }
}
