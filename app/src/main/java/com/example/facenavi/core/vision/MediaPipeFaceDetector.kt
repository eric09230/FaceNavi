package com.example.facenavi.core.vision

import android.content.Context
import android.graphics.Bitmap
import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.HeadPose
import com.example.facenavi.domain.model.Landmark
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * MediaPipe Face Landmarker 配置
 *
 * @param minDetectionConfidence 臉部偵測信心閾值 (0.0~1.0)，越高過濾越嚴格
 * @param minPresenceConfidence 臉部存在信心閾值 (0.0~1.0)
 * @param minTrackingConfidence 追蹤信心閾值 (0.0~1.0)
 * @param useGpuDelegate 是否使用 GPU 加速
 */
data class FaceLandmarkerConfig(
    val minDetectionConfidence: Float = 0.7f,
    val minPresenceConfidence: Float = 0.7f,
    val minTrackingConfidence: Float = 0.7f,
    val useGpuDelegate: Boolean = false  // 預設關閉，因為部分裝置不支援
) {
    companion object {
        /** 預設配置 - 平衡精準度與效能 */
        val DEFAULT = FaceLandmarkerConfig()

        /** 高精準配置 - 更嚴格的閾值 */
        val HIGH_ACCURACY = FaceLandmarkerConfig(
            minDetectionConfidence = 0.8f,
            minPresenceConfidence = 0.8f,
            minTrackingConfidence = 0.8f
        )

        /** 低光配置 - 較寬鬆的閾值以適應較差環境 */
        val LOW_LIGHT = FaceLandmarkerConfig(
            minDetectionConfidence = 0.5f,
            minPresenceConfidence = 0.5f,
            minTrackingConfidence = 0.5f
        )
    }
}

