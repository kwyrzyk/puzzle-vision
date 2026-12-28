package io.github.kwyrzyk.puzzlevision.vision

import io.github.kwyrzyk.puzzlevision.core.color.Color
import org.opencv.core.Mat
import org.opencv.imgproc.Imgproc

private const val RGB = 3

/**
 * From an 8-bit RGB image. Channels are scaled as their distances need and can be averaged, so a
 * hue is never one of them.
 */
fun interface ColorSpace {
    fun convert(image: Mat): ColorImage
}

/** CIE Lab, L within 0..100. */
object LabSpace : ColorSpace {
    override fun convert(image: Mat): ColorImage {
        val lab = Mat()
        Imgproc.cvtColor(image, lab, Imgproc.COLOR_RGB2Lab)
        val bytes = lab.bytes()
        lab.release()
        val values = FloatArray(bytes.size) {
            val value = bytes[it].toInt() and 0xFF
            // OpenCV stretches L to 0..255.
            if (it % RGB == 0) value / 2.55f else value.toFloat()
        }
        return ColorImage(image.width(), image.height(), RGB, values)
    }
}

/** The space of a [Color], e.g. `PixelSpace(HsvConeColor::fromRgb)`; slower than OpenCV. */
class PixelSpace(private val fromRgb: (r: Int, g: Int, b: Int) -> Color) : ColorSpace {
    override fun convert(image: Mat): ColorImage {
        val bytes = image.bytes()
        fun channel(idx: Int) = bytes[idx].toInt() and 0xFF
        val count = fromRgb(0, 0, 0).channelCount
        val values = FloatArray(bytes.size / RGB * count)
        for (pixel in 0 until bytes.size / RGB) {
            val at = RGB * pixel
            val color = fromRgb(channel(at), channel(at + 1), channel(at + 2))
            for (idx in 0 until count) {
                values[count * pixel + idx] = color.channels[idx].toFloat()
            }
        }
        return ColorImage(image.width(), image.height(), count, values)
    }
}

private fun Mat.bytes() = ByteArray(rows() * cols() * channels()).also { get(0, 0, it) }
