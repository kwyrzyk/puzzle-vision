package io.github.kwyrzyk.puzzlevision.vision

import kotlin.math.floor

/** An image in any color space, the [channelCount] values of a pixel next to each other. */
class ColorImage(
    private val width: Int,
    private val height: Int,
    val channelCount: Int,
    private val values: FloatArray
) {
    init {
        require(values.size == width * height * channelCount) { "not $width x $height pixels" }
    }

    /** Bilinear; off the image as the nearest pixel. */
    fun at(x: Double, y: Double, channel: Int): Double {
        val left = floor(x).toInt()
        val top = floor(y).toInt()
        val dx = x - left
        val dy = y - top
        val above = (1 - dx) * pixel(left, top, channel) + dx * pixel(left + 1, top, channel)
        val below =
            (1 - dx) * pixel(left, top + 1, channel) + dx * pixel(left + 1, top + 1, channel)
        return (1 - dy) * above + dy * below
    }

    private fun pixel(x: Int, y: Int, channel: Int): Float {
        val column = x.coerceIn(0, width - 1)
        val row = y.coerceIn(0, height - 1)
        return values[channelCount * (row * width + column) + channel]
    }
}
