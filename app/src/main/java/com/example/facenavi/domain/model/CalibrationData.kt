package com.example.facenavi.domain.model

/**
 * Stores the user's head pose range for calibration.
 *
 * COMFORT RANGE CALIBRATION (方案C):
 * Instead of requiring users to move their head to extreme positions to reach screen corners,
 * we let users calibrate within their "comfort zone" and then MAP that smaller range
 * to the FULL screen. This means:
 * - Users only need small, comfortable head movements
 * - The system expands this range to cover the entire screen
 * - Screen corners become reachable without straining
 *
 * The rangeMultiplier controls how much we expand beyond the calibrated range:
 * - 1.0 = exact mapping (calibrated range = screen range)
 * - 1.2 = 20% expansion (smaller head movement needed)
 * - 1.5 = 50% expansion (even smaller movement)
 */
data class CalibrationData(
    // Yaw range (horizontal head rotation) - user's COMFORTABLE range
    val yawMin: Float = -0.5f,   // Looking right (maps to screen left)
    val yawMax: Float = 0.5f,    // Looking left (maps to screen right)

    // Pitch range (vertical head tilt) - user's COMFORTABLE range
    val pitchMin: Float = -0.3f, // Looking down (maps to screen bottom)
    val pitchMax: Float = 0.3f,  // Looking up (maps to screen top)

    // Center offset (neutral head position)
    val yawCenter: Float = 0f,
    val pitchCenter: Float = 0f,

    // Range multiplier: how much to expand the calibrated range
    // Higher value = less head movement needed to reach screen edges
    // 注意：較高的值會放大噪音，導致游標飄動
    // 建議：1.0（精確）到 1.2（舒適），不建議超過 1.3
    val rangeMultiplier: Float = 1.15f,  // 調整為較保守的值（原 1.3）

    // 方向獨立靈敏度調整（乘數）
    // 數值 > 1.0 = 更容易到達該方向
    val sensitivityUp: Float = 1.4f,      // 往上：預設較高，因為抬頭範圍小
    val sensitivityDown: Float = 1.0f,    // 往下：正常
    val sensitivityLeft: Float = 1.0f,    // 往左：正常
    val sensitivityRight: Float = 1.0f,   // 往右：正常

    // 游標位置偏移補正（百分比，-0.5 到 +0.5）
    // 正值 = 游標整體往該方向偏移
    val offsetX: Float = 0f,  // 水平偏移：正值往右
    val offsetY: Float = 0f,  // 垂直偏移：正值往下

    // Whether calibration has been completed
    val isCalibrated: Boolean = false
) {
    /**
     * Maps head yaw to normalized screen X coordinate (0.0 to 1.0)
     *
     * 非對稱映射 + 方向獨立靈敏度：
     * - 往左和往右可以有不同的靈敏度
     * - 加上偏移補正
     */
    fun mapYawToScreenX(yaw: Float): Float {
        val adjustedYaw = yaw - yawCenter

        // 計算校準時記錄的左/右範圍（相對於中心點）
        val rangeLeft = yawCenter - yawMin   // 往左範圍（正值）
        val rangeRight = yawMax - yawCenter  // 往右範圍（正值）

        if (rangeLeft <= 0f && rangeRight <= 0f) return 0.5f + offsetX

        val normalized: Float

        if (adjustedYaw <= 0) {
            // 頭轉右（負 yaw）→ 螢幕左半部 (0.0 ~ 0.5)
            val effectiveRangeLeft = if (rangeLeft > 0f) rangeLeft / (rangeMultiplier * sensitivityLeft) else 0.5f
            val t = (-adjustedYaw / effectiveRangeLeft).coerceIn(0f, 1f)
            normalized = 0.5f - (t * 0.5f)  // 0.5 -> 0.0
        } else {
            // 頭轉左（正 yaw）→ 螢幕右半部 (0.5 ~ 1.0)
            val effectiveRangeRight = if (rangeRight > 0f) rangeRight / (rangeMultiplier * sensitivityRight) else 0.5f
            val t = (adjustedYaw / effectiveRangeRight).coerceIn(0f, 1f)
            normalized = 0.5f + (t * 0.5f)  // 0.5 -> 1.0
        }

        // 加上偏移補正
        return (normalized + offsetX).coerceIn(0f, 1f)
    }

    /**
     * Maps head pitch to normalized screen Y coordinate (0.0 to 1.0)
     *
     * 非對稱映射 + 方向獨立靈敏度：
     * - 往上和往下可以有不同的靈敏度（預設往上較高，因為抬頭範圍小）
     * - 加上偏移補正
     */
    fun mapPitchToScreenY(pitch: Float): Float {
        val adjustedPitch = pitch - pitchCenter

        // 計算校準時記錄的上/下範圍（相對於中心點）
        val rangeUp = pitchMax - pitchCenter    // 抬頭範圍（正值）
        val rangeDown = pitchCenter - pitchMin  // 低頭範圍（正值）

        if (rangeUp <= 0f && rangeDown <= 0f) return 0.5f + offsetY

        val normalized: Float

        if (adjustedPitch >= 0) {
            // 抬頭（正 pitch）→ 螢幕上半部 (0.0 ~ 0.5)
            // 應用 rangeMultiplier * sensitivityUp 讓小範圍的抬頭能覆蓋整個上半螢幕
            val effectiveRangeUp = if (rangeUp > 0f) rangeUp / (rangeMultiplier * sensitivityUp) else 0.3f
            val t = (adjustedPitch / effectiveRangeUp).coerceIn(0f, 1f)
            normalized = 0.5f - (t * 0.5f)  // 0.5 -> 0.0
        } else {
            // 低頭（負 pitch）→ 螢幕下半部 (0.5 ~ 1.0)
            val effectiveRangeDown = if (rangeDown > 0f) rangeDown / (rangeMultiplier * sensitivityDown) else 0.3f
            val t = (-adjustedPitch / effectiveRangeDown).coerceIn(0f, 1f)
            normalized = 0.5f + (t * 0.5f)  // 0.5 -> 1.0
        }

        // 加上偏移補正
        return (normalized + offsetY).coerceIn(0f, 1f)
    }

    companion object {
        val DEFAULT = CalibrationData()

        // Preset multipliers for different comfort levels
        // 注意：較高的值會放大噪音，可能導致游標飄動
        const val MULTIPLIER_PRECISE = 1.0f    // 完全精確，需要較大頭部移動
        const val MULTIPLIER_BALANCED = 1.15f  // 平衡模式（新預設值）
        const val MULTIPLIER_COMFORT = 1.25f   // 舒適模式，較容易到達角落
        const val MULTIPLIER_SENSITIVE = 1.4f  // 高靈敏度，可能有較多飄動
    }
}

