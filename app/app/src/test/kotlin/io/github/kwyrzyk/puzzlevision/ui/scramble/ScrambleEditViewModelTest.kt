package io.github.kwyrzyk.puzzlevision.ui.scramble

import androidx.lifecycle.SavedStateHandle
import io.github.kwyrzyk.puzzlevision.R
import io.github.kwyrzyk.puzzlevision.core.scramble.Key
import io.github.kwyrzyk.puzzlevision.core.store.InMemoryScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
import io.github.kwyrzyk.puzzlevision.puzzle.RegisteredPuzzle
import io.github.kwyrzyk.puzzlevision.puzzle.ScramblePreview
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.Clock
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockDisplay
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockEditRules
import io.github.kwyrzyk.puzzlevision.puzzles.clock.model.ClockOcrHints
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3Display
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3EditRules
import io.github.kwyrzyk.puzzlevision.puzzles.cube3x3.model.Cube3x3OcrHints
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private val cube =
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

/** For the cube any length is fine, so only the tested warnings show. */
private val ANY_LENGTH = 1..30

private val clock =
    RegisteredPuzzle(
        Clock,
        ClockEditRules(),
        ClockDisplay,
        ClockOcrHints,
        R.string.puzzle_name_clock,
        R.drawable.ic_puzzle_clock,
        R.drawable.ic_net_clock,
        ScramblePreview { emptyList() }
    )

@OptIn(ExperimentalCoroutinesApi::class)
class ScrambleEditViewModelTest {
    private val repository = InMemoryScrambleRepository()

    @Before
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun cubeEditor(text: String = "") =
        ScrambleEditViewModel(cube, repository, SavedStateHandle(), text, lengths = ANY_LENGTH)

    private fun ScrambleEditViewModel<*>.texts() = state.value.tiles.map { it.text }

    private suspend fun savedTexts() = repository.scrambles(cube.id).first().map { it.text }

    @Test
    fun `initial text with the cursor at the end`() {
        val state = cubeEditor("R U' F2").state.value
        assertEquals(listOf("R", "U'", "F2"), state.tiles.map { it.text })
        assertEquals(3, state.cursorGap)
        assertEquals(3, state.moveCount)
        assertTrue(state.tiles.none { it.selected })
    }

    @Test
    fun `typed moves are kept in the saved state, without a half typed move`() {
        val savedState = SavedStateHandle()
        val editor = ScrambleEditViewModel(clock, repository, savedState, "UR4+")
        editor.pressKey(Key.Typed("U"))
        assertEquals("UR4+", savedState.get<String>("moves"))
    }

    @Test
    fun `saved moves come back instead of the initial text`() {
        val savedState = SavedStateHandle(mapOf("moves" to "R U"))
        val editor = ScrambleEditViewModel(cube, repository, savedState, "F", lengths = ANY_LENGTH)
        assertEquals(listOf("R", "U"), editor.texts())
    }

    @Test
    fun `modifier keys enabled only after a face`() {
        val editor = cubeEditor()
        assertTrue(Key.Typed("'") !in editor.state.value.enabledKeys)
        editor.pressKey(Key.Typed("R"))
        assertTrue(Key.Typed("'") in editor.state.value.enabledKeys)
        editor.pressKey(Key.Typed("'"))
        assertEquals(listOf("R'"), editor.texts())
        assertTrue(editor.state.value.tiles.single().selected)
    }

    @Test
    fun `second tap on a tile changes the variant`() {
        val editor = cubeEditor("R U")
        editor.tapTile(0)
        assertEquals(listOf("R", "U"), editor.texts())
        assertNull(editor.state.value.cursorGap)
        editor.tapTile(0)
        assertEquals(listOf("R'", "U"), editor.texts())
    }

    @Test
    fun `delete removes the move before the cursor`() {
        val editor = cubeEditor("R U F")
        editor.tapGap(2)
        editor.pressKey(Key.Delete)
        assertEquals(listOf("R", "F"), editor.texts())
        assertEquals(1, editor.state.value.cursorGap)
    }

    @Test
    fun `valid scramble is saved`() = runTest {
        val editor = cubeEditor("R U' F2")
        editor.save(SaveTarget.NoSession)
        assertNull(editor.state.value.saveProblem)
        assertEquals(listOf("R U' F2"), savedTexts())
        assertNotNull(editor.state.value.savedText)
    }

    @Test
    fun `new session is named after the checks`() = runTest {
        val editor = cubeEditor("R U' F2")
        editor.save(SaveTarget.NewSession(null))
        assertTrue(editor.state.value.namingSession)
        assertEquals(emptyList<String>(), savedTexts())
        editor.nameSession("Finał")
        assertEquals(listOf("R U' F2"), savedTexts())
        assertEquals(listOf("Finał"), editor.state.value.sessions.map { it.name })
        assertFalse(editor.state.value.namingSession)
    }

    @Test
    fun `new session is named after saving anyway`() = runTest {
        val editor = cubeEditor("F R R'")
        editor.save(SaveTarget.NewSession(null))
        assertFalse(editor.state.value.namingSession)
        editor.saveAnyway()
        assertTrue(editor.state.value.namingSession)
        editor.nameSession("Finał")
        assertEquals(listOf("F R R'"), savedTexts())
    }

