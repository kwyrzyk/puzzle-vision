package io.github.kwyrzyk.puzzlevision.core.ocr

import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** Moves A, A', B, AB2; 3 or 4 in a scramble, A and A' not next to each other. */
private object Letters : OcrHints {
    override val moves = listOf("A", "A'", "B", "AB2")
    override fun group(move: String) = if (move.startsWith("A") && '2' !in move) "A" else null
}

private const val LABELS = "'12AB x:"

/** Each character of [text] as one sure frame, then a blank one. */
private fun sure(text: String) = TextProbabilities(
    LABELS,
    text.flatMap { character ->
        listOf(frame(character to 0.99f), frame())
    }
)

/** The given probabilities, the rest of 1 as "no new character". */
private fun frame(vararg characters: Pair<Char, Float>) = FloatArray(LABELS.length + 1).also {
    for ((character, probability) in characters) it[LABELS.indexOf(character) + 1] = probability
    it[0] = 1 - it.sum()
}

/** Level, 100 px wide. */
private fun line(text: String, y: Double) = TextLine(
    sure(text),
    y,
    height = 10.0,
    listOf(Point(0.0, y - 5), Point(100.0, y - 5), Point(100.0, y + 5), Point(0.0, y + 5))
)

class ScrambleTextDetectorTest {
    private class FakeReader(
        private val lines: List<TextLine>,
        override val habits: ReaderHabits = ReaderHabits()
    ) : ScrambleTextReader<Unit> {
        override suspend fun read(photo: Unit, isMoves: (TextProbabilities) -> Boolean) =
            lines.filter { isMoves(it.text) }
    }

    private fun detector(lines: List<TextLine>) = ScrambleTextDetector(
        FakeReader(lines),
        Letters,
        3..4
    )

    private suspend fun find(vararg lines: TextLine) =
        detector(lines.toList()).detect(Unit).map { it.moves.joinToString(" ") }

    private fun decode(text: TextProbabilities, habits: ReaderHabits = ReaderHabits()) =
        MoveDecoder(MoveGrammar(Letters), habits).decode(text)

    @Test
    fun `moves are read with and without spaces`() = runTest {
        assertEquals(listOf("A B A'"), find(line("A B A'", 0.0)))
        assertEquals(listOf("A B A'"), find(line("ABA'", 0.0)))
    }

    @Test
    fun `the longest move wins over two short ones`() =
        assertEquals(listOf("AB2", "B"), decode(sure("AB2 B"))?.moves)

    @Test
    fun `a doubtful character is read so that moves come out`() {
        // Read freely it would be 1, which is in no move.
        val doubtful = TextProbabilities(LABELS, listOf(frame('1' to 0.6f, 'B' to 0.3f)))
        assertEquals(listOf("B"), decode(doubtful)?.moves)
    }

    @Test
    fun `a character held over frames is one character`() {
        val held = TextProbabilities(LABELS, List(3) { frame('B' to 0.9f) })
        assertEquals(listOf("B"), decode(held)?.moves)
    }

    @Test
    fun `moves of one group do not follow each other`() =
        assertEquals(listOf("B", "A"), decode(sure("BAA"))?.moves)

    @Test
    fun `a look-alike counts as the character meant`() {
        val habits = ReaderHabits(lookalikes = mapOf('1' to 'B'))
        assertEquals(0.0, decode(sure("1"), habits)!!.loss, 0.1)
    }

    @Test
    fun `bias brings back a rarely read character`() {
        val weak = TextProbabilities(LABELS, listOf(frame('A' to 1f), frame(Char(39) to 0.1f)))
        assertEquals(listOf("A"), decode(weak)?.moves)
        val habits = ReaderHabits(bias = mapOf(Char(39) to 6.0))
        assertEquals(listOf("A'"), decode(weak, habits)?.moves)
    }

    @Test
    fun `text shorter than any move has no moves`() =
        assertNull(decode(TextProbabilities(LABELS, emptyList())))

    @Test
    fun `a scramble goes on in the next line`() = runTest {
        assertEquals(listOf("A B A'"), find(line("A B", 0.0), line("A'", 12.0)))
    }

    @Test
    fun `a scramble is outlined from its first line to its last`() = runTest {
        val found = detector(listOf(line("A B", 0.0), line("A'", 12.0))).detect(Unit).single()
        val outline =
            listOf(Point(0.0, -5.0), Point(100.0, -5.0), Point(100.0, 17.0), Point(0.0, 17.0))
        assertEquals(outline, found.outline)
    }

    @Test
    fun `a wide gap starts another scramble`() = runTest {
        val found = find(line("A B", 0.0), line("A'", 12.0), line("B A B", 40.0))
        assertEquals(listOf("A B A'", "B A B"), found)
    }

    @Test
    fun `lengths tell scrambles without a gap apart`() = runTest {
        val found = find(line("A B A'", 0.0), line("B A B", 12.0), line("AB2 B A B", 24.0))
        assertEquals(listOf("A B A'", "B A B", "AB2 B A B"), found)
    }

    @Test
    fun `a scramble of another length is read whole`() = runTest {
        assertEquals(listOf("A"), find(line("A", 0.0)))
        assertEquals(listOf("A B A' B A B"), find(line("A B A' B", 0.0), line("A B", 12.0)))
    }

    @Test
    fun `of several scrambles the one of the usual length is picked`() = runTest {
        val lines = listOf(line("A", 0.0), line("A B A'", 40.0), line("B A B A' B A", 80.0))
        assertEquals(listOf("A", "B", "A'"), detector(lines).detectOne(Unit)?.moves)
    }

    @Test
    fun `other text is no scramble`() = runTest {
        assertEquals(emptyList<String>(), find(line("11211", 0.0)))
        assertEquals(emptyList<String>(), find())
    }

    @Test
    fun `a free read joins held characters and keeps doubled ones`() {
        val text = TextProbabilities(
            LABELS,
            listOf(
                frame('A' to 0.9f),
                frame('A' to 0.9f),
                frame(),
                frame('A' to 0.9f),
                frame('1' to 0.6f)
            )
        )
        assertEquals("AA1", text.freeText)
    }

    @Test
    fun `other text before and after the moves is left out`() = runTest {
        assertEquals(listOf("A B A'"), find(line("xx: A B A'", 0.0)))
        assertEquals(listOf("A B A'"), find(line("A B A' xx", 0.0)))
        assertEquals(listOf("A B A'"), find(line("x:A B A'x", 0.0)))
    }

    @Test
    fun `a character of no move between moves does not end them`() {
        assertEquals(listOf("A", "B", "A'"), decode(sure("A B x A'"))?.moves)
        assertEquals(listOf("AB2", "B", "A"), decode(sure("AB2 x B A"))?.moves)
    }

    @Test
    fun `a line mostly of other text is no line of moves`() = runTest {
        assertEquals(emptyList<String>(), find(line("xxxxxx: A B A'", 0.0)))
    }
}
