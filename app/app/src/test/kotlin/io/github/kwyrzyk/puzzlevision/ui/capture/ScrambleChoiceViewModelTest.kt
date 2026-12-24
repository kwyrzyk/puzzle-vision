package io.github.kwyrzyk.puzzlevision.ui.capture

import io.github.kwyrzyk.puzzlevision.core.ocr.FoundScramble
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.store.InMemoryScrambleRepository
import io.github.kwyrzyk.puzzlevision.core.store.SaveTarget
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private val PUZZLE = PuzzleId("3x3")

@OptIn(ExperimentalCoroutinesApi::class)
class ScrambleChoiceViewModelTest {
    private val repository = InMemoryScrambleRepository()
    private val choice = PhotoChoice(
        Unit,
        listOf("R U", "F D", "L B").map {
            FoundScramble(it.split(" "), List(4) { Point(0.0, 0.0) })
        }
    )
    private val viewModel by lazy { ScrambleChoiceViewModel(PUZZLE, choice, repository) }

    @Before
    fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun resetMain() = Dispatchers.resetMain()

    @Test
    fun nothingPickedAddsNothing() = runTest {
        viewModel.add(SaveTarget.NoSession)
        assertFalse(viewModel.state.value.added)
        assertTrue(repository.scrambles(PUZZLE).first().isEmpty())
    }

    @Test
    fun thePickedOnesGoToOneNewSession() = runTest {
        viewModel.toggle(0)
        viewModel.toggle(2)
        viewModel.toggle(0)
        viewModel.toggle(1)
        viewModel.add(SaveTarget.NewSession(null))
        assertTrue(viewModel.state.value.namingSession)
        viewModel.nameSession("Final")
        val saved = repository.scrambles(PUZZLE).first()
        assertEquals(listOf("F D", "L B"), saved.map { it.text })
        assertEquals(1, saved.map { it.sessionId }.distinct().size)
        assertEquals(listOf(1, 2), saved.map { it.numberInSession })
        assertTrue(viewModel.state.value.added)
    }

    @Test
    fun aFixReplacesTheTextAndPicks() = runTest {
        choice.fix(1, "F D2")
        viewModel.add(SaveTarget.NoSession)
        assertEquals(listOf("F D2"), repository.scrambles(PUZZLE).first().map { it.text })
    }

    @Test
    fun theLastTappedScrambleIsPreviewed() {
        assertEquals(0, viewModel.state.value.previewed)
        viewModel.toggle(2)
        viewModel.toggle(2)
        assertEquals(2, viewModel.state.value.previewed)
    }
}
