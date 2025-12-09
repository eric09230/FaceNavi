package com.example.facenavi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.core.cursor.CursorController
import com.example.facenavi.data.repository.SettingsRepository
import com.example.facenavi.domain.model.CalibrationData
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
     * Toast message for user feedback
     */
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    /**
     * Recenter the cursor to the current head position.
     * This sets the current head pose as the new center point.
     */
    fun recenterCursor() {
        cursorController.recenterToCurrentPose()
        _toastMessage.value = "已重設中心點"
    }
}
