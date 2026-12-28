package io.github.kwyrzyk.puzzlevision.vision

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.opencv.android.OpenCVLoader
import org.opencv.core.CvType
import org.opencv.core.Mat
import org.opencv.core.Point
import org.opencv.core.Rect
import org.opencv.core.Scalar
import org.opencv.imgproc.Imgproc

@RunWith(AndroidJUnit4::class)
class SquareCutTest {
    @Before
    fun loadOpenCv() {
        check(OpenCVLoader.initLocal())
    }

    /** A landscape sensor frame, black, with a red patch near the top left of its middle square. */
    private fun frame(): Mat {
        val frame = Mat(480, 640, CvType.CV_8UC4, Scalar(0.0, 0.0, 0.0, 255.0))
        Imgproc.rectangle(
            frame,
            Point(110.0, 30.0),
            Point(140.0, 60.0),
            Scalar(255.0, 0.0, 0.0, 255.0),
            -1
        )
        return frame
    }

    private fun red(image: Mat, x: Int, y: Int) = image.get(y, x)[0] > 200

    @Test
    fun portraitFrameIsTurnedUpright() {
        val cut = SquareCut(0.9, 300).cut(frame(), Rect(0, 0, 640, 480), 90)
        assertEquals(300, cut.cols())
        assertEquals(300, cut.rows())
        assertEquals(3, cut.channels())
        // The sensor's top left is the top right of an upright portrait.
        assertEquals(true, red(cut, 285, 15))
        assertEquals(false, red(cut, 15, 15))
    }

    @Test
    fun squareIsTheShareOfTheShownWidth() {
        // Turned: shown width 480, the square 432 px from (104, 24), the patch 6 px inside it.
        val turned = SquareCut(0.9, 432).cut(frame(), Rect(0, 0, 640, 480), 270)
        assertEquals(true, red(turned, 8, 432 - 9))
        assertEquals(false, red(turned, 3, 432 - 4))
        // Upright: 0.9 of 640 is more than the height, so the square is 480 px from x 80.
        val upright = SquareCut(0.9, 480).cut(frame(), Rect(0, 0, 640, 480), 0)
        assertEquals(true, red(upright, 31, 31))
        assertEquals(false, red(upright, 28, 28))
    }
}
