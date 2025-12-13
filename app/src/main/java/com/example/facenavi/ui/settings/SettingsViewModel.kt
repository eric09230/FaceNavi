package com.example.facenavi.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.data.repository.SettingsRepository
import com.example.facenavi.core.cursor.DiscreteNavigationMode
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.domain.model.CameraFpsMode
import com.example.facenavi.domain.model.CursorControlMode
import com.example.facenavi.domain.model.MediaPipePreset
import com.example.facenavi.domain.model.SnappingConfig
import com.example.facenavi.domain.model.SnappingMode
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
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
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

    val snappingConfig: StateFlow<SnappingConfig> = settingsRepository.snappingConfigFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SnappingConfig.DEFAULT
        )

    val hasCustomProfile: StateFlow<Boolean> = settingsRepository.hasCustomProfileFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    // Toast message for user feedback
    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    fun toggleDwell(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateDwellSettings(
                enabled = enabled,
                timeMs = settings.value.dwellTimeMs,
                radiusPx = settings.value.dwellRadiusPx
            )
        }
    }

    fun updateDwellTime(timeMs: Long) {
        viewModelScope.launch {
            settingsRepository.updateDwellSettings(
                enabled = settings.value.dwellEnabled,
                timeMs = timeMs,
                radiusPx = settings.value.dwellRadiusPx
            )
        }
    }

    fun updateDwellRadius(radiusPx: Float) {
        viewModelScope.launch {
            settingsRepository.updateDwellSettings(
                enabled = settings.value.dwellEnabled,
                timeMs = settings.value.dwellTimeMs,
                radiusPx = radiusPx
            )
        }
    }

    fun clearCalibration() {
        viewModelScope.launch {
            settingsRepository.clearCalibration()
        }
    }

    fun toggleAcceleration(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateAccelerationSettings(
                enabled = enabled,
                strength = settings.value.accelerationStrength,
                threshold = settings.value.accelerationThreshold
            )
        }
    }

    fun updateAccelerationStrength(strength: Float) {
        viewModelScope.launch {
            settingsRepository.updateAccelerationSettings(
                enabled = settings.value.accelerationEnabled,
                strength = strength,
                threshold = settings.value.accelerationThreshold
            )
        }
    }

    fun updateAccelerationThreshold(threshold: Float) {
        viewModelScope.launch {
            settingsRepository.updateAccelerationSettings(
                enabled = settings.value.accelerationEnabled,
                strength = settings.value.accelerationStrength,
                threshold = threshold
            )
        }
    }

    fun updateRangeMultiplier(multiplier: Float) {
        viewModelScope.launch {
            settingsRepository.updateRangeMultiplier(multiplier)
        }
    }

    fun updateOffset(offsetX: Float, offsetY: Float) {
        viewModelScope.launch {
            settingsRepository.updateOffset(offsetX, offsetY)
        }
    }

    fun updateDirectionalSensitivity(up: Float, down: Float, left: Float, right: Float) {
        viewModelScope.launch {
            settingsRepository.updateDirectionalSensitivity(up, down, left, right)
        }
    }

    fun updateSensitivityUp(value: Float) {
        viewModelScope.launch {
            val current = calibration.value
            settingsRepository.updateDirectionalSensitivity(
                up = value,
                down = current.sensitivityDown,
                left = current.sensitivityLeft,
                right = current.sensitivityRight
            )
        }
    }

    fun updateSensitivityDown(value: Float) {
        viewModelScope.launch {
            val current = calibration.value
            settingsRepository.updateDirectionalSensitivity(
                up = current.sensitivityUp,
                down = value,
                left = current.sensitivityLeft,
                right = current.sensitivityRight
            )
        }
    }

    fun updateSensitivityLeft(value: Float) {
        viewModelScope.launch {
            val current = calibration.value
            settingsRepository.updateDirectionalSensitivity(
                up = current.sensitivityUp,
                down = current.sensitivityDown,
                left = value,
                right = current.sensitivityRight
            )
        }
    }

    fun updateSensitivityRight(value: Float) {
        viewModelScope.launch {
            val current = calibration.value
            settingsRepository.updateDirectionalSensitivity(
                up = current.sensitivityUp,
                down = current.sensitivityDown,
                left = current.sensitivityLeft,
                right = value
            )
        }
    }

    fun updateOffsetX(value: Float) {
        viewModelScope.launch {
            val current = calibration.value
            settingsRepository.updateOffset(value, current.offsetY)
        }
    }

    fun updateOffsetY(value: Float) {
        viewModelScope.launch {
            val current = calibration.value
            settingsRepository.updateOffset(current.offsetX, value)
        }
    }

    fun resetOffsetAndSensitivity() {
        viewModelScope.launch {
            settingsRepository.updateOffset(0f, 0f)
            settingsRepository.updateDirectionalSensitivity(1.4f, 1.0f, 1.0f, 1.0f)
        }
    }

    // ==================== 相機 FPS 設定 ====================

    fun updateCameraFpsMode(mode: CameraFpsMode) {
        viewModelScope.launch {
            settingsRepository.updateCameraFpsMode(mode)
        }
    }

    fun updateCustomFps(fps: Int, cameraMaxFps: Int = CameraFpsMode.MAX_FPS) {
        viewModelScope.launch {
            settingsRepository.updateCustomFps(fps, cameraMaxFps)
        }
    }

    fun updateCameraFpsSettings(mode: CameraFpsMode, customFps: Int = 30, cameraMaxFps: Int = CameraFpsMode.MAX_FPS) {
        viewModelScope.launch {
            settingsRepository.updateCameraFpsSettings(mode, customFps, cameraMaxFps)
        }
    }

    // ==================== 游標移動方式設定（互斥模式）====================

    /**
     * 切換游標移動方式（位置控制 vs 速度控制）
     * 這兩種模式互斥，切換時會自動啟用一個並停用另一個
     */
    fun setCursorMovementMode(mode: CursorMovementMode) {
        viewModelScope.launch {
            when (mode) {
                CursorMovementMode.POSITION -> {
                    // 啟用位置控制（回應曲線），停用速度控制
                    settingsRepository.updateResponseCurveSettings(
                        enabled = true,
                        deadZone = settings.value.responseCurveDeadZone,
                        precisionThreshold = settings.value.responseCurvePrecisionThreshold,
                        precisionSensitivity = settings.value.responseCurvePrecisionSensitivity,
                        fastMaxSensitivity = settings.value.responseCurveFastMaxSensitivity,
                        curveType = settings.value.responseCurveType
                    )
                    settingsRepository.updateVelocityControlEnabled(false)
                }
                CursorMovementMode.VELOCITY -> {
                    // 啟用速度控制，停用位置控制（回應曲線）
                    settingsRepository.updateVelocityControlEnabled(true)
                    settingsRepository.updateResponseCurveSettings(
                        enabled = false,
                        deadZone = settings.value.responseCurveDeadZone,
                        precisionThreshold = settings.value.responseCurvePrecisionThreshold,
                        precisionSensitivity = settings.value.responseCurvePrecisionSensitivity,
                        fastMaxSensitivity = settings.value.responseCurveFastMaxSensitivity,
                        curveType = settings.value.responseCurveType
                    )
                }
            }
        }
    }

    /**
     * 取得當前游標移動方式
     */
    fun getCurrentCursorMovementMode(): CursorMovementMode {
        return if (settings.value.velocityControlEnabled) {
            CursorMovementMode.VELOCITY
        } else {
            CursorMovementMode.POSITION
        }
    }

    // ==================== 響應曲線設定 ====================

    fun toggleResponseCurve(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateResponseCurveSettings(
                enabled = enabled,
                deadZone = settings.value.responseCurveDeadZone,
                precisionThreshold = settings.value.responseCurvePrecisionThreshold,
                precisionSensitivity = settings.value.responseCurvePrecisionSensitivity,
                fastMaxSensitivity = settings.value.responseCurveFastMaxSensitivity,
                curveType = settings.value.responseCurveType
            )
        }
    }

    fun updateResponseCurvePreset(preset: String) {
        viewModelScope.launch {
            settingsRepository.updateResponseCurvePreset(preset)
        }
    }

    fun updateResponseCurveDeadZone(deadZone: Float) {
        viewModelScope.launch {
            settingsRepository.updateResponseCurveSettings(
                enabled = settings.value.responseCurveEnabled,
                deadZone = deadZone,
                precisionThreshold = settings.value.responseCurvePrecisionThreshold,
                precisionSensitivity = settings.value.responseCurvePrecisionSensitivity,
                fastMaxSensitivity = settings.value.responseCurveFastMaxSensitivity,
                curveType = settings.value.responseCurveType
            )
        }
    }

    fun updateResponseCurvePrecisionThreshold(threshold: Float) {
        viewModelScope.launch {
            settingsRepository.updateResponseCurveSettings(
                enabled = settings.value.responseCurveEnabled,
                deadZone = settings.value.responseCurveDeadZone,
                precisionThreshold = threshold,
                precisionSensitivity = settings.value.responseCurvePrecisionSensitivity,
                fastMaxSensitivity = settings.value.responseCurveFastMaxSensitivity,
                curveType = settings.value.responseCurveType
            )
        }
    }

    fun updateResponseCurvePrecisionSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            settingsRepository.updateResponseCurveSettings(
                enabled = settings.value.responseCurveEnabled,
                deadZone = settings.value.responseCurveDeadZone,
                precisionThreshold = settings.value.responseCurvePrecisionThreshold,
                precisionSensitivity = sensitivity,
                fastMaxSensitivity = settings.value.responseCurveFastMaxSensitivity,
                curveType = settings.value.responseCurveType
            )
        }
    }

    fun updateResponseCurveFastMaxSensitivity(sensitivity: Float) {
        viewModelScope.launch {
            settingsRepository.updateResponseCurveSettings(
                enabled = settings.value.responseCurveEnabled,
                deadZone = settings.value.responseCurveDeadZone,
                precisionThreshold = settings.value.responseCurvePrecisionThreshold,
                precisionSensitivity = settings.value.responseCurvePrecisionSensitivity,
                fastMaxSensitivity = sensitivity,
                curveType = settings.value.responseCurveType
            )
        }
    }

    fun updateResponseCurveCurveType(curveType: String) {
        viewModelScope.launch {
            settingsRepository.updateResponseCurveSettings(
                enabled = settings.value.responseCurveEnabled,
                deadZone = settings.value.responseCurveDeadZone,
                precisionThreshold = settings.value.responseCurvePrecisionThreshold,
                precisionSensitivity = settings.value.responseCurvePrecisionSensitivity,
                fastMaxSensitivity = settings.value.responseCurveFastMaxSensitivity,
                curveType = curveType
            )
        }
    }

    // ==================== 吸附設定 ====================

    fun toggleSnapping(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSnappingEnabled(enabled)
        }
    }

    fun updateSnappingMode(mode: SnappingMode) {
        viewModelScope.launch {
            settingsRepository.updateSnappingMode(mode)
        }
    }

    fun updateSnappingRadius(radiusDp: Float) {
        viewModelScope.launch {
            settingsRepository.updateSnappingRadius(radiusDp)
        }
    }

    fun updateSnappingExitMultiplier(multiplier: Float) {
        viewModelScope.launch {
            settingsRepository.updateSnappingExitMultiplier(multiplier)
        }
    }

    fun updateSnappingMagnetStrength(strength: Float) {
        viewModelScope.launch {
            settingsRepository.updateSnappingMagnetStrength(strength)
        }
    }

    fun updateSnappingHideCursor(hide: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateSnappingHideCursor(hide)
        }
    }

    // ==================== MediaPipe 臉部辨識設定 ====================

    fun updateMediaPipePreset(preset: MediaPipePreset) {
        viewModelScope.launch {
            settingsRepository.updateMediaPipePreset(preset)
        }
    }

    fun updateMediaPipeDetectionConfidence(confidence: Float) {
        viewModelScope.launch {
            settingsRepository.updateMediaPipeDetectionConfidence(confidence)
        }
    }

    fun updateMediaPipePresenceConfidence(confidence: Float) {
        viewModelScope.launch {
            settingsRepository.updateMediaPipePresenceConfidence(confidence)
        }
    }

    fun updateMediaPipeTrackingConfidence(confidence: Float) {
        viewModelScope.launch {
            settingsRepository.updateMediaPipeTrackingConfidence(confidence)
        }
    }

    fun updateMediaPipeGpuEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateMediaPipeGpuEnabled(enabled)
        }
    }

    fun updateMediaPipeAdaptiveEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateMediaPipeAdaptiveEnabled(enabled)
        }
    }

    // ==================== Blendshape 平滑設定 ====================

    fun updateBlendshapeSmoothingEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateBlendshapeSmoothingEnabled(enabled)
        }
    }

    fun updateBlendshapeMinCutoff(minCutoff: Float) {
        viewModelScope.launch {
            settingsRepository.updateBlendshapeMinCutoff(minCutoff)
        }
    }

    fun updateBlendshapeBeta(beta: Float) {
        viewModelScope.launch {
            settingsRepository.updateBlendshapeBeta(beta)
        }
    }

    // ==================== 游標控制模式設定 ====================

    fun updateCursorControlMode(mode: CursorControlMode) {
        viewModelScope.launch {
            settingsRepository.updateCursorControlMode(mode)
        }
    }

    // HeadPose 策略設定
    fun updateHeadPoseMaxAngle(maxAngle: Float) {
        viewModelScope.launch {
            settingsRepository.updateHeadPoseMaxAngle(maxAngle)
        }
    }

    fun updateHeadPoseAverageFrames(frames: Int) {
        viewModelScope.launch {
            settingsRepository.updateHeadPoseAverageFrames(frames)
        }
    }

    fun updateHeadPoseStrategySettings(maxAngle: Float, averageFrames: Int, outlierSigma: Float) {
        viewModelScope.launch {
            settingsRepository.updateHeadPoseStrategySettings(maxAngle, averageFrames, outlierSigma)
        }
    }

    // Landmark 策略設定
    fun updateLandmarkSensitivityX(sensitivity: Float) {
        viewModelScope.launch {
            settingsRepository.updateLandmarkSensitivityX(sensitivity)
        }
    }

    fun updateLandmarkSensitivityY(sensitivity: Float) {
        viewModelScope.launch {
            settingsRepository.updateLandmarkSensitivityY(sensitivity)
        }
    }

    fun updateLandmarkAverageFrames(frames: Int) {
        viewModelScope.launch {
            settingsRepository.updateLandmarkAverageFrames(frames)
        }
    }

    fun updateLandmarkStrategySettings(sensitivityX: Float, sensitivityY: Float, averageFrames: Int) {
        viewModelScope.launch {
            settingsRepository.updateLandmarkStrategySettings(sensitivityX, sensitivityY, averageFrames)
        }
    }

    // ==================== 離散導航設定 ====================

    fun updateDiscreteNavigationMode(mode: DiscreteNavigationMode) {
        viewModelScope.launch {
            settingsRepository.updateDiscreteNavigationMode(mode)
        }
    }

    fun updateDiscreteDensityRadius(radiusDp: Float) {
        viewModelScope.launch {
            settingsRepository.updateDiscreteDensityRadius(radiusDp)
        }
    }

    fun updateDiscreteDensityThreshold(threshold: Int) {
        viewModelScope.launch {
            settingsRepository.updateDiscreteDensityThreshold(threshold)
        }
    }

    fun updateDirectionTurnThreshold(threshold: Float) {
        viewModelScope.launch {
            settingsRepository.updateDirectionTurnThreshold(threshold)
        }
    }

    fun updateDirectionReturnThreshold(threshold: Float) {
        viewModelScope.launch {
            settingsRepository.updateDirectionReturnThreshold(threshold)
        }
    }

    fun updateDirectionCooldownMs(cooldownMs: Long) {
        viewModelScope.launch {
            settingsRepository.updateDirectionCooldownMs(cooldownMs)
        }
    }

    // ==================== 速度控制模式設定 ====================

    fun toggleVelocityControl(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateVelocityControlEnabled(enabled)
        }
    }

    fun updateVelocityControlPreset(preset: String) {
        viewModelScope.launch {
            settingsRepository.updateVelocityControlPreset(preset)
        }
    }

    fun updateVelocitySlowSpeed(speed: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityControlSpeeds(
                slow = speed,
                medium = current.velocityMediumSpeed,
                fast = current.velocityFastSpeed
            )
        }
    }

    fun updateVelocityMediumSpeed(speed: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityControlSpeeds(
                slow = current.velocitySlowSpeed,
                medium = speed,
                fast = current.velocityFastSpeed
            )
        }
    }

    fun updateVelocityFastSpeed(speed: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityControlSpeeds(
                slow = current.velocitySlowSpeed,
                medium = current.velocityMediumSpeed,
                fast = speed
            )
        }
    }

    fun updateVelocityDeadZone(deadZone: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityControlThresholds(
                deadZone = deadZone,
                slowThreshold = current.velocitySlowThreshold,
                fastThreshold = current.velocityFastThreshold
            )
        }
    }

    fun updateVelocitySlowThreshold(threshold: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityControlThresholds(
                deadZone = current.velocityDeadZone,
                slowThreshold = threshold,
                fastThreshold = current.velocityFastThreshold
            )
        }
    }

    fun updateVelocityFastThreshold(threshold: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityControlThresholds(
                deadZone = current.velocityDeadZone,
                slowThreshold = current.velocitySlowThreshold,
                fastThreshold = threshold
            )
        }
    }

    fun toggleVelocityDirectionLock(enabled: Boolean) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityDirectionLock(
                enabled = enabled,
                ratio = current.velocityDirectionLockRatio,
                durationMs = current.velocityDirectionLockDurationMs
            )
        }
    }

    fun updateVelocityDirectionLockRatio(ratio: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityDirectionLock(
                enabled = current.velocityDirectionLockEnabled,
                ratio = ratio,
                durationMs = current.velocityDirectionLockDurationMs
            )
        }
    }

    fun updateVelocityDirectionLockDuration(durationMs: Long) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityDirectionLock(
                enabled = current.velocityDirectionLockEnabled,
                ratio = current.velocityDirectionLockRatio,
                durationMs = durationMs
            )
        }
    }

    fun toggleVelocityAcceleration(enabled: Boolean) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityAcceleration(
                enabled = enabled,
                rampUpMs = current.velocityAccelerationRampUpMs,
                startMultiplier = current.velocityAccelerationStartMultiplier,
                accelerationStartMs = current.velocityAccelerationStartMs,
                maxMultiplier = current.velocityAccelerationMaxMultiplier,
                maxTimeMs = current.velocityAccelerationMaxTimeMs
            )
        }
    }

    fun updateVelocityAccelerationRampUpMs(rampUpMs: Long) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityAcceleration(
                enabled = current.velocityAccelerationEnabled,
                rampUpMs = rampUpMs,
                startMultiplier = current.velocityAccelerationStartMultiplier,
                accelerationStartMs = current.velocityAccelerationStartMs,
                maxMultiplier = current.velocityAccelerationMaxMultiplier,
                maxTimeMs = current.velocityAccelerationMaxTimeMs
            )
        }
    }

    fun updateVelocityAccelerationStartMultiplier(startMultiplier: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityAcceleration(
                enabled = current.velocityAccelerationEnabled,
                rampUpMs = current.velocityAccelerationRampUpMs,
                startMultiplier = startMultiplier,
                accelerationStartMs = current.velocityAccelerationStartMs,
                maxMultiplier = current.velocityAccelerationMaxMultiplier,
                maxTimeMs = current.velocityAccelerationMaxTimeMs
            )
        }
    }

    fun updateVelocityAccelerationStartMs(startMs: Long) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityAcceleration(
                enabled = current.velocityAccelerationEnabled,
                rampUpMs = current.velocityAccelerationRampUpMs,
                startMultiplier = current.velocityAccelerationStartMultiplier,
                accelerationStartMs = startMs,
                maxMultiplier = current.velocityAccelerationMaxMultiplier,
                maxTimeMs = current.velocityAccelerationMaxTimeMs
            )
        }
    }

    fun updateVelocityAccelerationMaxMultiplier(maxMultiplier: Float) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityAcceleration(
                enabled = current.velocityAccelerationEnabled,
                rampUpMs = current.velocityAccelerationRampUpMs,
                startMultiplier = current.velocityAccelerationStartMultiplier,
                accelerationStartMs = current.velocityAccelerationStartMs,
                maxMultiplier = maxMultiplier,
                maxTimeMs = current.velocityAccelerationMaxTimeMs
            )
        }
    }

    fun updateVelocityAccelerationMaxTimeMs(maxTimeMs: Long) {
        viewModelScope.launch {
            val current = settings.value
            settingsRepository.updateVelocityAcceleration(
                enabled = current.velocityAccelerationEnabled,
                rampUpMs = current.velocityAccelerationRampUpMs,
                startMultiplier = current.velocityAccelerationStartMultiplier,
                accelerationStartMs = current.velocityAccelerationStartMs,
                maxMultiplier = current.velocityAccelerationMaxMultiplier,
                maxTimeMs = maxTimeMs
            )
        }
    }

    // ==================== 速度控制 - 邊緣自動回中心設定 ====================

    fun toggleVelocityEdgeReset(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateVelocityEdgeResetEnabled(enabled)
        }
    }

    fun updateVelocityEdgeThreshold(thresholdPx: Float) {
        viewModelScope.launch {
            settingsRepository.updateVelocityEdgeThreshold(thresholdPx)
        }
    }

    fun updateVelocityEdgeResetDelay(delayMs: Long) {
        viewModelScope.launch {
            settingsRepository.updateVelocityEdgeResetDelay(delayMs)
        }
    }

    // ==================== 靈敏度設定 (從 DashboardViewModel 移入) ====================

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

    fun updateSmoothingFactor(value: Float) {
        viewModelScope.launch {
            settingsRepository.updateSmoothingFactor(value)
        }
    }

    fun updateCustomSensitivityEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateCustomSensitivityEnabled(enabled)
        }
    }

    // ==================== 設定檔管理 (從 DashboardViewModel 移入) ====================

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

    // ==================== 影片播放設定 ====================

    /**
     * 更新影片播放時自動隱藏游標開關
     */
    fun updateVideoAutoHideCursorEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.updateVideoAutoHideCursorEnabled(enabled)
        }
    }
}
