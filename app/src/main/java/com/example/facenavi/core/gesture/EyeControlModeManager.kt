package com.example.facenavi.core.gesture

import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureCategory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 眼睛控制模式管理器
 *
 * 眼睛方向類手勢（LOOK_UP, LOOK_DOWN, LOOK_LEFT, LOOK_RIGHT, SQUINT, WIDE_EYES）
 * 需要先進入「眼睛控制模式」才會被處理，以避免日常眼球運動誤觸發。
 *
 * 二次開發指南：
 * 1. 進入模式：呼叫 toggle() 或 enter()
 * 2. 離開模式：再次 toggle()、呼叫 exit()、或等待 AUTO_EXIT_DELAY 秒無活動
 * 3. 檢查手勢是否需要模式：isEyeDirectionGesture(gesture)
 * 4. 檢查手勢是否應被處理：shouldProcessGesture(gesture)
 *
 * 設計考量：
 * - 皺鼻 (NOSE_WRINKLE) 作為預設切換觸發
 * - 3 秒無眼睛方向手勢自動退出
 * - 進入/離開時會通知 UI 更新游標樣式
 */
@Singleton
class EyeControlModeManager @Inject constructor() {

    private val scope = CoroutineScope(Dispatchers.Main)

    // 模式狀態
    private val _isActive = MutableStateFlow(false)
    val isActive: StateFlow<Boolean> = _isActive.asStateFlow()

    // 模式事件（用於通知 UI）
    private val _modeEvent = MutableStateFlow<ModeEvent>(ModeEvent.Idle)
    val modeEvent: StateFlow<ModeEvent> = _modeEvent.asStateFlow()

    // 自動退出計時器
    private var autoExitJob: Job? = null

    // 上次活動時間
    private var lastActivityTime = 0L

    /**
     * 切換眼睛控制模式
     */
    fun toggle() {
        if (_isActive.value) {
            exit()
        } else {
            enter()
        }
    }

    /**
     * 進入眼睛控制模式
     */
    fun enter() {
        if (_isActive.value) return

        _isActive.value = true
        _modeEvent.value = ModeEvent.Entered
        lastActivityTime = System.currentTimeMillis()

        // 啟動自動退出計時器
        startAutoExitTimer()
    }

    /**
     * 離開眼睛控制模式
     */
    fun exit() {
        if (!_isActive.value) return

        _isActive.value = false
        _modeEvent.value = ModeEvent.Exited
        autoExitJob?.cancel()
        autoExitJob = null
    }

    /**
     * 記錄眼睛方向手勢活動（重置自動退出計時器）
     */
    fun recordActivity() {
        if (!_isActive.value) return

        lastActivityTime = System.currentTimeMillis()
        startAutoExitTimer()
    }

    /**
     * 檢查手勢是否為眼睛方向類（需要眼睛控制模式）
     */
    fun isEyeDirectionGesture(gesture: FaceGesture): Boolean {
        return gesture.category == GestureCategory.EYE_DIRECTION
    }

    /**
     * 檢查手勢是否應該被處理
     *
     * @return true 如果：
     *   - 手勢不是眼睛方向類，或
     *   - 手勢是眼睛方向類且眼睛控制模式已啟動
     */
    fun shouldProcessGesture(gesture: FaceGesture): Boolean {
        return if (isEyeDirectionGesture(gesture)) {
            _isActive.value
        } else {
            true
        }
    }

    /**
     * 處理可能的模式切換手勢
     * @return true 如果手勢被用於切換模式（不應再處理為一般手勢）
     */
    fun handlePotentialToggleGesture(gesture: FaceGesture): Boolean {
        if (gesture == TOGGLE_GESTURE) {
            toggle()
            return true
        }
        return false
    }

    private fun startAutoExitTimer() {
        autoExitJob?.cancel()
        autoExitJob = scope.launch {
            delay(AUTO_EXIT_DELAY)
            val timeSinceLastActivity = System.currentTimeMillis() - lastActivityTime
            if (timeSinceLastActivity >= AUTO_EXIT_DELAY) {
                exit()
            }
        }
    }

    /**
     * 清除事件（UI 處理完畢後呼叫）
     */
    fun clearEvent() {
        _modeEvent.value = ModeEvent.Idle
    }

    /**
     * 模式事件
     */
    sealed class ModeEvent {
        object Idle : ModeEvent()
        object Entered : ModeEvent()
        object Exited : ModeEvent()
    }

    companion object {
        // 自動退出延遲（毫秒）
        const val AUTO_EXIT_DELAY = 3000L

        // 用於切換模式的手勢
        val TOGGLE_GESTURE = FaceGesture.NOSE_WRINKLE

        // 眼睛方向手勢列表
        val EYE_DIRECTION_GESTURES = listOf(
            FaceGesture.LOOK_UP,
            FaceGesture.LOOK_DOWN,
            FaceGesture.LOOK_LEFT,
            FaceGesture.LOOK_RIGHT,
            FaceGesture.SQUINT,
            FaceGesture.WIDE_EYES
        )
    }
}
