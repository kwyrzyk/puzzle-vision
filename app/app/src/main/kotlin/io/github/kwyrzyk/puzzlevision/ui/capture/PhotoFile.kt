package io.github.kwyrzyk.puzzlevision.ui.capture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri

/** The picture at [uri], upright, 8 bits per channel, its longer side at most [MAX_SIDE] px; slow. */
fun Context.loadPhoto(uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(contentResolver, uri)) { decoder, info, _ ->
        // Read by OpenCV, which needs the pixels in memory.
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        val side = maxOf(info.size.width, info.size.height)
        if (side > MAX_SIDE) {
            val scale = MAX_SIDE.toFloat() / side
            decoder.setTargetSize(
                (info.size.width * scale).toInt(),
                (info.size.height * scale).toInt()
            )
        }
    }.let {
        if (it.config ==
            Bitmap.Config.ARGB_8888
        ) {
            it
        } else {
            it.copy(Bitmap.Config.ARGB_8888, false)
        }
    }

/** As large as photos of the camera of the phones in use. */
private const val MAX_SIDE = 4096

/** Turned a quarter clockwise. */
fun Bitmap.turned(): Bitmap =
    Bitmap.createBitmap(this, 0, 0, width, height, Matrix().apply { postRotate(90f) }, true)
