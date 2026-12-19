package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.color.HsvConeColor
import io.github.kwyrzyk.puzzlevision.core.color.LightnessDistance
import io.github.kwyrzyk.puzzlevision.core.color.MedianColorTracker
import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.scan.CellTracker
import io.github.kwyrzyk.puzzlevision.core.scan.GapTracker
import io.github.kwyrzyk.puzzlevision.core.scan.MaxDistanceDuplicate
import io.github.kwyrzyk.puzzlevision.core.scan.PuzzleScan
import io.github.kwyrzyk.puzzlevision.core.scan.ScanPlan
import io.github.kwyrzyk.puzzlevision.core.scan.ViewPattern
import io.github.kwyrzyk.puzzlevision.core.scan.ViewSpec
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import kotlin.math.atan2
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Keys as in `REPLAY` of notebook 3.5, so its values carry over. */
@Serializable
data class Cube3x3ScanParams(
    @SerialName("hold_ms") val holdMs: Long,
    @SerialName("max_gap_ms") val maxGapMs: Long,
    /** Shift of the cells between frames, in pitches. */
    val motion: Double,
    val drift: Double,
    /** A view closer than this to a captured one in every cell is a duplicate. */
    val dedup: Double,
    /** Weight of V in color distances (notebook 3.1). */
    @SerialName("lightness_weight") val lightnessWeight: Double
) {
    companion object {
        /** From `scan.json` next to this class. */
        fun default(): Cube3x3ScanParams {
            val file = checkNotNull(Cube3x3ScanParams::class.java.getResource("scan.json"))
            return Json.decodeFromString(file.readText())
        }
    }
}

class Cube3x3Scan(private val params: Cube3x3ScanParams = Cube3x3ScanParams.default()) :
    PuzzleScan<Cube3x3Face, HsvConeColor> {
    private val metric = LightnessDistance<HsvConeColor>(params.lightnessWeight)

    override val plan = PLAN

    override val duplicateRule = MaxDistanceDuplicate(metric, params.dedup)

    override val holdMs = params.holdMs

    override fun readingTracker() = MedianColorTracker(metric, params.drift, ::HsvConeColor)

    override fun stabilityTrackers() =
        listOf(CellTracker<HsvConeColor>(params.motion), GapTracker(params.maxGapMs))
}

/** Faces in the order of the dataset photos, each with the face at the top of the photo. */
private val PHOTOS = listOf(
    Cube3x3Face.U to Cube3x3Face.B,
    Cube3x3Face.F to Cube3x3Face.U,
    Cube3x3Face.L to Cube3x3Face.U,
    Cube3x3Face.B to Cube3x3Face.U,
    Cube3x3Face.R to Cube3x3Face.U,
    Cube3x3Face.D to Cube3x3Face.R
)

private val PLAN = ViewTemplate.grid(3).let { template ->
    ScanPlan(
        PHOTOS.mapIndexed { idx, (face, up) ->
            val pattern = ViewPattern(template, faceView(face, up).map { Cell(face, it) })
            val previous = PHOTOS.getOrNull(idx - 1)
            ViewSpec(
                listOf(pattern),
                previous?.let { (seen, seenUp) ->
                    arrival(seen, seenUp, face)
                }
            )
        }
    )
}

/**
 * Screen direction in which the front moves to bring [next] after [face] seen with [up] at the
 * top, as in [ViewSpec.arrival]: away from where [next] is.
 */
internal fun arrival(face: Cube3x3Face, up: Cube3x3Face, next: Cube3x3Face): Double {
    val right = up.normal cross face.normal
    // Screen y grows downwards.
    val x = next.normal dot right
    val y = -(next.normal dot up.normal)
    require(x != 0 || y != 0) { "$next is not next to $face" }
    // + 0.0 turns -0.0 into 0.0.
    return Math.toDegrees(atan2(-y.toDouble(), -x.toDouble())).mod(360.0) + 0.0
}

/** Facelet indices of [face] row by row, as seen with [up] at the top. */
internal fun faceView(face: Cube3x3Face, up: Cube3x3Face): List<Int> {
    val top = up.normal
    val right = top cross face.normal
    return (0 until FACELETS_PER_FACE).map { cell ->
        val cubie = face.normal + right * (cell % 3 - 1) + top * (1 - cell / 3)
        faceletId(cubie, face) % FACELETS_PER_FACE
    }
}
