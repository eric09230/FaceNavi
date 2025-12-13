package com.example.facenavi.domain.model

data class UserSettings(
    val sensitivityX: Float = 200f,  // Default sensitivity: 200 (range 50-500)
    val sensitivityY: Float = 200f,  // Default sensitivity: 200 (range 50-500)
    val dwellEnabled: Boolean = true,
    val dwellTimeMs: Long = 1000L,
    val dwellRadiusPx: Float = 80f,  // 增大容許範圍，讓停留更容易觸發
    val smoothingFactor: Float = 0.5f,

    // ============ 自訂靈敏度開關 ============
    // 開啟時使用上方的 sensitivityX/Y/smoothingFactor
    // 關閉時使用預設值
    val customSensitivityEnabled: Boolean = false,

    // ============ 游標控制模式設定 ============
    val cursorControlMode: CursorControlMode = CursorControlMode.DEFAULT,

    // 模式 A (HeadPose) 專用設定
    val headPoseMaxAngle: Float = 15f,           // 有效角度範圍 (5~30)
    val headPoseAverageFrames: Int = 3,          // 多幀平均數 (1~10)
    val headPoseOutlierSigma: Float = 3f,        // 異常值閾值 (1~5)

    // 模式 B (Landmark) 專用設定
    val landmarkSensitivityX: Float = 2.5f,      // X 軸靈敏度 (0.5~5.0)
    val landmarkSensitivityY: Float = 2.5f,      // Y 軸靈敏度 (0.5~5.0)
    val landmarkAverageFrames: Int = 3,          // 多幀平均數 (1~10)

    // ============ 響應曲線設定 (三層 FPS 風格) - 位置控制模式使用 ============
    // 這取代了舊的 acceleration 設定，提供更精細的控制
    val responseCurveEnabled: Boolean = true,               // 是否啟用響應曲線
    val responseCurveDeadZone: Float = 0.05f,               // 死區 (0~0.15)
    val responseCurvePrecisionThreshold: Float = 0.35f,     // 精準區上限 (0.1~0.8)
    val responseCurvePrecisionSensitivity: Float = 0.4f,    // 精準區靈敏度 (0.1~1.0)
    val responseCurveFastMaxSensitivity: Float = 2.0f,      // 快速區最大靈敏度 (1.0~4.0)
    val responseCurveType: String = "SMOOTH",               // 曲線類型: LINEAR, SMOOTH, DYNAMIC, EXPONENTIAL
    val responseCurvePreset: String = "DEFAULT",            // 預設模式: DEFAULT, PRECISION, FAST, LINEAR_ONLY, CUSTOM

    // ============ 速度控制模式設定 ============
    // 與位置控制不同，頭部偏移控制游標移動「速度」而非「位置」
    // 優點：對 MediaPipe 精度要求較低，更穩定
    val velocityControlEnabled: Boolean = false,            // 是否啟用速度控制模式
    val velocityControlPreset: String = "DEFAULT",          // 預設模式: DEFAULT, PRECISION, FAST, CUSTOM

    // 速度控制 - 區間閾值（進入）
    val velocityDeadZone: Float = 0.05f,                    // 死區閾值 (0.02~0.15)
    val velocitySlowThreshold: Float = 0.20f,               // 慢速區上限 (0.10~0.80)
    val velocityFastThreshold: Float = 0.45f,               // 中速區上限 (0.10~0.80)

    // 速度控制 - 遲滯閾值（離開）- 防止邊界抖動
    val velocityDeadZoneExit: Float = 0.03f,                // 離開死區閾值
    val velocitySlowThresholdExit: Float = 0.15f,           // 離開中速區閾值
    val velocityFastThresholdExit: Float = 0.35f,           // 離開快速區閾值

    // 速度控制 - 各區間速度 (px/秒)
    val velocitySlowSpeed: Float = 80f,                     // 慢速區速度 (30~1000)
    val velocityMediumSpeed: Float = 200f,                  // 中速區速度 (30~1000)
    val velocityFastSpeed: Float = 500f,                    // 快速區速度 (30~1000)

    // 速度控制 - 方向鎖定
    val velocityDirectionLockEnabled: Boolean = true,       // 是否啟用方向鎖定
    val velocityDirectionLockRatio: Float = 2.0f,           // 鎖定比例閾值 (1.2~4.0)
    val velocityDirectionLockDurationMs: Long = 150L,       // 鎖定持續時間 (50~500)

    // 速度控制 - 加速度曲線
    val velocityAccelerationEnabled: Boolean = true,        // 是否啟用加速度曲線
    val velocityAccelerationRampUpMs: Long = 300L,          // 啟動期時間 (100~1000)
    val velocityAccelerationStartMultiplier: Float = 0.5f,  // 啟動期起始速度倍率 (0.3~1.0)
    val velocityAccelerationStartMs: Long = 1500L,          // 加速開始時間 (500~5000)
    val velocityAccelerationMaxMultiplier: Float = 1.5f,    // 最大速度倍率 (1.0~3.0)
    val velocityAccelerationMaxTimeMs: Long = 3000L,        // 達到最大速度的時間 (1000~10000)

    // 速度控制 - 邊緣自動回中心
    val velocityEdgeResetEnabled: Boolean = true,           // 是否啟用邊緣自動回中心
    val velocityEdgeThresholdPx: Float = 5f,                // 邊緣檢測閾值 (1~50 px)
    val velocityEdgeResetDelayMs: Long = 3000L,             // 停留多久後回中心 (500~10000 ms)

    // ============ 舊的加速曲線設定 (保留向後兼容) ============
    // 這些設定已被響應曲線取代，但保留以避免遷移問題
    @Deprecated("Use responseCurveEnabled instead")
    val accelerationEnabled: Boolean = true,  // Enable velocity-based acceleration
    @Deprecated("Use responseCurveFastMaxSensitivity instead")
    val accelerationStrength: Float = 0.5f,   // 0.0 = linear, 1.0 = strong acceleration
    @Deprecated("Use responseCurvePrecisionThreshold instead")
    val accelerationThreshold: Float = 0.15f, // Below this velocity, no acceleration (precision zone)

    // ============ 相機設定 ============
    // 注意：死區設定已統一到 responseCurveDeadZone，不再需要獨立的 deadZoneYaw/deadZonePitch
    val cameraFpsMode: CameraFpsMode = CameraFpsMode.PERFORMANCE,  // 預設 30 FPS
    val customFps: Int = 30,  // 自訂 FPS (僅在 CUSTOM 模式下使用)

    // ============ MediaPipe 臉部辨識設定 ============
    val mediaPipeDetectionConfidence: Float = 0.7f,     // 偵測信心閾值 (0.0~1.0)
    val mediaPipePresenceConfidence: Float = 0.7f,      // 存在信心閾值 (0.0~1.0)
    val mediaPipeTrackingConfidence: Float = 0.7f,      // 追蹤信心閾值 (0.0~1.0)
    val mediaPipeGpuEnabled: Boolean = false,           // GPU 加速
    val mediaPipeAdaptiveEnabled: Boolean = true,       // 自適應閾值
    val mediaPipePreset: MediaPipePreset = MediaPipePreset.DEFAULT,  // 預設模式

    // ============ Blendshape 平滑設定 ============
    val blendshapeSmoothingEnabled: Boolean = true,     // 啟用 Blendshape 平滑
    val blendshapeMinCutoff: Float = 1.0f,              // 最小截止頻率 (0.5~2.0)
    val blendshapeBeta: Float = 0.5f,                   // 速度係數 (0.0~1.0)

    // ============ 影片播放自動隱藏游標 ============
    val videoAutoHideCursorEnabled: Boolean = false     // 全螢幕播放影片時自動隱藏游標
) {
    /**
     * 轉換為 ResponseCurveConfig
     */
    fun toResponseCurveConfig(): ResponseCurveConfig {
        // 如果使用預設模式，直接返回對應的預設設定
        return when (responseCurvePreset) {
            "PRECISION" -> ResponseCurveConfig.PRECISION
            "FAST" -> ResponseCurveConfig.FAST
            "LINEAR_ONLY" -> ResponseCurveConfig.LINEAR_ONLY
            "DISABLED" -> ResponseCurveConfig.DISABLED
            "CUSTOM", "DEFAULT" -> {
                // 使用自訂值
                ResponseCurveConfig(
                    deadZone = responseCurveDeadZone,
                    precisionThreshold = responseCurvePrecisionThreshold,
                    precisionSensitivity = responseCurvePrecisionSensitivity,
                    fastMaxSensitivity = responseCurveFastMaxSensitivity,
                    curveType = try {
                        ResponseCurveConfig.CurveType.valueOf(responseCurveType)
                    } catch (e: Exception) {
                        ResponseCurveConfig.CurveType.SMOOTH
                    },
                    enabled = responseCurveEnabled
                )
            }
            else -> ResponseCurveConfig.DEFAULT
        }
    }

    /**
     * 轉換為 VelocityControlConfig
     */
    fun toVelocityControlConfig(): VelocityControlConfig {
        // 邊緣回中心設定在所有模式下都使用使用者自訂值
        val edgeResetConfig = { config: VelocityControlConfig ->
            config.copy(
                edgeResetEnabled = velocityEdgeResetEnabled,
                edgeThresholdPx = velocityEdgeThresholdPx,
                edgeResetDelayMs = velocityEdgeResetDelayMs
            )
        }

        // 如果使用預設模式，直接返回對應的預設設定
        return when (velocityControlPreset) {
            "PRECISION" -> edgeResetConfig(VelocityControlConfig.PRECISION.copy(enabled = velocityControlEnabled))
            "FAST" -> edgeResetConfig(VelocityControlConfig.FAST.copy(enabled = velocityControlEnabled))
            "CUSTOM", "DEFAULT" -> {
                // 使用自訂值
                VelocityControlConfig(
                    enabled = velocityControlEnabled,
                    deadZone = velocityDeadZone,
                    slowThreshold = velocitySlowThreshold,
                    fastThreshold = velocityFastThreshold,
                    deadZoneExit = velocityDeadZoneExit,
                    slowThresholdExit = velocitySlowThresholdExit,
                    fastThresholdExit = velocityFastThresholdExit,
                    slowSpeed = velocitySlowSpeed,
                    mediumSpeed = velocityMediumSpeed,
                    fastSpeed = velocityFastSpeed,
                    directionLockEnabled = velocityDirectionLockEnabled,
                    directionLockRatio = velocityDirectionLockRatio,
                    directionLockDurationMs = velocityDirectionLockDurationMs,
                    accelerationEnabled = velocityAccelerationEnabled,
                    accelerationRampUpMs = velocityAccelerationRampUpMs,
                    accelerationStartMultiplier = velocityAccelerationStartMultiplier,
                    accelerationStartMs = velocityAccelerationStartMs,
                    accelerationMaxMultiplier = velocityAccelerationMaxMultiplier,
                    accelerationMaxTimeMs = velocityAccelerationMaxTimeMs,
                    edgeResetEnabled = velocityEdgeResetEnabled,
                    edgeThresholdPx = velocityEdgeThresholdPx,
                    edgeResetDelayMs = velocityEdgeResetDelayMs
                )
            }
            else -> edgeResetConfig(VelocityControlConfig.DEFAULT.copy(enabled = velocityControlEnabled))
        }
    }

    companion object {
        /**
         * 從 ResponseCurveConfig 建立 UserSettings 的響應曲線欄位
         */
        fun fromResponseCurveConfig(
            base: UserSettings,
            config: ResponseCurveConfig,
            preset: String = "CUSTOM"
        ): UserSettings {
            return base.copy(
                responseCurveEnabled = config.enabled,
                responseCurveDeadZone = config.deadZone,
                responseCurvePrecisionThreshold = config.precisionThreshold,
                responseCurvePrecisionSensitivity = config.precisionSensitivity,
                responseCurveFastMaxSensitivity = config.fastMaxSensitivity,
                responseCurveType = config.curveType.name,
                responseCurvePreset = preset
            )
        }
    }
}

