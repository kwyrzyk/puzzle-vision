package io.github.kwyrzyk.puzzlevision.ocr

import ai.onnxruntime.OnnxTensor
import ai.onnxruntime.OrtEnvironment
import ai.onnxruntime.OrtSession
import java.nio.FloatBuffer
import org.opencv.core.Core
import org.opencv.core.CvType
import org.opencv.core.Mat

/** A network with one image as the input and one tensor as the output. */
internal class OnnxModel(content: ByteArray) {
    private val environment = OrtEnvironment.getEnvironment()
    private val session = OrtSession.SessionOptions().use { options ->
        options.setIntraOpNumThreads(THREADS)
        environment.createSession(content, options)
    }

    class Output(val shape: List<Int>, val values: FloatArray)

    fun metadata(key: String): String = checkNotNull(session.metadata.customMetadata[key])

    /** [bgr]: 8 bit channels, scaled to -1..1 for the network. */
    fun run(bgr: Mat): Output {
        val shape = longArrayOf(1, 3, bgr.rows().toLong(), bgr.cols().toLong())
        OnnxTensor.createTensor(environment, planes(bgr), shape).use { input ->
            session.run(mapOf(session.inputNames.first() to input)).use { results ->
                val output = results[0] as OnnxTensor
                val values = FloatArray(output.floatBuffer.remaining())
                output.floatBuffer.get(values)
                return Output(output.info.shape.map { it.toInt() }, values)
            }
        }
    }

    /** All blue values, then green, then red. */
    private fun planes(bgr: Mat): FloatBuffer {
        val scaled = Mat()
        bgr.convertTo(scaled, CvType.CV_32F, 1 / 127.5, -1.0)
        val channels = mutableListOf<Mat>()
        Core.split(scaled, channels)
        val size = bgr.rows() * bgr.cols()
        val values = FloatArray(channels.size * size)
        val plane = FloatArray(size)
        for ((idx, channel) in channels.withIndex()) {
            channel.get(0, 0, plane)
            plane.copyInto(values, idx * size)
            channel.release()
        }
        scaled.release()
        return FloatBuffer.wrap(values)
    }

    private companion object {
        /** The fast cores of the test phones. */
        const val THREADS = 4
    }
}
