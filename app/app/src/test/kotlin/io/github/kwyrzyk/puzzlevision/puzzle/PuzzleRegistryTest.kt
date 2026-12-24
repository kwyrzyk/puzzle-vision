package io.github.kwyrzyk.puzzlevision.puzzle

import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Display
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3EditRules
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3OcrHints
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class PuzzleRegistryTest {
    private val registry = PuzzleRegistry.DEFAULT

    @Test
    fun `3x3 and Clock registered`() {
        assertEquals(listOf("3x3", "clock"), registry.all.map { it.id.value })
    }

    @Test
    fun `every puzzle can be scanned`() {
        assertEquals(listOf(6, 2), registry.all.map { it.scanSetup?.scan?.plan?.views?.size })
    }

    @Test
    fun `puzzle by id`() {
        assertEquals(PuzzleId("clock"), registry.byId(PuzzleId("clock")).id)
        assertThrows(IllegalArgumentException::class.java) { registry.byId(PuzzleId("4x4")) }
    }

    @Test
    fun `ids must be unique`() {
        val cube =
            RegisteredPuzzle(
                Cube3x3,
                Cube3x3EditRules(),
                Cube3x3Display,
                Cube3x3OcrHints,
                R.string.puzzle_name_3x3,
                R.drawable.ic_puzzle_3x3,
                R.drawable.ic_net_3x3,
                ScramblePreview { emptyList() }
            )
        assertThrows(IllegalArgumentException::class.java) { PuzzleRegistry(listOf(cube, cube)) }
    }
}
