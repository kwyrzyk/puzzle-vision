package io.github.kwyrzyk.puzzlevision.ocr

import android.content.Context
import android.graphics.Bitmap
import io.github.kwyrzyk.puzzlevision.core.math.median
import io.github.kwyrzyk.puzzlevision.core.ocr.ReaderHabits
import io.github.kwyrzyk.puzzlevision.core.ocr.ScrambleTextReader
import io.github.kwyrzyk.puzzlevision.core.ocr.TextLine
import io.github.kwyrzyk.puzzlevision.core.ocr.TextProbabilities
import io.github.kwyrzyk.puzzlevision.core.ocr.lineGroups
import kotlin.math.abs
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.opencv.android.Utils
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Size
import org.opencv.imgproc.Imgproc

/**
 * PaddleOCR on ONNX Runtime (pipeline P3 of 3.4): boxes with moves tell where the scrambles are;
 * that part, turned level and enlarged, is searched again and read line by line.
 */
class OnnxScrambleReader(private val context: Context) : ScrambleTextReader<Bitmap> {
    private val detector by lazy { TextDetector(model("ocr/text_detector.onnx")) }
    private val recognizer by lazy { TextRecognizer(model("ocr/text_recognizer.onnx")) }

    /** One photo at a time: the networks take much memory. */
    private val working = Mutex()

    override val habits = ReaderHabits(
        lookalikes = mapOf('1' to 'L', 'E' to 'F', 'O' to '0', '′' to '\''),
        bias = mapOf('\'' to 6.0)
    )

    private fun model(path: String) = OnnxModel(context.assets.open(path).use { it.readBytes() })

    override suspend fun prepare(): Unit = working.withLock {
        detector
        recognizer
    }

    override suspend fun read(
        photo: Bitmap,
        isMoves: (TextProbabilities) -> Boolean
    ): List<TextLine> = working.withLock {
        val image = Mat()
        Utils.bitmapToMat(photo, image)
        Imgproc.cvtColor(image, image, Imgproc.COLOR_RGBA2BGR)
        try {
            val found = detector.detect(image)
            // Corners named anew with the text level, so that the top ones are above the text.
            val level = Similarity.leveling(textAngle(found))
            val back = level.inverse()
            val boxes = found.map { Quad.of(it.map(level::invoke).corners).map(back::invoke) }
                .filter { isMoves(readStrip(image, it)) }
            if (boxes.isEmpty()) emptyList() else readLines(image, boxes, isMoves)
        } finally {
            image.release()
        }
    }

    private suspend fun readStrip(
        image: Mat,
        quad: Quad,
        trim: Boolean = false
    ): TextProbabilities {
        currentCoroutineContext().ensureActive()
        val strip = strip(image, quad)
        val text = recognizer.recognize(if (trim) trimmed(strip) else strip)
        strip.release()
        return text
    }

    /** The second pass, on the part of [image] around [boxes]. */
    private suspend fun readLines(
        image: Mat,
        boxes: List<Quad>,
        isMoves: (TextProbabilities) -> Boolean
    ): List<TextLine> {
        val toPart = partAround(boxes)
        val toImage = toPart.transform.inverse()
        val part = cut(image, toPart)
        val found = detector.detect(part, maxOf(part.rows(), part.cols()))
        part.release()
        val lines = boxLines(
            found.filter { isMoves(readStrip(image, it.map(toImage::invoke))) }
                .map { Box(it.minX, it.maxX, it.minY, it.maxY) }
        ) ?: return emptyList()
        return lineGroups(lines.lines.map { it.y }, lines.height, BLOCK_GAP).flatMap { group ->
            block(group.map(lines.lines::get), lines.height).map { (y, strip) ->
                val onImage = strip.map(toImage::invoke)
                TextLine(readStrip(image, onImage, trim = true), y, lines.height, onImage.corners)
            }
        }
    }

    private class Part(val transform: Similarity, val size: Size)

    private fun partAround(boxes: List<Quad>): Part {
        val height = boxes.map { it.height }.median()
        val level = Similarity.leveling(textAngle(boxes))
        val leveled = boxes.map { it.map(level::invoke) }
        val left = leveled.minOf { it.minX } - PART_MARGIN_X * height
        val top = leveled.minOf { it.minY } - PART_MARGIN_Y * height
        val width = leveled.maxOf { it.maxX } + PART_MARGIN_X * height - left
        val tall = leveled.maxOf { it.maxY } + PART_MARGIN_Y * height - top
        val scale = minOf(PART_TEXT_HEIGHT / height, MAX_PART_SIDE / maxOf(width, tall))
        val size = Size(
            (width * scale).toInt().coerceAtLeast(8).toDouble(),
            (tall * scale).toInt().coerceAtLeast(8).toDouble()
        )
        return Part(level.cut(left, top, scale), size)
    }

    private fun cut(image: Mat, part: Part): Mat {
        val matrix = Mat(2, 3, CvType.CV_64F)
        part.transform.run { matrix.put(0, 0, a, b, dx, -b, a, dy) }
        val shrinks = part.transform.run { a * a + b * b } < 1
        val result = Mat()
        Imgproc.warpAffine(
            image,
            result,
            matrix,
            part.size,
            if (shrinks) Imgproc.INTER_AREA else Imgproc.INTER_CUBIC,
            Core.BORDER_REPLICATE
        )
        matrix.release()
        return result
    }

    /** Strips along [lines] of one block, all as wide as the block, with their middles. */
    private fun block(lines: List<BoxLine>, height: Double): List<Pair<Double, Quad>> {
        val left = lines.minOf { it.left } - STRIP_PADDING * height
        val right = lines.maxOf { it.right } + STRIP_PADDING * height
        return lines.map { line ->
            val distances = lines.filter { it !== line }.map { abs(it.y - line.y) }
            val half = (distances + STRIP_HEIGHT * height).min() / 2
            line.y to Quad.rectangle(left, line.y - half, right, line.y + half)
        }
    }

    /** Values chosen in 3.4; in text heights unless noted. */
    private companion object {
        const val PART_MARGIN_X = 4.0
        const val PART_MARGIN_Y = 1.5

        /** px */
        const val PART_TEXT_HEIGHT = 48.0
        const val MAX_PART_SIDE = 2016.0

        /** In usual distances of lines. */
        const val BLOCK_GAP = 1.25
        const val STRIP_PADDING = 0.6
        const val STRIP_HEIGHT = 1.25
    }
}
