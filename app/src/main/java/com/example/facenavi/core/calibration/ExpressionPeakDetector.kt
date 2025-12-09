package com.example.facenavi.core.calibration

import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.PeakDetectorStatus
import com.example.facenavi.domain.model.PeakSample

/**
 * 表情校正用峰值偵測器
 *
 * 使用「波峰偵測」策略自動偵測完整的表情動作：
 * 1. 數值從 baseline 上升超過 entryMargin → 進入「上升中」狀態
 * 2. 數值達到峰值後開始下降 → 記錄峰值
 * 3. 數值回落到 baseline + exitMargin 以下 → 完成一次採樣
 *
 * ```
 *      峰值 (peakValue)
 *        ╭───╮
 *       ╱     ╲
 * ─────╱───────╲───── entryMargin
 *     ╱         ╲
 * ───╱───────────╲─── baseline + exitMargin
 *    ↑           ↑
 *   開始        結束
 * ```
 *
 * 二次開發指南：
 * 1. 調整偵測敏感度：修改 entryMargin 和 exitMargin
 * 2. 調整防抖時間：修改 minIntervalMs
 * 3. 自訂手勢的偵測邏輯：覆寫 feedMultiple()
 */
class ExpressionPeakDetector(
    private val baselineValue: Float,
    private val entryMargin: Float = 0.15f,   // 進入表情的邊距
    private val exitMargin: Float = 0.10f,    // 退出表情的邊距
    private val minIntervalMs: Long = 500L    // 最小採樣間隔
) {
    /**
     * 內部狀態
     */
    private sealed class State {
        object Idle : State()                           // 等待表情開始
        data class Rising(val startTime: Long) : State() // 數值上升中
        object Falling : State()                         // 數值下降中
    }

    private var state: State = State.Idle
    private var lastSampleTime: Long = 0
    private var currentMax: Float = 0f

    // 公開狀態（供 UI 顯示）
    var status: PeakDetectorStatus = PeakDetectorStatus.WAITING
        private set

    /**
     * 輸入新的 blendshape 數值
     *
     * @param value 當前 blendshape 數值 (0.0 ~ 1.0)
     * @param timestamp 時間戳（毫秒）
     * @return 如果偵測到完整峰值，回傳 PeakSample；否則回傳 null
     */
    fun feed(value: Float, timestamp: Long): PeakSample? {
        val entryThreshold = baselineValue + entryMargin
        val exitThreshold = baselineValue + exitMargin

        return when (val currentState = state) {
            is State.Idle -> {
                // 等待表情開始
                if (value > entryThreshold) {
                    // 數值超過進入閾值，開始追蹤
                    state = State.Rising(timestamp)
                    currentMax = value
                    status = PeakDetectorStatus.RISING
                }
                null
            }

            is State.Rising -> {
                when {
                    value > currentMax -> {
                        // 還在上升，更新最大值
                        currentMax = value
                        null
                    }
                    value < currentMax - 0.05f -> {
                        // 開始下降（峰值減少超過 0.05），進入 Falling 狀態
                        state = State.Falling
                        null
                    }
                    else -> null
                }
            }

            is State.Falling -> {
                if (value < exitThreshold) {
                    // 回到接近 baseline，完成一次採樣
                    val peak = currentMax

                    // 重置狀態
                    state = State.Idle
                    currentMax = 0f
                    status = PeakDetectorStatus.CAPTURED

                    // 檢查間隔時間
                    if (timestamp - lastSampleTime >= minIntervalMs) {
                        lastSampleTime = timestamp

                        // 短暫顯示 CAPTURED 狀態後回到 WAITING
                        // (實際的 UI 更新會在下一幀處理)

                        PeakSample(value = peak, timestamp = timestamp)
                    } else {
                        // 間隔太短，忽略
                        status = PeakDetectorStatus.WAITING
                        null
                    }
                } else if (value > currentMax) {
                    // 假下降，實際還在上升
                    currentMax = value
                    state = State.Rising(System.currentTimeMillis())
                    status = PeakDetectorStatus.RISING
                    null
                } else {
                    null
                }
            }
        }
    }

    /**
     * 重置偵測器狀態
     */
    fun reset() {
        state = State.Idle
        currentMax = 0f
        lastSampleTime = 0
        status = PeakDetectorStatus.WAITING
    }

    /**
     * 更新 baseline 值
     */
    fun updateBaseline(newBaseline: Float): ExpressionPeakDetector {
        return ExpressionPeakDetector(
            baselineValue = newBaseline,
            entryMargin = entryMargin,
            exitMargin = exitMargin,
            minIntervalMs = minIntervalMs
        )
    }

    companion object {
        /**
         * 為特定手勢建立峰值偵測器
         *
         * 根據手勢類型調整參數
         */
        fun forGesture(
            gesture: FaceGesture,
            baselineValue: Float
        ): ExpressionPeakDetector {
            // 根據手勢類型調整參數
            val (entryMargin, exitMargin, minInterval) = when (gesture) {
                // 眨眼類：快速動作，使用較短間隔
                FaceGesture.BLINK_LEFT,
                FaceGesture.BLINK_RIGHT,
                FaceGesture.BLINK_BOTH -> Triple(0.15f, 0.10f, 400L)

                // 眼睛方向類：可能較慢，使用較長間隔
                FaceGesture.LOOK_UP,
                FaceGesture.LOOK_DOWN,
                FaceGesture.LOOK_LEFT,
                FaceGesture.LOOK_RIGHT -> Triple(0.12f, 0.08f, 600L)

                // 瞇眼/睜大眼：中等速度
                FaceGesture.SQUINT,
                FaceGesture.WIDE_EYES -> Triple(0.15f, 0.10f, 500L)

                // 嘴巴類：一般速度
                FaceGesture.MOUTH_OPEN,
                FaceGesture.MOUTH_PUCKER,
                FaceGesture.MOUTH_LEFT,
                FaceGesture.MOUTH_RIGHT,
                FaceGesture.MOUTH_SMILE_LEFT,
                FaceGesture.MOUTH_SMILE_RIGHT -> Triple(0.15f, 0.10f, 500L)

                // 眉毛類
                FaceGesture.EYEBROW_LEFT,
                FaceGesture.EYEBROW_RIGHT -> Triple(0.12f, 0.08f, 500L)

                // 其他
                FaceGesture.CHEEK_PUFF,
                FaceGesture.NOSE_WRINKLE -> Triple(0.15f, 0.10f, 500L)

                else -> Triple(0.15f, 0.10f, 500L)
            }

            return ExpressionPeakDetector(
                baselineValue = baselineValue,
                entryMargin = entryMargin,
                exitMargin = exitMargin,
                minIntervalMs = minInterval
            )
        }
    }
}

