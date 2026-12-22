package io.github.kwyrzyk.puzzlevision.ui.capture

import io.github.kwyrzyk.puzzlevision.core.ocr.OcrHints
import io.github.kwyrzyk.puzzlevision.core.ocr.ReaderHabits
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextDetector
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextReader
import io.github.kwyrzyk.puzzlevision.core.ocr.TextLine
import io.github.kwyrzyk.puzzlevision.core.ocr.TextProbabilities
import io.github.kwyrzyk.puzzlevision.core.puzzle.PuzzleId
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import io.github.kwyrzyk.puzzlevision.core.store.BandPlace
import io.github.kwyrzyk.puzzlevision.core.store.ScrambleBandPlaces
import kotlinx.coroutines.CompletableDeferred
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

private val PUZZLE = PuzzleId("test")

/** A scramble is one move, A. */
private object OneMove : OcrHints {
    override val moves = listOf("A")
    override val lengths = 1..1
    override fun group(move: String) = null
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScrambleCaptureViewModelTest {
    /** A photo is the text on it, read once [gate] opens. */
    private class FakeReader(private val gate: CompletableDeferred<Unit>) :
        ScrambleTextReader<String> {
        override val habits = ReaderHabits()

        override suspend fun read(
            photo: String,
            isMoves: (TextProbabilities) -> Boolean
        ): List<TextLine> {
            gate.await()
            val frames = photo.map { character ->
                FloatArray(3).also { it[" A".indexOf(character) + 1] = 1f }
            }
            return listOf(
                TextLine(
                    TextProbabilities(" A", frames),
                    0.0,
                    1.0,
                    List(4) {
                        Point(0.0, 0.0)
                    }
                )
            )
        }
    }

    private class FakePlaces : ScrambleBandPlaces {
        val saved = mutableMapOf<PuzzleId, BandPlace>()
        override fun get(puzzle: PuzzleId) = saved[puzzle]
        override fun set(puzzle: PuzzleId, place: BandPlace) = saved.set(puzzle, place)
    }

    private val places = FakePlaces()

    private val dispatcher = UnconfinedTestDispatcher()

    @Before
    fun setMain() = Dispatchers.setMain(dispatcher)

    @After
    fun resetMain() = Dispatchers.resetMain()

    private fun viewModel(gate: CompletableDeferred<Unit> = CompletableDeferred(Unit)) =
        ScrambleCaptureViewModel(
            PUZZLE,
            ScrambleTextDetector(FakeReader(gate), OneMove, dispatcher),
            places
        )

    private suspend fun stepAfter(photo: String): CaptureStep<String> {
        val viewModel = viewModel()
        viewModel.startPhoto()
        viewModel.read(photo)
        return viewModel.state.first { it.step !is CaptureStep.Reading }.step
    }

    @Test
    fun aPhotoIsReadIntoAScramble() = runTest {
        assertEquals(CaptureStep.Read("A"), stepAfter("A"))
    }

    @Test
    fun aPhotoWithoutAScrambleIsAProblem() = runTest {
        assertEquals(CaptureStep.NoScramble, stepAfter("   "))
    }

    @Test
    fun onePhotoAtATime() {
        val viewModel = viewModel()
        assertTrue(viewModel.startPhoto())
        assertFalse(viewModel.startPhoto())
        viewModel.failPhoto()
        assertEquals(CaptureStep.NoPhoto, viewModel.state.value.step)
        viewModel.restart()
        assertTrue(viewModel.startPhoto())
    }

    @Test
    fun restartDropsThePhotoBeingRead() {
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel(gate)
        viewModel.startPhoto()
        viewModel.read("A")
        assertEquals(CaptureStep.Reading("A"), viewModel.state.value.step)
        viewModel.restart()
        gate.complete(Unit)
        assertEquals(CaptureStep.Aiming, viewModel.state.value.step)
    }

    @Test
    fun thePlaceOfTheBandIsKeptForTheNextTime() {
        val viewModel = viewModel()
        viewModel.moveBand(0.1f)
        viewModel.resizeBand(0.1f)
        assertTrue(places.saved.isEmpty())
        viewModel.startPhoto()
        assertEquals(viewModel.state.value.band, viewModel().state.value.band)
    }
}
