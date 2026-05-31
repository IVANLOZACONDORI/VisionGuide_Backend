package com.example.visionguide.vision

import android.content.Context
import android.graphics.*
import android.media.Image
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.example.visionguide.SceneSummary
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.Detection
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectorResult
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.util.concurrent.atomic.AtomicBoolean

class MediaPipeAnalyzer(
    context: Context,
    private val onSceneReady: (SceneSummary) -> Unit,
    private val onStatus: (String) -> Unit,
    private val onBitmapReady: (Bitmap) -> Unit
) : ImageAnalysis.Analyzer {

    private val isProcessing = AtomicBoolean(false)
    private val shouldAnalyze = AtomicBoolean(false)

    private val textRecognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private val objectDetector: ObjectDetector

    init {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath("efficientdet_lite0.tflite")
            .build()

        val options = ObjectDetector.ObjectDetectorOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setScoreThreshold(0.35f)
            .setMaxResults(15)
            .build()

        objectDetector = ObjectDetector.createFromOptions(context, options)
    }

    fun requestOneScan() {
        shouldAnalyze.set(true)
    }

    override fun analyze(imageProxy: ImageProxy) {
        if (!shouldAnalyze.get()) {
            imageProxy.close()
            return
        }

        if (isProcessing.get()) {
            imageProxy.close()
            return
        }

        val mediaImage: Image = imageProxy.image ?: run {
            imageProxy.close()
            return
        }

        isProcessing.set(true)
        shouldAnalyze.set(false)

        try {
            val bitmap = imageProxy.toBitmap() ?: run {
                isProcessing.set(false)
                imageProxy.close()
                return
            }

            onBitmapReady(bitmap)

            val mpImage = BitmapImageBuilder(bitmap).build()
            val result: ObjectDetectorResult = objectDetector.detect(mpImage)

            val labels = mutableListOf<String>()
            val imageWidth = bitmap.width.toFloat()
            val imageHeight = bitmap.height.toFloat()
            val imageArea = imageWidth * imageHeight
            var trafficLightState = ""

            for (detection: Detection in result.detections()) {
                val category = detection.categories().firstOrNull() ?: continue
                val rawLabel = category.categoryName()
                val score = category.score()

                if (rawLabel.isNullOrBlank() || score < 0.35f) continue

                val translated = LabelTranslator.toSpanish(rawLabel)

                val box = detection.boundingBox()
                val centerX = box.left + (box.width() / 2f)
                val areaRatio = (box.width() * box.height()) / imageArea

                val position = when {
                    centerX < imageWidth * 0.33f -> "izquierda"
                    centerX > imageWidth * 0.66f -> "derecha"
                    else -> "delante"
                }

                val distanceHint = when {
                    areaRatio >= 0.22f -> "muy cerca"
                    areaRatio >= 0.12f -> "cerca"
                    else -> "visible"
                }

                labels.add("$translated:$position:$distanceHint")

                if (position == "delante" && areaRatio >= 0.12f && isObstacleCandidate(translated)) {
                    labels.add("obstaculo_cercano:delante:$distanceHint")
                }

                if (translated == "semáforo" && trafficLightState.isBlank()) {
                    val rect = Rect(
                        box.left.toInt().coerceAtLeast(0),
                        box.top.toInt().coerceAtLeast(0),
                        box.right.toInt().coerceAtMost(bitmap.width),
                        box.bottom.toInt().coerceAtMost(bitmap.height)
                    )
                    trafficLightState = TrafficLightUtils.detectTrafficLightState(bitmap, rect)
                }
            }

            val inputImage = InputImage.fromMediaImage(
                mediaImage,
                imageProxy.imageInfo.rotationDegrees
            )

            textRecognizer.process(inputImage)
                .addOnSuccessListener { visionText ->
                    val text = visionText.text
                        .replace("\n", " ")
                        .replace(Regex("\\s+"), " ")
                        .trim()
                        .take(120)

                    val color = if (labels.isEmpty()) {
                        ColorUtils.getDominantColorName(bitmap)
                    } else {
                        ""
                    }

                    onSceneReady(
                        SceneSummary(
                            objects = labels.distinct(),
                            recognizedText = text,
                            dominantColor = color,
                            trafficLightState = trafficLightState
                        )
                    )
                }
                .addOnFailureListener {
                    onStatus("Error OCR: ${it.message}")
                }
                .addOnCompleteListener {
                    isProcessing.set(false)
                    imageProxy.close()
                }

        } catch (e: Exception) {
            onStatus("Error detector: ${e.message}")
            isProcessing.set(false)
            imageProxy.close()
        }
    }

    private fun isObstacleCandidate(label: String): Boolean {
        return label in setOf(
            "persona", "silla", "mesa", "puerta", "coche", "camión", "autobús",
            "bicicleta", "moto", "perro", "gato", "poste", "árbol", "semáforo", "banco",
            "mochila", "bolso", "sofá", "cama", "maceta", "maleta", "botella",
            "señal de alto", "cartel", "tren", "inodoro", "lavamanos", "refrigerador",
            "televisor", "portátil", "microondas", "horno"
        )
    }
}

private fun ImageProxy.toBitmap(): Bitmap? {
    return try {
        val yBuffer: ByteBuffer = planes[0].buffer
        val uBuffer: ByteBuffer = planes[1].buffer
        val vBuffer: ByteBuffer = planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)

        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(
            nv21,
            ImageFormat.NV21,
            width,
            height,
            null
        )

        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, width, height), 82, out)

        val imageBytes = out.toByteArray()
        var bitmap = BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)

        val matrix = Matrix()
        matrix.postRotate(imageInfo.rotationDegrees.toFloat())

        bitmap = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )

        bitmap
    } catch (_: Exception) {
        null
    }
}