/**
 * 多 Blendshape 峰值偵測器
 *
 * 用於需要同時偵測多個 blendshapes 的手勢（如雙眼眨眼）
 */
class MultiBlendshapePeakDetector(
    private val blendshapeNames: List<String>,
    private val baselineValues: Map<String, Float>,
    private val entryMargin: Float = 0.15f,
    private val exitMargin: Float = 0.10f,
    private val minIntervalMs: Long = 500L
) {
    private sealed class State {
        object Idle : State()
        data class Rising(val startTime: Long) : State()
        object Falling : State()
    }

    private var state: State = State.Idle
    private var lastSampleTime: Long = 0
    private var currentMaxValues: MutableMap<String, Float> = mutableMapOf()

    var status: PeakDetectorStatus = PeakDetectorStatus.WAITING
        private set

    /**
     * 輸入新的 blendshapes 數值
     *
     * @param blendshapes 所有 blendshapes 的當前數值
     * @param timestamp 時間戳
     * @return 如果偵測到完整峰值，回傳 PeakSample（使用最小值作為代表）
     */
    fun feed(blendshapes: Map<String, Float>, timestamp: Long): PeakSample? {
        // 取得所有目標 blendshapes 的當前值
        val currentValues = blendshapeNames.associateWith { name ->
            blendshapes[name] ?: 0f
        }

        // 計算「組合值」：取所有 blendshapes 的最小值
        // 這確保所有目標都達到閾值
        val combinedValue = currentValues.values.minOrNull() ?: 0f
        val combinedBaseline = blendshapeNames.map { baselineValues[it] ?: 0f }.average().toFloat()

        val entryThreshold = combinedBaseline + entryMargin
        val exitThreshold = combinedBaseline + exitMargin

        return when (val currentState = state) {
            is State.Idle -> {
                if (combinedValue > entryThreshold) {
                    state = State.Rising(timestamp)
                    currentMaxValues = currentValues.toMutableMap()
                    status = PeakDetectorStatus.RISING
                }
                null
            }

            is State.Rising -> {
                // 更新每個 blendshape 的最大值
                currentValues.forEach { (name, value) ->
                    val currentMax = currentMaxValues[name] ?: 0f
                    if (value > currentMax) {
                        currentMaxValues[name] = value
                    }
                }

                val currentCombinedMax = currentMaxValues.values.minOrNull() ?: 0f

                when {
                    combinedValue > currentCombinedMax -> null  // 還在上升
                    combinedValue < currentCombinedMax - 0.05f -> {
                        state = State.Falling
                        null
                    }
                    else -> null
                }
            }

            is State.Falling -> {
                if (combinedValue < exitThreshold) {
                    val peakValue = currentMaxValues.values.minOrNull() ?: 0f

                    state = State.Idle
                    currentMaxValues.clear()
                    status = PeakDetectorStatus.CAPTURED

                    if (timestamp - lastSampleTime >= minIntervalMs) {
                        lastSampleTime = timestamp
                        PeakSample(value = peakValue, timestamp = timestamp)
                    } else {
                        status = PeakDetectorStatus.WAITING
                        null
                    }
                } else {
                    null
                }
            }
        }
    }

    fun reset() {
        state = State.Idle
        currentMaxValues.clear()
        lastSampleTime = 0
        status = PeakDetectorStatus.WAITING
    }
}
