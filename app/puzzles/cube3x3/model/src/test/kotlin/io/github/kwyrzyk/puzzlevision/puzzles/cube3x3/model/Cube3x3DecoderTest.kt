package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.color.HsvConeColor
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.verify.Decoded
import kotlin.random.Random
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private const val SCRAMBLE = "B' L' U2 F R2 F2 L2 U' L' U' D' F R U' B' F R2 F' L' F' U D' F' B2 R"

/** Standard scheme in Kociemba's face order: white, red, green, yellow, orange, blue. */
private val PALETTE = listOf(
    HsvConeColor(listOf(0.0, 0.0, 0.9)),
    HsvConeColor(listOf(0.8, 0.0, 0.7)),
    HsvConeColor(listOf(-0.4, 0.7, 0.6)),
    HsvConeColor(listOf(0.4, 0.7, 0.9)),
    HsvConeColor(listOf(0.5, 0.45, 0.9)),
    HsvConeColor(listOf(-0.4, -0.7, 0.6))
)

class Cube3x3DecoderTest {
    private val decoder = Cube3x3Decoder(lightnessWeight = 0.4)
    private val scrambled = Cube3x3.fromScramble(
        (ScrambleText.parse(SCRAMBLE, Cube3x3Notation) as ParseResult.Valid).moves
    )

    /** Colors of [state] in [palette] with a little noise, as facelet ids -> color. */
    private fun colors(state: Cube3x3State, palette: List<HsvConeColor> = PALETTE) =
        Random(1).let { random ->
            FACELETS.map { cell ->
                HsvConeColor(
                    palette[state[cell].ordinal].channels.map {
                        it +
                            0.02 * random.nextDouble(-1.0, 1.0)
                    }
                )
            }.toMutableList()
        }

    private fun decode(colors: List<HsvConeColor>) = decoder.decode(FACELETS.zip(colors).toMap())

    private fun read(colors: List<HsvConeColor>) = decode(colors) as Decoded.Read

    @Test
    fun `decodes a clean read to its state, labels near the palette`() {
        val read = read(colors(scrambled))
        assertEquals(scrambled, read.state)
        read.values.zip(PALETTE).forEach { (got, want) -> assertTrue(got.distanceTo(want) < 0.05) }
    }

    @Test
    fun `the color scheme does not matter`() {
        val japanese = PALETTE.toMutableList().apply {
            this[3] =
                PALETTE[5].also { this[5] = this[3] }
        }
        assertEquals(scrambled, read(colors(scrambled, japanese)).state)
    }

    @Test
    fun `corrects colors exchanged between two pieces`() {
        val colors = colors(scrambled)
        val (a, b) = CORNER_FACELETS[0][0] to EDGE_FACELETS[5][1]
        colors[a] = colors[b].also { colors[b] = colors[a] }
        assertTrue(colors[a] != colors[b])
        assertEquals(scrambled, read(colors).state)
    }

    @Test
    fun `a twisted corner is impossible`() {
        val colors = colors(scrambled)
        val corner = CORNER_FACELETS[3]
        val turned = corner.map { colors[it] }
        corner.forEachIndexed { k, facelet -> colors[facelet] = turned[(k + 1) % 3] }
        assertEquals(Decoded.Impossible, decode(colors))
    }

    @Test
    fun `decoded states are legal`() {
        val colors = colors(scrambled)
        val random = Random(3)
        repeat(4) {
            val (a, b) = random.nextInt(54) to random.nextInt(54)
            colors[a] = colors[b].also { colors[b] = colors[a] }
        }
        val decoded = decode(colors)
        if (decoded is Decoded.Read) assertTrue(decoded.state.defects().isEmpty())
    }
}
