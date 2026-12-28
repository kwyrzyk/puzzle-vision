package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GeometryTest {
    @Test
    fun `cross product follows the right hand rule`() {
        assertEquals(Cube3x3Face.F.normal, Cube3x3Face.R.normal cross Cube3x3Face.U.normal)
        assertEquals(Cube3x3Face.B.normal, Cube3x3Face.U.normal cross Cube3x3Face.R.normal)
    }

    @Test
    fun `opposite faces have opposite normals`() {
        val opposite = mapOf(
            Cube3x3Face.U to Cube3x3Face.D,
            Cube3x3Face.R to Cube3x3Face.L,
            Cube3x3Face.F to Cube3x3Face.B
        )
        for ((face, other) in opposite) {
            assertEquals(face.normal * -1, other.normal)
        }
    }

    @Test
    fun `top face is next to the face`() {
        for (face in Cube3x3Face.entries) {
            assertEquals(0, face.normal dot face.top.normal, "$face")
        }
    }

    @Test
    fun `face of a normal is the face`() {
        assertEquals(Cube3x3Face.entries, Cube3x3Face.entries.map { faceOfNormal(it.normal) })
    }
}
