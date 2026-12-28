package io.github.kwyrzyk.puzzlevision.ocr

import io.github.kwyrzyk.puzzlevision.core.ocr.TextProbabilities
import org.opencv.core.Mat

/** Reads a straight line of text. */
internal class TextRecognizer(private val model: OnnxModel) {
    /** Columns of the output used: the blank, then single characters of scrambles and alike. */
    private val columns: List<Int>
    private val labels: String

    init {
        val characters = model.metadata("character").split("\n") + " "
        val used = characters.withIndex().filter { (_, text) ->
            text.length == 1 && (text[0] in PRINTABLE || text[0] in MARKS)
        }
        columns = listOf(0) + used.map { it.index + 1 }
        labels = used.joinToString("") { it.value }
    }

    /** [strip]: BGR, [HEIGHT] px high. */
    fun recognize(strip: Mat): TextProbabilities {
        val output = model.run(strip)
        val (_, frames, width) = output.shape
        return TextProbabilities(
            labels,
            List(frames) { time ->
                FloatArray(columns.size) { output.values[time * width + columns[it]] }
            }
        )
    }

    companion object {
        /** px */
        const val HEIGHT = 48
        private val PRINTABLE = ' '..'~'
        private const val MARKS = "’‘´′`–—"
    }
}
