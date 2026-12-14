package io.github.kwyrzyk.puzzlevision.puzzles.cubenxn.common.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GeometryTest {
    @Test
    fun `cross product follows the right hand rule`() {
        assertEquals(CubeFace.F.normal, CubeFace.R.normal cross CubeFace.U.normal)
        assertEquals(CubeFace.B.normal, CubeFace.U.normal cross CubeFace.R.normal)
    }

    @Test
    fun `opposite faces have opposite normals`() {
        val opposite = mapOf(
            CubeFace.U to CubeFace.D,
            CubeFace.R to CubeFace.L,
            CubeFace.F to CubeFace.B
        )
        for ((face, other) in opposite) {
            assertEquals(face.normal * -1, other.normal)
        }
    }

    @Test
    fun `top face is next to the face`() {
        for (face in CubeFace.entries) {
            assertEquals(0, face.normal dot face.top.normal, "$face")
        }
    }

    @Test
    fun `face of a normal is the face`() {
        assertEquals(CubeFace.entries, CubeFace.entries.map { faceOfNormal(it.normal) })
    }
}
