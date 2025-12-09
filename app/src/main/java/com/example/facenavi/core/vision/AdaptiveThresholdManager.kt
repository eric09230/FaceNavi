package com.example.facenavi.core.vision

import android.graphics.Bitmap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt

/**
 * 自適應閾值管理器
 *
 * 根據圖像亮度自動調整 MediaPipe 的信心閾值：
 * - 低光環境：降低閾值以提高偵測率
 * - 正常環境：使用預設閾值
 * - 高亮環境：提高閾值以減少誤判
 *
 * 二次開發指南：
 * - 調整 BRIGHTNESS_LOW/HIGH 可以改變判定閾值
 * - 調整 LOW_LIGHT_THRESHOLD_FACTOR 可以改變低光補償強度
 * - 調整 UPDATE_INTERVAL_FRAMES 可以改變更新頻率
 */
@Singleton
class AdaptiveThresholdManager @Inject constructor() {

    companion object {
        // 亮度判定閾值 (0-255)
        private const val BRIGHTNESS_LOW = 60       // 低於此值視為低光環境
        private const val BRIGHTNESS_NORMAL = 100   // 高於此值視為正常環境
        private const val BRIGHTNESS_HIGH = 180     // 高於此值視為高亮環境

        // 閾值調整係數
        private const val LOW_LIGHT_THRESHOLD_FACTOR = 0.75f    // 低光時閾值降為 75%
        private const val NORMAL_THRESHOLD_FACTOR = 1.0f        // 正常環境不調整
        private const val HIGH_LIGHT_THRESHOLD_FACTOR = 1.1f    // 高亮時閾值升為 110%

        // 最小和最大閾值限制
        private const val MIN_THRESHOLD = 0.3f
        private const val MAX_THRESHOLD = 0.95f

        // 更新間隔（每 N 幀更新一次，減少運算量）
        private const val UPDATE_INTERVAL_FRAMES = 30

        // 平滑係數（防止閾值快速跳動）
        private const val SMOOTHING_FACTOR = 0.3f
    }

    private var enabled: Boolean = true
    private var frameCount: Int = 0
    private var currentBrightness: Float = BRIGHTNESS_NORMAL.toFloat()
    private var currentFactor: Float = NORMAL_THRESHOLD_FACTOR

    // 基礎閾值（來自使用者設定）
    private var baseDetectionThreshold: Float = 0.7f
    private var basePresenceThreshold: Float = 0.7f
    private var baseTrackingThreshold: Float = 0.7f

    /**
     * 環境亮度等級
     */
    enum class LightingLevel {
        LOW,        // 低光環境
        NORMAL,     // 正常環境
        HIGH        // 高亮環境
    }

    /**
     * 自適應閾值結果
     */
    data class AdaptiveThresholds(
        val detectionConfidence: Float,
        val presenceConfidence: Float,
        val trackingConfidence: Float,
        val lightingLevel: LightingLevel,
        val brightness: Float
    )

    /**
     * 啟用/停用自適應閾值
     */
    fun setEnabled(enabled: Boolean) {
        this.enabled = enabled
        if (!enabled) {
            // 停用時重置為基礎閾值
            currentFactor = NORMAL_THRESHOLD_FACTOR
        }
    }

    /**
     * 更新基礎閾值（來自使用者設定）
     */
    fun updateBaseThresholds(
        detection: Float,
        presence: Float,
        tracking: Float
    ) {
        baseDetectionThreshold = detection
        basePresenceThreshold = presence
        baseTrackingThreshold = tracking
    }

