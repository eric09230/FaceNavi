package com.example.facenavi.core.gesture

import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Blendshape 平滑過濾器
 *
 * 使用 One Euro Filter 對每個 blendshape 進行平滑處理，
 * 減少 MediaPipe 輸出的抖動問題。
 *
 * 二次開發指南：
 * - 調整 minCutoff: 降低 → 更平滑但延遲增加
 * - 調整 beta: 提高 → 快速變化時更靈敏
 * - 調整 dCutoff: 控制導數估計的平滑程度
 */
@Singleton
class BlendshapeFilter @Inject constructor() {

    private val filters = mutableMapOf<String, BlendshapeOneEuroFilter>()

    // 過濾器配置
    private var config = BlendshapeFilterConfig.DEFAULT

    /**
     * 更新配置
     */
    fun updateConfig(newConfig: BlendshapeFilterConfig) {
        if (newConfig != config) {
            config = newConfig
            // 重置所有過濾器以套用新配置
            reset()
        }
    }

    /**
     * 取得當前配置
     */
    fun getConfig(): BlendshapeFilterConfig = config

    /**
     * 對 blendshapes 進行平滑處理
     *
     * @param blendshapes 原始 blendshape 資料 (名稱 → 數值)
     * @param timestampMs 時間戳記 (毫秒)
     * @return 平滑後的 blendshape 資料
     */
    fun smooth(blendshapes: Map<String, Float>, timestampMs: Long): Map<String, Float> {
        if (!config.enabled) {
            return blendshapes
        }

        return blendshapes.mapValues { (name, value) ->
            val filter = filters.getOrPut(name) {
                BlendshapeOneEuroFilter(
                    minCutoff = config.minCutoff,
                    beta = config.beta,
                    dCutoff = config.dCutoff
                )
            }
            filter.filter(value.toDouble(), timestampMs).toFloat()
        }
    }

    /**
     * 重置所有過濾器狀態
     * 在校正或重新開始追蹤時呼叫
     */
    fun reset() {
        filters.clear()
    }
}

/**
 * Blendshape 過濾器配置
 *
 * @param enabled 是否啟用平滑
 * @param minCutoff 最小截止頻率，越低越平滑 (建議 0.5 ~ 2.0)
 * @param beta 速度係數，越高對快速變化越靈敏 (建議 0.0 ~ 1.0)
 * @param dCutoff 導數截止頻率 (通常保持 1.0)
 */
data class BlendshapeFilterConfig(
    val enabled: Boolean = true,
    val minCutoff: Double = 1.0,
    val beta: Double = 0.5,
    val dCutoff: Double = 1.0
) {
    companion object {
        /** 預設配置 - 適度平滑 */
        val DEFAULT = BlendshapeFilterConfig()

        /** 高平滑配置 - 適合需要穩定輸出的場景 */
        val HIGH_SMOOTH = BlendshapeFilterConfig(
            minCutoff = 0.5,
            beta = 0.3
        )

        /** 低延遲配置 - 適合需要即時反應的場景 */
        val LOW_LATENCY = BlendshapeFilterConfig(
            minCutoff = 2.0,
            beta = 0.8
        )

        /** 關閉平滑 */
        val DISABLED = BlendshapeFilterConfig(enabled = false)
    }
}

/**
 * 專為 Blendshape 設計的 One Euro Filter
 *
 * One Euro Filter 是一種自適應低通濾波器：
 * - 低速移動時：高過濾（減少抖動）
 * - 高速移動時：低過濾（減少延遲）
 *
 * 參考: https://github.com/jaantollander/OneEuroFilter
 */
private class BlendshapeOneEuroFilter(
    private val minCutoff: Double = 1.0,
    private val beta: Double = 0.5,
    private val dCutoff: Double = 1.0
) {
    private var x: LowPassFilter? = null
    private var dx: LowPassFilter? = null
    private var lastTime: Long = 0

    fun filter(value: Double, timestampMs: Long): Double {
        if (x == null) {
            x = LowPassFilter(alpha(minCutoff, 1.0 / 30.0), value)  // 假設 30 FPS
            dx = LowPassFilter(alpha(dCutoff, 1.0 / 30.0), 0.0)
            lastTime = timestampMs
            return value
        }

        // 計算時間差 (毫秒轉秒)
        val dt = (timestampMs - lastTime) / 1000.0
        lastTime = timestampMs

        // 防止無效時間差
        if (dt <= 0.0 || dt > 1.0) {  // 超過 1 秒視為異常
            return x!!.lastValue
        }

        // 計算變化速度
        val edx = (value - x!!.lastValue) / dt

        // 防止無效數值
        if (!edx.isFinite()) {
            return x!!.lastValue
        }

        // 更新導數濾波器
        dx!!.alpha = alpha(dCutoff, dt)
        val edxFiltered = dx!!.filter(edx)

        // 根據速度自適應調整截止頻率
        val cutoff = minCutoff + beta * abs(edxFiltered)
        x!!.alpha = alpha(cutoff, dt)

        return x!!.filter(value)
    }

    private fun alpha(cutoff: Double, dt: Double): Double {
        val tau = 1.0 / (2 * Math.PI * cutoff)
        return 1.0 / (1.0 + tau / dt)
    }

    fun reset() {
        x = null
        dx = null
    }

    private class LowPassFilter(var alpha: Double, initValue: Double) {
        var lastValue: Double = initValue

        fun filter(value: Double): Double {
            lastValue = alpha * value + (1 - alpha) * lastValue
            return lastValue
        }
    }
}
