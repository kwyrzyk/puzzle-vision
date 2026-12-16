package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.ParseResult
import io.github.kwyrzyk.puzzlevision.core.puzzle.ScrambleText
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource

private const val SOLVED = "UUUUUUUUURRRRRRRRRFFFFFFFFFDDDDDDDDDLLLLLLLLLBBBBBBBBB"
private const val SCRAMBLE = "B' L' U2 F R2 F2 L2 U' L' U' D' F R U' B' F R2 F' L' F' U D' F' B2 R"

private fun moves(text: String) =
    (ScrambleText.parse(text, Cube3x3Notation) as ParseResult.Valid).moves

/** Values of [facelets], a Kociemba facelet string such as [SOLVED]. */
private fun values(facelets: String) =
    IntArray(facelets.length) { Cube3x3Face.valueOf(facelets[it].toString()).ordinal }

/** [facelets] with the facelets [names], e.g. "U9 R1", set to [colors], e.g. "UR". */
private fun edit(facelets: String, names: String, colors: String): String {
    val chars = facelets.toCharArray()
    for ((name, color) in names.split(" ").zip(colors.toList())) {
        chars[Cube3x3Face.valueOf(name.take(1)).ordinal * 9 + name.drop(1).toInt() - 1] = color
    }
    return String(chars)
}

/** [facelets] after [moves]; facelets as Kociemba's facelet strings. */
private fun apply(facelets: String, moves: List<Cube3x3Move>): String {
    var values = values(facelets)
    for (move in moves) values = applyMove(values, move)
    return values.joinToString("") { Cube3x3Face.entries[it].name }
}

private fun after(text: String, facelets: String = SOLVED) = apply(facelets, moves(text))

class MechanicsTest {
    // Expected states from Kociemba's twophase solver.
    @ParameterizedTest
    @CsvSource(
        "R, UUFUUFUUFRRRRRRRRRFFDFFDFFDDDBDDBDDBLLLLLLLLLUBBUBBUBB",
        "U, UUUUUUUUUBBBRRRRRRRRRFFFFFFDDDDDDDDDFFFLLLLLLLLLBBBBBB",
        "F', UUUUUURRRDRRDRRDRRFFFFFFFFFLLLDDDDDDLLULLULLUBBBBBBBBB"
    )
    fun `single moves match Kociemba`(move: String, expected: String) {
        assertEquals(expected, after(move))
    }

    @Test
    fun `centers never move`() {
        val scrambled = after(SCRAMBLE)
        val centers = Cube3x3Face.entries.map { scrambled[it.ordinal * 9 + CENTER_INDEX] }
        assertEquals("URFDLB", centers.joinToString(""))
    }

    @ParameterizedTest
    @EnumSource(Cube3x3Face::class)
    fun `turn identities`(face: Cube3x3Face) {
        assertEquals(SOLVED, after("$face $face $face $face"))
        assertEquals(after("$face $face"), after("${face}2"))
        assertEquals(after("$face $face $face"), after("$face'"))
        assertEquals(SOLVED, after("$face $face'"))
    }

    @Test
    fun `opposite faces commute`() {
        for ((a, b) in listOf("U" to "D", "R" to "L", "F" to "B")) {
            assertEquals(after("$a $b"), after("$b $a"))
        }
    }

    @Test
    fun `adjacent faces do not commute`() {
        assertNotEquals(after("R U"), after("U R"))
    }

    @ParameterizedTest
    @CsvSource("R U R' U', 6", "R U, 105")
    fun `sequence returns to solved after its order and not before`(sequence: String, order: Int) {
        var facelets = SOLVED
        for (i in 1..order) {
            facelets = after(sequence, facelets)
            assertEquals(i == order, facelets == SOLVED, "after $i repetitions")
        }
    }

    @Test
    fun `scramble followed by its inverse is solved`() {
        val inverse = moves(SCRAMBLE).reversed().map { Cube3x3Move(it.face, 4 - it.quarterTurns) }
        assertEquals(SOLVED, apply(after(SCRAMBLE), inverse))
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/scrambles_cube3x3.csv"], numLinesToSkip = 1)
    fun `scrambled states have no defects`(scramble: String) {
        assertEquals(emptyList<Cube3x3Defect>(), defects(values(after(scramble))))
    }

    @ParameterizedTest
    @CsvSource(
        // impossible colors: U and D on one piece
        "U9, D, CORNERS",
        "U6, D, EDGES",
        "U5, D, CENTERS",
        // mirrored corner: colors of URF counterclockwise
        "U9 R1 F3, UFR, CORNERS",
        // corner URF also on the place of UFL
        "U7 F1 L3, URF, CORNERS",
        // edge UR also on the place of UF
        "U8 F2, UR, EDGES",
        "U9 R1 F3, FUR, CORNER_TWIST",
        "U6 R2, RU, EDGE_FLIP",
        "U9 R1 F3 U6 R2, FURRU, CORNER_TWIST EDGE_FLIP",
        // swapped edges UR and UF
        "U6 R2 U8 F2, UFUR, PARITY",
        // swapped corners URF and UFL, and edges UR and UF: reachable
        "U9 R1 F3 U7 F1 L3 U6 R2 U8 F2, UFLURFUFUR, ''"
    )
    fun `defects of edited states`(names: String, colors: String, expected: String) {
        val expectedDefects =
            expected.split(" ").filter(String::isNotEmpty).map(Cube3x3Defect::valueOf)
        assertEquals(expectedDefects, defects(values(edit(SOLVED, names, colors))))
    }

    @Test
    fun `24 different rotations, identity first`() {
        assertEquals(24, ROTATIONS.map { it.toList() }.toSet().size)
        assertEquals((0 until 54).toList(), ROTATIONS.first().toList())
    }

    @Test
    fun `rotation after rotation is a rotation`() {
        val rotations = ROTATIONS.map { it.toList() }.toSet()
        for (a in ROTATIONS) {
            for (b in ROTATIONS) assertTrue(permute(a, b).toList() in rotations)
        }
    }

    @Test
    fun `rotations move whole faces`() {
        val rotated = ROTATIONS.map { rotation ->
            permute(values(SOLVED), rotation).joinToString("") { Cube3x3Face.entries[it].name }
        }
        assertEquals(24, rotated.toSet().size)
        assertTrue(rotated.all { it.chunked(9).all { face -> face.toSet().size == 1 } })
        // x: F goes up; y: F goes left
        assertTrue("FFFFFFFFFRRRRRRRRRDDDDDDDDDBBBBBBBBBLLLLLLLLLUUUUUUUUU" in rotated)
        assertTrue("UUUUUUUUUBBBBBBBBBRRRRRRRRRDDDDDDDDDFFFFFFFFFLLLLLLLLL" in rotated)
    }
}
