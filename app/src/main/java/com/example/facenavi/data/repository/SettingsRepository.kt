package com.example.facenavi.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.facenavi.core.cursor.DiscreteNavigationMode
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.domain.model.CameraFpsMode
import com.example.facenavi.domain.model.CursorControlMode
import com.example.facenavi.domain.model.MediaPipePreset
import com.example.facenavi.domain.model.SnappingConfig
import com.example.facenavi.domain.model.SnappingMode
import com.example.facenavi.domain.model.UserSettings
import com.example.facenavi.domain.model.VelocityControlConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object PreferencesKeys {
        val SENSITIVITY_X = floatPreferencesKey("sensitivity_x")
        val SENSITIVITY_Y = floatPreferencesKey("sensitivity_y")
        val DWELL_ENABLED = booleanPreferencesKey("dwell_enabled")
        val DWELL_TIME_MS = longPreferencesKey("dwell_time_ms")
        val DWELL_RADIUS_PX = floatPreferencesKey("dwell_radius_px")
        val SMOOTHING_FACTOR = floatPreferencesKey("smoothing_factor")
        val CUSTOM_SENSITIVITY_ENABLED = booleanPreferencesKey("custom_sensitivity_enabled")

        // 自訂設定檔 (使用者的「我的設定」)
        val HAS_CUSTOM_PROFILE = booleanPreferencesKey("has_custom_profile")
        val CUSTOM_SENSITIVITY_X = floatPreferencesKey("custom_sensitivity_x")
        val CUSTOM_SENSITIVITY_Y = floatPreferencesKey("custom_sensitivity_y")
        val CUSTOM_SMOOTHING_FACTOR = floatPreferencesKey("custom_smoothing_factor")
        val CUSTOM_DWELL_ENABLED = booleanPreferencesKey("custom_dwell_enabled")
        val CUSTOM_DWELL_TIME_MS = longPreferencesKey("custom_dwell_time_ms")
        val CUSTOM_DWELL_RADIUS_PX = floatPreferencesKey("custom_dwell_radius_px")
        val CUSTOM_RESPONSE_CURVE_ENABLED = booleanPreferencesKey("custom_response_curve_enabled")
        val CUSTOM_RESPONSE_CURVE_DEAD_ZONE = floatPreferencesKey("custom_response_curve_dead_zone")
        val CUSTOM_RESPONSE_CURVE_PRECISION_THRESHOLD = floatPreferencesKey("custom_response_curve_precision_threshold")
        val CUSTOM_RESPONSE_CURVE_PRECISION_SENSITIVITY = floatPreferencesKey("custom_response_curve_precision_sensitivity")
        val CUSTOM_RESPONSE_CURVE_FAST_MAX_SENSITIVITY = floatPreferencesKey("custom_response_curve_fast_max_sensitivity")
        val CUSTOM_RESPONSE_CURVE_TYPE = stringPreferencesKey("custom_response_curve_type")
        val CUSTOM_RESPONSE_CURVE_PRESET = stringPreferencesKey("custom_response_curve_preset")
        // 死區設定已統一到 responseCurveDeadZone，不再需要獨立的 CUSTOM_DEAD_ZONE_YAW/PITCH

        // Response curve keys (三層 FPS 風格響應曲線)
        val RESPONSE_CURVE_ENABLED = booleanPreferencesKey("response_curve_enabled")
        val RESPONSE_CURVE_DEAD_ZONE = floatPreferencesKey("response_curve_dead_zone")
        val RESPONSE_CURVE_PRECISION_THRESHOLD = floatPreferencesKey("response_curve_precision_threshold")
        val RESPONSE_CURVE_PRECISION_SENSITIVITY = floatPreferencesKey("response_curve_precision_sensitivity")
        val RESPONSE_CURVE_FAST_MAX_SENSITIVITY = floatPreferencesKey("response_curve_fast_max_sensitivity")
        val RESPONSE_CURVE_TYPE = stringPreferencesKey("response_curve_type")
        val RESPONSE_CURVE_PRESET = stringPreferencesKey("response_curve_preset")

        // Acceleration curve keys (舊版，保留向後兼容)
        val ACCELERATION_ENABLED = booleanPreferencesKey("acceleration_enabled")
        val ACCELERATION_STRENGTH = floatPreferencesKey("acceleration_strength")
        val ACCELERATION_THRESHOLD = floatPreferencesKey("acceleration_threshold")

        // Calibration keys
        val CALIBRATION_YAW_MIN = floatPreferencesKey("calibration_yaw_min")
        val CALIBRATION_YAW_MAX = floatPreferencesKey("calibration_yaw_max")
        val CALIBRATION_PITCH_MIN = floatPreferencesKey("calibration_pitch_min")
        val CALIBRATION_PITCH_MAX = floatPreferencesKey("calibration_pitch_max")
        val CALIBRATION_YAW_CENTER = floatPreferencesKey("calibration_yaw_center")
        val CALIBRATION_PITCH_CENTER = floatPreferencesKey("calibration_pitch_center")
        val CALIBRATION_RANGE_MULTIPLIER = floatPreferencesKey("calibration_range_multiplier")
        val CALIBRATION_IS_CALIBRATED = booleanPreferencesKey("calibration_is_calibrated")

        // 方向獨立靈敏度
        val SENSITIVITY_UP = floatPreferencesKey("sensitivity_up")
        val SENSITIVITY_DOWN = floatPreferencesKey("sensitivity_down")
        val SENSITIVITY_LEFT = floatPreferencesKey("sensitivity_left")
        val SENSITIVITY_RIGHT = floatPreferencesKey("sensitivity_right")

        // 偏移補正
        val OFFSET_X = floatPreferencesKey("offset_x")
        val OFFSET_Y = floatPreferencesKey("offset_y")

        // 死區設定已統一到 RESPONSE_CURVE_DEAD_ZONE，不再需要獨立的 DEAD_ZONE_YAW/PITCH

        // 相機 FPS 設定
        val CAMERA_FPS_MODE = stringPreferencesKey("camera_fps_mode")
        val CUSTOM_FPS = intPreferencesKey("custom_fps")

        // 吸附設定
        val SNAPPING_ENABLED = booleanPreferencesKey("snapping_enabled")
        val SNAPPING_MODE = stringPreferencesKey("snapping_mode")
        val SNAPPING_RADIUS_DP = floatPreferencesKey("snapping_radius_dp")
        val SNAPPING_EXIT_MULTIPLIER = floatPreferencesKey("snapping_exit_multiplier")
        val SNAPPING_MAGNET_STRENGTH = floatPreferencesKey("snapping_magnet_strength")
        val SNAPPING_MAGNET_SNAP_THRESHOLD = floatPreferencesKey("snapping_magnet_snap_threshold")
        val SNAPPING_FILTER_LARGE = booleanPreferencesKey("snapping_filter_large")
        val SNAPPING_MAX_WIDTH = intPreferencesKey("snapping_max_width")
        val SNAPPING_MAX_HEIGHT = intPreferencesKey("snapping_max_height")
        val SNAPPING_FILTER_SMALL = booleanPreferencesKey("snapping_filter_small")
        val SNAPPING_MIN_SIZE = intPreferencesKey("snapping_min_size")
        val SNAPPING_SHOW_HIGHLIGHT = booleanPreferencesKey("snapping_show_highlight")
        val SNAPPING_HIDE_CURSOR = booleanPreferencesKey("snapping_hide_cursor")

        // 離散導航設定
        val DISCRETE_NAVIGATION_MODE = stringPreferencesKey("discrete_navigation_mode")
        val DISCRETE_DENSITY_RADIUS_DP = floatPreferencesKey("discrete_density_radius_dp")
        val DISCRETE_DENSITY_THRESHOLD = intPreferencesKey("discrete_density_threshold")
        val DISCRETE_TURN_THRESHOLD = floatPreferencesKey("discrete_turn_threshold")
        val DISCRETE_RETURN_THRESHOLD = floatPreferencesKey("discrete_return_threshold")
        val DISCRETE_COOLDOWN_MS = longPreferencesKey("discrete_cooldown_ms")

        // MediaPipe 臉部辨識設定
        val MEDIAPIPE_DETECTION_CONFIDENCE = floatPreferencesKey("mediapipe_detection_confidence")
        val MEDIAPIPE_PRESENCE_CONFIDENCE = floatPreferencesKey("mediapipe_presence_confidence")
        val MEDIAPIPE_TRACKING_CONFIDENCE = floatPreferencesKey("mediapipe_tracking_confidence")
        val MEDIAPIPE_GPU_ENABLED = booleanPreferencesKey("mediapipe_gpu_enabled")
        val MEDIAPIPE_ADAPTIVE_ENABLED = booleanPreferencesKey("mediapipe_adaptive_enabled")
        val MEDIAPIPE_PRESET = stringPreferencesKey("mediapipe_preset")

        // Blendshape 平滑設定
        val BLENDSHAPE_SMOOTHING_ENABLED = booleanPreferencesKey("blendshape_smoothing_enabled")
        val BLENDSHAPE_MIN_CUTOFF = floatPreferencesKey("blendshape_min_cutoff")
        val BLENDSHAPE_BETA = floatPreferencesKey("blendshape_beta")

        // 游標控制模式設定
        val CURSOR_CONTROL_MODE = stringPreferencesKey("cursor_control_mode")
        // HeadPose 策略設定
        val HEAD_POSE_MAX_ANGLE = floatPreferencesKey("head_pose_max_angle")
        val HEAD_POSE_AVERAGE_FRAMES = intPreferencesKey("head_pose_average_frames")
        val HEAD_POSE_OUTLIER_SIGMA = floatPreferencesKey("head_pose_outlier_sigma")
        // Landmark 策略設定
        val LANDMARK_SENSITIVITY_X = floatPreferencesKey("landmark_sensitivity_x")
        val LANDMARK_SENSITIVITY_Y = floatPreferencesKey("landmark_sensitivity_y")
        val LANDMARK_AVERAGE_FRAMES = intPreferencesKey("landmark_average_frames")

        // 速度控制模式設定
        val VELOCITY_CONTROL_ENABLED = booleanPreferencesKey("velocity_control_enabled")
        val VELOCITY_CONTROL_PRESET = stringPreferencesKey("velocity_control_preset")
        val VELOCITY_DEAD_ZONE = floatPreferencesKey("velocity_dead_zone")
        val VELOCITY_SLOW_THRESHOLD = floatPreferencesKey("velocity_slow_threshold")
        val VELOCITY_FAST_THRESHOLD = floatPreferencesKey("velocity_fast_threshold")
        val VELOCITY_DEAD_ZONE_EXIT = floatPreferencesKey("velocity_dead_zone_exit")
        val VELOCITY_SLOW_THRESHOLD_EXIT = floatPreferencesKey("velocity_slow_threshold_exit")
        val VELOCITY_FAST_THRESHOLD_EXIT = floatPreferencesKey("velocity_fast_threshold_exit")
        val VELOCITY_SLOW_SPEED = floatPreferencesKey("velocity_slow_speed")
        val VELOCITY_MEDIUM_SPEED = floatPreferencesKey("velocity_medium_speed")
        val VELOCITY_FAST_SPEED = floatPreferencesKey("velocity_fast_speed")
        val VELOCITY_DIRECTION_LOCK_ENABLED = booleanPreferencesKey("velocity_direction_lock_enabled")
        val VELOCITY_DIRECTION_LOCK_RATIO = floatPreferencesKey("velocity_direction_lock_ratio")
        val VELOCITY_DIRECTION_LOCK_DURATION_MS = longPreferencesKey("velocity_direction_lock_duration_ms")
        val VELOCITY_ACCELERATION_ENABLED = booleanPreferencesKey("velocity_acceleration_enabled")
        val VELOCITY_ACCELERATION_RAMP_UP_MS = longPreferencesKey("velocity_acceleration_ramp_up_ms")
        val VELOCITY_ACCELERATION_START_MULTIPLIER = floatPreferencesKey("velocity_acceleration_start_multiplier")
        val VELOCITY_ACCELERATION_START_MS = longPreferencesKey("velocity_acceleration_start_ms")
        val VELOCITY_ACCELERATION_MAX_MULTIPLIER = floatPreferencesKey("velocity_acceleration_max_multiplier")
        val VELOCITY_ACCELERATION_MAX_TIME_MS = longPreferencesKey("velocity_acceleration_max_time_ms")
        val VELOCITY_EDGE_RESET_ENABLED = booleanPreferencesKey("velocity_edge_reset_enabled")
        val VELOCITY_EDGE_THRESHOLD_PX = floatPreferencesKey("velocity_edge_threshold_px")
        val VELOCITY_EDGE_RESET_DELAY_MS = longPreferencesKey("velocity_edge_reset_delay_ms")

        // 影片播放自動隱藏游標
        val VIDEO_AUTO_HIDE_CURSOR_ENABLED = booleanPreferencesKey("video_auto_hide_cursor_enabled")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data
        .map { preferences ->
            UserSettings(
                sensitivityX = preferences[PreferencesKeys.SENSITIVITY_X] ?: 200f,
                sensitivityY = preferences[PreferencesKeys.SENSITIVITY_Y] ?: 200f,
                dwellEnabled = preferences[PreferencesKeys.DWELL_ENABLED] ?: true,
                dwellTimeMs = preferences[PreferencesKeys.DWELL_TIME_MS] ?: 1000L,
                dwellRadiusPx = preferences[PreferencesKeys.DWELL_RADIUS_PX] ?: 50f,
                smoothingFactor = preferences[PreferencesKeys.SMOOTHING_FACTOR] ?: 0.5f,
                customSensitivityEnabled = preferences[PreferencesKeys.CUSTOM_SENSITIVITY_ENABLED] ?: false,
                // 游標控制模式設定
                cursorControlMode = preferences[PreferencesKeys.CURSOR_CONTROL_MODE]?.let {
                    try { CursorControlMode.valueOf(it) } catch (e: Exception) { CursorControlMode.DEFAULT }
                } ?: CursorControlMode.DEFAULT,
                // HeadPose 策略設定
                headPoseMaxAngle = preferences[PreferencesKeys.HEAD_POSE_MAX_ANGLE] ?: 15f,
                headPoseAverageFrames = preferences[PreferencesKeys.HEAD_POSE_AVERAGE_FRAMES] ?: 3,
                headPoseOutlierSigma = preferences[PreferencesKeys.HEAD_POSE_OUTLIER_SIGMA] ?: 3f,
                // Landmark 策略設定
                landmarkSensitivityX = preferences[PreferencesKeys.LANDMARK_SENSITIVITY_X] ?: 2.5f,
                landmarkSensitivityY = preferences[PreferencesKeys.LANDMARK_SENSITIVITY_Y] ?: 2.5f,
                landmarkAverageFrames = preferences[PreferencesKeys.LANDMARK_AVERAGE_FRAMES] ?: 3,
                // Response curve settings (新版三層曲線)
                responseCurveEnabled = preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] ?: true,
                responseCurveDeadZone = preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] ?: 0.05f,
                responseCurvePrecisionThreshold = preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] ?: 0.35f,
                responseCurvePrecisionSensitivity = preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] ?: 0.4f,
                responseCurveFastMaxSensitivity = preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] ?: 2.0f,
                responseCurveType = preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] ?: "SMOOTH",
                responseCurvePreset = preferences[PreferencesKeys.RESPONSE_CURVE_PRESET] ?: "DEFAULT",
                // 舊版 acceleration 設定 (保留向後兼容)
                accelerationEnabled = preferences[PreferencesKeys.ACCELERATION_ENABLED] ?: true,
                accelerationStrength = preferences[PreferencesKeys.ACCELERATION_STRENGTH] ?: 0.5f,
                accelerationThreshold = preferences[PreferencesKeys.ACCELERATION_THRESHOLD] ?: 0.15f,
                // 死區設定已統一到 responseCurveDeadZone
                // 相機設定
                cameraFpsMode = preferences[PreferencesKeys.CAMERA_FPS_MODE]?.let {
                    try { CameraFpsMode.valueOf(it) } catch (e: Exception) { CameraFpsMode.PERFORMANCE }
                } ?: CameraFpsMode.PERFORMANCE,
                customFps = preferences[PreferencesKeys.CUSTOM_FPS] ?: 30,
                // MediaPipe 臉部辨識設定
                mediaPipeDetectionConfidence = preferences[PreferencesKeys.MEDIAPIPE_DETECTION_CONFIDENCE] ?: 0.7f,
                mediaPipePresenceConfidence = preferences[PreferencesKeys.MEDIAPIPE_PRESENCE_CONFIDENCE] ?: 0.7f,
                mediaPipeTrackingConfidence = preferences[PreferencesKeys.MEDIAPIPE_TRACKING_CONFIDENCE] ?: 0.7f,
                mediaPipeGpuEnabled = preferences[PreferencesKeys.MEDIAPIPE_GPU_ENABLED] ?: false,
                mediaPipeAdaptiveEnabled = preferences[PreferencesKeys.MEDIAPIPE_ADAPTIVE_ENABLED] ?: true,
                mediaPipePreset = preferences[PreferencesKeys.MEDIAPIPE_PRESET]?.let {
                    try { MediaPipePreset.valueOf(it) } catch (e: Exception) { MediaPipePreset.DEFAULT }
                } ?: MediaPipePreset.DEFAULT,
                // Blendshape 平滑設定
                blendshapeSmoothingEnabled = preferences[PreferencesKeys.BLENDSHAPE_SMOOTHING_ENABLED] ?: true,
                blendshapeMinCutoff = preferences[PreferencesKeys.BLENDSHAPE_MIN_CUTOFF] ?: 1.0f,
                blendshapeBeta = preferences[PreferencesKeys.BLENDSHAPE_BETA] ?: 0.5f,
                // 速度控制模式設定
                velocityControlEnabled = preferences[PreferencesKeys.VELOCITY_CONTROL_ENABLED] ?: false,
                velocityControlPreset = preferences[PreferencesKeys.VELOCITY_CONTROL_PRESET] ?: "DEFAULT",
                velocityDeadZone = preferences[PreferencesKeys.VELOCITY_DEAD_ZONE] ?: 0.05f,
                velocitySlowThreshold = preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD] ?: 0.20f,
                velocityFastThreshold = preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD] ?: 0.45f,
                velocityDeadZoneExit = preferences[PreferencesKeys.VELOCITY_DEAD_ZONE_EXIT] ?: 0.03f,
                velocitySlowThresholdExit = preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD_EXIT] ?: 0.15f,
                velocityFastThresholdExit = preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD_EXIT] ?: 0.35f,
                velocitySlowSpeed = preferences[PreferencesKeys.VELOCITY_SLOW_SPEED] ?: 80f,
                velocityMediumSpeed = preferences[PreferencesKeys.VELOCITY_MEDIUM_SPEED] ?: 200f,
                velocityFastSpeed = preferences[PreferencesKeys.VELOCITY_FAST_SPEED] ?: 500f,
                velocityDirectionLockEnabled = preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_ENABLED] ?: true,
                velocityDirectionLockRatio = preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_RATIO] ?: 2.0f,
                velocityDirectionLockDurationMs = preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_DURATION_MS] ?: 150L,
                velocityAccelerationEnabled = preferences[PreferencesKeys.VELOCITY_ACCELERATION_ENABLED] ?: true,
                velocityAccelerationRampUpMs = preferences[PreferencesKeys.VELOCITY_ACCELERATION_RAMP_UP_MS] ?: 300L,
                velocityAccelerationStartMultiplier = preferences[PreferencesKeys.VELOCITY_ACCELERATION_START_MULTIPLIER] ?: 0.5f,
                velocityAccelerationStartMs = preferences[PreferencesKeys.VELOCITY_ACCELERATION_START_MS] ?: 1500L,
                velocityAccelerationMaxMultiplier = preferences[PreferencesKeys.VELOCITY_ACCELERATION_MAX_MULTIPLIER] ?: 1.5f,
                velocityAccelerationMaxTimeMs = preferences[PreferencesKeys.VELOCITY_ACCELERATION_MAX_TIME_MS] ?: 3000L,
                velocityEdgeResetEnabled = preferences[PreferencesKeys.VELOCITY_EDGE_RESET_ENABLED] ?: true,
                velocityEdgeThresholdPx = preferences[PreferencesKeys.VELOCITY_EDGE_THRESHOLD_PX] ?: 5f,
                velocityEdgeResetDelayMs = preferences[PreferencesKeys.VELOCITY_EDGE_RESET_DELAY_MS] ?: 3000L,
                // 影片播放自動隱藏游標
                videoAutoHideCursorEnabled = preferences[PreferencesKeys.VIDEO_AUTO_HIDE_CURSOR_ENABLED] ?: false
            )
        }

    suspend fun updateSensitivity(x: Float, y: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SENSITIVITY_X] = x
            preferences[PreferencesKeys.SENSITIVITY_Y] = y
        }
    }

    suspend fun updateDwellSettings(enabled: Boolean, timeMs: Long, radiusPx: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DWELL_ENABLED] = enabled
            preferences[PreferencesKeys.DWELL_TIME_MS] = timeMs
            preferences[PreferencesKeys.DWELL_RADIUS_PX] = radiusPx
        }
    }

    suspend fun updateSmoothingFactor(factor: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SMOOTHING_FACTOR] = factor
        }
    }

    suspend fun updateCustomSensitivityEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CUSTOM_SENSITIVITY_ENABLED] = enabled
        }
    }

    suspend fun updateSettings(settings: UserSettings) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SENSITIVITY_X] = settings.sensitivityX
            preferences[PreferencesKeys.SENSITIVITY_Y] = settings.sensitivityY
            preferences[PreferencesKeys.DWELL_ENABLED] = settings.dwellEnabled
            preferences[PreferencesKeys.DWELL_TIME_MS] = settings.dwellTimeMs
            preferences[PreferencesKeys.DWELL_RADIUS_PX] = settings.dwellRadiusPx
            preferences[PreferencesKeys.SMOOTHING_FACTOR] = settings.smoothingFactor
            preferences[PreferencesKeys.CUSTOM_SENSITIVITY_ENABLED] = settings.customSensitivityEnabled
            // Cursor control mode settings
            preferences[PreferencesKeys.CURSOR_CONTROL_MODE] = settings.cursorControlMode.name
            preferences[PreferencesKeys.HEAD_POSE_MAX_ANGLE] = settings.headPoseMaxAngle
            preferences[PreferencesKeys.HEAD_POSE_AVERAGE_FRAMES] = settings.headPoseAverageFrames
            preferences[PreferencesKeys.HEAD_POSE_OUTLIER_SIGMA] = settings.headPoseOutlierSigma
            preferences[PreferencesKeys.LANDMARK_SENSITIVITY_X] = settings.landmarkSensitivityX
            preferences[PreferencesKeys.LANDMARK_SENSITIVITY_Y] = settings.landmarkSensitivityY
            preferences[PreferencesKeys.LANDMARK_AVERAGE_FRAMES] = settings.landmarkAverageFrames
            // Response curve settings
            preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = settings.responseCurveEnabled
            preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = settings.responseCurveDeadZone
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = settings.responseCurvePrecisionThreshold
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = settings.responseCurvePrecisionSensitivity
            preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = settings.responseCurveFastMaxSensitivity
            preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = settings.responseCurveType
            preferences[PreferencesKeys.RESPONSE_CURVE_PRESET] = settings.responseCurvePreset
            // Legacy acceleration settings
            @Suppress("DEPRECATION")
            preferences[PreferencesKeys.ACCELERATION_ENABLED] = settings.accelerationEnabled
            @Suppress("DEPRECATION")
            preferences[PreferencesKeys.ACCELERATION_STRENGTH] = settings.accelerationStrength
            @Suppress("DEPRECATION")
            preferences[PreferencesKeys.ACCELERATION_THRESHOLD] = settings.accelerationThreshold
            // 死區設定已統一到 RESPONSE_CURVE_DEAD_ZONE
            // Camera settings
            preferences[PreferencesKeys.CAMERA_FPS_MODE] = settings.cameraFpsMode.name
            preferences[PreferencesKeys.CUSTOM_FPS] = settings.customFps
            // MediaPipe settings
            preferences[PreferencesKeys.MEDIAPIPE_DETECTION_CONFIDENCE] = settings.mediaPipeDetectionConfidence
            preferences[PreferencesKeys.MEDIAPIPE_PRESENCE_CONFIDENCE] = settings.mediaPipePresenceConfidence
            preferences[PreferencesKeys.MEDIAPIPE_TRACKING_CONFIDENCE] = settings.mediaPipeTrackingConfidence
            preferences[PreferencesKeys.MEDIAPIPE_GPU_ENABLED] = settings.mediaPipeGpuEnabled
            preferences[PreferencesKeys.MEDIAPIPE_ADAPTIVE_ENABLED] = settings.mediaPipeAdaptiveEnabled
            preferences[PreferencesKeys.MEDIAPIPE_PRESET] = settings.mediaPipePreset.name
            // Blendshape smoothing settings
            preferences[PreferencesKeys.BLENDSHAPE_SMOOTHING_ENABLED] = settings.blendshapeSmoothingEnabled
            preferences[PreferencesKeys.BLENDSHAPE_MIN_CUTOFF] = settings.blendshapeMinCutoff
            preferences[PreferencesKeys.BLENDSHAPE_BETA] = settings.blendshapeBeta
            // Velocity control settings
            preferences[PreferencesKeys.VELOCITY_CONTROL_ENABLED] = settings.velocityControlEnabled
            preferences[PreferencesKeys.VELOCITY_CONTROL_PRESET] = settings.velocityControlPreset
            preferences[PreferencesKeys.VELOCITY_DEAD_ZONE] = settings.velocityDeadZone
            preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD] = settings.velocitySlowThreshold
            preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD] = settings.velocityFastThreshold
            preferences[PreferencesKeys.VELOCITY_DEAD_ZONE_EXIT] = settings.velocityDeadZoneExit
            preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD_EXIT] = settings.velocitySlowThresholdExit
            preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD_EXIT] = settings.velocityFastThresholdExit
            preferences[PreferencesKeys.VELOCITY_SLOW_SPEED] = settings.velocitySlowSpeed
            preferences[PreferencesKeys.VELOCITY_MEDIUM_SPEED] = settings.velocityMediumSpeed
            preferences[PreferencesKeys.VELOCITY_FAST_SPEED] = settings.velocityFastSpeed
            preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_ENABLED] = settings.velocityDirectionLockEnabled
            preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_RATIO] = settings.velocityDirectionLockRatio
            preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_DURATION_MS] = settings.velocityDirectionLockDurationMs
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_ENABLED] = settings.velocityAccelerationEnabled
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_RAMP_UP_MS] = settings.velocityAccelerationRampUpMs
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_START_MULTIPLIER] = settings.velocityAccelerationStartMultiplier
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_START_MS] = settings.velocityAccelerationStartMs
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_MAX_MULTIPLIER] = settings.velocityAccelerationMaxMultiplier
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_MAX_TIME_MS] = settings.velocityAccelerationMaxTimeMs
            preferences[PreferencesKeys.VELOCITY_EDGE_RESET_ENABLED] = settings.velocityEdgeResetEnabled
            preferences[PreferencesKeys.VELOCITY_EDGE_THRESHOLD_PX] = settings.velocityEdgeThresholdPx
            preferences[PreferencesKeys.VELOCITY_EDGE_RESET_DELAY_MS] = settings.velocityEdgeResetDelayMs
            // 影片播放自動隱藏游標
            preferences[PreferencesKeys.VIDEO_AUTO_HIDE_CURSOR_ENABLED] = settings.videoAutoHideCursorEnabled
        }
    }

    suspend fun updateAccelerationSettings(enabled: Boolean, strength: Float, threshold: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.ACCELERATION_ENABLED] = enabled
            preferences[PreferencesKeys.ACCELERATION_STRENGTH] = strength
            preferences[PreferencesKeys.ACCELERATION_THRESHOLD] = threshold
        }
    }

    // Calibration data flow
    val calibrationFlow: Flow<CalibrationData> = context.dataStore.data
        .map { preferences ->
            CalibrationData(
                yawMin = preferences[PreferencesKeys.CALIBRATION_YAW_MIN] ?: -0.5f,
                yawMax = preferences[PreferencesKeys.CALIBRATION_YAW_MAX] ?: 0.5f,
                pitchMin = preferences[PreferencesKeys.CALIBRATION_PITCH_MIN] ?: -0.3f,
                pitchMax = preferences[PreferencesKeys.CALIBRATION_PITCH_MAX] ?: 0.3f,
                yawCenter = preferences[PreferencesKeys.CALIBRATION_YAW_CENTER] ?: 0f,
                pitchCenter = preferences[PreferencesKeys.CALIBRATION_PITCH_CENTER] ?: 0f,
                rangeMultiplier = preferences[PreferencesKeys.CALIBRATION_RANGE_MULTIPLIER] ?: CalibrationData.MULTIPLIER_BALANCED,
                sensitivityUp = preferences[PreferencesKeys.SENSITIVITY_UP] ?: 1.4f,
                sensitivityDown = preferences[PreferencesKeys.SENSITIVITY_DOWN] ?: 1.0f,
                sensitivityLeft = preferences[PreferencesKeys.SENSITIVITY_LEFT] ?: 1.0f,
                sensitivityRight = preferences[PreferencesKeys.SENSITIVITY_RIGHT] ?: 1.0f,
                offsetX = preferences[PreferencesKeys.OFFSET_X] ?: 0f,
                offsetY = preferences[PreferencesKeys.OFFSET_Y] ?: 0f,
                isCalibrated = preferences[PreferencesKeys.CALIBRATION_IS_CALIBRATED] ?: false
            )
        }

    suspend fun updateCalibrationData(calibration: CalibrationData) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CALIBRATION_YAW_MIN] = calibration.yawMin
            preferences[PreferencesKeys.CALIBRATION_YAW_MAX] = calibration.yawMax
            preferences[PreferencesKeys.CALIBRATION_PITCH_MIN] = calibration.pitchMin
            preferences[PreferencesKeys.CALIBRATION_PITCH_MAX] = calibration.pitchMax
            preferences[PreferencesKeys.CALIBRATION_YAW_CENTER] = calibration.yawCenter
            preferences[PreferencesKeys.CALIBRATION_PITCH_CENTER] = calibration.pitchCenter
            preferences[PreferencesKeys.CALIBRATION_RANGE_MULTIPLIER] = calibration.rangeMultiplier
            preferences[PreferencesKeys.SENSITIVITY_UP] = calibration.sensitivityUp
            preferences[PreferencesKeys.SENSITIVITY_DOWN] = calibration.sensitivityDown
            preferences[PreferencesKeys.SENSITIVITY_LEFT] = calibration.sensitivityLeft
            preferences[PreferencesKeys.SENSITIVITY_RIGHT] = calibration.sensitivityRight
            preferences[PreferencesKeys.OFFSET_X] = calibration.offsetX
            preferences[PreferencesKeys.OFFSET_Y] = calibration.offsetY
            preferences[PreferencesKeys.CALIBRATION_IS_CALIBRATED] = calibration.isCalibrated
        }
    }

    suspend fun updateRangeMultiplier(multiplier: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CALIBRATION_RANGE_MULTIPLIER] = multiplier
        }
    }

    suspend fun clearCalibration() {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CALIBRATION_IS_CALIBRATED] = false
        }
    }

    /**
     * 更新偏移補正
     */
    suspend fun updateOffset(offsetX: Float, offsetY: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.OFFSET_X] = offsetX
            preferences[PreferencesKeys.OFFSET_Y] = offsetY
        }
    }

    /**
     * 更新方向靈敏度
     */
    suspend fun updateDirectionalSensitivity(
        up: Float,
        down: Float,
        left: Float,
        right: Float
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SENSITIVITY_UP] = up
            preferences[PreferencesKeys.SENSITIVITY_DOWN] = down
            preferences[PreferencesKeys.SENSITIVITY_LEFT] = left
            preferences[PreferencesKeys.SENSITIVITY_RIGHT] = right
        }
    }

    // 死區設定已統一到 ResponseCurve，移除獨立的 updateDeadZone 等方法

    /**
     * 更新相機 FPS 模式
     */
    suspend fun updateCameraFpsMode(mode: CameraFpsMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CAMERA_FPS_MODE] = mode.name
        }
    }

    /**
     * 更新自訂 FPS
     * @param fps 使用者輸入的 FPS，會自動修正到合法範圍
     * @param cameraMaxFps 相機支援的最大 FPS
     */
    suspend fun updateCustomFps(fps: Int, cameraMaxFps: Int = CameraFpsMode.MAX_FPS) {
        val validatedFps = CameraFpsMode.validateFps(fps, cameraMaxFps)
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CUSTOM_FPS] = validatedFps
        }
    }

    /**
     * 同時更新 FPS 模式和自訂值
     */
    suspend fun updateCameraFpsSettings(mode: CameraFpsMode, customFps: Int = 30, cameraMaxFps: Int = CameraFpsMode.MAX_FPS) {
        val validatedFps = CameraFpsMode.validateFps(customFps, cameraMaxFps)
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CAMERA_FPS_MODE] = mode.name
            preferences[PreferencesKeys.CUSTOM_FPS] = validatedFps
        }
    }

    // ============ 響應曲線設定 ============

    /**
     * 更新響應曲線設定
     */
    suspend fun updateResponseCurveSettings(
        enabled: Boolean,
        deadZone: Float,
        precisionThreshold: Float,
        precisionSensitivity: Float,
        fastMaxSensitivity: Float,
        curveType: String,
        preset: String = "CUSTOM"
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = enabled
            preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = deadZone
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = precisionThreshold
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = precisionSensitivity
            preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = fastMaxSensitivity
            preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = curveType
            preferences[PreferencesKeys.RESPONSE_CURVE_PRESET] = preset
        }
    }

    /**
     * 使用預設模式更新響應曲線
     */
    suspend fun updateResponseCurvePreset(preset: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.RESPONSE_CURVE_PRESET] = preset
            // 根據預設模式設定對應的值
            when (preset) {
                "PRECISION" -> {
                    preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = true
                    preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = 0.06f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = 0.5f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = 0.3f
                    preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = 1.5f
                    preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = "SMOOTH"
                }
                "FAST" -> {
                    preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = true
                    preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = 0.04f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = 0.25f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = 0.5f
                    preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = 2.5f
                    preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = "DYNAMIC"
                }
                "LINEAR_ONLY" -> {
                    preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = true
                    preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = 0.05f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = 1.0f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = 1.0f
                    preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = 1.0f
                    preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = "LINEAR"
                }
                "DISABLED" -> {
                    preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = false
                }
                else -> { // DEFAULT
                    preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = true
                    preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = 0.05f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = 0.35f
                    preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = 0.4f
                    preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = 2.0f
                    preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = "SMOOTH"
                }
            }
        }
    }

    /**
     * 切換響應曲線啟用狀態
     */
    suspend fun updateResponseCurveEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = enabled
        }
    }

    // ============ 自訂設定檔功能 ============

    /**
     * 檢查是否有已儲存的自訂設定檔
     */
    val hasCustomProfileFlow: Flow<Boolean> = context.dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.HAS_CUSTOM_PROFILE] ?: false
        }

    /**
     * 將當前設定儲存為自訂設定檔（「我的設定」）
     */
    suspend fun saveCurrentAsCustomProfile() {
        context.dataStore.edit { preferences ->
            // 標記有自訂設定檔
            preferences[PreferencesKeys.HAS_CUSTOM_PROFILE] = true

            // 複製當前設定到自訂設定檔
            preferences[PreferencesKeys.CUSTOM_SENSITIVITY_X] = preferences[PreferencesKeys.SENSITIVITY_X] ?: 200f
            preferences[PreferencesKeys.CUSTOM_SENSITIVITY_Y] = preferences[PreferencesKeys.SENSITIVITY_Y] ?: 200f
            preferences[PreferencesKeys.CUSTOM_SMOOTHING_FACTOR] = preferences[PreferencesKeys.SMOOTHING_FACTOR] ?: 0.5f
            preferences[PreferencesKeys.CUSTOM_DWELL_ENABLED] = preferences[PreferencesKeys.DWELL_ENABLED] ?: true
            preferences[PreferencesKeys.CUSTOM_DWELL_TIME_MS] = preferences[PreferencesKeys.DWELL_TIME_MS] ?: 1000L
            preferences[PreferencesKeys.CUSTOM_DWELL_RADIUS_PX] = preferences[PreferencesKeys.DWELL_RADIUS_PX] ?: 80f
            preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_ENABLED] = preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] ?: true
            preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_DEAD_ZONE] = preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] ?: 0.05f
            preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_PRECISION_THRESHOLD] = preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] ?: 0.35f
            preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_PRECISION_SENSITIVITY] = preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] ?: 0.4f
            preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] ?: 2.0f
            preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_TYPE] = preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] ?: "SMOOTH"
            preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_PRESET] = preferences[PreferencesKeys.RESPONSE_CURVE_PRESET] ?: "DEFAULT"
            // 死區設定已統一到 RESPONSE_CURVE_DEAD_ZONE
        }
    }

    /**
     * 載入自訂設定檔（恢復「我的設定」）
     */
    suspend fun loadCustomProfile() {
        context.dataStore.edit { preferences ->
            // 確認有自訂設定檔
            if (preferences[PreferencesKeys.HAS_CUSTOM_PROFILE] != true) return@edit

            // 從自訂設定檔恢復設定
            preferences[PreferencesKeys.SENSITIVITY_X] = preferences[PreferencesKeys.CUSTOM_SENSITIVITY_X] ?: 200f
            preferences[PreferencesKeys.SENSITIVITY_Y] = preferences[PreferencesKeys.CUSTOM_SENSITIVITY_Y] ?: 200f
            preferences[PreferencesKeys.SMOOTHING_FACTOR] = preferences[PreferencesKeys.CUSTOM_SMOOTHING_FACTOR] ?: 0.5f
            preferences[PreferencesKeys.DWELL_ENABLED] = preferences[PreferencesKeys.CUSTOM_DWELL_ENABLED] ?: true
            preferences[PreferencesKeys.DWELL_TIME_MS] = preferences[PreferencesKeys.CUSTOM_DWELL_TIME_MS] ?: 1000L
            preferences[PreferencesKeys.DWELL_RADIUS_PX] = preferences[PreferencesKeys.CUSTOM_DWELL_RADIUS_PX] ?: 80f
            preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_ENABLED] ?: true
            preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_DEAD_ZONE] ?: 0.05f
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_PRECISION_THRESHOLD] ?: 0.35f
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_PRECISION_SENSITIVITY] ?: 0.4f
            preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_FAST_MAX_SENSITIVITY] ?: 2.0f
            preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_TYPE] ?: "SMOOTH"
            preferences[PreferencesKeys.RESPONSE_CURVE_PRESET] = preferences[PreferencesKeys.CUSTOM_RESPONSE_CURVE_PRESET] ?: "DEFAULT"
            // 死區設定已統一到 RESPONSE_CURVE_DEAD_ZONE
        }
    }

    /**
     * 刪除自訂設定檔
     */
    suspend fun deleteCustomProfile() {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAS_CUSTOM_PROFILE] = false
        }
    }

    /**
     * 重置為系統預設值（不影響自訂設定檔）
     */
    suspend fun resetToSystemDefaults() {
        val defaults = UserSettings()
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SENSITIVITY_X] = defaults.sensitivityX
            preferences[PreferencesKeys.SENSITIVITY_Y] = defaults.sensitivityY
            preferences[PreferencesKeys.SMOOTHING_FACTOR] = defaults.smoothingFactor
            preferences[PreferencesKeys.DWELL_ENABLED] = defaults.dwellEnabled
            preferences[PreferencesKeys.DWELL_TIME_MS] = defaults.dwellTimeMs
            preferences[PreferencesKeys.DWELL_RADIUS_PX] = defaults.dwellRadiusPx
            preferences[PreferencesKeys.RESPONSE_CURVE_ENABLED] = defaults.responseCurveEnabled
            preferences[PreferencesKeys.RESPONSE_CURVE_DEAD_ZONE] = defaults.responseCurveDeadZone
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_THRESHOLD] = defaults.responseCurvePrecisionThreshold
            preferences[PreferencesKeys.RESPONSE_CURVE_PRECISION_SENSITIVITY] = defaults.responseCurvePrecisionSensitivity
            preferences[PreferencesKeys.RESPONSE_CURVE_FAST_MAX_SENSITIVITY] = defaults.responseCurveFastMaxSensitivity
            preferences[PreferencesKeys.RESPONSE_CURVE_TYPE] = defaults.responseCurveType
            preferences[PreferencesKeys.RESPONSE_CURVE_PRESET] = defaults.responseCurvePreset
            // 死區設定已統一到 RESPONSE_CURVE_DEAD_ZONE
        }
    }

    // ============ 吸附設定 ============

    /**
     * 吸附設定 Flow
     */
    val snappingConfigFlow: Flow<SnappingConfig> = context.dataStore.data
        .map { preferences ->
            SnappingConfig(
                enabled = preferences[PreferencesKeys.SNAPPING_ENABLED] ?: true,
                mode = preferences[PreferencesKeys.SNAPPING_MODE]?.let {
                    try { SnappingMode.valueOf(it) } catch (e: Exception) { SnappingMode.HARD }
                } ?: SnappingMode.HARD,
                snapRadiusDp = preferences[PreferencesKeys.SNAPPING_RADIUS_DP] ?: 50f,
                exitRadiusMultiplier = preferences[PreferencesKeys.SNAPPING_EXIT_MULTIPLIER] ?: 1.2f,
                magnetStrength = preferences[PreferencesKeys.SNAPPING_MAGNET_STRENGTH] ?: 0.3f,
                magnetSnapThresholdDp = preferences[PreferencesKeys.SNAPPING_MAGNET_SNAP_THRESHOLD] ?: 15f,
                filterLargeElements = preferences[PreferencesKeys.SNAPPING_FILTER_LARGE] ?: true,
                maxElementWidth = preferences[PreferencesKeys.SNAPPING_MAX_WIDTH] ?: 600,
                maxElementHeight = preferences[PreferencesKeys.SNAPPING_MAX_HEIGHT] ?: 300,
                filterSmallElements = preferences[PreferencesKeys.SNAPPING_FILTER_SMALL] ?: true,
                minElementSize = preferences[PreferencesKeys.SNAPPING_MIN_SIZE] ?: 20,
                showTargetHighlight = preferences[PreferencesKeys.SNAPPING_SHOW_HIGHLIGHT] ?: true,
                hideCursorWhenSnapped = preferences[PreferencesKeys.SNAPPING_HIDE_CURSOR] ?: true,
                // 離散導航設定
                discreteNavigationMode = preferences[PreferencesKeys.DISCRETE_NAVIGATION_MODE]?.let {
                    try { DiscreteNavigationMode.valueOf(it) } catch (e: Exception) { DiscreteNavigationMode.AUTO }
                } ?: DiscreteNavigationMode.AUTO,
                densityRadiusDp = preferences[PreferencesKeys.DISCRETE_DENSITY_RADIUS_DP] ?: 80f,
                densityThreshold = preferences[PreferencesKeys.DISCRETE_DENSITY_THRESHOLD] ?: 2,
                directionTurnThreshold = preferences[PreferencesKeys.DISCRETE_TURN_THRESHOLD] ?: 10f,
                directionReturnThreshold = preferences[PreferencesKeys.DISCRETE_RETURN_THRESHOLD] ?: 5f,
                directionCooldownMs = preferences[PreferencesKeys.DISCRETE_COOLDOWN_MS] ?: 300L
            )
        }

    /**
     * 更新吸附啟用狀態
     */
    suspend fun updateSnappingEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SNAPPING_ENABLED] = enabled
        }
    }

    /**
     * 更新吸附模式
     */
    suspend fun updateSnappingMode(mode: SnappingMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SNAPPING_MODE] = mode.name
        }
    }

    /**
     * 更新吸附半徑
     */
    suspend fun updateSnappingRadius(radiusDp: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SNAPPING_RADIUS_DP] = radiusDp
        }
    }

    /**
     * 更新完整吸附設定
     */
    suspend fun updateSnappingConfig(config: SnappingConfig) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SNAPPING_ENABLED] = config.enabled
            preferences[PreferencesKeys.SNAPPING_MODE] = config.mode.name
            preferences[PreferencesKeys.SNAPPING_RADIUS_DP] = config.snapRadiusDp
            preferences[PreferencesKeys.SNAPPING_EXIT_MULTIPLIER] = config.exitRadiusMultiplier
            preferences[PreferencesKeys.SNAPPING_MAGNET_STRENGTH] = config.magnetStrength
            preferences[PreferencesKeys.SNAPPING_MAGNET_SNAP_THRESHOLD] = config.magnetSnapThresholdDp
            preferences[PreferencesKeys.SNAPPING_FILTER_LARGE] = config.filterLargeElements
            preferences[PreferencesKeys.SNAPPING_MAX_WIDTH] = config.maxElementWidth
            preferences[PreferencesKeys.SNAPPING_MAX_HEIGHT] = config.maxElementHeight
            preferences[PreferencesKeys.SNAPPING_FILTER_SMALL] = config.filterSmallElements
            preferences[PreferencesKeys.SNAPPING_MIN_SIZE] = config.minElementSize
            preferences[PreferencesKeys.SNAPPING_SHOW_HIGHLIGHT] = config.showTargetHighlight
            preferences[PreferencesKeys.SNAPPING_HIDE_CURSOR] = config.hideCursorWhenSnapped
            // 離散導航設定
            preferences[PreferencesKeys.DISCRETE_NAVIGATION_MODE] = config.discreteNavigationMode.name
            preferences[PreferencesKeys.DISCRETE_DENSITY_RADIUS_DP] = config.densityRadiusDp
            preferences[PreferencesKeys.DISCRETE_DENSITY_THRESHOLD] = config.densityThreshold
            preferences[PreferencesKeys.DISCRETE_TURN_THRESHOLD] = config.directionTurnThreshold
            preferences[PreferencesKeys.DISCRETE_RETURN_THRESHOLD] = config.directionReturnThreshold
            preferences[PreferencesKeys.DISCRETE_COOLDOWN_MS] = config.directionCooldownMs
        }
    }

    /**
     * 更新吸附黏性（脫離倍數）
     */
    suspend fun updateSnappingExitMultiplier(multiplier: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SNAPPING_EXIT_MULTIPLIER] = multiplier
        }
    }

    /**
     * 更新磁鐵模式強度
     */
    suspend fun updateSnappingMagnetStrength(strength: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SNAPPING_MAGNET_STRENGTH] = strength
        }
    }

    /**
     * 更新吸附時是否隱藏游標
     */
    suspend fun updateSnappingHideCursor(hide: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.SNAPPING_HIDE_CURSOR] = hide
        }
    }

    // ============ MediaPipe 臉部辨識設定 ============

    /**
     * 更新 MediaPipe 預設模式
     * 會根據預設模式自動設定對應的信心閾值
     */
    suspend fun updateMediaPipePreset(preset: MediaPipePreset) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDIAPIPE_PRESET] = preset.name
            // 根據預設模式設定對應的閾值
            if (preset != MediaPipePreset.CUSTOM) {
                preferences[PreferencesKeys.MEDIAPIPE_DETECTION_CONFIDENCE] = preset.detectionConfidence
                preferences[PreferencesKeys.MEDIAPIPE_PRESENCE_CONFIDENCE] = preset.presenceConfidence
                preferences[PreferencesKeys.MEDIAPIPE_TRACKING_CONFIDENCE] = preset.trackingConfidence
            }
        }
    }

    /**
     * 更新 MediaPipe 偵測信心閾值
     */
    suspend fun updateMediaPipeDetectionConfidence(confidence: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDIAPIPE_DETECTION_CONFIDENCE] = confidence.coerceIn(0.1f, 1.0f)
            preferences[PreferencesKeys.MEDIAPIPE_PRESET] = MediaPipePreset.CUSTOM.name
        }
    }

    /**
     * 更新 MediaPipe 存在信心閾值
     */
    suspend fun updateMediaPipePresenceConfidence(confidence: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDIAPIPE_PRESENCE_CONFIDENCE] = confidence.coerceIn(0.1f, 1.0f)
            preferences[PreferencesKeys.MEDIAPIPE_PRESET] = MediaPipePreset.CUSTOM.name
        }
    }

    /**
     * 更新 MediaPipe 追蹤信心閾值
     */
    suspend fun updateMediaPipeTrackingConfidence(confidence: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDIAPIPE_TRACKING_CONFIDENCE] = confidence.coerceIn(0.1f, 1.0f)
            preferences[PreferencesKeys.MEDIAPIPE_PRESET] = MediaPipePreset.CUSTOM.name
        }
    }

    /**
     * 更新所有 MediaPipe 信心閾值（同步調整）
     */
    suspend fun updateMediaPipeAllConfidences(detection: Float, presence: Float, tracking: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDIAPIPE_DETECTION_CONFIDENCE] = detection.coerceIn(0.1f, 1.0f)
            preferences[PreferencesKeys.MEDIAPIPE_PRESENCE_CONFIDENCE] = presence.coerceIn(0.1f, 1.0f)
            preferences[PreferencesKeys.MEDIAPIPE_TRACKING_CONFIDENCE] = tracking.coerceIn(0.1f, 1.0f)
            preferences[PreferencesKeys.MEDIAPIPE_PRESET] = MediaPipePreset.CUSTOM.name
        }
    }

    /**
     * 更新 GPU 加速開關
     */
    suspend fun updateMediaPipeGpuEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDIAPIPE_GPU_ENABLED] = enabled
        }
    }

    /**
     * 更新自適應閾值開關
     */
    suspend fun updateMediaPipeAdaptiveEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.MEDIAPIPE_ADAPTIVE_ENABLED] = enabled
        }
    }

    // ============ Blendshape 平滑設定 ============

    /**
     * 更新 Blendshape 平滑開關
     */
    suspend fun updateBlendshapeSmoothingEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLENDSHAPE_SMOOTHING_ENABLED] = enabled
        }
    }

    /**
     * 更新 Blendshape 最小截止頻率
     * @param minCutoff 範圍 0.5~2.0，越低越平滑
     */
    suspend fun updateBlendshapeMinCutoff(minCutoff: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLENDSHAPE_MIN_CUTOFF] = minCutoff.coerceIn(0.5f, 2.0f)
        }
    }

    /**
     * 更新 Blendshape 速度係數
     * @param beta 範圍 0.0~1.0，越高對快速變化越靈敏
     */
    suspend fun updateBlendshapeBeta(beta: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLENDSHAPE_BETA] = beta.coerceIn(0.0f, 1.0f)
        }
    }

    /**
     * 更新完整 Blendshape 平滑設定
     */
    suspend fun updateBlendshapeSmoothingSettings(enabled: Boolean, minCutoff: Float, beta: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BLENDSHAPE_SMOOTHING_ENABLED] = enabled
            preferences[PreferencesKeys.BLENDSHAPE_MIN_CUTOFF] = minCutoff.coerceIn(0.5f, 2.0f)
            preferences[PreferencesKeys.BLENDSHAPE_BETA] = beta.coerceIn(0.0f, 1.0f)
        }
    }

    // ============ 游標控制模式設定 ============

    /**
     * 更新游標控制模式
     */
    suspend fun updateCursorControlMode(mode: CursorControlMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CURSOR_CONTROL_MODE] = mode.name
        }
    }

    /**
     * 更新 HeadPose 策略設定
     */
    suspend fun updateHeadPoseStrategySettings(
        maxAngle: Float,
        averageFrames: Int,
        outlierSigma: Float
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HEAD_POSE_MAX_ANGLE] = maxAngle.coerceIn(5f, 30f)
            preferences[PreferencesKeys.HEAD_POSE_AVERAGE_FRAMES] = averageFrames.coerceIn(1, 10)
            preferences[PreferencesKeys.HEAD_POSE_OUTLIER_SIGMA] = outlierSigma.coerceIn(1f, 5f)
        }
    }

    /**
     * 更新 HeadPose 有效角度範圍
     */
    suspend fun updateHeadPoseMaxAngle(maxAngle: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HEAD_POSE_MAX_ANGLE] = maxAngle.coerceIn(5f, 30f)
        }
    }

    /**
     * 更新 HeadPose 多幀平均數
     */
    suspend fun updateHeadPoseAverageFrames(frames: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HEAD_POSE_AVERAGE_FRAMES] = frames.coerceIn(1, 10)
        }
    }

    /**
     * 更新 Landmark 策略設定
     */
    suspend fun updateLandmarkStrategySettings(
        sensitivityX: Float,
        sensitivityY: Float,
        averageFrames: Int
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANDMARK_SENSITIVITY_X] = sensitivityX.coerceIn(0.5f, 5f)
            preferences[PreferencesKeys.LANDMARK_SENSITIVITY_Y] = sensitivityY.coerceIn(0.5f, 5f)
            preferences[PreferencesKeys.LANDMARK_AVERAGE_FRAMES] = averageFrames.coerceIn(1, 10)
        }
    }

    /**
     * 更新 Landmark X 軸靈敏度
     */
    suspend fun updateLandmarkSensitivityX(sensitivity: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANDMARK_SENSITIVITY_X] = sensitivity.coerceIn(0.5f, 5f)
        }
    }

    /**
     * 更新 Landmark Y 軸靈敏度
     */
    suspend fun updateLandmarkSensitivityY(sensitivity: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANDMARK_SENSITIVITY_Y] = sensitivity.coerceIn(0.5f, 5f)
        }
    }

    /**
     * 更新 Landmark 多幀平均數
     */
    suspend fun updateLandmarkAverageFrames(frames: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LANDMARK_AVERAGE_FRAMES] = frames.coerceIn(1, 10)
        }
    }

    // ============ 離散導航設定 ============

    /**
     * 更新離散導航模式
     */
    suspend fun updateDiscreteNavigationMode(mode: DiscreteNavigationMode) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISCRETE_NAVIGATION_MODE] = mode.name
        }
    }

    /**
     * 更新密集區域判定半徑
     */
    suspend fun updateDiscreteDensityRadius(radiusDp: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISCRETE_DENSITY_RADIUS_DP] = radiusDp.coerceIn(40f, 160f)
        }
    }

    /**
     * 更新密集區域判定閾值
     */
    suspend fun updateDiscreteDensityThreshold(threshold: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISCRETE_DENSITY_THRESHOLD] = threshold.coerceIn(1, 5)
        }
    }

    /**
     * 更新方向手勢轉頭閾值
     */
    suspend fun updateDirectionTurnThreshold(threshold: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISCRETE_TURN_THRESHOLD] = threshold.coerceIn(5f, 20f)
        }
    }

    /**
     * 更新方向手勢回正閾值
     */
    suspend fun updateDirectionReturnThreshold(threshold: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISCRETE_RETURN_THRESHOLD] = threshold.coerceIn(2f, 10f)
        }
    }

    /**
     * 更新方向手勢冷卻時間
     */
    suspend fun updateDirectionCooldownMs(cooldownMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISCRETE_COOLDOWN_MS] = cooldownMs.coerceIn(100L, 1000L)
        }
    }

    /**
     * 更新完整離散導航設定
     */
    suspend fun updateDiscreteNavigationSettings(
        mode: DiscreteNavigationMode,
        densityRadiusDp: Float,
        densityThreshold: Int,
        turnThreshold: Float,
        returnThreshold: Float,
        cooldownMs: Long
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISCRETE_NAVIGATION_MODE] = mode.name
            preferences[PreferencesKeys.DISCRETE_DENSITY_RADIUS_DP] = densityRadiusDp.coerceIn(40f, 160f)
            preferences[PreferencesKeys.DISCRETE_DENSITY_THRESHOLD] = densityThreshold.coerceIn(1, 5)
            preferences[PreferencesKeys.DISCRETE_TURN_THRESHOLD] = turnThreshold.coerceIn(5f, 20f)
            preferences[PreferencesKeys.DISCRETE_RETURN_THRESHOLD] = returnThreshold.coerceIn(2f, 10f)
            preferences[PreferencesKeys.DISCRETE_COOLDOWN_MS] = cooldownMs.coerceIn(100L, 1000L)
        }
    }

    // ============ 速度控制模式設定 ============

    /**
     * 更新速度控制模式開關
     */
    suspend fun updateVelocityControlEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_CONTROL_ENABLED] = enabled
        }
    }

    /**
     * 更新速度控制預設模式
     */
    suspend fun updateVelocityControlPreset(preset: String) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_CONTROL_PRESET] = preset
            // 根據預設模式設定對應的值
            when (preset) {
                "PRECISION" -> {
                    preferences[PreferencesKeys.VELOCITY_DEAD_ZONE] = 0.06f
                    preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD] = 0.30f
                    preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD] = 0.55f
                    preferences[PreferencesKeys.VELOCITY_DEAD_ZONE_EXIT] = 0.04f
                    preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD_EXIT] = 0.22f
                    preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD_EXIT] = 0.45f
                    preferences[PreferencesKeys.VELOCITY_SLOW_SPEED] = 60f
                    preferences[PreferencesKeys.VELOCITY_MEDIUM_SPEED] = 150f
                    preferences[PreferencesKeys.VELOCITY_FAST_SPEED] = 350f
                    preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_RATIO] = 1.8f
                }
                "FAST" -> {
                    preferences[PreferencesKeys.VELOCITY_DEAD_ZONE] = 0.04f
                    preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD] = 0.15f
                    preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD] = 0.35f
                    preferences[PreferencesKeys.VELOCITY_DEAD_ZONE_EXIT] = 0.025f
                    preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD_EXIT] = 0.10f
                    preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD_EXIT] = 0.25f
                    preferences[PreferencesKeys.VELOCITY_SLOW_SPEED] = 100f
                    preferences[PreferencesKeys.VELOCITY_MEDIUM_SPEED] = 280f
                    preferences[PreferencesKeys.VELOCITY_FAST_SPEED] = 650f
                    preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_RATIO] = 2.2f
                }
                else -> { // DEFAULT
                    preferences[PreferencesKeys.VELOCITY_DEAD_ZONE] = 0.05f
                    preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD] = 0.20f
                    preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD] = 0.45f
                    preferences[PreferencesKeys.VELOCITY_DEAD_ZONE_EXIT] = 0.03f
                    preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD_EXIT] = 0.15f
                    preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD_EXIT] = 0.35f
                    preferences[PreferencesKeys.VELOCITY_SLOW_SPEED] = 80f
                    preferences[PreferencesKeys.VELOCITY_MEDIUM_SPEED] = 200f
                    preferences[PreferencesKeys.VELOCITY_FAST_SPEED] = 500f
                    preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_RATIO] = 2.0f
                }
            }
        }
    }

    /**
     * 更新速度控制的速度設定
     */
    suspend fun updateVelocityControlSpeeds(slow: Float, medium: Float, fast: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_SLOW_SPEED] = slow.coerceIn(30f, 1000f)
            preferences[PreferencesKeys.VELOCITY_MEDIUM_SPEED] = medium.coerceIn(30f, 1000f)
            preferences[PreferencesKeys.VELOCITY_FAST_SPEED] = fast.coerceIn(30f, 1000f)
            preferences[PreferencesKeys.VELOCITY_CONTROL_PRESET] = "CUSTOM"
        }
    }

    /**
     * 更新速度控制的閾值設定
     */
    suspend fun updateVelocityControlThresholds(
        deadZone: Float,
        slowThreshold: Float,
        fastThreshold: Float
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_DEAD_ZONE] = deadZone.coerceIn(0.02f, 0.15f)
            preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD] = slowThreshold.coerceIn(0.10f, 0.80f)
            preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD] = fastThreshold.coerceIn(0.10f, 0.80f)
            // 自動計算遲滯閾值
            preferences[PreferencesKeys.VELOCITY_DEAD_ZONE_EXIT] = (deadZone * 0.6f).coerceIn(0.01f, deadZone)
            preferences[PreferencesKeys.VELOCITY_SLOW_THRESHOLD_EXIT] = (slowThreshold * 0.75f).coerceIn(deadZone, slowThreshold)
            preferences[PreferencesKeys.VELOCITY_FAST_THRESHOLD_EXIT] = (fastThreshold * 0.8f).coerceIn(slowThreshold, fastThreshold)
            preferences[PreferencesKeys.VELOCITY_CONTROL_PRESET] = "CUSTOM"
        }
    }

    /**
     * 更新速度控制的方向鎖定設定
     */
    suspend fun updateVelocityDirectionLock(enabled: Boolean, ratio: Float, durationMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_ENABLED] = enabled
            preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_RATIO] = ratio.coerceIn(1.2f, 4.0f)
            preferences[PreferencesKeys.VELOCITY_DIRECTION_LOCK_DURATION_MS] = durationMs.coerceIn(50L, 500L)
        }
    }

    /**
     * 更新速度控制的加速度曲線設定
     */
    suspend fun updateVelocityAcceleration(
        enabled: Boolean,
        rampUpMs: Long,
        startMultiplier: Float,
        accelerationStartMs: Long,
        maxMultiplier: Float,
        maxTimeMs: Long
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_ENABLED] = enabled
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_RAMP_UP_MS] = rampUpMs.coerceIn(100L, 1000L)
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_START_MULTIPLIER] = startMultiplier.coerceIn(0.3f, 1.0f)
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_START_MS] = accelerationStartMs.coerceIn(500L, 5000L)
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_MAX_MULTIPLIER] = maxMultiplier.coerceIn(1.0f, 3.0f)
            preferences[PreferencesKeys.VELOCITY_ACCELERATION_MAX_TIME_MS] = maxTimeMs.coerceIn(1000L, 10000L)
        }
    }

    /**
     * 更新速度控制的邊緣自動回中心設定
     */
    suspend fun updateVelocityEdgeReset(
        enabled: Boolean,
        thresholdPx: Float,
        delayMs: Long
    ) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_EDGE_RESET_ENABLED] = enabled
            preferences[PreferencesKeys.VELOCITY_EDGE_THRESHOLD_PX] = thresholdPx.coerceIn(
                VelocityControlConfig.EDGE_THRESHOLD_MIN,
                VelocityControlConfig.EDGE_THRESHOLD_MAX
            )
            preferences[PreferencesKeys.VELOCITY_EDGE_RESET_DELAY_MS] = delayMs.coerceIn(
                VelocityControlConfig.EDGE_RESET_DELAY_MIN,
                VelocityControlConfig.EDGE_RESET_DELAY_MAX
            )
        }
    }

    /**
     * 更新邊緣自動回中心是否啟用
     */
    suspend fun updateVelocityEdgeResetEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_EDGE_RESET_ENABLED] = enabled
        }
    }

    /**
     * 更新邊緣檢測閾值
     */
    suspend fun updateVelocityEdgeThreshold(thresholdPx: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_EDGE_THRESHOLD_PX] = thresholdPx.coerceIn(
                VelocityControlConfig.EDGE_THRESHOLD_MIN,
                VelocityControlConfig.EDGE_THRESHOLD_MAX
            )
        }
    }

    /**
     * 更新邊緣停留延遲時間
     */
    suspend fun updateVelocityEdgeResetDelay(delayMs: Long) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VELOCITY_EDGE_RESET_DELAY_MS] = delayMs.coerceIn(
                VelocityControlConfig.EDGE_RESET_DELAY_MIN,
                VelocityControlConfig.EDGE_RESET_DELAY_MAX
            )
        }
    }

    // ============ 影片播放自動隱藏游標 ============

    /**
     * 更新影片播放時自動隱藏游標開關
     */
    suspend fun updateVideoAutoHideCursorEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.VIDEO_AUTO_HIDE_CURSOR_ENABLED] = enabled
        }
    }
}
