package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText

internal const val SCRAMBLE =
    "UR0+ DR4- DL5- UL1+ U3- R5- D0+ L2- ALL6+ y2 U0+ R5- D4+ L4+ ALL3-"

internal fun scrambled(text: String = SCRAMBLE) =
    Clock.fromScramble((ScrambleText.parse(text, ClockNotation) as ParseResult.Valid).moves)

/** Sure of [hour]. */
internal fun reading(hour: Int) =
    DialReading(angle = 30.0 * hour, costs = List(HOURS) { if (it == hour) 0.0 else 1.0 })

/** [state] as read with the clock held turned by 0, 90, 180 and 270 degrees. */
internal fun rotations(state: ClockState) =
    (0 until 4).map { state.scannedTurned(it, (4 - it) % 4) }
