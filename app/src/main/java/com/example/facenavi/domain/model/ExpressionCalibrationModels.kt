package com.example.facenavi.domain.model

/**
 * 表情校正系統 - 數據模型
 *
 * 用於儲存使用者個人化的表情校正數據，
 * 解決每個人臉部特徵不同導致固定閾值不準確的問題。
 *
 * 二次開發指南：
 * 1. 新增校正項目：在 CalibrationItem 新增枚舉值
 * 2. 修改閾值計算：調整 GestureCalibrationResult.calculateThreshold()
 * 3. 調整校正流程：修改 ExpressionCalibrationViewModel
 */

/**
 * 峰值採樣結果
 *
 * @param value 採樣到的峰值
 * @param timestamp 採樣時間戳
 */
data class PeakSample(
    val value: Float,
    val timestamp: Long
)

/**
 * 單一手勢的校正結果
 *
 * @param gesture 對應的手勢
 * @param primaryBlendshape 主要的 blendshape 名稱
 * @param baselineValue 放鬆狀態的數值
 * @param peakSamples 5 次峰值採樣
 * @param calculatedThreshold 計算出的個人化閾值
 * @param isSkipped 使用者是否跳過此項目
 * @param calibratedAt 校正時間
 */
data class GestureCalibrationResult(
    val gesture: FaceGesture,
    val primaryBlendshape: String,
    val baselineValue: Float,
    val peakSamples: List<PeakSample>,
    val calculatedThreshold: Float,
    val isSkipped: Boolean = false,
    val calibratedAt: Long = System.currentTimeMillis()
) {
    /**
     * 峰值中位數
     */
    val peakMedian: Float
        get() = if (peakSamples.isEmpty()) 0f
        else peakSamples.map { it.value }.sorted().let { sorted ->
            sorted[sorted.size / 2]
        }

    /**
     * 動態範圍 (峰值 - 基準值)
     */
    val dynamicRange: Float
        get() = peakMedian - baselineValue

    /**
     * 閾值在動態範圍中的百分比位置
     */
    val thresholdPercentage: Float
        get() = if (dynamicRange > 0) {
            (calculatedThreshold - baselineValue) / dynamicRange
        } else 0f

    companion object {
        /**
         * 計算個人化閾值
         *
         * 策略：閾值 = baseline + (peak - baseline) × factor
         * - factor = 0.5 表示閾值設在動態範圍的中間
         * - 確保閾值至少比 baseline 高 minMargin
         * - 確保閾值不超過峰值的 90%
         *
         * @param baselineValue 放鬆狀態數值
         * @param peakSamples 峰值採樣列表
         * @param factor 閾值在動態範圍中的位置 (0.0 ~ 1.0)
         * @param minMargin 最小安全邊距
         */
        fun calculateThreshold(
            baselineValue: Float,
            peakSamples: List<Float>,
            factor: Float = 0.5f,
            minMargin: Float = 0.08f
        ): Float {
            if (peakSamples.isEmpty()) return 0.5f

            // 取中位數作為峰值（避免異常值影響）
            val sortedSamples = peakSamples.sorted()
            val peakMedian = sortedSamples[sortedSamples.size / 2]

            // 動態範圍
            val dynamicRange = peakMedian - baselineValue

            // 如果動態範圍太小，使用預設閾值
            if (dynamicRange < minMargin * 2) {
                return (baselineValue + peakMedian) / 2
            }

            // 閾值 = baseline + 動態範圍 × factor
            var threshold = baselineValue + dynamicRange * factor

            // 確保閾值至少比 baseline 高出 minMargin
            threshold = maxOf(threshold, baselineValue + minMargin)

            // 確保閾值不超過峰值的 90%（留些容錯空間）
            threshold = minOf(threshold, peakMedian * 0.9f)

            return threshold
        }
    }
}

/**
 * 校正項目定義
 *
 * 定義需要校正的表情項目，包含說明文字和對應的手勢
 */
