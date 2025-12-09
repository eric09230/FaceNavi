package com.example.facenavi.core.gesture

import com.example.facenavi.data.repository.ExpressionCalibrationRepository
import com.example.facenavi.domain.model.FaceGesture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 手勢閾值管理器
 *
 * 二次開發指南：
 * 1. 每個手勢都有獨立的閾值設定
 * 2. 閾值範圍：0.0f ~ 1.0f
 * 3. 數值越低越敏感，越高越需要明顯動作
 * 4. 建議敏感手勢（如眼睛方向）使用較高閾值避免誤觸
 * 5. 如果使用者有做過表情校正，會自動載入個人化閾值
 */
@Singleton
class GestureThresholds @Inject constructor(
    private val expressionCalibrationRepository: ExpressionCalibrationRepository
) {

    // 閾值存儲（使用 FaceGesture 作為 key）
    private val thresholds = mutableMapOf<FaceGesture, Float>()

    // 閾值變更通知
    private val _thresholdsFlow = MutableStateFlow<Map<FaceGesture, Float>>(emptyMap())
    val thresholdsFlow: StateFlow<Map<FaceGesture, Float>> = _thresholdsFlow.asStateFlow()

    // 是否已載入個人化閾值
    private val _hasPersonalizedThresholds = MutableStateFlow(false)
    val hasPersonalizedThresholds: StateFlow<Boolean> = _hasPersonalizedThresholds.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        // 初始化為預設閾值
        resetToDefaults()
        // 嘗試載入個人化閾值
        loadPersonalizedThresholds()
    }

    /**
     * 從校正資料庫載入個人化閾值
     */
    private fun loadPersonalizedThresholds() {
        scope.launch {
            val savedThresholds = expressionCalibrationRepository.getAllThresholds()
            if (savedThresholds.isNotEmpty()) {
                setThresholds(savedThresholds)
                _hasPersonalizedThresholds.value = true
            }
        }
    }

    /**
     * 取得指定手勢的閾值
     */
    fun getThreshold(gesture: FaceGesture): Float {
        return thresholds[gesture] ?: gesture.defaultThreshold
    }

    /**
     * 設定指定手勢的閾值
     * @param gesture 目標手勢
     * @param threshold 閾值 (0.0f ~ 1.0f)
     */
    fun setThreshold(gesture: FaceGesture, threshold: Float) {
        val clampedThreshold = threshold.coerceIn(MIN_THRESHOLD, MAX_THRESHOLD)
        thresholds[gesture] = clampedThreshold
        _thresholdsFlow.value = thresholds.toMap()
    }

    /**
     * 批量設定閾值
     */
    fun setThresholds(newThresholds: Map<FaceGesture, Float>) {
        newThresholds.forEach { (gesture, threshold) ->
            thresholds[gesture] = threshold.coerceIn(MIN_THRESHOLD, MAX_THRESHOLD)
        }
        _thresholdsFlow.value = thresholds.toMap()
    }

    /**
     * 重置所有閾值為預設值
     */
    fun resetToDefaults() {
        FaceGesture.entries.forEach { gesture ->
            thresholds[gesture] = gesture.defaultThreshold
        }
        _thresholdsFlow.value = thresholds.toMap()
    }

    /**
     * 重置單一手勢閾值為預設值
     */
    fun resetToDefault(gesture: FaceGesture) {
        thresholds[gesture] = gesture.defaultThreshold
        _thresholdsFlow.value = thresholds.toMap()
    }

    /**
     * 取得所有閾值設定
     */
    fun getAllThresholds(): Map<FaceGesture, Float> {
        return thresholds.toMap()
    }

    /**
     * 檢查 blendshape 值是否超過閾值
     * @param gesture 要檢查的手勢
     * @param blendshapeValues blendshape 名稱對應的數值
     * @return 是否觸發
     */
    fun checkThreshold(gesture: FaceGesture, blendshapeValues: Map<String, Float>): Boolean {
        if (gesture.requiredBlendshapes.isEmpty()) {
            return false
        }

        val threshold = getThreshold(gesture)

        // 所有必需的 blendshapes 都必須超過閾值
        return gesture.requiredBlendshapes.all { blendshapeName ->
            val value = blendshapeValues[blendshapeName] ?: 0f
            value >= threshold
        }
    }

    /**
     * 計算手勢的觸發強度 (0.0f ~ 1.0f)
     * 用於 UI 顯示或漸進式觸發
     */
    fun calculateIntensity(gesture: FaceGesture, blendshapeValues: Map<String, Float>): Float {
        if (gesture.requiredBlendshapes.isEmpty()) {
            return 0f
        }

        // 取所有必需 blendshapes 的最小值作為整體強度
        val minValue = gesture.requiredBlendshapes.minOfOrNull { blendshapeName ->
            blendshapeValues[blendshapeName] ?: 0f
        } ?: 0f

        return minValue.coerceIn(0f, 1f)
    }

    /**
     * 計算手勢觸發的信心度
     * @return 0.0 (未觸發) ~ 1.0 (完全觸發) 之間的值
     */
    fun calculateConfidence(gesture: FaceGesture, blendshapeValues: Map<String, Float>): Float {
        val threshold = getThreshold(gesture)
        val intensity = calculateIntensity(gesture, blendshapeValues)

        if (intensity < threshold * CONFIDENCE_START_RATIO) {
            return 0f
        }

        // 從閾值的 70% 開始計算信心度
        val startPoint = threshold * CONFIDENCE_START_RATIO
        val range = threshold - startPoint

        return ((intensity - startPoint) / range).coerceIn(0f, 1f)
    }

    companion object {
        const val MIN_THRESHOLD = 0.1f
        const val MAX_THRESHOLD = 0.9f
        const val CONFIDENCE_START_RATIO = 0.7f

        // ==================== 眨眼山峰偵測參數 ====================
        /** 眼睛閉上的最小持續時間（毫秒），短於此時間視為噪音 */
        const val MIN_BLINK_CLOSE_DURATION_MS = 50L

        /** 完整眨眼週期的最小時間（毫秒），符合人類生理極限 */
        const val MIN_BLINK_CYCLE_MS = 100L

        /** 山峰的最小高度，峰值必須達到此值才算有效眨眼 */
        const val MIN_PEAK_VALUE = 0.55f

        /** 眼睛睜開的基準線，低於此值才算完全睜開（預設值，優先使用個人化值） */
        const val EYE_OPEN_BASELINE = 0.25f

        /** 預設的眼睛睜開基準線（無個人化校正時使用） */
        const val DEFAULT_EYE_OPEN_BASELINE = 0.08f

        /** 基準線安全邊距，加在個人化 baseline 上避免過於敏感 */
        const val BASELINE_SAFETY_MARGIN = 0.07f

        // ==================== 連續眨眼 (雙擊) 時間參數 ====================
        /** 兩次眨眼的最大間隔（毫秒），超過此時間視為獨立眨眼 */
        const val DOUBLE_BLINK_WINDOW_MS = 600L

        /** 兩次眨眼的最小間隔（毫秒），防止一次長眨被誤判為兩次 */
        const val DOUBLE_BLINK_MIN_INTERVAL_MS = 100L

        /** 眨眼結束後的冷卻時間（毫秒），眼睛必須睜開這段時間才算完成一次眨眼 */
        const val BLINK_RELEASE_COOLDOWN_MS = 100L

        // 推薦閾值預設組
        val SENSITIVE_PRESET = mapOf(
            FaceGesture.BLINK_LEFT to 0.4f,
            FaceGesture.BLINK_RIGHT to 0.4f,
            FaceGesture.BLINK_BOTH to 0.4f,
            FaceGesture.DOUBLE_BLINK_LEFT to 0.4f,
            FaceGesture.DOUBLE_BLINK_RIGHT to 0.4f,
            FaceGesture.DOUBLE_BLINK_BOTH to 0.4f,
            FaceGesture.MOUTH_OPEN to 0.4f
        )

        val NORMAL_PRESET = mapOf(
            FaceGesture.BLINK_LEFT to 0.5f,
            FaceGesture.BLINK_RIGHT to 0.5f,
            FaceGesture.BLINK_BOTH to 0.5f,
            FaceGesture.DOUBLE_BLINK_LEFT to 0.5f,
            FaceGesture.DOUBLE_BLINK_RIGHT to 0.5f,
            FaceGesture.DOUBLE_BLINK_BOTH to 0.5f,
            FaceGesture.MOUTH_OPEN to 0.5f
        )

        val STRICT_PRESET = mapOf(
            FaceGesture.BLINK_LEFT to 0.6f,
            FaceGesture.BLINK_RIGHT to 0.6f,
            FaceGesture.BLINK_BOTH to 0.6f,
            FaceGesture.DOUBLE_BLINK_LEFT to 0.6f,
            FaceGesture.DOUBLE_BLINK_RIGHT to 0.6f,
            FaceGesture.DOUBLE_BLINK_BOTH to 0.6f,
            FaceGesture.MOUTH_OPEN to 0.6f
        )
    }
}
