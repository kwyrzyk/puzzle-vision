package io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model

import io.github.kwyrzyk.puzzlevision.core.scramble.DraftWarnings
import io.github.kwyrzyk.puzzlevision.core.scramble.ParseResult
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleDraft
import io.github.kwyrzyk.puzzlevision.core.scramble.ScrambleText
import io.github.kwyrzyk.puzzlevision.core.scramble.warnings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvFileSource

private typealias Draft = ScrambleDraft<Cube3x3Move>

private val RULES = Cube3x3EditRules()

private fun moves(text: String) =
    (ScrambleText.parse(text, Cube3x3Notation) as ParseResult.Valid).moves

private fun draft(text: String = "") = ScrambleDraft.of(Cube3x3Notation, moves(text))

/** [draft] after typing [keys], e.g. "R ' U 2". */
private fun Draft.type(keys: String) =
    keys.split(" ").fold(this) { draft, key -> RULES.typeKey(key, draft) }

private fun Draft.text() = tokensText.joinToString(" ")

class Cube3x3EditRulesTest {
    @Test
    fun `face keys start moves and modifiers end them`() {
        assertEquals("R U' F2", draft().type("R U ' F 2").text())
    }

    @Test
    fun `face key overwrites a selected move, then typing inserts after it`() {
        val overwritten = draft("R U F").select(1).type("L '")
        assertEquals("R L' F", overwritten.text())
        assertEquals("R L' B F", overwritten.type("B").text())
    }

    @Test
    fun `modifiers only right after a face key, face keys always`() {
        val states = listOf(
            draft(),
            draft("R U"),
            draft("R U").select(0),
            draft().type("R '"),
            draft().type("R 2")
        )
        for (draft in states) {
            assertFalse(RULES.enabled("'", draft) || RULES.enabled("2", draft))
            assertTrue(Cube3x3Face.entries.all { RULES.enabled(it.name, draft) })
        }
        assertTrue(RULES.enabled("'", draft().type("R")))
        assertTrue(RULES.enabled("2", draft("U").select(0).type("R")))
    }

    @Test
    fun `next variant goes R, R', R2, R`() {
        var draft = draft("U R F").select(1)
        val variants = (1..3).map {
            draft = RULES.nextVariant(draft)
            draft.text()
        }
        assertEquals(listOf("U R' F", "U R2 F", "U R F"), variants)
    }

    @Test
    fun `neighbours on the same face are a warning`() {
        assertEquals(listOf(1), warnings(draft("U R R' F"), RULES).mergeable)
        assertTrue(RULES.mergeable(moves("R")[0], moves("R2")[0]))
        assertFalse(RULES.mergeable(moves("R")[0], moves("L")[0]))
    }

    @Test
    fun `length range comes from the constructor`() {
        val scramble = draft("R U F D L B R U F D L B R U F D L B")
        assertFalse(warnings(scramble, RULES).lengthOutOfRange)
        assertTrue(warnings(scramble, Cube3x3EditRules(20..25)).lengthOutOfRange)
    }

    @Test
    fun `delete takes back one key`() {
        val typed = draft().type("R '")
        assertEquals(listOf("R"), RULES.delete(typed).tokensText)
        assertEquals(emptyList<String>(), RULES.delete(RULES.delete(typed)).tokensText)
    }

    @ParameterizedTest
    @CsvFileSource(resources = ["/scrambles_cube3x3.csv"], numLinesToSkip = 1)
    fun `scrambles of the dataset are typed by keys and have no warnings`(scramble: String) {
        val keys = scramble.split(" ").joinToString(" ") { it.toList().joinToString(" ") }
        val typed = draft().type(keys)
        assertEquals(moves(scramble), typed.moves())
        assertEquals(DraftWarnings(emptyList(), false), warnings(typed, RULES))
    }
}