/**
 * 相機幀率模式
 */
enum class CameraFpsMode(
    val displayName: String,
    val description: String,
    val targetFps: Int  // 預設值，CUSTOM 模式會使用 customFps
) {
    PERFORMANCE("效能優先", "30 FPS - 最流暢", 30),
    BALANCED("平衡模式", "20 FPS - 省電與效能兼顧", 20),
    POWER_SAVING("省電模式", "15 FPS - 最省電", 15),
    CUSTOM("自訂", "自行設定 FPS", 0);  // targetFps 為 0 表示使用 customFps

    companion object {
        const val MIN_FPS = 5
        const val MAX_FPS = 60  // 會在執行時根據相機能力調整

        /**
         * 驗證並修正 FPS 值
         * @param fps 使用者輸入的 FPS
         * @param cameraMaxFps 相機支援的最大 FPS（執行時取得）
         * @return 修正後的合法 FPS 值
         */
        fun validateFps(fps: Int, cameraMaxFps: Int = MAX_FPS): Int {
            return fps.coerceIn(MIN_FPS, minOf(MAX_FPS, cameraMaxFps))
        }
    }
}

/**
 * MediaPipe 預設模式
 */
enum class MediaPipePreset(
    val displayName: String,
    val description: String,
    val detectionConfidence: Float,
    val presenceConfidence: Float,
    val trackingConfidence: Float
) {
    DEFAULT(
        displayName = "預設",
        description = "平衡精準度與效能",
        detectionConfidence = 0.7f,
        presenceConfidence = 0.7f,
        trackingConfidence = 0.7f
    ),
    HIGH_ACCURACY(
        displayName = "高精準",
        description = "更嚴格的偵測，減少誤判",
        detectionConfidence = 0.8f,
        presenceConfidence = 0.8f,
        trackingConfidence = 0.8f
    ),
    LOW_LIGHT(
        displayName = "低光環境",
        description = "適應較差光線條件",
        detectionConfidence = 0.5f,
        presenceConfidence = 0.5f,
        trackingConfidence = 0.5f
    ),
    CUSTOM(
        displayName = "自訂",
        description = "手動調整參數",
        detectionConfidence = 0.7f,
        presenceConfidence = 0.7f,
        trackingConfidence = 0.7f
    )
}
