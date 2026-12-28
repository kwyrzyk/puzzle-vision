package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.puzzle.Cell
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class Cube3x3ScanTest {
    @Test
    fun `face seen with its net top up reads as numbered`() {
        assertEquals((0..8).toList(), faceView(Cube3x3Face.F, Cube3x3Face.U))
        assertEquals((0..8).toList(), faceView(Cube3x3Face.U, Cube3x3Face.B))
    }

    @Test
    fun `D seen with R up is turned a quarter counterclockwise`() {
        assertEquals(listOf(2, 5, 8, 1, 4, 7, 0, 3, 6), faceView(Cube3x3Face.D, Cube3x3Face.R))
    }

    @Test
    fun `plan shows every facelet once, in the order of the dataset photos`() {
        val views = Cube3x3Scan().plan.views.map { it.patterns.single().cells }
        assertEquals(FACELETS.toSet(), views.flatten().toSet())
        assertEquals(54, views.flatten().size)
        assertEquals(
            "UFLBRD",
            views.joinToString("") { it.first().face.name }
        )
        assertEquals(Cell(Cube3x3Face.D, 2), views.last().first())
    }

    @Test
    fun `each face after the first comes with a turn of the whole cube`() {
        val arrivals = Cube3x3Scan().plan.views.map { it.arrival }
        // F from below, L, B and R from the left, D from below.
        assertEquals(listOf(null, 270.0, 0.0, 0.0, 0.0, 270.0), arrivals)
    }

    @Test
    fun `default params are read from the file`() {
        assertEquals(Cube3x3ScanParams(300, 200, 0.2, 0.1, 0.23, 0.4), Cube3x3ScanParams.default())
    }
}
