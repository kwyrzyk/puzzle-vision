package io.github.kwyrzyk.puzzlevision.ui.capture

import io.github.kwyrzyk.puzzlevision.core.ocr.FoundScramble
import io.github.kwyrzyk.puzzlevision.core.scan.Point
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** A scramble found on a photo, maybe fixed by hand; [outline] as of [FoundScramble]. */
data class Candidate(val text: String, val outline: List<Point>, val picked: Boolean = false)

/** Scrambles found on [photo], shared by the choice and the fixes of single ones. */
class PhotoChoice<P>(val photo: P, found: List<FoundScramble>) {
    private val mutableCandidates = MutableStateFlow(
        found.map { Candidate(it.moves.joinToString(" "), it.outline) }
    )
    val candidates: StateFlow<List<Candidate>> = mutableCandidates.asStateFlow()

    /** As read, before fixes; for the test log. */
    val read = found.map { it.moves.joinToString(" ") }

    fun toggle(index: Int) = change(index) { it.copy(picked = !it.picked) }

    /** [text] fixed by hand; the scramble gets picked. */
    fun fix(index: Int, text: String) = change(index) { it.copy(text = text, picked = true) }

    private fun change(index: Int, how: (Candidate) -> Candidate) = mutableCandidates.update {
        it.mapIndexed { idx, candidate -> if (idx == index) how(candidate) else candidate }
    }
}
