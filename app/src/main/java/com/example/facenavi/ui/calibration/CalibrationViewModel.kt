package com.example.facenavi.ui.calibration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.core.vision.FaceDetector
import com.example.facenavi.data.repository.SettingsRepository
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.domain.model.CalibrationMode
import com.example.facenavi.domain.model.CalibrationPoint
import com.example.facenavi.domain.model.CalibrationQuality
import com.example.facenavi.domain.model.CalibrationState
import com.example.facenavi.domain.model.HeadPose
import com.example.facenavi.service.OverlayService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CalibrationViewModel @Inject constructor(
    private val faceDetector: FaceDetector,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _calibrationState = MutableStateFlow(CalibrationState())
    val calibrationState: StateFlow<CalibrationState> = _calibrationState

    private val _currentHeadPose = MutableStateFlow<HeadPose?>(null)
    val currentHeadPose: StateFlow<HeadPose?> = _currentHeadPose

    private val _isFaceDetected = MutableStateFlow(false)
    val isFaceDetected: StateFlow<Boolean> = _isFaceDetected

    private var recordingJob: Job? = null
    private var autoCalibrationJob: Job? = null
    private val samples = mutableListOf<HeadPose>()
    private val autoSamples = mutableListOf<HeadPose>()

    companion object {
        private const val RECORDING_DURATION_MS = 2000L  // 2 seconds per point
        private const val SAMPLE_INTERVAL_MS = 50L      // Sample every 50ms
        private const val AUTO_CALIBRATION_DURATION_MS = 20000L  // 20 seconds for auto calibration
        private const val AUTO_SAMPLE_INTERVAL_MS = 100L  // Sample every 100ms for auto
    }

    init {
        // 進入校準畫面時隱藏游標，避免使用者本能地想「移動游標對準校準點」
        OverlayService.calibrationModeFlow.value = true

        // Observe face data for real-time display
        viewModelScope.launch {
            faceDetector.faceDataFlow.collect { faceData ->
                _isFaceDetected.value = faceData != null
                faceData?.let {
                    _currentHeadPose.value = it.headPose
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        // 離開校準畫面時恢復游標顯示
        OverlayService.calibrationModeFlow.value = false
    }

    /**
     * Start recording samples for the current calibration point
     */
    fun startRecording() {
        if (_calibrationState.value.isRecording) return

        samples.clear()
        _calibrationState.value = _calibrationState.value.copy(
            isRecording = true,
            progress = 0f
        )

        recordingJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val endTime = startTime + RECORDING_DURATION_MS

            while (System.currentTimeMillis() < endTime) {
                // Collect sample
                _currentHeadPose.value?.let { samples.add(it) }

                // Update progress
                val elapsed = System.currentTimeMillis() - startTime
                _calibrationState.value = _calibrationState.value.copy(
                    progress = (elapsed.toFloat() / RECORDING_DURATION_MS).coerceIn(0f, 1f)
                )

                delay(SAMPLE_INTERVAL_MS)
            }

            // Recording complete - calculate average
            finishRecording()
        }
    }

    /**
     * Cancel current recording
     */
    fun cancelRecording() {
        recordingJob?.cancel()
        recordingJob = null
        samples.clear()
        _calibrationState.value = _calibrationState.value.copy(
            isRecording = false,
            progress = 0f
        )
    }

    private fun finishRecording() {
        if (samples.isEmpty()) {
            _calibrationState.value = _calibrationState.value.copy(
                isRecording = false,
                progress = 0f
            )
            return
        }

        // Calculate average pose
        val avgYaw = samples.map { it.yaw }.average().toFloat()
        val avgPitch = samples.map { it.pitch }.average().toFloat()
        val avgRoll = samples.map { it.roll }.average().toFloat()
        val averagePose = HeadPose(avgPitch, avgYaw, avgRoll)

        val currentPoint = _calibrationState.value.currentPoint
        val newRecordedPoints = _calibrationState.value.recordedPoints + (currentPoint to averagePose)

        _calibrationState.value = _calibrationState.value.copy(
            isRecording = false,
            progress = 1f,
            recordedPoints = newRecordedPoints
        )

        samples.clear()
    }

    /**
     * Move to the next calibration point
     */
    fun nextPoint() {
        val currentPoint = _calibrationState.value.currentPoint
        val points = CalibrationPoint.entries

        val currentIndex = points.indexOf(currentPoint)
        if (currentIndex < points.size - 1) {
            _calibrationState.value = _calibrationState.value.copy(
                currentPoint = points[currentIndex + 1],
                progress = 0f
            )
        } else {
            // All points recorded - complete calibration
            completeCalibration()
        }
    }

    /**
     * Go back to previous calibration point
     */
    fun previousPoint() {
        val currentPoint = _calibrationState.value.currentPoint
        val points = CalibrationPoint.entries

        val currentIndex = points.indexOf(currentPoint)
        if (currentIndex > 0) {
            val prevPoint = points[currentIndex - 1]
            val newRecordedPoints = _calibrationState.value.recordedPoints - prevPoint

            _calibrationState.value = _calibrationState.value.copy(
                currentPoint = prevPoint,
                progress = 0f,
                recordedPoints = newRecordedPoints
            )
        }
    }

    /**
     * Reset calibration to start
     */
    fun resetCalibration() {
        cancelRecording()
        // Reset face detector to ensure clean timestamp state
        faceDetector.reset()
        _calibrationState.value = CalibrationState()
    }

    private fun completeCalibration() {
        val recorded = _calibrationState.value.recordedPoints

        val center = recorded[CalibrationPoint.CENTER] ?: HeadPose(0f, 0f, 0f)
        val topLeft = recorded[CalibrationPoint.TOP_LEFT]
        val topRight = recorded[CalibrationPoint.TOP_RIGHT]
        val bottomLeft = recorded[CalibrationPoint.BOTTOM_LEFT]
        val bottomRight = recorded[CalibrationPoint.BOTTOM_RIGHT]

        // Calculate ranges
        val yawValues = listOfNotNull(
            topLeft?.yaw, topRight?.yaw, bottomLeft?.yaw, bottomRight?.yaw
        )
        val pitchValues = listOfNotNull(
            topLeft?.pitch, topRight?.pitch, bottomLeft?.pitch, bottomRight?.pitch
        )

        val calibrationData = if (yawValues.isNotEmpty() && pitchValues.isNotEmpty()) {
            CalibrationData(
                yawMin = yawValues.minOrNull() ?: -0.5f,
                yawMax = yawValues.maxOrNull() ?: 0.5f,
                pitchMin = pitchValues.minOrNull() ?: -0.3f,
                pitchMax = pitchValues.maxOrNull() ?: 0.3f,
                yawCenter = center.yaw,
                pitchCenter = center.pitch,
                // Use balanced multiplier by default for comfort
                rangeMultiplier = CalibrationData.MULTIPLIER_BALANCED,
                isCalibrated = true
            )
        } else {
            CalibrationData.DEFAULT
        }

        // Save calibration data
        viewModelScope.launch {
            settingsRepository.updateCalibrationData(calibrationData)
        }

        _calibrationState.value = _calibrationState.value.copy(
            isComplete = true
        )
    }

    /**
     * Skip calibration and use default values
     */
    fun skipCalibration() {
        viewModelScope.launch {
            settingsRepository.updateCalibrationData(CalibrationData.DEFAULT.copy(isCalibrated = true))
        }
        _calibrationState.value = _calibrationState.value.copy(isComplete = true)
    }

    // ==================== Auto Calibration ====================

    /**
     * Switch between manual and auto calibration mode
     */
    fun setCalibrationMode(mode: CalibrationMode) {
        // Cancel any ongoing calibration
        cancelRecording()
        cancelAutoCalibration()

        // Reset face detector to ensure clean timestamp state
        faceDetector.reset()

        _calibrationState.value = CalibrationState(mode = mode)
    }

    /**
     * Start automatic calibration.
     * User should move their head naturally for 20 seconds.
     */
    fun startAutoCalibration() {
        if (_calibrationState.value.isAutoCalibrating) return

        autoSamples.clear()
        _calibrationState.value = _calibrationState.value.copy(
            isAutoCalibrating = true,
            autoProgress = 0f,
            quality = null,
            showQualityResult = false
        )

        autoCalibrationJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            val endTime = startTime + AUTO_CALIBRATION_DURATION_MS

            while (System.currentTimeMillis() < endTime) {
                // Collect sample if face is detected
                _currentHeadPose.value?.let { autoSamples.add(it) }

                // Update progress
                val elapsed = System.currentTimeMillis() - startTime
                _calibrationState.value = _calibrationState.value.copy(
                    autoProgress = (elapsed.toFloat() / AUTO_CALIBRATION_DURATION_MS).coerceIn(0f, 1f)
                )

                delay(AUTO_SAMPLE_INTERVAL_MS)
            }

            // Auto calibration complete
            finishAutoCalibration()
        }
    }

    /**
     * Cancel ongoing auto calibration
     */
    fun cancelAutoCalibration() {
        autoCalibrationJob?.cancel()
        autoCalibrationJob = null
        autoSamples.clear()
        _calibrationState.value = _calibrationState.value.copy(
            isAutoCalibrating = false,
            autoProgress = 0f
        )
    }

    private fun finishAutoCalibration() {
        if (autoSamples.size < 50) {
            // Not enough samples collected
            _calibrationState.value = _calibrationState.value.copy(
                isAutoCalibrating = false,
                autoProgress = 0f,
                quality = CalibrationQuality(
                    stabilityScore = 0f,
                    rangeScore = 0f,
                    overallScore = 0f,
                    recommendation = "Not enough data collected. Please ensure your face is visible.",
                    isAcceptable = false
                ),
                showQualityResult = true
            )
            autoSamples.clear()
            return
        }

        // Calculate calibration quality
        val quality = CalibrationQuality.calculate(autoSamples)

        // Calculate calibration data from samples
        val yawValues = autoSamples.map { it.yaw }
        val pitchValues = autoSamples.map { it.pitch }

        val calibrationData = CalibrationData(
            yawMin = yawValues.minOrNull() ?: -0.5f,
            yawMax = yawValues.maxOrNull() ?: 0.5f,
            pitchMin = pitchValues.minOrNull() ?: -0.3f,
            pitchMax = pitchValues.maxOrNull() ?: 0.3f,
            yawCenter = yawValues.average().toFloat(),
            pitchCenter = pitchValues.average().toFloat(),
            // Use balanced multiplier by default for comfort
            rangeMultiplier = CalibrationData.MULTIPLIER_BALANCED,
            isCalibrated = true
        )

        // Save calibration data
        viewModelScope.launch {
            settingsRepository.updateCalibrationData(calibrationData)
        }

        _calibrationState.value = _calibrationState.value.copy(
            isAutoCalibrating = false,
            autoProgress = 1f,
            quality = quality,
            showQualityResult = true
        )

        autoSamples.clear()
    }

    /**
     * Accept the auto calibration result and navigate away
     */
    fun acceptAutoCalibration() {
        _calibrationState.value = _calibrationState.value.copy(
            isComplete = true
        )
    }

    /**
     * Retry auto calibration
     */
    fun retryAutoCalibration() {
        _calibrationState.value = _calibrationState.value.copy(
            autoProgress = 0f,
            quality = null,
            showQualityResult = false
        )
    }

    /**
     * Dismiss quality result and go back to mode selection
     */
    fun dismissQualityResult() {
        _calibrationState.value = _calibrationState.value.copy(
            showQualityResult = false,
            quality = null
        )
    }
}
