package com.aureiq.vemotrix.ai

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import java.nio.ByteBuffer

object AiCutoutAndTracker {

    private val segmenterOptions = SelfieSegmenterOptions.Builder()
        .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
        .build()

    private val segmenter = Segmentation.getClient(segmenterOptions)

    private val faceOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .build()

    private val faceDetector = FaceDetection.getClient(faceOptions)

    /**
     * 100% Offline 1-Tap AI Subject Cutout.
     * Removes background pixels and optionally draws a glowing electric-violet/magenta rim.
     */
    fun extractSubjectCutout(
        sourceBitmap: Bitmap,
        addNeonRim: Boolean = false,
        onResult: (Bitmap?) -> Unit
    ) {
        val image = InputImage.fromBitmap(sourceBitmap, 0)
        segmenter.process(image)
            .addOnSuccessListener { mask ->
                val width = mask.width
                val height = mask.height
                val buffer: ByteBuffer = mask.buffer
                buffer.rewind()

                val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                val scaledSource = if (sourceBitmap.width != width || sourceBitmap.height != height) {
                    Bitmap.createScaledBitmap(sourceBitmap, width, height, true)
                } else {
                    sourceBitmap
                }

                for (y in 0 until height) {
                    for (x in 0 until width) {
                        val confidence = buffer.float
                        if (confidence > 0.65f) {
                            output.setPixel(x, y, scaledSource.getPixel(x, y))
                        } else if (addNeonRim && confidence > 0.35f) {
                            // Subtle Neon Magenta outline around the cutout
                            output.setPixel(x, y, Color.argb(220, 255, 42, 133))
                        } else {
                            output.setPixel(x, y, Color.TRANSPARENT)
                        }
                    }
                }
                onResult(output)
            }
            .addOnFailureListener {
                onResult(null)
            }
    }

    /**
     * 100% Offline Face Detection for Auto Face-Blur Privacy or Pin-to-Target Tracking.
     */
    fun detectFaceBounds(
        sourceBitmap: Bitmap,
        onFacesDetected: (List<Rect>) -> Unit
    ) {
        val image = InputImage.fromBitmap(sourceBitmap, 0)
        faceDetector.process(image)
            .addOnSuccessListener { faces ->
                onFacesDetected(faces.map { it.boundingBox })
            }
            .addOnFailureListener {
                onFacesDetected(emptyList())
            }
    }
}
