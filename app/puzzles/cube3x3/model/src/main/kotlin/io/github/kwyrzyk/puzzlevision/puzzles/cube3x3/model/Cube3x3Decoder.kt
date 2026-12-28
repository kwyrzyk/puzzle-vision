/*
 * C-720 of notebook 3.3: the 54 colors grouped 6 x 9 without the centers as references, each of
 * the 720 namings of the groups (30 color schemes x 24 rotations) decoded to its cheapest legal
 * state, the cheapest of all kept.
 *
 * Decoding (optimal): pieces of an orbit placed by the cheapest assignment, orientations by
 * dynamic programming with the twist sum 0, assignments ranked (Murty) until the cheapest of
 * each permutation parity is known; corners and edges of equal parity.
 */
package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.color.HsvConeColor
import io.github.kwyrzyk.puzzlevision.core.math.balancedGroups
import io.github.kwyrzyk.puzzlevision.core.math.cheapestAssignment
import io.github.kwyrzyk.puzzlevision.core.math.distance
import io.github.kwyrzyk.puzzlevision.core.math.rankedAssignments
import io.github.kwyrzyk.puzzlevision.core.math.wardCenters
import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import io.github.kwyrzyk.puzzlevision.core.verify.StateDecoder

/**
 * The state is in the colors of [STANDARD_PALETTE] (the face whose center has the color in the
 * standard scheme), matched to the groups as a whole; another scheme or orientation then shows
 * in [Cube3x3.withoutScheme]. Impossible if the decoding changes more than [MAX_CHANGES] stickers
 * of the read or 2 of one piece.
 */
class Cube3x3Decoder(
    private val lightnessWeight: Double = Cube3x3ScanParams.default().lightnessWeight
) : StateDecoder<Cube3x3State, Cube3x3Face, HsvConeColor> {
    override fun decode(readings: Map<Cell<Cube3x3Face>, HsvConeColor>): Decoded<Cube3x3State> {
        val colors = FACELETS.map(readings::getValue)
        val points = colors.map(::weighted)
        val grouping = balancedGroups(points, wardCenters(points, FACES))
        val cost = points.map { p -> DoubleArray(FACES) { distance(p, grouping.centers[it]) } }
        // minBy keeps the first of equal costs.
        val (naming, decoded) = NAMINGS.map { it to decoded(cost, it) }.minBy { it.second.cost }
        val changed = decoded.values.indices.filter {
            decoded.values[it] != naming.indexOf(grouping.groups[it])
        }
        val pieces = changed.map(PIECE_OF::getValue)
        if (changed.size > MAX_CHANGES || pieces.toSet().size < pieces.size) {
            return Decoded.Impossible
        }
        val palette = STANDARD_PALETTE.map(::weighted)
        val toPalette = naming.map { group ->
            DoubleArray(FACES) { distance(grouping.centers[group], palette[it]) }
        }
        val color = cheapestAssignment(toPalette.toTypedArray()).columns
        return Decoded.Read(Cube3x3State(decoded.values.map { Cube3x3Face.entries[color[it]] }))
    }

    companion object {
        /**
         * Legal states differ in at least 3 stickers, so a change of 2 corrects a single exchange
         * of colors between two pieces (notebook 3.3).
         */
        const val MAX_CHANGES = 2

        /** The palette of notes 3.1 (all 48 cubes), V not weighted. */
        val STANDARD_PALETTE = listOf(
            listOf(0.004, 0.033, 0.888),
            listOf(0.856, 0.034, 0.753),
            listOf(-0.600, 0.567, 0.720),
            listOf(0.419, 0.697, 0.882),
            listOf(0.806, 0.279, 0.941),
            listOf(-0.794, -0.459, 0.694)
        ).map(::HsvConeColor)
    }

    private fun weighted(color: HsvConeColor) = color.channels.let { (a, b, v) ->
        doubleArrayOf(a, b, lightnessWeight * v)
    }
}

private val FACES = Cube3x3Face.entries.size

/** Face (label) -> group, in lexicographic order of the permutations. */
private val NAMINGS: List<List<Int>> = permutations((0 until FACES).toList())

private fun permutations(items: List<Int>): List<List<Int>> = if (items.isEmpty()) {
    listOf(emptyList())
} else {
    items.flatMap { first -> permutations(items - first).map { listOf(first) + it } }
}

private val CENTERS = Cube3x3Face.entries.map { it.ordinal * FACELETS_PER_FACE + CENTER_INDEX }