    /**
     * 處理圖像並計算自適應閾值
     *
     * @param bitmap 相機圖像
     * @return 調整後的閾值，如果未到更新間隔則返回 null
     */
    fun processFrame(bitmap: Bitmap): AdaptiveThresholds? {
        if (!enabled) {
            return AdaptiveThresholds(
                detectionConfidence = baseDetectionThreshold,
                presenceConfidence = basePresenceThreshold,
                trackingConfidence = baseTrackingThreshold,
                lightingLevel = LightingLevel.NORMAL,
                brightness = currentBrightness
            )
        }

        frameCount++

        // 每 N 幀更新一次
        if (frameCount < UPDATE_INTERVAL_FRAMES) {
            return null
        }

        frameCount = 0

        // 計算圖像亮度
        val newBrightness = calculateBrightness(bitmap)

        // 平滑亮度值
        currentBrightness = currentBrightness * (1 - SMOOTHING_FACTOR) + newBrightness * SMOOTHING_FACTOR

        // 根據亮度計算調整係數
        val targetFactor = when {
            currentBrightness < BRIGHTNESS_LOW -> LOW_LIGHT_THRESHOLD_FACTOR
            currentBrightness < BRIGHTNESS_NORMAL -> {
                // 線性插值
                val ratio = (currentBrightness - BRIGHTNESS_LOW) / (BRIGHTNESS_NORMAL - BRIGHTNESS_LOW)
                LOW_LIGHT_THRESHOLD_FACTOR + ratio * (NORMAL_THRESHOLD_FACTOR - LOW_LIGHT_THRESHOLD_FACTOR)
            }
            currentBrightness < BRIGHTNESS_HIGH -> NORMAL_THRESHOLD_FACTOR
            else -> HIGH_LIGHT_THRESHOLD_FACTOR
        }

        // 平滑係數變化
        currentFactor = currentFactor * (1 - SMOOTHING_FACTOR) + targetFactor * SMOOTHING_FACTOR

        // 計算調整後的閾值
        val lightingLevel = when {
            currentBrightness < BRIGHTNESS_LOW -> LightingLevel.LOW
            currentBrightness >= BRIGHTNESS_HIGH -> LightingLevel.HIGH
            else -> LightingLevel.NORMAL
        }

        return AdaptiveThresholds(
            detectionConfidence = (baseDetectionThreshold * currentFactor).coerceIn(MIN_THRESHOLD, MAX_THRESHOLD),
            presenceConfidence = (basePresenceThreshold * currentFactor).coerceIn(MIN_THRESHOLD, MAX_THRESHOLD),
            trackingConfidence = (baseTrackingThreshold * currentFactor).coerceIn(MIN_THRESHOLD, MAX_THRESHOLD),
            lightingLevel = lightingLevel,
            brightness = currentBrightness
        )
    }

    /**
     * 取得當前閾值（不處理圖像）
     */
    fun getCurrentThresholds(): AdaptiveThresholds {
        val lightingLevel = when {
            currentBrightness < BRIGHTNESS_LOW -> LightingLevel.LOW
            currentBrightness >= BRIGHTNESS_HIGH -> LightingLevel.HIGH
            else -> LightingLevel.NORMAL
        }

        return if (enabled) {
            AdaptiveThresholds(
                detectionConfidence = (baseDetectionThreshold * currentFactor).coerceIn(MIN_THRESHOLD, MAX_THRESHOLD),
                presenceConfidence = (basePresenceThreshold * currentFactor).coerceIn(MIN_THRESHOLD, MAX_THRESHOLD),
                trackingConfidence = (baseTrackingThreshold * currentFactor).coerceIn(MIN_THRESHOLD, MAX_THRESHOLD),
                lightingLevel = lightingLevel,
                brightness = currentBrightness
            )
        } else {
            AdaptiveThresholds(
                detectionConfidence = baseDetectionThreshold,
                presenceConfidence = basePresenceThreshold,
                trackingConfidence = baseTrackingThreshold,
                lightingLevel = lightingLevel,
                brightness = currentBrightness
            )
        }
    }

    /**
     * 計算圖像平均亮度
     * 使用降採樣以減少運算量
     */
    private fun calculateBrightness(bitmap: Bitmap): Float {
        // 降採樣到較小尺寸計算
        val sampleSize = 10  // 每隔 10 個像素採樣一次
        var totalLuminance = 0L
        var pixelCount = 0

        val width = bitmap.width
        val height = bitmap.height

        // 只採樣中央區域（臉部通常在中央）
        val startX = width / 4
        val endX = width * 3 / 4
        val startY = height / 4
        val endY = height * 3 / 4

        for (y in startY until endY step sampleSize) {
            for (x in startX until endX step sampleSize) {
                val pixel = bitmap.getPixel(x, y)

                // 計算 luminance (相對亮度)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF

                // 使用 ITU-R BT.601 標準計算亮度
                // Y = 0.299R + 0.587G + 0.114B
                val luminance = (0.299f * r + 0.587f * g + 0.114f * b).roundToInt()
                totalLuminance += luminance
                pixelCount++
            }
        }

        return if (pixelCount > 0) {
            totalLuminance.toFloat() / pixelCount
        } else {
            BRIGHTNESS_NORMAL.toFloat()
        }
    }

    /**
     * 重置狀態
     */
    fun reset() {
        frameCount = 0
        currentBrightness = BRIGHTNESS_NORMAL.toFloat()
        currentFactor = NORMAL_THRESHOLD_FACTOR
    }
}
