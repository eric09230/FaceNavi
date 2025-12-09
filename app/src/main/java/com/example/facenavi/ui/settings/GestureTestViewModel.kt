package com.example.facenavi.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.core.gesture.GestureProcessor
import com.example.facenavi.data.repository.GestureMappingRepository
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GestureTestViewModel @Inject constructor(
    private val gestureProcessor: GestureProcessor,
    private val mappingRepository: GestureMappingRepository
) : ViewModel() {

    // 即時 blendshapes 數值
    val blendshapes: StateFlow<Map<String, Float>> = gestureProcessor.blendshapesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyMap()
        )

    // 當前偵測到的手勢
    val currentGesture: StateFlow<FaceGesture> = gestureProcessor.currentGestureFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = FaceGesture.NONE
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
    }

    // 取得關鍵 blendshapes 列表
    fun getKeyBlendshapes(): List<String> = gestureProcessor.getKeyBlendshapes()

    // 清除歷史記錄
    fun clearHistory() {
        _recentGestures.value = emptyList()
    }

    data class GestureHistoryItem(
        val gesture: FaceGesture,
        val action: SystemAction,
        val timestamp: Long
    )
}
