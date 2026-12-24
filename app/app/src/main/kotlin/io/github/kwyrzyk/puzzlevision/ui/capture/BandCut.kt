package io.github.kwyrzyk.puzzlevision.ui.capture

import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.ImageProxy
import androidx.compose.ui.unit.IntRect
import kotlin.math.roundToInt

/** The [band] of the preview cut from a photo, upright. */
fun ImageProxy.cut(band: ScrambleBand): Bitmap {
    // The crop rectangle is the part seen in the preview.
    val seen = cropRect.run { IntRect(left, top, right, bottom) }
    val degrees = imageInfo.rotationDegrees
    val part = bandPart(seen, degrees, band)
    val upright = Matrix().apply { postRotate(degrees.toFloat()) }
    return Bitmap.createBitmap(
        toBitmap(),
        part.left,
        part.top,
        part.width,
        part.height,
        upright,
        true
    )
}

/** Where [band] lies in [seen] on an image that is upright after a turn by [degrees] clockwise. */
internal fun bandPart(seen: IntRect, degrees: Int, band: ScrambleBand): IntRect {
    fun along(length: Int, share: Float) = (length * share).roundToInt()
    return when (degrees) {
        0 -> seen.copy(
            top = seen.top + along(seen.height, band.top),
            bottom = seen.top + along(seen.height, band.bottom)
        )

        90 -> seen.copy(
            left = seen.left + along(seen.width, band.top),
            right = seen.left + along(seen.width, band.bottom)
        )

        180 -> seen.copy(
            top = seen.bottom - along(seen.height, band.bottom),
            bottom = seen.bottom - along(seen.height, band.top)
        )

        270 -> seen.copy(
            left = seen.right - along(seen.width, band.bottom),
            right = seen.right - along(seen.width, band.top)
        )

        else -> error("not a right angle: $degrees")
    }
}