/**
 * Represents a calibration point (corner of screen)
 *
 * 游標控制原理：追蹤頭部的 3D 旋轉角度（Yaw/Pitch），不是追蹤鼻子或眼睛位置。
 * - 頭部左右轉 → 游標左右移動
 * - 頭部上下點 → 游標上下移動
 *
 * 重要：校準時游標會隱藏，使用者應該自然地轉動頭部看向校準點，
 * 不需要刻意大幅度轉頭，保持舒適即可。
 */
enum class CalibrationPoint(val displayName: String, val instruction: String) {
    CENTER("中心", "保持舒適坐姿，頭部自然正對螢幕中心"),
    TOP_LEFT("左上", "輕輕轉頭看向左上角（保持舒適，不要過度仰頭）"),
    TOP_RIGHT("右上", "輕輕轉頭看向右上角（保持舒適，不要過度仰頭）"),
    BOTTOM_LEFT("左下", "輕輕低頭看向左下角"),
    BOTTOM_RIGHT("右下", "輕輕低頭看向右下角")
}

/**
 * State during calibration process
 */
data class CalibrationState(
    val currentPoint: CalibrationPoint = CalibrationPoint.CENTER,
    val isRecording: Boolean = false,
    val progress: Float = 0f,  // 0.0 to 1.0 for current point
    val recordedPoints: Map<CalibrationPoint, HeadPose> = emptyMap(),
    val isComplete: Boolean = false,
    // Auto calibration fields
    val mode: CalibrationMode = CalibrationMode.MANUAL,
    val autoProgress: Float = 0f,  // 0.0 to 1.0 for auto calibration
    val quality: CalibrationQuality? = null,
    val isAutoCalibrating: Boolean = false,
    val showQualityResult: Boolean = false
)
