package com.example.facenavi.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.core.cursor.CursorController
import com.example.facenavi.data.repository.SettingsRepository
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.domain.model.UserSettings
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val cursorController: CursorController
) : ViewModel() {

    val settings: StateFlow<UserSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = UserSettings()
        )

    val calibration: StateFlow<CalibrationData> = settingsRepository.calibrationFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = CalibrationData.DEFAULT
        )

    val hasCustomProfile: StateFlow<Boolean> = settingsRepository.hasCustomProfileFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    // 提示訊息狀態
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    fun updateSensitivityX(value: Float) {
        viewModelScope.launch {
            settingsRepository.updateSensitivity(
                x = value,
                y = settings.value.sensitivityY
            )
        }
    }

    fun updateSensitivityY(value: Float) {
        viewModelScope.launch {
            settingsRepository.updateSensitivity(
                x = settings.value.sensitivityX,
                y = value
            )
        }
    }

    fun updateSmoothing(value: Float) {
        viewModelScope.launch {
            settingsRepository.updateSmoothingFactor(value)
        }
    }

    fun updateCustomSensitivityEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateCustomSensitivityEnabled(enabled)
        }
    }

    fun recenterCursor() {
        cursorController.recenterToCurrentPose()
    }

    /**
     * 儲存當前設定為「我的設定」
     */
    fun saveAsCustomProfile() {
        viewModelScope.launch {
            settingsRepository.saveCurrentAsCustomProfile()
            _toastMessage.value = "已儲存為我的設定"
        }
    }

    /**
     * 載入「我的設定」
     */
    fun loadCustomProfile() {
        viewModelScope.launch {
            settingsRepository.loadCustomProfile()
            _toastMessage.value = "已載入我的設定"
        }
    }

    /**
     * 重置為系統預設值
     */
    fun resetToDefaults() {
        viewModelScope.launch {
            settingsRepository.resetToSystemDefaults()
            _toastMessage.value = "已重置為預設值"
        }
    }

    /**
     * 舊的重置方法 - 保留向後兼容，但改為呼叫新方法
     */
    fun resetSettings() {
        resetToDefaults()
    }
}
