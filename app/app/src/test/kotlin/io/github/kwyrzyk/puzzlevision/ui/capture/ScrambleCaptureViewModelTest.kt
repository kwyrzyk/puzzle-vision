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
    override fun group(move: String) = null
}

@OptIn(ExperimentalCoroutinesApi::class)
class ScrambleCaptureViewModelTest {
    /** A photo is the text on it, lines far apart split by |, read once [gate] opens. */
    private class FakeReader(private val gate: CompletableDeferred<Unit>) :
        ScrambleTextReader<String> {
        override val habits = ReaderHabits()

        override suspend fun read(
            photo: String,
            isMoves: (TextProbabilities) -> Boolean
        ): List<TextLine> {
            gate.await()
            return photo.split("|").mapIndexed { index, text ->
                val frames = text.map { character ->
                    FloatArray(3).also { it[" A".indexOf(character) + 1] = 1f }
                }
                val y = 10.0 * index
                val outline = listOf(
                    Point(0.0, y),
                    Point(1.0, y),
                    Point(1.0, y + 1),
                    Point(
                        0.0,
                        y + 1
                    )
                )
                TextLine(TextProbabilities(" A", frames), y, 1.0, outline)
            }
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
            ScrambleTextDetector(FakeReader(gate), OneMove, 1..1, dispatcher),
            places
        )

    private suspend fun stepAfter(
        photo: String,
        viewModel: ScrambleCaptureViewModel<String> = viewModel()
    ): CaptureStep<String> {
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
        assertEquals(CaptureStep.NoScramble(whole = false), stepAfter("   "))
    }

    @Test
    fun manyScramblesAreFoundForAChoice() = runTest {
        val viewModel = viewModel().apply { pickMode(many = true) }
        val found = stepAfter("A|A", viewModel)
        assertEquals(2, (found as CaptureStep.Found).scrambles.size)
    }

    @Test
    fun aSingleScrambleOfManyIsShownForTheChoice() = runTest {
        val viewModel = viewModel().apply { pickMode(many = true) }
        val found = stepAfter("A", viewModel)
        assertEquals(1, (found as CaptureStep.Found).scrambles.size)
        assertTrue(places.saved.isEmpty())
    }

    @Test
    fun aPictureOfTheGalleryIsSearchedWhole() = runTest {
        val viewModel = viewModel()
        viewModel.startPhoto(picked = true)
        viewModel.pick("A|A")
        viewModel.readPicked()
        val step = viewModel.state.first { it.step !is CaptureStep.Reading }.step
        assertEquals(2, (step as CaptureStep.Found).scrambles.size)
        assertTrue(places.saved.isEmpty())
    }

    @Test
    fun theGalleryIsShownBeforeItsPictureIsPicked() {
        val viewModel = viewModel()
        viewModel.startPhoto(picked = true)
        assertTrue(viewModel.state.value.gallery)
        viewModel.keepPicked()
        assertFalse(viewModel.state.value.gallery)
    }

    @Test
    fun aPictureOfTheGalleryWaitsForTheScan() {
        val viewModel = viewModel()
        viewModel.startPhoto(picked = true)
        viewModel.pick("A")
        viewModel.replacePicked("A|A")
        assertEquals(CaptureStep.Picked("A|A"), viewModel.state.value.step)
        assertTrue(viewModel.state.value.gallery)
    }

    @Test
    fun aPictureWithoutScramblesIsShownAgain() = runTest {
        val viewModel = viewModel()
        viewModel.startPhoto(picked = true)
        viewModel.pick("   ")
        viewModel.readPicked()
        val step = viewModel.state.first { it.step !is CaptureStep.Reading }.step
        assertEquals(CaptureStep.NoScramble(whole = true, picked = true), step)
        viewModel.dismissProblem()
        assertEquals(CaptureStep.Picked("   "), viewModel.state.value.step)
    }

    @Test
    fun anotherPictureReplacesTheShownOneUnlessTheGalleryIsClosed() {
        val viewModel = viewModel()
        viewModel.startPhoto(picked = true)
        viewModel.pick("A")
        assertTrue(viewModel.pickAnother())
        viewModel.keepPicked()
        assertEquals(CaptureStep.Picked("A"), viewModel.state.value.step)
        viewModel.pickAnother()
        viewModel.pick("A|A")
        assertEquals(CaptureStep.Picked("A|A"), viewModel.state.value.step)
        viewModel.restart()
        assertEquals(CaptureStep.Aiming, viewModel.state.value.step)
        assertFalse(viewModel.state.value.gallery)
    }

    @Test
    fun stoppingTheReadingOfAPictureShowsItAgain() {
        val viewModel = viewModel(CompletableDeferred())
        viewModel.startPhoto(picked = true)
        viewModel.pick("A")
        viewModel.readPicked()
        viewModel.stopReading()
        assertEquals(CaptureStep.Picked("A"), viewModel.state.value.step)
    }

    @Test
    fun aViewWithoutScramblesIsAProblem() = runTest {
        val viewModel = viewModel().apply { pickMode(many = true) }
        assertEquals(CaptureStep.NoScramble(whole = true), stepAfter("   ", viewModel))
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