enum class CalibrationItem(
    val displayName: String,
    val instruction: String,
    val gesture: FaceGesture,
    val requiredSamples: Int = 5
) {
    // 放鬆狀態不對應特定手勢，但需要特別處理
    BASELINE(
        displayName = "放鬆狀態",
        instruction = "請保持面無表情，放鬆臉部所有肌肉\n眼睛直視畫面、不要眨眼",
        gesture = FaceGesture.NONE,
        requiredSamples = 0  // 使用時間採集，非次數採集
    ),

    // ==================== 眼睛類 ====================
    BLINK_BOTH(
        displayName = "雙眼眨眼",
        instruction = "請同時眨雙眼 5 次",
        gesture = FaceGesture.BLINK_BOTH
    ),
    BLINK_LEFT(
        displayName = "左眼眨眼",
        instruction = "請只眨左眼 5 次\n右眼保持睜開",
        gesture = FaceGesture.BLINK_LEFT
    ),
    BLINK_RIGHT(
        displayName = "右眼眨眼",
        instruction = "請只眨右眼 5 次\n左眼保持睜開",
        gesture = FaceGesture.BLINK_RIGHT
    ),
    LOOK_UP(
        displayName = "眼睛看上",
        instruction = "請向上看 5 次\n每次保持 1 秒再恢復",
        gesture = FaceGesture.LOOK_UP
    ),
    LOOK_DOWN(
        displayName = "眼睛看下",
        instruction = "請向下看 5 次\n每次保持 1 秒再恢復",
        gesture = FaceGesture.LOOK_DOWN
    ),
    LOOK_LEFT(
        displayName = "眼睛看左",
        instruction = "請向左看 5 次\n每次保持 1 秒再恢復",
        gesture = FaceGesture.LOOK_LEFT
    ),
    LOOK_RIGHT(
        displayName = "眼睛看右",
        instruction = "請向右看 5 次\n每次保持 1 秒再恢復",
        gesture = FaceGesture.LOOK_RIGHT
    ),
    SQUINT(
        displayName = "瞇眼",
        instruction = "請瞇起雙眼 5 次",
        gesture = FaceGesture.SQUINT
    ),
    WIDE_EYES(
        displayName = "睜大眼",
        instruction = "請睜大雙眼 5 次",
        gesture = FaceGesture.WIDE_EYES
    ),

    // ==================== 嘴巴類 ====================
    MOUTH_OPEN(
        displayName = "張嘴",
        instruction = "請張開嘴巴 5 次",
        gesture = FaceGesture.MOUTH_OPEN
    ),
    MOUTH_PUCKER(
        displayName = "嘟嘴",
        instruction = "請嘟起嘴巴 5 次",
        gesture = FaceGesture.MOUTH_PUCKER
    ),
    MOUTH_LEFT(
        displayName = "嘴巴往左",
        instruction = "請把嘴巴移向左邊 5 次",
        gesture = FaceGesture.MOUTH_LEFT
    ),
    MOUTH_RIGHT(
        displayName = "嘴巴往右",
        instruction = "請把嘴巴移向右邊 5 次",
        gesture = FaceGesture.MOUTH_RIGHT
    ),
    MOUTH_SMILE_LEFT(
        displayName = "左嘴角上揚",
        instruction = "請抬起左嘴角微笑 5 次",
        gesture = FaceGesture.MOUTH_SMILE_LEFT
    ),
    MOUTH_SMILE_RIGHT(
        displayName = "右嘴角上揚",
        instruction = "請抬起右嘴角微笑 5 次",
        gesture = FaceGesture.MOUTH_SMILE_RIGHT
    ),

    // ==================== 眉毛類 ====================
    EYEBROW_LEFT(
        displayName = "左眉上揚",
        instruction = "請挑起左眉 5 次",
        gesture = FaceGesture.EYEBROW_LEFT
    ),
    EYEBROW_RIGHT(
        displayName = "右眉上揚",
        instruction = "請挑起右眉 5 次",
        gesture = FaceGesture.EYEBROW_RIGHT
    ),

    // ==================== 其他類 ====================
    CHEEK_PUFF(
        displayName = "鼓腮",
        instruction = "請鼓起臉頰 5 次",
        gesture = FaceGesture.CHEEK_PUFF
    ),
    NOSE_WRINKLE(
        displayName = "皺鼻",
        instruction = "請皺起鼻子 5 次",
        gesture = FaceGesture.NOSE_WRINKLE
    );

    companion object {
        /**
         * 取得所有需要校正的表情項目（不含 BASELINE）
         */
        fun getGestureItems(): List<CalibrationItem> =
            entries.filter { it != BASELINE }

        /**
         * 取得完整的校正流程項目（含 BASELINE）
         */
        fun getFullCalibrationItems(): List<CalibrationItem> =
            entries.toList()

        /**
         * 從 FaceGesture 取得對應的 CalibrationItem
         */
        fun fromGesture(gesture: FaceGesture): CalibrationItem? =
            entries.find { it.gesture == gesture }
    }
}

/**
 * 完整校正 Profile
 *
 * 儲存使用者完整的表情校正數據
 *
 * @param baselineSnapshot 放鬆狀態時所有 blendshapes 的快照
 * @param gestureCalibrations 各手勢的校正結果
 * @param calibratedAt 校正時間
 * @param appVersion App 版本（用於相容性檢查）
 */
