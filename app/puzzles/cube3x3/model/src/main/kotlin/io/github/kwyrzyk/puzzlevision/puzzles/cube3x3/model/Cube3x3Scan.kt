package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.scan.CellTracker
import io.github.kwyrzyk.puzzlevision.core.scan.GapTracker
import io.github.kwyrzyk.puzzlevision.core.scan.MaxDistanceDuplicate
import io.github.kwyrzyk.puzzlevision.core.scan.PuzzleScan
import io.github.kwyrzyk.puzzlevision.core.scan.ReadingMetric
import io.github.kwyrzyk.puzzlevision.core.scan.ReadingTracker
import io.github.kwyrzyk.puzzlevision.core.scan.ScanPlan
import io.github.kwyrzyk.puzzlevision.core.scan.ViewPattern
import io.github.kwyrzyk.puzzlevision.core.scan.ViewSpec
import io.github.kwyrzyk.puzzlevision.core.scan.ViewTemplate
import kotlin.math.sqrt
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Color of a sticker as a point of the HSV cone: (S cos H, S sin H, weighted V). */
data class ConeColor(val x: Double, val y: Double, val v: Double)

object ConeDistance : ReadingMetric<ConeColor> {
    override fun distance(a: ConeColor, b: ConeColor): Double {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val dv = a.v - b.v
        return sqrt(dx * dx + dy * dy + dv * dv)
    }
}

/** The median of each coordinate. */
class ColorTracker(driftLimit: Double) : ReadingTracker<ConeColor>(ConeDistance, driftLimit) {
    override fun combine(values: List<ConeColor>) = ConeColor(
        x = values.map { it.x }.median(),
        y = values.map { it.y }.median(),
        v = values.map { it.v }.median()
    )
}

/** Keys as in `REPLAY` of notebook 3.5, so its values carry over. */
@Serializable
data class Cube3x3ScanParams(
    @SerialName("hold_ms") val holdMs: Long,
    @SerialName("max_gap_ms") val maxGapMs: Long,
    /** Shift of the cells between frames, in pitches. */
    val motion: Double,
    val drift: Double,
    /** A view closer than this to a captured one in every cell is a duplicate. */
    val dedup: Double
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
    PuzzleScan<Cube3x3Face, ConeColor> {
    override val plan = PLAN

    override val duplicateRule = MaxDistanceDuplicate(ConeDistance, params.dedup)

    override val holdMs = params.holdMs

    override fun readingTracker() = ColorTracker(params.drift)

    override fun stabilityTrackers() =
        listOf(CellTracker<ConeColor>(params.motion), GapTracker(params.maxGapMs))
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
        PHOTOS.map { (face, up) ->
            ViewSpec(listOf(ViewPattern(template, faceView(face, up).map { Cell(face, it) })))
        }
    )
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

/** As numpy: the mean of the two middle values for an even count. */
private fun List<Double>.median(): Double {
    val sorted = sorted()
    val mid = size / 2
    return if (size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
}
