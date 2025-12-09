package com.example.facenavi.ui.calibration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.core.calibration.ExpressionPeakDetector
import com.example.facenavi.core.calibration.MultiBlendshapePeakDetector
import com.example.facenavi.core.gesture.GestureProcessor
import com.example.facenavi.core.gesture.GestureThresholds
import com.example.facenavi.data.repository.ExpressionCalibrationRepository
import com.example.facenavi.domain.model.CalibrationItem
import com.example.facenavi.domain.model.ExpressionCalibrationMode
import com.example.facenavi.domain.model.ExpressionCalibrationState
import com.example.facenavi.domain.model.ExpressionCalibrationProfile
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureCalibrationResult
import com.example.facenavi.domain.model.PeakDetectorStatus
import com.example.facenavi.domain.model.PeakSample
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 表情校正 ViewModel
 *
 * 負責管理整個校正流程，包括：
 * 1. 放鬆狀態採集 (10 秒)
 * 2. 各表情的峰值採集 (每個 5 次)
 * 3. 閾值計算和儲存
 *
 * 二次開發指南：
 * 1. 修改校正流程：調整 startCalibration() 和各階段方法
 * 2. 修改閾值計算：調整 calculateAndSaveResult()
 * 3. 新增校正項目：在 CalibrationItem 新增項目
 */
