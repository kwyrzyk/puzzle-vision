package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import io.github.kwyrzyk.puzzlevision.core.verify.StateDecoder

/**
 * The hours as read. Nothing is corrected: the two readings of a corner wheel detect one misread
 * hand but do not tell which, and every other dial is independent. Corners that disagree are left
 * to the verdict, as a side scanned turned explains them too.
 */
class ClockDecoder : StateDecoder<ClockState, ClockFace, DialReading> {
    override fun decode(readings: Map<Cell<ClockFace>, DialReading>): Decoded<ClockState> {
        val hours = ClockFace.entries.flatMap { face ->
            (0 until DIALS_PER_FACE).map { readings.getValue(Cell(face, it)).hour }
        }
        return Decoded.Read(ClockState(hours))
    }
}