data class ExpressionCalibrationProfile(
    val baselineSnapshot: Map<String, Float>,
    val gestureCalibrations: Map<FaceGesture, GestureCalibrationResult>,
    val calibratedAt: Long,
    val appVersion: String? = null
) {
    /**
     * 是否完成所有校正
     */
    val isComplete: Boolean
        get() = gestureCalibrations.size >= CalibrationItem.getGestureItems().size

    /**
     * 已校正的項目數量
     */
    val completedCount: Int
        get() = gestureCalibrations.count { !it.value.isSkipped }

    /**
     * 已跳過的項目數量
     */
    val skippedCount: Int
        get() = gestureCalibrations.count { it.value.isSkipped }

    /**
     * 取得校正後的閾值
     *
     * @param gesture 目標手勢
     * @return 個人化閾值，若未校正則回傳 null
     */
    fun getThreshold(gesture: FaceGesture): Float? {
        return gestureCalibrations[gesture]?.calculatedThreshold
    }

    /**
     * 取得 baseline 值
     *
     * @param blendshapeName blendshape 名稱
     * @return baseline 數值，若未記錄則回傳 0
     */
    fun getBaseline(blendshapeName: String): Float {
        return baselineSnapshot[blendshapeName] ?: 0f
    }

    /**
     * 取得所有個人化閾值 Map
     */
    fun getAllThresholds(): Map<FaceGesture, Float> {
        return gestureCalibrations
            .filterValues { !it.isSkipped }
            .mapValues { it.value.calculatedThreshold }
    }

    companion object {
        /**
         * 建立空的 Profile
         */
        fun empty(): ExpressionCalibrationProfile = ExpressionCalibrationProfile(
            baselineSnapshot = emptyMap(),
            gestureCalibrations = emptyMap(),
            calibratedAt = 0L
        )
    }
}

/**
 * 表情校正狀態
 *
 * 用於追蹤校正精靈的進度
 */
sealed class ExpressionCalibrationState {
    /**
     * 介紹畫面
     */
    data object Intro : ExpressionCalibrationState()

    /**
     * 放鬆狀態採集中
     *
     * @param elapsedSeconds 已經過的秒數
     * @param totalSeconds 總共需要的秒數
     * @param currentBlendshapes 目前即時的 blendshapes 數值
     */
    data class BaselineCapture(
        val elapsedSeconds: Float,
        val totalSeconds: Float = 10f,
        val currentBlendshapes: Map<String, Float> = emptyMap()
    ) : ExpressionCalibrationState() {
        val progress: Float get() = elapsedSeconds / totalSeconds
    }

    /**
     * 表情校正中
     *
     * @param item 當前校正的項目
     * @param itemIndex 項目索引 (0-based)
     * @param totalItems 總項目數
     * @param collectedPeaks 已採集的峰值
     * @param currentBlendshapes 目前即時的 blendshapes 數值
     * @param peakDetectorStatus 峰值偵測器狀態
     */
    data class GestureCapture(
        val item: CalibrationItem,
        val itemIndex: Int,
        val totalItems: Int,
        val collectedPeaks: List<PeakSample>,
        val currentBlendshapes: Map<String, Float> = emptyMap(),
        val peakDetectorStatus: PeakDetectorStatus = PeakDetectorStatus.WAITING
    ) : ExpressionCalibrationState() {
        val progress: Float get() = collectedPeaks.size.toFloat() / item.requiredSamples
        val isComplete: Boolean get() = collectedPeaks.size >= item.requiredSamples
    }

    /**
     * 校正完成
     *
     * @param profile 完成的校正 Profile
     */
    data class Complete(
        val profile: ExpressionCalibrationProfile
    ) : ExpressionCalibrationState()

    /**
     * 錯誤狀態
     *
     * @param message 錯誤訊息
     * @param canRetry 是否可重試
     */
    data class Error(
        val message: String,
        val canRetry: Boolean = true
    ) : ExpressionCalibrationState()
}

/**
 * 峰值偵測器狀態
 *
 * 用於 UI 顯示目前的偵測狀態
 */
enum class PeakDetectorStatus {
    WAITING,    // 等待使用者做表情
    RISING,     // 偵測到數值上升
    CAPTURED    // 完成一次採樣
}

/**
 * 表情校正模式
 *
 * 用於區分完整校正和手動選擇校正
 */
enum class ExpressionCalibrationMode {
    FULL,       // 完整校正（所有項目）
    SELECTIVE   // 選擇性校正（使用者選擇的項目）
}
