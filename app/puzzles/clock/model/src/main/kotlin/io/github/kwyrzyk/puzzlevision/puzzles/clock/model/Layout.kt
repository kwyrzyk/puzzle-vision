/*
 * Layout of the Rubik's Clock: dials and pins.
 *
 * Each face is seen from its own side with 12 at the top, dials row by row. The id of a dial is
 * its position in the state, 0 until 18: front 0..8, back 9..17. Pins are named as seen on the
 * front; on the back they are the same pins, seen from the other side:
 *
 *         front                  back (after y2)
 *     0     1     2          9    10    11
 *        UL    UR               UR    UL
 *     3     4     5         12    13    14
 *        DL    DR               DR    DL
 *     6     7     8         15    16    17
 *
 * Pin names follow the current front: after y2 the same names mean other pins. The back is the
 * front mirrored left to right, so a corner dial is the same wheel as the mirrored corner on the
 * other face: 0 = 11, 2 = 9, 6 = 17, 8 = 15.
 */
package io.github.kwyrzyk.puzzlevision.puzzles.clock.model

internal const val SIZE = 3
internal const val DIALS_PER_FACE = SIZE * SIZE

/** Number of dials on both faces, the size of the state. */
internal val DIALS = ClockFace.entries.size * DIALS_PER_FACE

/** Id of the front dial in [row] and [column]; add [DIALS_PER_FACE] for the back. */
internal fun dial(row: Int, column: Int) = row * SIZE + column

/** Ids of the front dials around the pin, the 2x2 block turned with it. */
internal val ClockPin.block: List<Int>
    get() = listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1).map { (r, c) -> dial(row + r, column + c) }

/** Id of the corner dial of the pin on the front. */
internal val ClockPin.frontCorner: Int get() = dial(2 * row, 2 * column)

/** Id of the same wheel as [frontCorner], on the back. */
internal val ClockPin.backCorner: Int get() = DIALS_PER_FACE + dial(2 * row, 2 * (1 - column))