@HiltViewModel
class ExpressionCalibrationViewModel @Inject constructor(
    private val repository: ExpressionCalibrationRepository,
    private val gestureProcessor: GestureProcessor,
    private val gestureThresholds: GestureThresholds
) : ViewModel() {

    // ==================== 狀態 ====================

    private val _state = MutableStateFlow<ExpressionCalibrationState>(ExpressionCalibrationState.Intro)
    val state: StateFlow<ExpressionCalibrationState> = _state.asStateFlow()

    private val _currentBlendshapes = MutableStateFlow<Map<String, Float>>(emptyMap())
    val currentBlendshapes: StateFlow<Map<String, Float>> = _currentBlendshapes.asStateFlow()

    private val _hasExistingCalibration = MutableStateFlow(false)
    val hasExistingCalibration: StateFlow<Boolean> = _hasExistingCalibration.asStateFlow()

    private val _existingProfile = MutableStateFlow<ExpressionCalibrationProfile?>(null)
    val existingProfile: StateFlow<ExpressionCalibrationProfile?> = _existingProfile.asStateFlow()

    // ==================== 內部狀態 ====================

    private var calibrationMode: ExpressionCalibrationMode = ExpressionCalibrationMode.FULL
    private var selectedItems: List<CalibrationItem> = emptyList()
    private var currentItemIndex: Int = 0

    // Baseline 採集
    private var baselineJob: Job? = null
    private var baselineStartTime: Long = 0
    private val baselineSamples = mutableListOf<Map<String, Float>>()
    private var collectedBaseline: Map<String, Float> = emptyMap()

    // 峰值偵測
    private var peakDetector: ExpressionPeakDetector? = null
    private var multiPeakDetector: MultiBlendshapePeakDetector? = null
    private val collectedPeaks = mutableListOf<PeakSample>()

    // 校正結果
    private val calibrationResults = mutableMapOf<FaceGesture, GestureCalibrationResult>()

    // Blendshapes 訂閱
    private var blendshapesJob: Job? = null

    companion object {
        const val BASELINE_DURATION_SECONDS = 10f
        const val REQUIRED_PEAKS = 5
    }

    init {
        loadExistingCalibration()
        startBlendshapesCollection()
    }

    private fun loadExistingCalibration() {
        viewModelScope.launch {
            repository.profileFlow.collect { profile ->
                _existingProfile.value = profile
                _hasExistingCalibration.value = profile != null
            }
        }
    }

    private fun startBlendshapesCollection() {
        blendshapesJob?.cancel()
        blendshapesJob = viewModelScope.launch {
            gestureProcessor.blendshapesFlow.collect { blendshapes ->
                _currentBlendshapes.value = blendshapes
                processBlendshapes(blendshapes)
            }
        }
    }

    // ==================== 公開方法 ====================

    /**
     * 開始完整校正
     */
    fun startFullCalibration() {
        calibrationMode = ExpressionCalibrationMode.FULL
        selectedItems = listOf(CalibrationItem.BASELINE) + CalibrationItem.getGestureItems()
        currentItemIndex = 0
        calibrationResults.clear()

        startBaselineCapture()
    }

    /**
     * 開始選擇性校正
     *
     * @param items 使用者選擇的項目
     * @param includeBaseline 是否重新採集 baseline
     */
    fun startSelectiveCalibration(items: List<CalibrationItem>, includeBaseline: Boolean) {
        calibrationMode = ExpressionCalibrationMode.SELECTIVE
        selectedItems = if (includeBaseline) {
            listOf(CalibrationItem.BASELINE) + items.filter { it != CalibrationItem.BASELINE }
        } else {
            items.filter { it != CalibrationItem.BASELINE }
        }
        currentItemIndex = 0
        calibrationResults.clear()

        // 如果不包含 baseline，使用現有的
        if (!includeBaseline) {
            viewModelScope.launch {
                collectedBaseline = repository.getBaseline()
                if (selectedItems.isNotEmpty()) {
                    startGestureCapture(selectedItems.first())
                }
            }
        } else {
            startBaselineCapture()
        }
    }

    /**
     * 跳過當前項目
     */
    fun skipCurrentItem() {
        val currentState = _state.value
        if (currentState is ExpressionCalibrationState.GestureCapture) {
            // 建立跳過的結果
            val result = GestureCalibrationResult(
                gesture = currentState.item.gesture,
                primaryBlendshape = currentState.item.gesture.requiredBlendshapes.firstOrNull() ?: "",
                baselineValue = 0f,
                peakSamples = emptyList(),
                calculatedThreshold = currentState.item.gesture.defaultThreshold,
                isSkipped = true
            )
            calibrationResults[currentState.item.gesture] = result

            moveToNextItem()
        }
    }

    /**
     * 重做當前項目
     */
    fun redoCurrentItem() {
        val currentState = _state.value
        if (currentState is ExpressionCalibrationState.GestureCapture) {
            collectedPeaks.clear()
            peakDetector?.reset()
            multiPeakDetector?.reset()

            _state.value = currentState.copy(
                collectedPeaks = emptyList(),
                peakDetectorStatus = PeakDetectorStatus.WAITING
            )
        }
    }

    /**
     * 取消校正
     */
    fun cancelCalibration() {
        baselineJob?.cancel()
        _state.value = ExpressionCalibrationState.Intro
    }

    /**
     * 取得校正項目列表（供選擇畫面使用）
     */
    fun getCalibrationItems(): List<CalibrationItem> = CalibrationItem.getGestureItems()

    /**
     * 套用校正結果到系統
     */
    fun applyCalibration() {
        val profile = (_state.value as? ExpressionCalibrationState.Complete)?.profile ?: return

        viewModelScope.launch {
            // 儲存到 Repository
            repository.saveProfile(profile)

            // 套用閾值到 GestureThresholds
            profile.getAllThresholds().forEach { (gesture, threshold) ->
                gestureThresholds.setThreshold(gesture, threshold)
            }

            // 通知 GestureProcessor 重新載入個人化 baseline
            // 這樣山峰偵測（連續眨眼）會使用校正後的 baseline
            gestureProcessor.reloadPersonalizedBaseline()
        }
    }

    // ==================== 內部方法 ====================

    /**
     * 開始 Baseline 採集
     */
    private fun startBaselineCapture() {
        baselineSamples.clear()
        baselineStartTime = System.currentTimeMillis()

        _state.value = ExpressionCalibrationState.BaselineCapture(
            elapsedSeconds = 0f,
            totalSeconds = BASELINE_DURATION_SECONDS
        )

        baselineJob?.cancel()
        baselineJob = viewModelScope.launch {
            while (true) {
                delay(100) // 每 100ms 更新一次

                val elapsed = (System.currentTimeMillis() - baselineStartTime) / 1000f

                if (elapsed >= BASELINE_DURATION_SECONDS) {
                    // 採集完成
                    finishBaselineCapture()
                    break
                } else {
                    _state.value = ExpressionCalibrationState.BaselineCapture(
                        elapsedSeconds = elapsed,
                        totalSeconds = BASELINE_DURATION_SECONDS,
                        currentBlendshapes = _currentBlendshapes.value
                    )
                }
            }
        }
    }

    /**
     * 完成 Baseline 採集
     */
    private fun finishBaselineCapture() {
        // 計算每個 blendshape 的 baseline 值
        // 使用「平均值 + 小邊距」策略，而非 MAX
        //
        // 原因：
        // 1. 有些人天生臉部特徵會讓某些 blendshapes 偏高（如嘴唇較突）
        // 2. 使用 MAX 會讓這些人的閾值設得過高，導致難以觸發
        // 3. 平均值更能代表真正的放鬆狀態
        // 4. 加一個小邊距 (0.03) 來過濾微小抖動
        val allBlendshapes = baselineSamples.flatMap { it.keys }.toSet()
        collectedBaseline = allBlendshapes.associateWith { name ->
            val values = baselineSamples.mapNotNull { it[name] }
            if (values.isEmpty()) {
                0f
            } else {
                // 使用平均值 + 小邊距
                val average = values.average().toFloat()
                val safetyMargin = 0.03f
                average + safetyMargin
            }
        }

        // 移動到第一個表情項目
        val gestureItems = selectedItems.filter { it != CalibrationItem.BASELINE }
        if (gestureItems.isNotEmpty()) {
            currentItemIndex = 0
            startGestureCapture(gestureItems.first())
        } else {
            finishCalibration()
        }
    }

    /**
     * 開始表情採集
     */
    private fun startGestureCapture(item: CalibrationItem) {
        collectedPeaks.clear()

        val gesture = item.gesture
        val blendshapes = gesture.requiredBlendshapes

        // 取得 baseline 值
        val baselineValue = if (blendshapes.size == 1) {
            collectedBaseline[blendshapes.first()] ?: 0f
        } else {
            blendshapes.map { collectedBaseline[it] ?: 0f }.average().toFloat()
        }

        // 建立峰值偵測器
        if (blendshapes.size == 1) {
            peakDetector = ExpressionPeakDetector.forGesture(gesture, baselineValue)
            multiPeakDetector = null
        } else {
            peakDetector = null
            multiPeakDetector = MultiBlendshapePeakDetector(
                blendshapeNames = blendshapes,
                baselineValues = collectedBaseline
            )
        }

        val gestureItems = selectedItems.filter { it != CalibrationItem.BASELINE }
        val itemIndex = gestureItems.indexOf(item)

        _state.value = ExpressionCalibrationState.GestureCapture(
            item = item,
            itemIndex = itemIndex,
            totalItems = gestureItems.size,
            collectedPeaks = emptyList(),
            peakDetectorStatus = PeakDetectorStatus.WAITING
        )
    }

    /**
     * 處理 Blendshapes 更新
     */
    private fun processBlendshapes(blendshapes: Map<String, Float>) {
        val currentState = _state.value

        when (currentState) {
            is ExpressionCalibrationState.BaselineCapture -> {
                // 收集 baseline 樣本
                baselineSamples.add(blendshapes)
            }

            is ExpressionCalibrationState.GestureCapture -> {
                val timestamp = System.currentTimeMillis()

                // 使用峰值偵測器
                val peak = if (peakDetector != null) {
                    val blendshapeName = currentState.item.gesture.requiredBlendshapes.first()
                    val value = blendshapes[blendshapeName] ?: 0f
                    peakDetector!!.feed(value, timestamp)
                } else {
                    multiPeakDetector?.feed(blendshapes, timestamp)
                }

                // 如果偵測到峰值
                if (peak != null) {
                    collectedPeaks.add(peak)

                    val newState = currentState.copy(
                        collectedPeaks = collectedPeaks.toList(),
                        currentBlendshapes = blendshapes,
                        peakDetectorStatus = PeakDetectorStatus.CAPTURED
                    )
                    _state.value = newState

                    // 檢查是否採集完成
                    if (collectedPeaks.size >= REQUIRED_PEAKS) {
                        calculateAndSaveResult(currentState.item)
                        moveToNextItem()
                    }
                } else {
                    // 更新狀態
                    val status = peakDetector?.status ?: multiPeakDetector?.status ?: PeakDetectorStatus.WAITING
                    _state.value = currentState.copy(
                        currentBlendshapes = blendshapes,
                        peakDetectorStatus = status
                    )
                }
            }

            else -> {
                // 其他狀態不處理
            }
        }
    }

    /**
     * 計算並儲存校正結果
     */
    private fun calculateAndSaveResult(item: CalibrationItem) {
        val gesture = item.gesture
        val blendshapes = gesture.requiredBlendshapes
        val primaryBlendshape = blendshapes.first()

        val baselineValue = if (blendshapes.size == 1) {
            collectedBaseline[primaryBlendshape] ?: 0f
        } else {
            blendshapes.map { collectedBaseline[it] ?: 0f }.average().toFloat()
        }

        val peakValues = collectedPeaks.map { it.value }
        val threshold = GestureCalibrationResult.calculateThreshold(
            baselineValue = baselineValue,
            peakSamples = peakValues
        )

        val result = GestureCalibrationResult(
            gesture = gesture,
            primaryBlendshape = primaryBlendshape,
            baselineValue = baselineValue,
            peakSamples = collectedPeaks.toList(),
            calculatedThreshold = threshold,
            isSkipped = false
        )

        calibrationResults[gesture] = result
    }

    /**
     * 移動到下一個項目
     */
    private fun moveToNextItem() {
        val gestureItems = selectedItems.filter { it != CalibrationItem.BASELINE }

        val currentState = _state.value as? ExpressionCalibrationState.GestureCapture ?: return
        val nextIndex = currentState.itemIndex + 1

        if (nextIndex < gestureItems.size) {
            currentItemIndex = nextIndex
            startGestureCapture(gestureItems[nextIndex])
        } else {
            finishCalibration()
        }
    }

    /**
     * 完成校正
     */
    private fun finishCalibration() {
        val profile = ExpressionCalibrationProfile(
            baselineSnapshot = collectedBaseline,
            gestureCalibrations = calibrationResults.toMap(),
            calibratedAt = System.currentTimeMillis()
        )

        _state.value = ExpressionCalibrationState.Complete(profile)

        // 自動儲存並套用
        viewModelScope.launch {
            repository.saveProfile(profile)

            // 套用閾值
            profile.getAllThresholds().forEach { (gesture, threshold) ->
                gestureThresholds.setThreshold(gesture, threshold)
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        baselineJob?.cancel()
        blendshapesJob?.cancel()
    }
}
