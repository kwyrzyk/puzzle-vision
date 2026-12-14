package io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.cube3x3.model

import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.CubeFace
import io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model.normal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** Kociemba's facelets of the pieces, e.g. corner URF = U9 R1 F3. */
private val KOCIEMBA_CORNERS = listOf(
    "U9 R1 F3",
    "U7 F1 L3",
    "U1 L1 B3",
    "U3 B1 R3",
    "D3 F9 R7",
    "D1 L9 F7",
    "D7 B9 L7",
    "D9 R9 B7"
)
private val KOCIEMBA_EDGES = listOf(
    "U6 R2",
    "U8 F2",
    "U4 L2",
    "U2 B2",
    "D6 R8",
    "D2 F8",
    "D4 L8",
    "D8 B8",
    "F6 R4",
    "F4 L6",
    "B6 L4",
    "B4 R6"
)

/** Facelet ids of names such as "U9 R1 F3". */
private fun ids(names: String) = names.split(" ").map {
    CubeFace.valueOf(it.take(1)).ordinal * FACELETS_PER_FACE + it.drop(1).toInt() - 1
}

class LayoutTest {
    @Test
    fun `facelets are ordered face by face`() {
        assertEquals(54, FACELETS.size)
        val faces = CubeFace.entries.flatMap { face -> List(9) { face } }
        assertEquals(faces, FACELETS.map { it.face })
        assertEquals((0 until 54).map { it % 9 }, FACELETS.map { it.index })
    }

    @Test
    fun `facelets lie on their face`() {
        for (facelet in FACELETS) {
            val cubie = position(facelet)
            assertEquals(1, cubie dot facelet.face.normal, "$facelet")
            assertTrue(listOf(cubie.x, cubie.y, cubie.z).all { it in -1..1 }, "$facelet")
        }
    }

    @Test
    fun `centers lie on face normals`() {
        for (face in CubeFace.entries) {
            assertEquals(face.normal, position(FACELETS[face.ordinal * 9 + CENTER_INDEX]))
        }
    }

    @Test
    fun `6 centers, 12 edges and 8 corners`() {
        val faceletsPerCubie = FACELETS.groupingBy(::position).eachCount().values
        assertEquals(mapOf(1 to 6, 2 to 12, 3 to 8), faceletsPerCubie.groupingBy { it }.eachCount())
    }

    @Test
    fun `pieces have Kociemba's facelets in his order within a piece`() {
        assertEquals(KOCIEMBA_CORNERS.map(::ids).toSet(), CORNER_FACELETS.toSet())
        assertEquals(KOCIEMBA_EDGES.map(::ids).toSet(), EDGE_FACELETS.toSet())
    }
}
