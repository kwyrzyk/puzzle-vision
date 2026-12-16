/*
 * Mechanics of the 3x3 cube: moves and which states they can reach.
 *
 * A move is a permutation p of the 54 facelets: new[i] = old[p[i]]. Values are colors, given as
 * the face whose center has them (its ordinal); all of them are known.
 *
 * A state is reachable iff its pieces are all different and possible, corner twists add up to
 * 0 mod 3, edge flips to 0 mod 2, and corner and edge permutations have the same parity.
 * Orientation as in Kociemba's model.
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

/** Everything that makes the state of [values] unreachable; empty for a reachable state. */
internal fun defects(values: IntArray): List<Cube3x3Defect> = buildList {
    val centers = Cube3x3Face.entries.map { values[it.ordinal * FACELETS_PER_FACE + CENTER_INDEX] }
    if (centers != Cube3x3Face.entries.map { it.ordinal }) add(Cube3x3Defect.CENTERS)

    val corners = identify(values, CORNER_FACELETS)
    val edges = identify(values, EDGE_FACELETS)
    if (corners == null) add(Cube3x3Defect.CORNERS)
    if (edges == null) add(Cube3x3Defect.EDGES)

    if (corners != null && corners.sumOf { it.orientation } % 3 != 0) {
        add(Cube3x3Defect.CORNER_TWIST)
    }
    if (edges != null && edges.sumOf { it.orientation } % 2 != 0) add(Cube3x3Defect.EDGE_FLIP)
    if (corners != null && edges != null && parity(corners) != parity(edges)) {
        add(Cube3x3Defect.PARITY)
    }
}

/** Piece [index] (its place when solved) turned by [orientation] steps clockwise. */
private data class Piece(val index: Int, val orientation: Int)

/** Pieces on [places], null if some place fits no piece or two places hold the same one. */
private fun identify(values: IntArray, places: List<List<Int>>): List<Piece>? {
    val pieces = places.map { place -> fit(place.map { values[it] }, places) ?: return null }
    return pieces.takeIf { found -> found.distinctBy { it.index }.size == found.size }
}

/**
 * The piece with [colors]. Orientation o puts the k-th color of the piece on facelet
 * (k + o) mod n of the place, so a corner can only be turned (a mirrored one fits nothing).
 */
private fun fit(colors: List<Int>, places: List<List<Int>>): Piece? {
    val n = colors.size
    for ((index, place) in places.withIndex()) {
        val solved = place.map { FACELETS[it].face.ordinal }
        for (orientation in 0 until n) {
            if (colors.indices.all { colors[it] == solved[(it - orientation).mod(n)] }) {
                return Piece(index, orientation)
            }
        }
    }
    return null
}

/** 0 for an even permutation of [pieces], 1 for an odd one. */
private fun parity(pieces: List<Piece>): Int {
    val seen = BooleanArray(pieces.size)
    var cycles = 0
    for (start in pieces.indices) {
        if (seen[start]) continue
        cycles++
        var place = start
        while (!seen[place]) {
            seen[place] = true
            place = pieces[place].index
        }
    }
    return (pieces.size - cycles) % 2
}
