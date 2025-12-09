package com.example.facenavi.core.dwell

import com.example.facenavi.domain.model.CursorPosition
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.sqrt

@Singleton
class DwellDetector @Inject constructor() {

    // Configuration parameters (can be updated from settings)
    var dwellTimeMillis: Long = 1000L
    var dwellRadiusPx: Float = 80f  // 增大容許範圍
    var enabled: Boolean = true

    private var anchorPosition: CursorPosition? = null
    private var dwellStartTime: Long = 0L

    private val _dwellState = MutableStateFlow(DwellState.IDLE)
    val dwellState: StateFlow<DwellState> = _dwellState

    private val _dwellProgress = MutableStateFlow(0f)
    val dwellProgress: StateFlow<Float> = _dwellProgress

    // 觸發事件 Flow（使用 SharedFlow 確保每次觸發都能被收到）
    private val _dwellTriggered = MutableSharedFlow<CursorPosition>(
        replay = 0,
        extraBufferCapacity = 16
    )
    val dwellTriggered: SharedFlow<CursorPosition> = _dwellTriggered

    fun onCursorMoved(position: CursorPosition) {
        if (!enabled) {
            reset()
            return
        }

        val now = System.currentTimeMillis()
        val anchor = anchorPosition

        if (anchor == null || distanceTo(anchor, position) > dwellRadiusPx) {
            // Outside radius or first position, reset anchor
            anchorPosition = position
            dwellStartTime = now
            _dwellState.value = DwellState.IDLE
            _dwellProgress.value = 0f
        } else {
            // Within radius, calculate progress
            val elapsed = now - dwellStartTime
            val progress = (elapsed.toFloat() / dwellTimeMillis).coerceIn(0f, 1f)
            _dwellProgress.value = progress

            if (progress >= 1f && _dwellState.value != DwellState.TRIGGERED) {
                android.util.Log.d("FaceNavi", "DwellDetector: TRIGGERED at (${position.x}, ${position.y})")
                _dwellState.value = DwellState.TRIGGERED
                // 發送觸發事件
                _dwellTriggered.tryEmit(position)
                // 重置以準備下一次觸發
                reset()
            } else if (progress > 0f) {
                _dwellState.value = DwellState.HOVERING
            }
        }
    }

    fun reset() {
        anchorPosition = null
        dwellStartTime = 0L
        _dwellState.value = DwellState.IDLE
        _dwellProgress.value = 0f
    }

    private fun distanceTo(p1: CursorPosition, p2: CursorPosition): Float {
        val dx = p2.x - p1.x
        val dy = p2.y - p1.y
        return sqrt(dx * dx + dy * dy)
    }

    fun updateSettings(enabled: Boolean, timeMs: Long, radiusPx: Float) {
        this.enabled = enabled
        this.dwellTimeMillis = timeMs
        this.dwellRadiusPx = radiusPx
        if (!enabled) {
            reset()
        }
    }
}
