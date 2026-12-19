package io.github.kwyrzyk.puzzlevision.core.color

import io.github.kwyrzyk.puzzlevision.core.scan.ReadingMetric
import io.github.kwyrzyk.puzzlevision.core.scan.ReadingTracker
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A point of a color space; the subclass is the space and checks its channels. */
abstract class Color(val channels: List<Double>) {
    val channelCount get() = channels.size

    /** Euclidean, within one space. */
    fun distanceTo(other: Color): Double {
        requireSameSpace(other)
        return sqrt(channels.indices.sumOf { square(channels[it] - other.channels[it]) })
    }

    protected fun requireSameSpace(other: Color) =
        require(other::class == this::class) { "colors of different spaces" }

    override fun equals(other: Any?) =
        other is Color && other::class == this::class && other.channels == channels

    override fun hashCode() = channels.hashCode()

    override fun toString() = "${this::class.simpleName}$channels"
}

/** A space with one channel of lightness: glare is cut by it, its weight in distances may vary. */
abstract class LightnessColor(channels: List<Double>, private val lightnessChannel: Int) :
    Color(channels) {
    val lightness get() = channels[lightnessChannel]

    /** As [distanceTo], the lightness difference scaled by [lightnessWeight]. */
    fun distanceTo(other: LightnessColor, lightnessWeight: Double): Double {
        requireSameSpace(other)
        return sqrt(
            channels.indices.sumOf {
                val weight = if (it == lightnessChannel) lightnessWeight else 1.0
                square(weight * (channels[it] - other.channels[it]))
            }
        )
    }
}

/** The HSV cone (S cos H, S sin H, V) of notebook 3.1; S and V within 0..1. */
class HsvConeColor(channels: List<Double>) : LightnessColor(channels, lightnessChannel = 2) {
    init {
        require(channelCount == 3) { "3 channels expected" }
    }

    companion object {
        /** From 8-bit RGB; hue as in OpenCV. */
        fun fromRgb(r: Int, g: Int, b: Int): HsvConeColor {
            val red = r / 255.0
            val green = g / 255.0
            val blue = b / 255.0
            val v = maxOf(red, green, blue)
            val range = v - minOf(red, green, blue)
            val s = if (v > 0) range / v else 0.0
            val degrees = when {
                range == 0.0 -> 0.0
                v == red -> 60 * (green - blue) / range
                v == green -> 120 + 60 * (blue - red) / range
                else -> 240 + 60 * (red - green) / range
            }
            val hue = Math.toRadians(degrees)
            return HsvConeColor(listOf(s * cos(hue), s * sin(hue), v))
        }
    }
}

/** The median of each channel; [create] makes a color of the same space. */
fun <C : Color> List<C>.channelMedian(create: (List<Double>) -> C): C =
    create(first().channels.indices.map { idx -> map { it.channels[idx] }.median() })

private fun square(x: Double) = x * x

/** As numpy: the mean of the two middle values for an even count. */
private fun List<Double>.median(): Double {
    val sorted = sorted()
    val mid = size / 2
    return if (size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
}

class LightnessDistance<C : LightnessColor>(private val lightnessWeight: Double) :
    ReadingMetric<C> {
    override fun distance(a: C, b: C) = a.distanceTo(b, lightnessWeight)
}

/** The color of a hold is the [channelMedian] of its frames. */
class MedianColorTracker<C : Color>(
    metric: ReadingMetric<C>,
    driftLimit: Double,
    private val create: (List<Double>) -> C
) : ReadingTracker<C>(metric, driftLimit) {
    override fun combine(values: List<C>) = values.channelMedian(create)
}