@Singleton
class MediaPipeFaceDetector @Inject constructor(
    @ApplicationContext private val context: Context,
    private val adaptiveThresholdManager: AdaptiveThresholdManager
) : FaceDetector {

    private val _faceDataFlow = MutableSharedFlow<FaceData?>(replay = 1)
    override val faceDataFlow: Flow<FaceData?> = _faceDataFlow

    private var faceLandmarker: FaceLandmarker? = null

    // Track last processed timestamp to ensure monotonicity
    // MediaPipe LIVE_STREAM mode requires timestamps to always increase
    private var lastProcessedTimestamp: Long = 0L

    // 當前配置
    private var currentConfig = FaceLandmarkerConfig.DEFAULT

    // 自適應閾值開關
    private var adaptiveEnabled = true

    init {
        initializeFaceLandmarker()
    }

    /**
     * 更新 FaceLandmarker 配置
     * 會重新初始化 FaceLandmarker
     */
    fun updateConfig(config: FaceLandmarkerConfig) {
        if (config != currentConfig) {
            currentConfig = config
            // 更新自適應閾值管理器的基礎閾值
            adaptiveThresholdManager.updateBaseThresholds(
                detection = config.minDetectionConfidence,
                presence = config.minPresenceConfidence,
                tracking = config.minTrackingConfidence
            )
            android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: Config updated, reinitializing...")
            initializeFaceLandmarker()
        }
    }

    /**
     * 取得當前配置
     */
    fun getConfig(): FaceLandmarkerConfig = currentConfig

    /**
     * 設定自適應閾值開關
     */
    fun setAdaptiveEnabled(enabled: Boolean) {
        adaptiveEnabled = enabled
        adaptiveThresholdManager.setEnabled(enabled)
        android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: Adaptive threshold ${if (enabled) "enabled" else "disabled"}")
    }

    /**
     * 取得當前自適應閾值狀態
     */
    fun getAdaptiveThresholds(): AdaptiveThresholdManager.AdaptiveThresholds {
        return adaptiveThresholdManager.getCurrentThresholds()
    }

    /**
     * Initialize or reinitialize the FaceLandmarker.
     * This is called on init and during reset() to clear internal state.
     */
    private fun initializeFaceLandmarker() {
        try {
            // Close existing instance if any
            faceLandmarker?.close()
            faceLandmarker = null

            android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: Initializing with config=$currentConfig")

            val baseOptionsBuilder = BaseOptions.builder()
                .setModelAssetPath("face_landmarker.task")

            // 嘗試啟用 GPU 加速
            if (currentConfig.useGpuDelegate) {
                try {
                    baseOptionsBuilder.setDelegate(Delegate.GPU)
                    android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: GPU delegate enabled")
                } catch (e: Exception) {
                    android.util.Log.w("FaceNavi", "MediaPipeFaceDetector: GPU delegate not available, falling back to CPU", e)
                    // GPU 不可用時會自動回退到 CPU
                }
            }

            val baseOptions = baseOptionsBuilder.build()

            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setOutputFaceBlendshapes(true)
                .setOutputFacialTransformationMatrixes(true)
                .setNumFaces(1)  // 單臉模式啟用內建平滑
                .setMinFaceDetectionConfidence(currentConfig.minDetectionConfidence)
                .setMinFacePresenceConfidence(currentConfig.minPresenceConfidence)
                .setMinTrackingConfidence(currentConfig.minTrackingConfidence)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setResultListener { result, _ ->
                    android.util.Log.v("FaceNavi", "MediaPipe: Result received, faces=${result.faceLandmarks().size}")
                    val faceData = mapToFaceData(result)
                    _faceDataFlow.tryEmit(faceData)
                }
                .setErrorListener { error ->
                    android.util.Log.e("FaceNavi", "MediaPipe error: ${error.message}", error)
                    error.printStackTrace()
                }
                .build()

            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
            // Reset timestamp tracking when reinitializing
            lastProcessedTimestamp = 0L
            android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: Initialized successfully (detection=${currentConfig.minDetectionConfidence}, presence=${currentConfig.minPresenceConfidence}, tracking=${currentConfig.minTrackingConfidence})")
        } catch (e: Exception) {
            android.util.Log.e("FaceNavi", "MediaPipeFaceDetector: Init failed", e)
            e.printStackTrace()
        }
    }

    // 上一次的光線等級，用於偵測顯著變化
    private var lastLightingLevel: AdaptiveThresholdManager.LightingLevel? = null

    override fun processImage(bitmap: Bitmap, timestamp: Long) {
        try {
            // Ensure timestamp is monotonically increasing
            // MediaPipe LIVE_STREAM mode will crash if timestamp goes backwards
            val safeTimestamp = if (timestamp <= lastProcessedTimestamp) {
                // If timestamp is not increasing, use lastProcessedTimestamp + 1ms
                lastProcessedTimestamp + 1
            } else {
                timestamp
            }
            lastProcessedTimestamp = safeTimestamp

            // 處理自適應閾值
            if (adaptiveEnabled) {
                val adaptiveResult = adaptiveThresholdManager.processFrame(bitmap)
                if (adaptiveResult != null) {
                    // 檢查光線等級是否有顯著變化
                    if (lastLightingLevel != adaptiveResult.lightingLevel) {
                        android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: Lighting changed from $lastLightingLevel to ${adaptiveResult.lightingLevel} (brightness: ${adaptiveResult.brightness.toInt()})")
                        lastLightingLevel = adaptiveResult.lightingLevel

                        // 如果光線等級變化，更新配置並重新初始化
                        val newConfig = currentConfig.copy(
                            minDetectionConfidence = adaptiveResult.detectionConfidence,
                            minPresenceConfidence = adaptiveResult.presenceConfidence,
                            minTrackingConfidence = adaptiveResult.trackingConfidence
                        )

                        // 只在閾值有顯著變化時重新初始化
                        val thresholdDiff = kotlin.math.abs(newConfig.minDetectionConfidence - currentConfig.minDetectionConfidence)
                        if (thresholdDiff > 0.05f) {
                            android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: Reinitializing with adaptive thresholds (detection: ${newConfig.minDetectionConfidence})")
                            currentConfig = newConfig
                            initializeFaceLandmarker()
                        }
                    }
                }
            }

            val mpImage = BitmapImageBuilder(bitmap).build()
            faceLandmarker?.detectAsync(mpImage, safeTimestamp)
        } catch (e: Exception) {
            android.util.Log.e("FaceNavi", "MediaPipeFaceDetector: processImage failed", e)
            e.printStackTrace()
        }
    }

    /**
     * Reset the face detector state.
     * This reinitializes the FaceLandmarker and clears timestamp tracking.
     * Call this before restarting camera or recalibration.
     */
    override fun reset() {
        android.util.Log.d("FaceNavi", "MediaPipeFaceDetector: Resetting...")
        adaptiveThresholdManager.reset()
        lastLightingLevel = null
        initializeFaceLandmarker()
    }

    private fun mapToFaceData(result: FaceLandmarkerResult): FaceData? {
        if (result.faceLandmarks().isEmpty()) {
            return null
        }

        val face = result.faceLandmarks()[0]
        val landmarks = face.map { landmark ->
            Landmark(
                x = landmark.x(),
                y = landmark.y(),
                z = 0f  // MediaPipe Face Landmarker typically provides 2D landmarks
            )
        }

        val matrix = if (result.facialTransformationMatrixes().isPresent) {
            result.facialTransformationMatrixes().get().firstOrNull()
        } else {
            null
        }

        val headPose = if (matrix != null) {
            extractHeadPoseFromMatrix(matrix)
        } else {
            HeadPose(0f, 0f, 0f)
        }

        val blendshapes = if (result.faceBlendshapes().isPresent) {
            result.faceBlendshapes().get().firstOrNull()?.let { blendshapesList ->
                blendshapesList.associate { category ->
                    category.categoryName() to category.score()
                }
            } ?: emptyMap()
        } else {
            emptyMap()
        }

        return FaceData(
            landmarks = landmarks,
            headPose = headPose,
            blendshapes = blendshapes,
            timestamp = System.currentTimeMillis()
        )
    }

    private fun extractHeadPoseFromMatrix(matrix: FloatArray): HeadPose {
        val data = matrix

        if (data.size >= 9) {
            // MediaPipe facial transformation matrix is column-major 4x4, but we only use rotation part (3x3)
            // Matrix layout (column-major):
            // [0  3  6  9 ]
            // [1  4  7  10]
            // [2  5  8  11]
            // But for rotation extraction, we treat it as row-major standard rotation matrix:
            val m00 = data[0]
            val m01 = data[1]
            val m02 = data[2]
            val m10 = data[3]
            val m11 = data[4]
            val m12 = data[5]
            val m20 = data[6]
            val m21 = data[7]
            val m22 = data[8]

            // Extract Euler angles (Tait-Bryan angles with intrinsic rotations Z-Y-X)
            // Yaw (rotation around Y-axis) - left/right head turn
            val yaw = Math.atan2(m02.toDouble(), Math.sqrt(m00.toDouble() * m00 + m01.toDouble() * m01)).toFloat()

            // Pitch (rotation around X-axis) - up/down head tilt
            val pitch = Math.atan2(-m12.toDouble(), m22.toDouble()).toFloat()

            // Roll (rotation around Z-axis) - head tilt left/right
            val roll = Math.atan2(-m01.toDouble(), m00.toDouble()).toFloat()

            return HeadPose(pitch, yaw, roll)
        }

        return HeadPose(0f, 0f, 0f)
    }

    override fun close() {
        faceLandmarker?.close()
        faceLandmarker = null
    }
}
