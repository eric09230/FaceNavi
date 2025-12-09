package com.example.facenavi.core.gesture

import com.example.facenavi.data.repository.ExpressionCalibrationRepository
import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureCategory
import com.example.facenavi.domain.model.TriggerType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 手勢處理器
 *
 * 負責從 FaceData 的 blendshapes 中偵測手勢，並發出對應事件。
 *
 * 二次開發指南：
 * 1. 所有手勢都在此處理（包含連續眨眼）
 * 2. 眼睛方向類手勢需要透過 EyeControlModeManager 檢查
 * 3. INSTANT 類型手勢有冷卻時間，CONTINUOUS 類型持續觸發
 * 4. 連續眨眼（雙擊）使用狀態機偵測，防止正常眨眼誤觸
 * 5. 手勢優先順序由 getPrimaryGesture() 中的順序決定
 * 6. Blendshapes 會經過 BlendshapeFilter 平滑處理以減少抖動
 */
@Singleton
class GestureProcessor @Inject constructor(
    private val gestureThresholds: GestureThresholds,
    private val eyeControlModeManager: EyeControlModeManager,
    private val blendshapeFilter: BlendshapeFilter,
    private val expressionCalibrationRepository: ExpressionCalibrationRepository
) {

    // 手勢事件流（供 ActionExecutor 訂閱）
    private val _gestureFlow = MutableSharedFlow<FaceGesture>(
        replay = 0,
        extraBufferCapacity = 64
    )
    val gestureFlow: SharedFlow<FaceGesture> = _gestureFlow

    // 持續觸發的手勢流（眼睛方向等）
    private val _continuousGestureFlow = MutableStateFlow<FaceGesture?>(null)
    val continuousGestureFlow: StateFlow<FaceGesture?> = _continuousGestureFlow

    // 即時 blendshapes 數值（供測試畫面使用）
    private val _blendshapesFlow = MutableStateFlow<Map<String, Float>>(emptyMap())
    val blendshapesFlow: StateFlow<Map<String, Float>> = _blendshapesFlow

    // 當前偵測到的手勢（供 UI 顯示）
    private val _currentGestureFlow = MutableStateFlow(FaceGesture.NONE)
    val currentGestureFlow: StateFlow<FaceGesture> = _currentGestureFlow

    // 所有偵測到的手勢（可能同時多個）
    private val _detectedGesturesFlow = MutableStateFlow<Set<FaceGesture>>(emptySet())
    val detectedGesturesFlow: StateFlow<Set<FaceGesture>> = _detectedGesturesFlow

    // 防抖動：記錄每個 INSTANT 手勢的最後觸發時間
    private val gestureCooldowns = mutableMapOf<FaceGesture, Long>()

    // ==================== 個人化 Baseline ====================

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * 個人化的 baseline 快照（從表情校正載入）
     * key: blendshape 名稱, value: 放鬆狀態時的數值
     */
    private var personalizedBaseline: Map<String, Float> = emptyMap()

    /**
     * 是否有個人化 baseline 資料
     */
    private val _hasPersonalizedBaseline = MutableStateFlow(false)
    val hasPersonalizedBaseline: StateFlow<Boolean> = _hasPersonalizedBaseline

    init {
        // 載入個人化 baseline
        loadPersonalizedBaseline()
    }

    /**
     * 從表情校正資料庫載入個人化 baseline
     */
    private fun loadPersonalizedBaseline() {
        scope.launch {
            val baseline = expressionCalibrationRepository.getBaseline()
            if (baseline.isNotEmpty()) {
                personalizedBaseline = baseline
                _hasPersonalizedBaseline.value = true
            }
        }
    }

    /**
     * 重新載入個人化 baseline（校正完成後呼叫）
     */
    fun reloadPersonalizedBaseline() {
        loadPersonalizedBaseline()
    }

    /**
     * 取得指定 blendshape 的個人化 baseline 值
     *
     * @param blendshapeName blendshape 名稱
     * @return 個人化的 baseline 值，若無則回傳預設值
     */
    private fun getPersonalizedBaseline(blendshapeName: String): Float {
        return personalizedBaseline[blendshapeName]
            ?: GestureThresholds.DEFAULT_EYE_OPEN_BASELINE
    }

    /**
     * 取得眨眼類型對應的個人化 baseline
     *
     * @param blinkType 眨眼類型
     * @return 個人化的 baseline 值（加上安全邊距）
     */
    private fun getBlinkBaseline(blinkType: BlinkType): Float {
        val baselineValue = when (blinkType) {
            BlinkType.LEFT -> getPersonalizedBaseline("eyeBlinkLeft")
            BlinkType.RIGHT -> getPersonalizedBaseline("eyeBlinkRight")
            BlinkType.BOTH -> {
                // 雙眼取平均
                val left = getPersonalizedBaseline("eyeBlinkLeft")
                val right = getPersonalizedBaseline("eyeBlinkRight")
                (left + right) / 2f
            }
        }
        // 加上安全邊距，確保有足夠的判斷空間
        return baselineValue + GestureThresholds.BASELINE_SAFETY_MARGIN
    }

    // 上一幀的持續手勢（用於偵測開始/結束）
    private var lastContinuousGesture: FaceGesture? = null

    // ==================== 連續眨眼 (雙擊) 狀態機 ====================

    /**
     * 眨眼狀態 - 使用山峰偵測邏輯
     *
     * 山峰偵測流程:
     * IDLE (眼睛睜開，等待閉眼)
     *   → 數值超過閾值，記錄開始時間
     *   → CLOSING (眼睛正在閉上，追蹤峰值)
     *
     * CLOSING (眼睛閉著，追蹤峰值)
     *   → 如果數值回到個人化基準線 (baseline + 安全邊距)：
     *     - 檢查閉眼持續時間 >= 50ms？
     *     - 檢查峰值 >= 0.55？
     *     - 都通過 → 這是有效的一次眨眼！
     *   → FIRST_BLINK_COMPLETE (第一次眨眼完成，等待第二次)
     *
     * FIRST_BLINK_COMPLETE (等待第二次眨眼)
     *   → 如果超過時間窗口 (600ms) → 回到 IDLE
     *   → 如果偵測到第二次有效眨眼 → 觸發連續眨眼！→ IDLE
     *
     * 注意：基準線使用表情校正的個人化數值，若無則使用預設值 0.08 + 0.07 邊距
     */
    private enum class BlinkState {
        IDLE,                   // 眼睛睜開，等待眨眼
        CLOSING,                // 眼睛正在閉上，追蹤峰值
        FIRST_BLINK_COMPLETE,   // 第一次眨眼完成，等待第二次
        SECOND_CLOSING          // 第二次眨眼中
    }

    /**
     * 眨眼類型（用於雙擊偵測）
     */
    private enum class BlinkType {
        LEFT,   // 只有左眼
        RIGHT,  // 只有右眼
        BOTH    // 雙眼
    }

    /**
     * 眨眼狀態數據 - 追蹤山峰形成
     */
    private data class DoubleBlinkState(
        var state: BlinkState = BlinkState.IDLE,
        var closeStartTime: Long = 0L,      // 眼睛開始閉上的時間
        var peakValue: Float = 0f,          // 當前山峰的最高值
        var firstBlinkEndTime: Long = 0L,   // 第一次眨眼完成的時間
        var wasAboveThreshold: Boolean = false  // 上一幀是否在閾值以上
    )

    private val doubleBlinkStates = mutableMapOf(
        BlinkType.LEFT to DoubleBlinkState(),
        BlinkType.RIGHT to DoubleBlinkState(),
        BlinkType.BOTH to DoubleBlinkState()
    )

    companion object {
        const val COOLDOWN_DURATION = 500L  // 500ms 冷卻時間

        // 關鍵 blendshapes（供 UI 顯示）
        val KEY_BLENDSHAPES = listOf(
            // 眼睛眨眼
            "eyeBlinkLeft",
            "eyeBlinkRight",
            // 眼睛方向
            "eyeLookUpLeft",
            "eyeLookUpRight",
            "eyeLookDownLeft",
            "eyeLookDownRight",
            "eyeLookInLeft",
            "eyeLookInRight",
            "eyeLookOutLeft",
            "eyeLookOutRight",
            "eyeSquintLeft",
            "eyeSquintRight",
            "eyeWideLeft",
            "eyeWideRight",
            // 嘴巴
            "jawOpen",
            "mouthPucker",
            "mouthLeft",
            "mouthRight",
            "mouthSmileLeft",
            "mouthSmileRight",
            // 眉毛
            "browOuterUpLeft",
            "browOuterUpRight",
            // 其他
            "cheekPuff",
            "noseSneerLeft",
            "noseSneerRight"
        )
    }

    /**
     * 處理 FaceData，偵測並發出手勢事件
     */
    fun processGesture(faceData: FaceData) {
        val currentTime = System.currentTimeMillis()

        // 對 blendshapes 進行平滑處理以減少抖動
        val smoothedBlendshapes = blendshapeFilter.smooth(
            faceData.blendshapes,
            faceData.timestamp
        )

        // 更新即時數值（使用平滑後的資料）
        _blendshapesFlow.value = smoothedBlendshapes

        // 使用平滑後的 blendshapes 進行手勢偵測
        val blendshapes = smoothedBlendshapes

        // 處理連續眨眼（雙擊）偵測
        val doubleBlinkGesture = processDoubleBlinkDetection(blendshapes, currentTime)

        // 偵測所有觸發的手勢（不含連續眨眼，因為已單獨處理）
        val triggeredGestures = detectAllTriggeredGestures(blendshapes).toMutableSet()

        // 如果偵測到連續眨眼，加入觸發集合
        if (doubleBlinkGesture != null) {
            triggeredGestures.add(doubleBlinkGesture)
        }

        _detectedGesturesFlow.value = triggeredGestures

        // 處理模式切換手勢（NOSE_WRINKLE）
        if (FaceGesture.NOSE_WRINKLE in triggeredGestures) {
            if (canTriggerInstantGesture(FaceGesture.NOSE_WRINKLE)) {
                gestureCooldowns[FaceGesture.NOSE_WRINKLE] = currentTime
                eyeControlModeManager.toggle()
            }
        }

        // 依優先順序取得主要手勢
        val primaryGesture = getPrimaryGesture(triggeredGestures)
        _currentGestureFlow.value = primaryGesture

        // 處理手勢
        when {
            primaryGesture == FaceGesture.NONE -> {
                handleNoGesture()
            }
            primaryGesture.triggerType == TriggerType.CONTINUOUS -> {
                handleContinuousGesture(primaryGesture)
            }
            primaryGesture.triggerType == TriggerType.INSTANT -> {
                handleInstantGesture(primaryGesture)
            }
        }
    }

    // ==================== 連續眨眼偵測邏輯（山峰偵測版）====================

    /**
     * 處理連續眨眼（雙擊）偵測
     *
     * 使用山峰偵測（Peak Detection）機制：
     * 1. 眼睛必須從基準線（< 0.25）開始
     * 2. 數值上升超過閾值（> 0.5）
     * 3. 達到峰值（追蹤最大值，必須 >= 0.55）
     * 4. 數值下降回到基準線（< 0.25）
     * 5. 整個週期必須 >= 50ms（過濾噪音）
     *
     * 只有完成完整的山峰週期，才算一次有效眨眼。
     *
     * @return 如果偵測到連續眨眼，回傳對應的 FaceGesture，否則回傳 null
     */
    private fun processDoubleBlinkDetection(
        blendshapes: Map<String, Float>,
        currentTime: Long
    ): FaceGesture? {
        var triggeredGesture: FaceGesture? = null

        // 取得眨眼閾值
        val bothThreshold = gestureThresholds.getThreshold(FaceGesture.BLINK_BOTH)
        val leftThreshold = gestureThresholds.getThreshold(FaceGesture.BLINK_LEFT)
        val rightThreshold = gestureThresholds.getThreshold(FaceGesture.BLINK_RIGHT)

        // 取得當前眨眼數值
        val leftBlink = blendshapes["eyeBlinkLeft"] ?: 0f
        val rightBlink = blendshapes["eyeBlinkRight"] ?: 0f

        // 處理雙眼連續眨眼
        // 使用兩眼的最小值來確保雙眼都閉上
        val bothBlinkValue = minOf(leftBlink, rightBlink)
        if (processBlinkPeakDetection(
                BlinkType.BOTH,
                bothBlinkValue,
                bothThreshold,
                currentTime
            )
        ) {
            triggeredGesture = FaceGesture.DOUBLE_BLINK_BOTH
        }

        // 處理左眼連續眨眼（左眼閉，右眼開）
        // 只有當右眼明顯睜開時才算左眼單獨眨眼
        if (rightBlink < 0.3f) {  // 右眼必須睜開
            if (processBlinkPeakDetection(
                    BlinkType.LEFT,
                    leftBlink,
                    leftThreshold,
                    currentTime
                )
            ) {
                triggeredGesture = FaceGesture.DOUBLE_BLINK_LEFT
            }
        }

        // 處理右眼連續眨眼（右眼閉，左眼開）
        if (leftBlink < 0.3f) {  // 左眼必須睜開
            if (processBlinkPeakDetection(
                    BlinkType.RIGHT,
                    rightBlink,
                    rightThreshold,
                    currentTime
                )
            ) {
                triggeredGesture = FaceGesture.DOUBLE_BLINK_RIGHT
            }
        }

        return triggeredGesture
    }

    /**
     * 使用山峰偵測處理眨眼狀態機
     *
     * 山峰偵測邏輯：
     * ```
     *      峰值 (peakValue)
     *        ╭───╮
     *       ╱     ╲
     * ─────╱───────╲───── 閾值 (threshold)
     *     ╱         ╲
     * ───╱───────────╲─── 基準線 (baseline)
     *    ↑           ↑
     *   開始        結束
     *   (closeStartTime)  (有效眨眼！)
     * ```
     *
     * @param blinkType 眨眼類型
     * @param blinkValue 眨眼數值 (0.0 ~ 1.0)
     * @param threshold 觸發閾值
     * @param currentTime 當前時間
     * @return true 如果偵測到連續眨眼（雙擊）
     */
    private fun processBlinkPeakDetection(
        blinkType: BlinkType,
        blinkValue: Float,
        threshold: Float,
        currentTime: Long
    ): Boolean {
        val stateData = doubleBlinkStates[blinkType]!!
        var triggered = false

        // 使用個人化的 baseline（從表情校正載入）
        val baseline = getBlinkBaseline(blinkType)
        val minPeakValue = GestureThresholds.MIN_PEAK_VALUE
        val minCloseDuration = GestureThresholds.MIN_BLINK_CLOSE_DURATION_MS

        // 判斷當前眼睛狀態
        val isAboveThreshold = blinkValue >= threshold
        val isBelowBaseline = blinkValue < baseline

        when (stateData.state) {
            BlinkState.IDLE -> {
                // 等待眼睛開始閉上
                if (isAboveThreshold && !stateData.wasAboveThreshold) {
                    // 數值剛超過閾值，開始追蹤山峰
                    stateData.state = BlinkState.CLOSING
                    stateData.closeStartTime = currentTime
                    stateData.peakValue = blinkValue
                }
            }

            BlinkState.CLOSING -> {
                // 眼睛正在閉上，追蹤峰值
                if (blinkValue > stateData.peakValue) {
                    stateData.peakValue = blinkValue
                }

                if (isBelowBaseline) {
                    // 眼睛睜開了，檢查是否為有效眨眼
                    val closeDuration = currentTime - stateData.closeStartTime

                    if (closeDuration >= minCloseDuration && stateData.peakValue >= minPeakValue) {
                        // 這是一次有效的眨眼！
                        // 進入等待第二次眨眼的狀態
                        stateData.state = BlinkState.FIRST_BLINK_COMPLETE
                        stateData.firstBlinkEndTime = currentTime
                    } else {
                        // 持續時間太短或峰值不夠，視為噪音
                        stateData.state = BlinkState.IDLE
                    }
                    // 重置峰值追蹤
                    stateData.peakValue = 0f
                    stateData.closeStartTime = 0L
                }
            }

            BlinkState.FIRST_BLINK_COMPLETE -> {
                // 第一次眨眼完成，等待第二次
                val timeSinceFirstBlink = currentTime - stateData.firstBlinkEndTime

                when {
                    timeSinceFirstBlink > GestureThresholds.DOUBLE_BLINK_WINDOW_MS -> {
                        // 超過時間窗口，重置
                        stateData.state = BlinkState.IDLE
                        stateData.firstBlinkEndTime = 0L
                    }
                    isAboveThreshold && !stateData.wasAboveThreshold &&
                            timeSinceFirstBlink >= GestureThresholds.DOUBLE_BLINK_MIN_INTERVAL_MS -> {
                        // 在時間窗口內，開始第二次眨眼
                        stateData.state = BlinkState.SECOND_CLOSING
                        stateData.closeStartTime = currentTime
                        stateData.peakValue = blinkValue
                    }
                }
            }

            BlinkState.SECOND_CLOSING -> {
                // 第二次眨眼中
                val timeSinceFirstBlink = currentTime - stateData.firstBlinkEndTime

                // 追蹤峰值
                if (blinkValue > stateData.peakValue) {
                    stateData.peakValue = blinkValue
                }

                when {
                    timeSinceFirstBlink > GestureThresholds.DOUBLE_BLINK_WINDOW_MS -> {
                        // 超時，重置
                        stateData.state = BlinkState.IDLE
                        stateData.firstBlinkEndTime = 0L
                        stateData.peakValue = 0f
                        stateData.closeStartTime = 0L
                    }
                    isBelowBaseline -> {
                        // 第二次眨眼結束，檢查是否有效
                        val closeDuration = currentTime - stateData.closeStartTime

                        if (closeDuration >= minCloseDuration && stateData.peakValue >= minPeakValue) {
                            // 第二次眨眼也是有效的！觸發連續眨眼
                            triggered = true

                            // 設定冷卻時間
                            val gesture = when (blinkType) {
                                BlinkType.LEFT -> FaceGesture.DOUBLE_BLINK_LEFT
                                BlinkType.RIGHT -> FaceGesture.DOUBLE_BLINK_RIGHT
                                BlinkType.BOTH -> FaceGesture.DOUBLE_BLINK_BOTH
                            }
                            gestureCooldowns[gesture] = currentTime
                        }

                        // 重置狀態
                        stateData.state = BlinkState.IDLE
                        stateData.firstBlinkEndTime = 0L
                        stateData.peakValue = 0f
                        stateData.closeStartTime = 0L
                    }
                }
            }
        }

        // 記錄本幀狀態，供下一幀使用
        stateData.wasAboveThreshold = isAboveThreshold

        return triggered
    }

    /**
     * 偵測所有觸發的手勢
     */
    private fun detectAllTriggeredGestures(blendshapes: Map<String, Float>): Set<FaceGesture> {
        val triggered = mutableSetOf<FaceGesture>()

        for (gesture in FaceGesture.entries) {
            if (gesture == FaceGesture.NONE || gesture == FaceGesture.DWELL) continue

            if (gestureThresholds.checkThreshold(gesture, blendshapes)) {
                // 檢查眼睛方向手勢是否應被處理
                if (eyeControlModeManager.shouldProcessGesture(gesture)) {
                    triggered.add(gesture)
                }
            }
        }

        return triggered
    }

    /**
     * 取得主要手勢（依優先順序）
     *
     * 優先順序：連續眨眼（最高，因為是明確意圖） > 嘴巴 > 眉毛 > 其他 > 眼睛方向 > 單次眨眼（最低，容易誤觸）
     */
    private fun getPrimaryGesture(gestures: Set<FaceGesture>): FaceGesture {
        if (gestures.isEmpty()) return FaceGesture.NONE

        // 優先順序：連續眨眼 > 嘴巴 > 眉毛 > 其他 > 眼睛方向 > 單次眨眼
        // 連續眨眼優先，因為它代表使用者的明確意圖
        // 單次眨眼放最後，因為容易被正常眨眼誤觸
        val priorityOrder = listOf(
            GestureCategory.EYE_DOUBLE_BLINK,  // 連續眨眼最優先
            GestureCategory.MOUTH,
            GestureCategory.EYEBROW,
            GestureCategory.OTHER,
            GestureCategory.EYE_DIRECTION,
            GestureCategory.EYE_BLINK          // 單次眨眼優先度最低
        )

        for (category in priorityOrder) {
            val gestureInCategory = gestures.find { it.category == category }
            if (gestureInCategory != null) {
                return gestureInCategory
            }
        }

        return gestures.first()
    }

    /**
     * 處理瞬間觸發手勢
     */
    private fun handleInstantGesture(gesture: FaceGesture) {
        // 清除持續手勢
        if (lastContinuousGesture != null) {
            lastContinuousGesture = null
            _continuousGestureFlow.value = null
        }

        // 防抖動檢查
        if (canTriggerInstantGesture(gesture)) {
            gestureCooldowns[gesture] = System.currentTimeMillis()
            _gestureFlow.tryEmit(gesture)
        }
    }

    /**
     * 處理持續觸發手勢
     */
    private fun handleContinuousGesture(gesture: FaceGesture) {
        // 記錄眼睛方向活動（重置自動退出計時器）
        if (gesture.category == GestureCategory.EYE_DIRECTION) {
            eyeControlModeManager.recordActivity()
        }

        // 更新持續手勢狀態
        _continuousGestureFlow.value = gesture

        // 如果是新的持續手勢，發出開始事件
        if (lastContinuousGesture != gesture) {
            lastContinuousGesture = gesture
            _gestureFlow.tryEmit(gesture)
        }
    }

    /**
     * 處理無手勢狀態
     */
    private fun handleNoGesture() {
        if (lastContinuousGesture != null) {
            lastContinuousGesture = null
            _continuousGestureFlow.value = null
        }
    }

    /**
     * 檢查 INSTANT 手勢是否可以觸發（冷卻時間檢查）
     */
    private fun canTriggerInstantGesture(gesture: FaceGesture): Boolean {
        val lastTrigger = gestureCooldowns[gesture] ?: 0L
        return System.currentTimeMillis() - lastTrigger >= COOLDOWN_DURATION
    }

    /**
     * 設定冷卻時間
     */
    fun setCooldownDuration(duration: Long) {
        // 可透過設定調整
    }

    /**
     * 取得關鍵 blendshapes 列表（供測試畫面使用）
     */
    fun getKeyBlendshapes(): List<String> = KEY_BLENDSHAPES

    /**
     * 重置 Blendshape 過濾器
     * 在校正或重新開始追蹤時呼叫
     */
    fun resetBlendshapeFilter() {
        blendshapeFilter.reset()
    }

    /**
     * 更新 Blendshape 過濾器配置
     */
    fun updateBlendshapeFilterConfig(config: BlendshapeFilterConfig) {
        blendshapeFilter.updateConfig(config)
    }

    /**
     * 取得目前 Blendshape 過濾器配置
     */
    fun getBlendshapeFilterConfig(): BlendshapeFilterConfig = blendshapeFilter.getConfig()
}
