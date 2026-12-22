package io.github.kwyrzyk.puzzlevision.core.ocr

import io.github.kwyrzyk.puzzlevision.core.scan.Point

/**
 * Plays back the text lines of a photo of the dataset as read by the pipeline of notebook 3.4: the
 * [scramble] on it, the labels, then a `line <y> <height>` before the frames of each line, a frame
 * being `index:probability` pairs.
 */
class RecordedReader(recording: String) : ScrambleTextReader<Unit> {
    val scramble: String
    private val lines: List<TextLine>

    /** Of the engine of the notebook. */
    override val habits = ReaderHabits(
        lookalikes = mapOf('1' to 'L', 'E' to 'F', 'O' to '0', '′' to Char(39)),
        bias = mapOf(Char(39) to 6.0)
    )

    init {
        val rows = recording.trimEnd().split("\n")
        scramble = rows[0]
        val labels = rows[1]
        val starts = rows.indices.filter { rows[it].startsWith("line ") } + rows.size
        lines = starts.zipWithNext { start, end ->
            val (_, y, height) = rows[start].split(" ")
            val frames = rows.subList(start + 1, end).map { frame(it, labels.length + 1) }
            TextLine(
                TextProbabilities(labels, frames),
                y.toDouble(),
                height.toDouble(),
                level(y.toDouble(), height.toDouble())
            )
        }
    }

    override suspend fun read(photo: Unit, isMoves: (TextProbabilities) -> Boolean) = lines

    /** The recording has no outlines. */
    private fun level(y: Double, height: Double) = listOf(
        Point(0.0, y - height / 2),
        Point(1.0, y - height / 2),
        Point(1.0, y + height / 2),
        Point(0.0, y + height / 2)
    )

    private fun frame(row: String, size: Int) = FloatArray(size).also { frame ->
        for (entry in row.split(" ")) {
            val (index, probability) = entry.split(":")
            frame[index.toInt()] = probability.toFloat()
        }
    }
}
