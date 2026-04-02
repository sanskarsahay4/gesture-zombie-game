package com.example.myapplication

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.*
import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.handlandmarker.HandLandmarker
import java.io.ByteArrayOutputStream
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class MainActivity : AppCompatActivity() {

    private lateinit var previewView: PreviewView
    private lateinit var overlayView: OverlayView
    private lateinit var gestureText: TextView
    private lateinit var gameView: GameView
    private lateinit var cameraExecutor: ExecutorService
    private var handLandmarker: HandLandmarker? = null

    private val gestureBuffer = ArrayDeque<String>()
    private val BUFFER_SIZE = 15
    private var lockedGesture = "NONE"
    private var lockTime = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        previewView = findViewById(R.id.previewView)
        overlayView = findViewById(R.id.overlayView)
        gestureText = findViewById(R.id.gestureText)
        gameView = findViewById(R.id.gameView)

        cameraExecutor = Executors.newSingleThreadExecutor()

        setupHandLandmarker()
        requestCameraPermission()
    }

    private fun setupHandLandmarker() {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath("hand_landmarker.task")
                .build()

            val options = HandLandmarker.HandLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.IMAGE)
                .setNumHands(1)
                .build()

            handLandmarker = HandLandmarker.createFromOptions(this, options)
        } catch (e: Exception) {
            Log.e("HAND", "Hand Landmarker init failed: ${e.message}")
        }
    }

    private fun requestCameraPermission() {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.CAMERA
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this,
                arrayOf(Manifest.permission.CAMERA),
                100
            )
        } else {
            startCamera()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() &&
            grantResults[0] == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        }
    }

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(this)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()

                val preview = Preview.Builder().build()
                preview.setSurfaceProvider(previewView.surfaceProvider)

                val imageAnalyzer = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()

                imageAnalyzer.setAnalyzer(cameraExecutor) { imageProxy ->
                    try {
                        processImage(imageProxy)
                    } catch (e: Exception) {
                        Log.e("HAND", "Analysis error", e)
                    } finally {
                        imageProxy.close()
                    }
                }

                // Try to find any available camera if DEFAULT_FRONT_CAMERA fails
                val cameraSelector = if (cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else if (cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.Builder().build() // Last resort
                }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    this,
                    cameraSelector,
                    preview,
                    imageAnalyzer
                )
            } catch (e: Exception) {
                Log.e("CAMERA", "Binding failed", e)
            }
        }, ContextCompat.getMainExecutor(this))
    }

    private fun processImage(imageProxy: ImageProxy) {
        val bitmap = imageProxy.toBitmap()
        val rotationDegrees = imageProxy.imageInfo.rotationDegrees

        val matrix = Matrix()
        matrix.postRotate(rotationDegrees.toFloat())
        
        // Mirroring is handled by CameraX PreviewView. 
        // We avoid mirroring here to prevent a "double mirror" effect on landmarks.

        val rotatedBitmap = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )

        val mpImage = BitmapImageBuilder(rotatedBitmap).build()
        
        handLandmarker?.let { detector ->
            try {
                val result = detector.detect(mpImage)
                if (result.landmarks().isNotEmpty()) {
                    val landmarks = result.landmarks()[0]
                    if (landmarks.size < 21) return

                    val gesture = detectGesture(landmarks)
                    val stableGesture = getStableGesture(gesture)

                    runOnUiThread {
                        overlayView.landmarks = landmarks
                        gameView.currentGesture = stableGesture
                        gestureText.text = "Gesture: $stableGesture"
                    }
                } else {
                    runOnUiThread {
                        overlayView.landmarks = emptyList()
                        gameView.currentGesture = "NONE"
                        gestureText.text = "Gesture: NONE"
                    }
                }
            } catch (e: Exception) {
                Log.e("HAND", "Detection failed", e)
            }
        }
    }

    private fun ImageProxy.toBitmap(): Bitmap {
        val yBuffer = planes[0].buffer
        val uBuffer = planes[1].buffer
        val vBuffer = planes[2].buffer

        val ySize = yBuffer.remaining()
        val uSize = uBuffer.remaining()
        val vSize = vBuffer.remaining()

        val nv21 = ByteArray(ySize + uSize + vSize)

        yBuffer.get(nv21, 0, ySize)
        vBuffer.get(nv21, ySize, vSize)
        uBuffer.get(nv21, ySize + vSize, uSize)

        val yuvImage = YuvImage(nv21, ImageFormat.NV21, width, height, null)

        val out = ByteArrayOutputStream()
        yuvImage.compressToJpeg(Rect(0, 0, width, height), 100, out)
        val imageBytes = out.toByteArray()

        return BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size)
    }

    private fun isFingerUp(tip: Int, pip: Int, lm: List<NormalizedLandmark>): Boolean {
        return lm[tip].y() < lm[pip].y()
    }

    private fun getFingerStates(lm: List<NormalizedLandmark>): List<Boolean> {
        return listOf(
            isFingerUp(8, 6, lm),   // Index
            isFingerUp(12, 10, lm), // Middle
            isFingerUp(16, 14, lm), // Ring
            isFingerUp(20, 18, lm)  // Pinky
        )
    }

    private fun detectGesture(lm: List<NormalizedLandmark>): String {
        val fingers = getFingerStates(lm)
        val openCount = fingers.count { it }
        val closedCount = fingers.count { !it }

        return when {
            closedCount >= 3 -> "FIST"
            openCount >= 3 -> "PALM"
            fingers[0] && fingers[1] && !fingers[2] && !fingers[3] -> "TWO"
            else -> "NONE"
        }
    }

    private fun getStableGesture(newGesture: String): String {
        val currentTime = System.currentTimeMillis()

        // If locked, return same gesture
        if (currentTime - lockTime < 500) {
            return lockedGesture
        }

        if (gestureBuffer.size >= BUFFER_SIZE) {
            gestureBuffer.removeFirst()
        }

        gestureBuffer.addLast(newGesture)

        val counts = gestureBuffer.groupingBy { it }.eachCount()
        val best = counts.maxByOrNull { it.value }

        if (best != null && best.value >= 10 && best.key != "NONE") {
            lockedGesture = best.key
            lockTime = currentTime
            return best.key
        }

        return "NONE"
    }

    override fun onDestroy() {
        super.onDestroy()
        cameraExecutor.shutdown()
    }
}