    @Test
    fun `cancelled naming saves nothing`() = runTest {
        val editor = cubeEditor("R U' F2")
        editor.save(SaveTarget.NewSession(null))
        editor.dismissProblem()
        assertFalse(editor.state.value.namingSession)
        assertEquals(emptyList<String>(), savedTexts())
    }

    @Test
    fun `second save is ignored`() = runTest {
        val editor = cubeEditor("R U' F2")
        editor.save(SaveTarget.NoSession)
        editor.save(SaveTarget.NoSession)
        assertEquals(listOf("R U' F2"), savedTexts())
    }

    @Test
    fun `second save anyway is ignored`() = runTest {
        val editor = cubeEditor("F R R'")
        editor.save(SaveTarget.NoSession)
        editor.saveAnyway()
        editor.saveAnyway()
        assertEquals(listOf("F R R'"), savedTexts())
    }

    @Test
    fun `empty scramble is not saved`() = runTest {
        val editor = cubeEditor()
        editor.save(SaveTarget.NoSession)
        assertEquals(SaveProblem.Empty, editor.state.value.saveProblem)
        assertEquals(emptyList<String>(), savedTexts())
        assertNull(editor.state.value.savedText)
    }

    @Test
    fun `half typed move is not saved`() = runTest {
        val editor = ScrambleEditViewModel(clock, repository, SavedStateHandle())
        editor.pressKey(Key.Typed("U"))
        editor.save(SaveTarget.NoSession)
        assertEquals(SaveProblem.HalfTypedMove, editor.state.value.saveProblem)
        assertEquals(emptyList<String>(), repository.scrambles(clock.id).first())
    }

    @Test
    fun `warnings stop the save until saved anyway`() = runTest {
        val editor = cubeEditor("F R R'")
        editor.save(SaveTarget.NewSession("Finał"))
        assertEquals(SaveProblem.Warnings(listOf(1), false), editor.state.value.saveProblem)
        assertEquals(emptyList<String>(), savedTexts())
        editor.saveAnyway()
        assertNull(editor.state.value.saveProblem)
        assertEquals(listOf("F R R'"), savedTexts())
        assertEquals(1, editor.state.value.sessions.size)
    }

    @Test
    fun `mergeable tiles are highlighted while typing, until merged`() {
        val editor = cubeEditor("F R")
        assertTrue(editor.state.value.tiles.none { it.highlighted })
        editor.pressKey(Key.Typed("R"))
        assertEquals(listOf(false, true, true), editor.state.value.tiles.map { it.highlighted })
        editor.pressKey(Key.Delete)
        assertTrue(editor.state.value.tiles.none { it.highlighted })
    }

    @Test
    fun `edited scramble is updated in its session`() = runTest {
        val saved = repository.add(cube.id, "R U", SaveTarget.NewSession("Finał"))
        val editor =
            ScrambleEditViewModel(
                cube,
                repository,
                SavedStateHandle(),
                saved.text,
                saved.id,
                lengths = ANY_LENGTH
            )
        editor.pressKey(Key.Typed("F"))
        editor.save(SaveTarget.NewSession(null))
        assertFalse(editor.state.value.namingSession)
        assertEquals(listOf(saved.copy(text = "R U F")), repository.scrambles(cube.id).first())
        assertNotNull(editor.state.value.savedText)
    }

    @Test
    fun `a fixed scramble of a photo is only given back`() = runTest {
        val editor = ScrambleEditViewModel(
            cube,
            repository,
            SavedStateHandle(),
            "R U",
            stores = false,
            lengths = ANY_LENGTH
        )
        editor.pressKey(Key.Typed("F"))
        editor.save(SaveTarget.NoSession)
        assertEquals("R U F", editor.state.value.savedText)
        assertTrue(repository.scrambles(cube.id).first().isEmpty())
    }

    @Test
    fun `leaving a new scramble discards anything typed`() {
        val editor = cubeEditor()
        assertFalse(editor.state.value.leavingDiscards)
        editor.pressKey(Key.Typed("R"))
        assertTrue(editor.state.value.leavingDiscards)
    }

    @Test
    fun `leaving a scramble read from a photo discards only a change`() {
        val editor = cubeEditor("R U")
        assertFalse(editor.state.value.leavingDiscards)
        editor.pressKey(Key.Typed("F"))
        assertTrue(editor.state.value.leavingDiscards)
    }

    @Test
    fun `leaving an edited scramble discards only a change`() = runTest {
        val saved = repository.add(cube.id, "R U", SaveTarget.NoSession)
        val editor =
            ScrambleEditViewModel(
                cube,
                repository,
                SavedStateHandle(),
                saved.text,
                saved.id,
                lengths = ANY_LENGTH
            )
        editor.tapTile(1)
        assertFalse(editor.state.value.leavingDiscards)
        editor.tapTile(1)
        assertTrue(editor.state.value.leavingDiscards)
    }

    @Test
    fun `length out of the range is shown while typing`() {
        val editor =
            ScrambleEditViewModel(cube, repository, SavedStateHandle(), "R", lengths = 2..3)
        assertTrue(editor.state.value.lengthOutOfRange)
        assertEquals(2..3, editor.state.value.expectedLength)
        editor.pressKey(Key.Typed("U"))
        assertFalse(editor.state.value.lengthOutOfRange)
    }
}