/** Piece of each facelet; a center is a piece of its own. */
private val PIECE_OF: Map<Int, Int> = (CORNER_FACELETS + EDGE_FACELETS)
    .plus(CENTERS.map(::listOf))
    .withIndex()
    .flatMap { (piece, facelets) -> facelets.map { it to piece } }
    .toMap()

private class State(val cost: Double, val values: IntArray)

/** Colors of the solved piece on each place, as label codes. */
private fun solvedColors(places: List<List<Int>>) =
    places.map { place -> place.map { FACELETS[it].face.ordinal } }

private val CORNER_COLORS = solvedColors(CORNER_FACELETS)
private val EDGE_COLORS = solvedColors(EDGE_FACELETS)

/** The cheapest legal state when label f is group [naming] of f. */
private fun decoded(groupCost: List<DoubleArray>, naming: List<Int>): State {
    val cost = groupCost.map { row -> DoubleArray(FACES) { row[naming[it]] } }
    val corners = bestByParity(pieceCost(cost, CORNER_FACELETS, CORNER_COLORS))
    val edges = bestByParity(pieceCost(cost, EDGE_FACELETS, EDGE_COLORS))
    val parity = (0..1).minBy { corners.getValue(it).cost + edges.getValue(it).cost }
    val values = IntArray(FACELETS.size)
    write(values, CORNER_FACELETS, CORNER_COLORS, corners.getValue(parity))
    write(values, EDGE_FACELETS, EDGE_COLORS, edges.getValue(parity))
    CENTERS.forEachIndexed { face, facelet -> values[facelet] = face }
    return State(values.indices.sumOf { cost[it][values[it]] }, values)
}

/** Pieces on places and their orientations. */
private class Placement(val cost: Double, val pieces: IntArray, val orientations: IntArray)

/** cost[place][piece][orientation]; orientation o puts color k on facelet (k + o) mod n. */
private fun pieceCost(
    cost: List<DoubleArray>,
    places: List<List<Int>>,
    colors: List<List<Int>>
): Array<Array<DoubleArray>> {
    val n = places.first().size
    return Array(places.size) { p ->
        Array(colors.size) { q ->
            DoubleArray(n) { o ->
                (0 until n).sumOf { j -> cost[places[p][j]][colors[q][(j - o).mod(n)]] }
            }
        }
    }
}

private fun write(
    values: IntArray,
    places: List<List<Int>>,
    colors: List<List<Int>>,
    placement: Placement
) {
    for ((p, place) in places.withIndex()) {
        val piece = colors[placement.pieces[p]]
        val o = placement.orientations[p]
        place.forEachIndexed { j, facelet -> values[facelet] = piece[(j - o).mod(place.size)] }
    }
}

/** The cheapest placement of each permutation parity; the assignment cost bounds the search. */
private fun bestByParity(cost: Array<Array<DoubleArray>>): Map<Int, Placement> {
    val best = mutableMapOf<Int, Placement>()
    val cheapestOrientation =
        Array(cost.size) { p -> DoubleArray(cost.size) { q -> cost[p][q].min() } }
    for (assignment in rankedAssignments(cheapestOrientation)) {
        if (best.size == 2 && assignment.cost >= best.values.maxOf { it.cost }) break
        val placement = oriented(cost, assignment.columns)
        val parity = parity(assignment.columns)
        if (best[parity].let { it == null || placement.cost < it.cost }) best[parity] = placement
    }
    return best
}

/** The cheapest orientations of [pieces] with the orientation sum 0 mod n. */
private fun oriented(cost: Array<Array<DoubleArray>>, pieces: IntArray): Placement {
    val n = cost.first().first().size
    // Twist sum so far -> cheapest cost and orientations.
    var best = mapOf(0 to (0.0 to intArrayOf()))
    for ((p, q) in pieces.withIndex()) {
        val step = mutableMapOf<Int, Pair<Double, IntArray>>()
        for ((twist, partial) in best) {
            for (o in 0 until n) {
                val key = (twist + o) % n
                val total = partial.first + cost[p][q][o]
                val known = step[key]
                if (known == null || total < known.first) step[key] = total to partial.second + o
            }
        }
        best = step
    }
    val (total, orientations) = best.getValue(0)
    return Placement(total, pieces, orientations)
}

private fun parity(permutation: IntArray): Int {
    var inversions = 0
    for (a in permutation.indices) {
        for (b in a + 1 until permutation.size) if (permutation[a] > permutation[b]) inversions++
    }
    return inversions % 2
}
