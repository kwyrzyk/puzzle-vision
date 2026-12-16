/*
 * Mechanics of the 3x3 cube: moves.
 *
 * A move is a permutation p of the 54 facelets: new[i] = old[p[i]]. Values are colors, given as
 * the face whose center has them (its ordinal).
 */
package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

/** Colors of all facelets after [move]. */
internal fun applyMove(values: IntArray, move: Cube3x3Move): IntArray {
    val permutation = MOVE_TABLE.getValue(move.face)[move.quarterTurns - 1]
    return IntArray(values.size) { values[permutation[it]] }
}

/** [v] turned by 90 degrees clockwise, looking at the face along -[axis]. */
private fun rotate(v: Vector, axis: Vector): Vector = axis * (axis dot v) + (axis cross v) * -1

/** Permutation of a clockwise quarter turn of [face]. */
private fun quarterTurn(face: Cube3x3Face): IntArray {
    val axis = face.normal
    val permutation = IntArray(FACELETS.size) { it }
    for ((id, facelet) in FACELETS.withIndex()) {
        val cubie = position(facelet)
        if (cubie dot axis == 1) {
            val targetFace = faceOfNormal(rotate(facelet.face.normal, axis))
            permutation[faceletId(rotate(cubie, axis), targetFace)] = id
        }
    }
    return permutation
}

private val MOVE_TABLE: Map<Cube3x3Face, List<IntArray>> =
    Cube3x3Face.entries.associateWith(::turns)

/** Permutations of 1, 2 and 3 clockwise quarter turns of [face]. */
private fun turns(face: Cube3x3Face): List<IntArray> {
    val quarter = quarterTurn(face)
    val turns = mutableListOf(quarter)
    repeat(2) {
        val previous = turns.last()
        turns += IntArray(quarter.size) { previous[quarter[it]] }
    }
    return turns
}
