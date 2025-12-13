package com.example.facenavi.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.core.gesture.GestureProcessor
import com.example.facenavi.core.gesture.GestureThresholds
import com.example.facenavi.core.vision.FaceDetector
import com.example.facenavi.data.repository.GestureMappingRepository
import com.example.facenavi.data.source.camera.CameraSource
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GestureTestViewModel @Inject constructor(
    application: Application,
    private val gestureProcessor: GestureProcessor,
    private val mappingRepository: GestureMappingRepository,
    private val cameraSource: CameraSource,
    private val faceDetector: FaceDetector,
    private val gestureThresholds: GestureThresholds
) : AndroidViewModel(application) {

    // 即時 blendshapes 數值
    val blendshapes: StateFlow<Map<String, Float>> = gestureProcessor.blendshapesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    // 即時 blendshapes 數值（按數值由高到低排序）
    val sortedBlendshapes: StateFlow<List<Pair<String, Float>>> = gestureProcessor.blendshapesFlow
        .map { blendshapes ->
            blendshapes.entries
                .sortedByDescending { it.value }
                .map { it.key to it.value }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 當前偵測到的手勢
    val currentGesture: StateFlow<FaceGesture> = gestureProcessor.currentGestureFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FaceGesture.NONE
        )

    // 所有同時偵測到的手勢
    val detectedGestures: StateFlow<Set<FaceGesture>> = gestureProcessor.detectedGesturesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptySet()
        )

    // 手勢映射列表
    val mappings: StateFlow<List<GestureMapping>> = mappingRepository.mappingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 最近觸發的手勢歷史
    private val _recentGestures = MutableStateFlow<List<GestureHistoryItem>>(emptyList())
    val recentGestures: StateFlow<List<GestureHistoryItem>> = _recentGestures.asStateFlow()

    // 獨立相機是否運作中
    private val _isTestCameraRunning = MutableStateFlow(false)
    val isTestCameraRunning: StateFlow<Boolean> = _isTestCameraRunning.asStateFlow()

    // 檢查是否有臉部追蹤數據進入
    private val _hasData = MutableStateFlow(false)
    val hasData: StateFlow<Boolean> = _hasData.asStateFlow()

    // 觸發閾值顯示用（預設 0.5）
    val triggerThreshold: Float
        get() = gestureThresholds.getThreshold(FaceGesture.BLINK_BOTH)

    init {
        // 監聽手勢觸發事件
        viewModelScope.launch {
            gestureProcessor.gestureFlow.collect { gesture ->
                val mappingsList = mappings.value
                val action = mappingRepository.getActionForGesture(gesture, mappingsList)

                val historyItem = GestureHistoryItem(
                    gesture = gesture,
                    action = action,
                    timestamp = System.currentTimeMillis()
                )

                // 保留最近 10 筆記錄
                _recentGestures.value = (listOf(historyItem) + _recentGestures.value).take(10)
            }
        }

        // 監聽 blendshapes 來判斷是否有數據
        viewModelScope.launch {
            gestureProcessor.blendshapesFlow.collect { data ->
                _hasData.value = data.isNotEmpty()
            }
        }
    }

    /**
     * 啟動獨立測試相機
     * 當 OverlayService 未運行時，可以獨立啟動相機進行手勢測試
     */
    fun startTestCamera(lifecycleOwner: androidx.lifecycle.LifecycleOwner) {
        if (_isTestCameraRunning.value) return

        android.util.Log.d("FaceNavi", "GestureTestViewModel: Starting test camera")

        // 啟動相機
        cameraSource.start(lifecycleOwner, 30)

        // 相機 -> 臉部偵測 -> 手勢處理
        viewModelScope.launch {
            cameraSource.frameFlow.collect { (bitmap, timestamp) ->
                faceDetector.processImage(bitmap, timestamp)
            }
        }

        viewModelScope.launch {
            faceDetector.faceDataFlow.collect { faceData ->
                faceData?.let {
                    gestureProcessor.processGesture(it)
                }
            }
        }

        _isTestCameraRunning.value = true
        android.util.Log.d("FaceNavi", "GestureTestViewModel: Test camera started")
    }

    /**
     * 停止獨立測試相機
     */
    fun stopTestCamera() {
        if (!_isTestCameraRunning.value) return

        android.util.Log.d("FaceNavi", "GestureTestViewModel: Stopping test camera")
        cameraSource.stop()
        _isTestCameraRunning.value = false
        _hasData.value = false
    }

    // 取得關鍵 blendshapes 列表
    fun getKeyBlendshapes(): List<String> = gestureProcessor.getKeyBlendshapes()

    // 清除歷史記錄
    fun clearHistory() {
        _recentGestures.value = emptyList()
    }

    override fun onCleared() {
        super.onCleared()
        // 確保退出時停止相機
        if (_isTestCameraRunning.value) {
            stopTestCamera()
        }
    }

    data class GestureHistoryItem(
        val gesture: FaceGesture,
        val action: SystemAction,
        val timestamp: Long
    )
}
