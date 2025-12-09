package com.example.facenavi.data.source.camera

import android.content.Context
import android.graphics.Bitmap
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Range
import android.util.Size
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.Executors
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CameraSourceImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : CameraSource {

    private val _frameFlow = MutableSharedFlow<Pair<Bitmap, Long>>(
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val frameFlow: Flow<Pair<Bitmap, Long>> = _frameFlow

    private val _supportedFpsRange = MutableStateFlow<Range<Int>?>(null)
    override val supportedFpsRange: StateFlow<Range<Int>?> = _supportedFpsRange

    private val _currentTargetFps = MutableStateFlow(30)
    override val currentTargetFps: StateFlow<Int> = _currentTargetFps

    private var cameraProvider: ProcessCameraProvider? = null
    private var analysisExecutor = Executors.newSingleThreadExecutor()
    private var currentLifecycleOwner: LifecycleOwner? = null

    // 幀率控制
    private var lastFrameTime = 0L
    private var frameIntervalMs = 33L  // 預設 30 FPS = 1000/30 ≈ 33ms

    override fun start(lifecycleOwner: LifecycleOwner, targetFps: Int) {
        android.util.Log.d("FaceNavi", "CameraSource: start() called with targetFps=$targetFps")
        currentLifecycleOwner = lifecycleOwner
        _currentTargetFps.value = targetFps
        frameIntervalMs = 1000L / targetFps

        // Recreate executor if it was shut down
        if (analysisExecutor.isShutdown) {
            android.util.Log.d("FaceNavi", "CameraSource: Recreating executor (was shut down)")
            analysisExecutor = Executors.newSingleThreadExecutor()
        }

        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                cameraProvider = cameraProviderFuture.get()
                android.util.Log.d("FaceNavi", "CameraSource: Got camera provider")

                // 查詢相機支援的 FPS 範圍
                querySupportedFpsRange()

                bindCamera(lifecycleOwner, targetFps)
            } catch (e: Exception) {
                android.util.Log.e("FaceNavi", "CameraSource: Error starting camera", e)
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(context))
    }

    @OptIn(ExperimentalCamera2Interop::class)
    private fun bindCamera(lifecycleOwner: LifecycleOwner, targetFps: Int) {
        val cameraSelector = CameraSelector.Builder()
            .requireLensFacing(CameraSelector.LENS_FACING_FRONT)
            .build()

        val imageAnalysis = ImageAnalysis.Builder()
            .setTargetResolution(Size(640, 480))
            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
            .build()
            .also { analysis ->
                analysis.setAnalyzer(analysisExecutor) { imageProxy ->
                    processImageProxyWithFpsLimit(imageProxy)
                }
            }

        cameraProvider?.unbindAll()
        val camera = cameraProvider?.bindToLifecycle(
            lifecycleOwner,
            cameraSelector,
            imageAnalysis
        )

        // 嘗試從 Camera2 取得更精確的 FPS 範圍
        camera?.cameraInfo?.let { cameraInfo ->
            try {
                val camera2Info = Camera2CameraInfo.from(cameraInfo)
                val fpsRanges = camera2Info.getCameraCharacteristic(
                    CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES
                )
                fpsRanges?.let { ranges ->
                    // 找到最大的 FPS 上限
                    val maxFps = ranges.maxOfOrNull { it.upper } ?: 30
                    val minFps = ranges.minOfOrNull { it.lower } ?: 15
                    _supportedFpsRange.value = Range(minFps, maxFps)
                    android.util.Log.d("FaceNavi", "CameraSource: Supported FPS range: $minFps-$maxFps")
                }
            } catch (e: Exception) {
                android.util.Log.w("FaceNavi", "CameraSource: Could not get FPS range from Camera2", e)
            }
        }

        android.util.Log.d("FaceNavi", "CameraSource: Camera bound with targetFps=$targetFps (interval=${frameIntervalMs}ms)")
    }

    private fun querySupportedFpsRange() {
        try {
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            // 找前置鏡頭
            for (cameraId in cameraManager.cameraIdList) {
                val characteristics = cameraManager.getCameraCharacteristics(cameraId)
                val facing = characteristics.get(CameraCharacteristics.LENS_FACING)
                if (facing == CameraCharacteristics.LENS_FACING_FRONT) {
                    val fpsRanges = characteristics.get(
                        CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES
                    )
                    fpsRanges?.let { ranges ->
                        val maxFps = ranges.maxOfOrNull { it.upper } ?: 30
                        val minFps = ranges.minOfOrNull { it.lower } ?: 15
                        _supportedFpsRange.value = Range(minFps, maxFps)
                        android.util.Log.d("FaceNavi", "CameraSource: Front camera FPS range: $minFps-$maxFps")
                    }
                    break
                }
            }
        } catch (e: Exception) {
            android.util.Log.w("FaceNavi", "CameraSource: Could not query FPS range", e)
            // 使用預設值
            _supportedFpsRange.value = Range(15, 30)
        }
    }

    /**
     * 帶有幀率限制的影像處理
     * 透過軟體層限制 FPS，避免過度處理
     */
    private fun processImageProxyWithFpsLimit(imageProxy: ImageProxy) {
        try {
            val currentTime = System.currentTimeMillis()

            // 檢查是否達到幀間隔
            if (currentTime - lastFrameTime >= frameIntervalMs) {
                lastFrameTime = currentTime

                val bitmap = imageProxy.toBitmap()
                // Convert nanoseconds to milliseconds for MediaPipe
                val timestamp = imageProxy.imageInfo.timestamp / 1_000_000
                _frameFlow.tryEmit(bitmap to timestamp)
            }
            // 否則丟棄這一幀
        } finally {
            imageProxy.close()
        }
    }

    private fun processImageProxy(imageProxy: ImageProxy) {
        try {
            val bitmap = imageProxy.toBitmap()
            // Convert nanoseconds to milliseconds for MediaPipe
            val timestamp = imageProxy.imageInfo.timestamp / 1_000_000
            _frameFlow.tryEmit(bitmap to timestamp)
        } finally {
            imageProxy.close()
        }
    }

    override fun updateTargetFps(lifecycleOwner: LifecycleOwner, targetFps: Int) {
        val validatedFps = _supportedFpsRange.value?.let { range ->
            targetFps.coerceIn(range.lower, range.upper)
        } ?: targetFps.coerceIn(5, 60)

        android.util.Log.d("FaceNavi", "CameraSource: updateTargetFps from ${_currentTargetFps.value} to $validatedFps")

        _currentTargetFps.value = validatedFps
        frameIntervalMs = 1000L / validatedFps

        // 不需要重新綁定相機，只更新幀間隔即可
        android.util.Log.d("FaceNavi", "CameraSource: Frame interval updated to ${frameIntervalMs}ms")
    }

    override fun stop() {
        android.util.Log.d("FaceNavi", "CameraSource: stop() called")
        cameraProvider?.unbindAll()
        currentLifecycleOwner = null
        // Don't shutdown executor here - it will be reused or recreated in start()
    }
}
