package com.example.facenavi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.core.cursor.CursorController
import com.example.facenavi.data.repository.SettingsRepository
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.service.OverlayService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/**
 * ViewModel for the simplified Home screen.
 * Handles cursor recenter and provides calibration state.
 */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val cursorController: CursorController
) : ViewModel() {

    /**
     * Calibration data state - used to show calibration status
     */
    val calibration: StateFlow<CalibrationData> = settingsRepository.calibrationFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CalibrationData.DEFAULT
        )

    /**
     * Cursor enabled state - controls whether cursor is visible and tracking
     * Separate from service running state, allows gesture-only mode
     */
    val isCursorEnabled: StateFlow<Boolean> = OverlayService.cursorEnabledFlow

    /**
     * Toast message for user feedback
     */
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    /**
     * Toggle cursor visibility.
     * When disabled, gestures still work but cursor is hidden.
     */
    fun toggleCursor(enabled: Boolean) {
        OverlayService.cursorEnabledFlow.value = enabled
        _toastMessage.value = if (enabled) "游標已開啟" else "游標已關閉（手勢仍可使用）"
    }

    /**
     * Recenter the cursor to the current head position.
     * This sets the current head pose as the new center point.
     */
    fun recenterCursor() {
        cursorController.recenterToCurrentPose()
        _toastMessage.value = "已重設中心點"
    }

    // ============ 診斷模式 ============

    /**
     * 診斷模式狀態
     */
    private val _diagnosticMode = MutableStateFlow(false)
    val diagnosticMode: StateFlow<Boolean> = _diagnosticMode.asStateFlow()

    /**
     * 切換診斷模式
     * 啟用後，會在 logcat 輸出詳細的游標追蹤數據
     *
     * 使用方式:
     * 1. 啟用診斷模式
     * 2. adb logcat | grep "診斷"
     * 3. 觀察原始數據跳動量、當前所在區域等資訊
     */
    fun toggleDiagnosticMode() {
        val newValue = !_diagnosticMode.value
        _diagnosticMode.value = newValue
        cursorController.setDiagnosticMode(newValue)
        _toastMessage.value = if (newValue) {
            "診斷模式已啟用\n請用 adb logcat 查看「診斷」標籤"
        } else {
            "診斷模式已停用"
        }
    }

    /**
     * 檢查診斷模式是否啟用
     */
    fun isDiagnosticModeEnabled(): Boolean = _diagnosticMode.value
}
