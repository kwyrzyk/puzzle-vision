/*
 * Layout of the 3x3 cube: facelets and pieces.
 *
 * Facelets are ordered as in Kociemba's facelet string: faces U, R, F, D, L, B, nine facelets
 * each, numbered row by row as seen on the cube net (U1 = index 0 on U):
 *
 *                 U1 U2 U3
 *                 U4 U5 U6
 *                 U7 U8 U9
 *        L1 L2 L3 F1 F2 F3 R1 R2 R3 B1 B2 B3
 *        L4 L5 L6 F4 F5 F6 R4 R5 R6 B4 B5 B6
 *        L7 L8 L9 F7 F8 F9 R7 R8 R9 B7 B8 B9
 *                 D1 D2 D3
 *                 D4 D5 D6
 *                 D7 D8 D9
 *
 * The id of a facelet is its position in the state, 0 until 54. Cubies have coordinates in
 * {-1, 0, 1}.
 */
package io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.CubeFace
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.Vector
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.normal
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.top

private const val SIZE = 3
const val FACELETS_PER_FACE = SIZE * SIZE
const val CENTER_INDEX = 4

internal val FACELETS: List<Cell<CubeFace>> =
    CubeFace.entries.flatMap { face -> (0 until FACELETS_PER_FACE).map { Cell(face, it) } }

/** Cubie the facelet belongs to. */
internal fun position(facelet: Cell<CubeFace>): Vector {
    val normal = facelet.face.normal
    val top = facelet.face.top.normal
    val right = top cross normal
    val row = facelet.index / SIZE
    val column = facelet.index % SIZE
    return normal + right * (column - 1) + top * (1 - row)
}

private val FACELET_ID: Map<Pair<Vector, CubeFace>, Int> =
    FACELETS.withIndex().associate { (id, facelet) -> (position(facelet) to facelet.face) to id }

/** Id of the facelet of [cubie] on [face]. */
internal fun faceletId(cubie: Vector, face: CubeFace): Int = FACELET_ID.getValue(cubie to face)

/** Faces whose facelet of a piece has orientation 0, as in Kociemba's model; U/D before F/B. */
private val REFERENCE_FACES = listOf(setOf(CubeFace.U, CubeFace.D), setOf(CubeFace.F, CubeFace.B))

/**
 * Facelet ids of the places of the pieces with [faceletCount] facelets: the reference facelet
 * first, the others clockwise around the cubie.
 */
private fun pieces(faceletCount: Int): List<List<Int>> = FACELETS.indices
    .groupBy { position(FACELETS[it]) }
    .values
    .filter { it.size == faceletCount }
    .map(::clockwiseFromReference)

private fun clockwiseFromReference(ids: List<Int>): List<Int> {
    val reference = REFERENCE_FACES.firstNotNullOf { faces ->
        ids.find { FACELETS[it].face in faces }
    }
    val others = ids - reference
    if (others.size < 2) return listOf(reference) + others
    val (a, b) = others.map { FACELETS[it].face.normal }
    // Looking at a corner from outside, the normals go clockwise when their triple product is -1.
    val clockwise = (FACELETS[reference].face.normal cross a) dot b == -1
    return listOf(reference) + if (clockwise) others else others.reversed()
}

internal val CORNER_FACELETS: List<List<Int>> = pieces(faceletCount = 3)
internal val EDGE_FACELETS: List<List<Int>> = pieces(faceletCount = 2)
