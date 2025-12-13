package com.example.facenavi.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import android.content.Intent
import android.provider.Settings
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.service.FaceNaviNotificationListenerService
import com.example.facenavi.domain.model.CameraFpsMode
import com.example.facenavi.ui.components.ios.SettingsGroup
import com.example.facenavi.ui.components.ios.SettingsNavigationRow
import com.example.facenavi.ui.components.ios.SettingsSectionTitle
import com.example.facenavi.ui.components.ios.SettingsSliderRow
import com.example.facenavi.ui.components.ios.SettingsSwitchRow
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import kotlinx.coroutines.delay

/**
 * Redesigned Settings Screen - iOS style with LazyColumn
 * Organized into logical sections with grouped cards
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToCalibration: () -> Unit,
    onNavigateToGestureMapping: () -> Unit = {},
    onNavigateToGestureTest: () -> Unit = {},
    onNavigateToComboAction: () -> Unit = {},
    onNavigateToExpressionCalibration: () -> Unit = {},
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val calibration by viewModel.calibration.collectAsState()
    val hasCustomProfile by viewModel.hasCustomProfile.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val context = LocalContext.current

    // 檢查 NotificationListener 權限狀態
    var hasNotificationListenerPermission by remember {
        mutableStateOf(FaceNaviNotificationListenerService.isEnabled(context))
    }

    // 當從系統設定返回時，重新檢查權限狀態
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        hasNotificationListenerPermission = FaceNaviNotificationListenerService.isEnabled(context)
    }

    // Auto-dismiss toast
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2000)
            viewModel.clearToastMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "設定",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = IOSColors.Blue
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // =============================================
            // Section 1: 手勢功能
            // =============================================
            item { SettingsSectionTitle("手勢功能") }
            item {
                SettingsGroup {
                    SettingsNavigationRow(
                        title = "手勢映射",
                        subtitle = "設定臉部表情對應的操作",
                        onClick = onNavigateToGestureMapping
                    )
                    SettingsNavigationRow(
                        title = "手勢測試",
                        subtitle = "即時檢視臉部表情數值",
                        onClick = onNavigateToGestureTest
                    )
                    SettingsNavigationRow(
                        title = "組合動作",
                        subtitle = "設定一個手勢觸發多個連續動作",
                        onClick = onNavigateToComboAction,
                        showDivider = false
                    )
                }
            }

            // =============================================
            // Section 2: 游標控制
            // =============================================
            item { SettingsSectionTitle("游標控制") }
            item {
                SettingsGroup {
                    // Control Mode
                    CursorControlModeSection(
                        selectedMode = settings.cursorControlMode,
                        onModeSelected = { viewModel.updateCursorControlMode(it) },
                        headPoseMaxAngle = settings.headPoseMaxAngle,
                        headPoseAverageFrames = settings.headPoseAverageFrames,
                        headPoseOutlierSigma = settings.headPoseOutlierSigma,
                        onHeadPoseMaxAngleChange = { viewModel.updateHeadPoseMaxAngle(it) },
                        onHeadPoseAverageFramesChange = { viewModel.updateHeadPoseAverageFrames(it) },
                        landmarkSensitivityX = settings.landmarkSensitivityX,
                        landmarkSensitivityY = settings.landmarkSensitivityY,
                        landmarkAverageFrames = settings.landmarkAverageFrames,
                        onLandmarkSensitivityXChange = { viewModel.updateLandmarkSensitivityX(it) },
                        onLandmarkSensitivityYChange = { viewModel.updateLandmarkSensitivityY(it) },
                        onLandmarkAverageFramesChange = { viewModel.updateLandmarkAverageFrames(it) }
                    )
                }
            }

            // Sensitivity sliders
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    // Custom sensitivity toggle
                    SettingsSwitchRow(
                        title = "自訂靈敏度",
                        subtitle = if (settings.customSensitivityEnabled) "已啟用自訂設定" else "使用預設值",
                        checked = settings.customSensitivityEnabled,
                        onCheckedChange = { viewModel.updateCustomSensitivityEnabled(it) },
                        showDivider = settings.customSensitivityEnabled
                    )

                    AnimatedVisibility(
                        visible = settings.customSensitivityEnabled,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column {
                            SettingsSliderRow(
                                title = "水平靈敏度 (X)",
                                value = (settings.sensitivityX - 50f) / 450f,
                                onValueChange = { viewModel.updateSensitivityX(50f + it * 450f) },
                                valueFormatter = { "${settings.sensitivityX.toInt()}" }
                            )
                            SettingsSliderRow(
                                title = "垂直靈敏度 (Y)",
                                value = (settings.sensitivityY - 50f) / 450f,
                                onValueChange = { viewModel.updateSensitivityY(50f + it * 450f) },
                                valueFormatter = { "${settings.sensitivityY.toInt()}" }
                            )
                            SettingsSliderRow(
                                title = "平滑度",
                                value = settings.smoothingFactor,
                                onValueChange = { viewModel.updateSmoothingFactor(it) },
                                valueFormatter = { "%.2f".format(settings.smoothingFactor) },
                                showDivider = false
                            )
                        }
                    }
                }
            }

            // Cursor Movement Mode Section (位置控制 vs 速度控制 - 互斥)
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    // 計算當前模式
                    val currentMode = if (settings.velocityControlEnabled) {
                        CursorMovementMode.VELOCITY
                    } else {
                        CursorMovementMode.POSITION
                    }

                    CursorMovementModeSection(
                        currentMode = currentMode,
                        onModeChange = { viewModel.setCursorMovementMode(it) },

                        // 位置控制（回應曲線）參數
                        responseCurveEnabled = settings.responseCurveEnabled,
                        responseCurvePreset = settings.responseCurvePreset,
                        responseCurveDeadZone = settings.responseCurveDeadZone,
                        responseCurvePrecisionThreshold = settings.responseCurvePrecisionThreshold,
                        responseCurvePrecisionSensitivity = settings.responseCurvePrecisionSensitivity,
                        responseCurveFastMaxSensitivity = settings.responseCurveFastMaxSensitivity,
                        responseCurveCurveType = settings.responseCurveType,
                        onResponseCurvePresetChange = { viewModel.updateResponseCurvePreset(it) },
                        onResponseCurveDeadZoneChange = { viewModel.updateResponseCurveDeadZone(it) },
                        onResponseCurvePrecisionThresholdChange = { viewModel.updateResponseCurvePrecisionThreshold(it) },
                        onResponseCurvePrecisionSensitivityChange = { viewModel.updateResponseCurvePrecisionSensitivity(it) },
                        onResponseCurveFastMaxSensitivityChange = { viewModel.updateResponseCurveFastMaxSensitivity(it) },
                        onResponseCurveCurveTypeChange = { viewModel.updateResponseCurveCurveType(it) },

                        // 速度控制參數
                        velocityControlEnabled = settings.velocityControlEnabled,
                        velocityControlPreset = settings.velocityControlPreset,
                        velocityDeadZone = settings.velocityDeadZone,
                        velocitySlowThreshold = settings.velocitySlowThreshold,
                        velocityFastThreshold = settings.velocityFastThreshold,
                        velocitySlowSpeed = settings.velocitySlowSpeed,
                        velocityMediumSpeed = settings.velocityMediumSpeed,
                        velocityFastSpeed = settings.velocityFastSpeed,
                        velocityDirectionLockEnabled = settings.velocityDirectionLockEnabled,
                        velocityDirectionLockRatio = settings.velocityDirectionLockRatio,
                        velocityAccelerationEnabled = settings.velocityAccelerationEnabled,
                        velocityAccelerationMaxMultiplier = settings.velocityAccelerationMaxMultiplier,
                        velocityEdgeResetEnabled = settings.velocityEdgeResetEnabled,
                        velocityEdgeThresholdPx = settings.velocityEdgeThresholdPx,
                        velocityEdgeResetDelayMs = settings.velocityEdgeResetDelayMs,
                        onVelocityControlPresetChange = { viewModel.updateVelocityControlPreset(it) },
                        onVelocityDeadZoneChange = { viewModel.updateVelocityDeadZone(it) },
                        onVelocitySlowThresholdChange = { viewModel.updateVelocitySlowThreshold(it) },
                        onVelocityFastThresholdChange = { viewModel.updateVelocityFastThreshold(it) },
                        onVelocitySlowSpeedChange = { viewModel.updateVelocitySlowSpeed(it) },
                        onVelocityMediumSpeedChange = { viewModel.updateVelocityMediumSpeed(it) },
                        onVelocityFastSpeedChange = { viewModel.updateVelocityFastSpeed(it) },
                        onVelocityDirectionLockEnabledChange = { viewModel.toggleVelocityDirectionLock(it) },
                        onVelocityDirectionLockRatioChange = { viewModel.updateVelocityDirectionLockRatio(it) },
                        onVelocityAccelerationEnabledChange = { viewModel.toggleVelocityAcceleration(it) },
                        onVelocityAccelerationMaxMultiplierChange = { viewModel.updateVelocityAccelerationMaxMultiplier(it) },
                        onVelocityEdgeResetEnabledChange = { viewModel.toggleVelocityEdgeReset(it) },
                        onVelocityEdgeThresholdChange = { viewModel.updateVelocityEdgeThreshold(it) },
                        onVelocityEdgeResetDelayChange = { viewModel.updateVelocityEdgeResetDelay(it) }
                    )
                }
            }

            // =============================================
            // Section 3: 輔助功能
            // =============================================
            item { SettingsSectionTitle("輔助功能") }
            item {
                SettingsGroup {
                    // Dwell Click
                    SettingsSwitchRow(
                        title = "停留點擊",
                        subtitle = "游標停留時自動點擊",
                        checked = settings.dwellEnabled,
                        onCheckedChange = { viewModel.toggleDwell(it) },
                        showDivider = settings.dwellEnabled
                    )

                    AnimatedVisibility(
                        visible = settings.dwellEnabled,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column {
                            SettingsSliderRow(
                                title = "停留時間",
                                value = (settings.dwellTimeMs - 500f) / 1500f,
                                onValueChange = {
                                    viewModel.updateDwellTime((it * 1500f + 500f).toLong())
                                },
                                valueFormatter = { "${settings.dwellTimeMs}ms" }
                            )
                            SettingsSliderRow(
                                title = "停留半徑",
                                value = (settings.dwellRadiusPx - 30f) / 120f,
                                onValueChange = {
                                    viewModel.updateDwellRadius(it * 120f + 30f)
                                },
                                valueFormatter = { "${settings.dwellRadiusPx.toInt()}px" },
                                showDivider = false
                            )
                        }
                    }
                }
            }

            // Target Snapping
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SnappingSettingsSection(viewModel = viewModel)
                }
            }

            // Discrete Navigation
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    DiscreteNavigationSection(viewModel = viewModel)
                }
            }

            // Video Auto-Hide Cursor
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    SettingsSwitchRow(
                        title = "影片自動隱藏游標",
                        subtitle = "全螢幕播放影片時自動隱藏",
                        checked = settings.videoAutoHideCursorEnabled && hasNotificationListenerPermission,
                        onCheckedChange = { enabled ->
                            if (hasNotificationListenerPermission) {
                                viewModel.updateVideoAutoHideCursorEnabled(enabled)
                            } else {
                                // 開啟通知存取設定頁面
                                val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                                context.startActivity(intent)
                            }
                        },
                        showDivider = !hasNotificationListenerPermission && settings.videoAutoHideCursorEnabled
                    )

                    // 權限提示
                    AnimatedVisibility(
                        visible = !hasNotificationListenerPermission && settings.videoAutoHideCursorEnabled,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "需要通知存取權限",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = IOSColors.Orange
                            )
                            Text(
                                text = "用於偵測影片播放狀態",
                                fontSize = 12.sp,
                                color = IOSColors.Orange.copy(alpha = 0.8f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                            TextButton(
                                onClick = {
                                    val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Text("前往設定", color = IOSColors.Blue)
                            }
                        }
                    }
                }
            }

            // =============================================
            // Section 4: 效能設定
            // =============================================
            item { SettingsSectionTitle("效能設定") }
            item {
                SettingsGroup {
                    // Camera FPS
                    CameraFpsSection(
                        currentMode = settings.cameraFpsMode,
                        customFps = settings.customFps,
                        onModeChange = { viewModel.updateCameraFpsMode(it) },
                        onCustomFpsChange = { viewModel.updateCustomFps(it) }
                    )
                }
            }

            // MediaPipe Settings
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    MediaPipeSettingsSection(
                        preset = settings.mediaPipePreset,
                        detectionConfidence = settings.mediaPipeDetectionConfidence,
                        presenceConfidence = settings.mediaPipePresenceConfidence,
                        trackingConfidence = settings.mediaPipeTrackingConfidence,
                        gpuEnabled = settings.mediaPipeGpuEnabled,
                        adaptiveEnabled = settings.mediaPipeAdaptiveEnabled,
                        blendshapeSmoothingEnabled = settings.blendshapeSmoothingEnabled,
                        blendshapeMinCutoff = settings.blendshapeMinCutoff,
                        blendshapeBeta = settings.blendshapeBeta,
                        onPresetChange = { viewModel.updateMediaPipePreset(it) },
                        onDetectionConfidenceChange = { viewModel.updateMediaPipeDetectionConfidence(it) },
                        onPresenceConfidenceChange = { viewModel.updateMediaPipePresenceConfidence(it) },
                        onTrackingConfidenceChange = { viewModel.updateMediaPipeTrackingConfidence(it) },
                        onGpuEnabledChange = { viewModel.updateMediaPipeGpuEnabled(it) },
                        onAdaptiveEnabledChange = { viewModel.updateMediaPipeAdaptiveEnabled(it) },
                        onBlendshapeSmoothingEnabledChange = { viewModel.updateBlendshapeSmoothingEnabled(it) },
                        onBlendshapeMinCutoffChange = { viewModel.updateBlendshapeMinCutoff(it) },
                        onBlendshapeBetaChange = { viewModel.updateBlendshapeBeta(it) }
                    )
                }
            }

            // =============================================
            // Section 5: 校準設定
            // =============================================
            item { SettingsSectionTitle("校準設定") }
            item {
                SettingsGroup {
                    // Calibration status
                    SettingsNavigationRow(
                        title = "頭部移動範圍",
                        subtitle = if (calibration.isCalibrated)
                            "已依據您的移動範圍校準"
                        else
                            "未校準 - 使用預設值",
                        value = if (calibration.isCalibrated) "重新校準" else "校準",
                        onClick = onNavigateToCalibration
                    )

                    // Expression calibration
                    SettingsNavigationRow(
                        title = "表情校正",
                        subtitle = "校正個人化表情閾值",
                        onClick = onNavigateToExpressionCalibration
                    )

                    // Range multiplier
                    ComfortLevelSection(
                        rangeMultiplier = calibration.rangeMultiplier,
                        onMultiplierChange = { viewModel.updateRangeMultiplier(it) }
                    )
                }
            }

            // Direction sensitivity
            item {
                Spacer(modifier = Modifier.height(8.dp))
                SettingsGroup {
                    DirectionalSensitivitySection(
                        calibration = calibration,
                        onSensitivityUpChange = { viewModel.updateSensitivityUp(it) },
                        onSensitivityDownChange = { viewModel.updateSensitivityDown(it) },
                        onSensitivityLeftChange = { viewModel.updateSensitivityLeft(it) },
                        onSensitivityRightChange = { viewModel.updateSensitivityRight(it) },
                        onOffsetXChange = { viewModel.updateOffsetX(it) },
                        onOffsetYChange = { viewModel.updateOffsetY(it) },
                        onReset = { viewModel.resetOffsetAndSensitivity() }
                    )
                }
            }

            // =============================================
            // Section 6: 設定檔
            // =============================================
            item { SettingsSectionTitle("設定檔") }
            item {
                SettingsGroup {
                    ProfileSection(
                        hasCustomProfile = hasCustomProfile,
                        onSave = { viewModel.saveAsCustomProfile() },
                        onLoad = { viewModel.loadCustomProfile() },
                        onReset = { viewModel.resetToDefaults() }
                    )
                }
            }

            // =============================================
            // Section 7: 關於
            // =============================================
            item { SettingsSectionTitle("關於") }
            item {
                SettingsGroup {
                    AboutSection()
                }
            }

            // Toast Message at bottom
            item {
                AnimatedVisibility(
                    visible = toastMessage != null,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    toastMessage?.let { message ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = IOSColors.Green.copy(alpha = 0.15f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = message,
                                modifier = Modifier.padding(16.dp),
                                color = IOSColors.Green,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }
    }
}

// =============================================
// Helper Sections
// =============================================

@Composable
private fun CameraFpsSection(
    currentMode: CameraFpsMode,
    customFps: Int,
    onModeChange: (CameraFpsMode) -> Unit,
    onCustomFpsChange: (Int) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "相機幀率",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "較低的幀率可以省電並降低發熱",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FpsModeButton(
                label = "效能",
                fps = "30",
                isSelected = currentMode == CameraFpsMode.PERFORMANCE,
                onClick = { onModeChange(CameraFpsMode.PERFORMANCE) },
                modifier = Modifier.weight(1f)
            )
            FpsModeButton(
                label = "平衡",
                fps = "20",
                isSelected = currentMode == CameraFpsMode.BALANCED,
                onClick = { onModeChange(CameraFpsMode.BALANCED) },
                modifier = Modifier.weight(1f)
            )
            FpsModeButton(
                label = "省電",
                fps = "15",
                isSelected = currentMode == CameraFpsMode.POWER_SAVING,
                onClick = { onModeChange(CameraFpsMode.POWER_SAVING) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun FpsModeButton(
    label: String,
    fps: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) IOSColors.Green.copy(alpha = 0.15f) else Color.Transparent,
            contentColor = if (isSelected) IOSColors.Green else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (isSelected) IOSColors.Green else Color.Gray.copy(alpha = 0.3f)
            )
        ),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
            Text(text = "$fps FPS", fontSize = 10.sp)
        }
    }
}

@Composable
private fun ComfortLevelSection(
    rangeMultiplier: Float,
    onMultiplierChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(16.dp)) {
        Text(
            text = "移動舒適度",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "數值越高 = 需要的頭部移動越少",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ComfortButton(
                label = "精確",
                isSelected = rangeMultiplier == CalibrationData.MULTIPLIER_PRECISE,
                onClick = { onMultiplierChange(CalibrationData.MULTIPLIER_PRECISE) },
                modifier = Modifier.weight(1f)
            )
            ComfortButton(
                label = "平衡",
                isSelected = rangeMultiplier == CalibrationData.MULTIPLIER_BALANCED,
                onClick = { onMultiplierChange(CalibrationData.MULTIPLIER_BALANCED) },
                modifier = Modifier.weight(1f)
            )
            ComfortButton(
                label = "舒適",
                isSelected = rangeMultiplier == CalibrationData.MULTIPLIER_COMFORT,
                onClick = { onMultiplierChange(CalibrationData.MULTIPLIER_COMFORT) },
                modifier = Modifier.weight(1f)
            )
            ComfortButton(
                label = "靈敏",
                isSelected = rangeMultiplier == CalibrationData.MULTIPLIER_SENSITIVE,
                onClick = { onMultiplierChange(CalibrationData.MULTIPLIER_SENSITIVE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ComfortButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(48.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) IOSColors.Blue.copy(alpha = 0.15f) else Color.Transparent,
            contentColor = if (isSelected) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (isSelected) IOSColors.Blue else Color.Gray.copy(alpha = 0.3f)
            )
        ),
        shape = RoundedCornerShape(10.dp),
        contentPadding = PaddingValues(4.dp)
    ) {
        Text(text = label, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
    }
}

@Composable
private fun DirectionalSensitivitySection(
    calibration: CalibrationData,
    onSensitivityUpChange: (Float) -> Unit,
    onSensitivityDownChange: (Float) -> Unit,
    onSensitivityLeftChange: (Float) -> Unit,
    onSensitivityRightChange: (Float) -> Unit,
    onOffsetXChange: (Float) -> Unit,
    onOffsetYChange: (Float) -> Unit,
    onReset: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column {
        // Header row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "游標位置微調",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "調整各方向靈敏度和位置偏移",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = { expanded = !expanded }) {
                Text(
                    if (expanded) "收起" else "展開",
                    color = IOSColors.Blue
                )
            }
        }

        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider)

                Text(
                    text = "方向靈敏度",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 12.dp)
                )

                SettingsSliderRow(
                    title = "↑ 往上",
                    value = (calibration.sensitivityUp - 0.5f) / 1.5f,
                    onValueChange = { onSensitivityUpChange(it * 1.5f + 0.5f) },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityUp) },
                    showDivider = false
                )
                SettingsSliderRow(
                    title = "↓ 往下",
                    value = (calibration.sensitivityDown - 0.5f) / 1.5f,
                    onValueChange = { onSensitivityDownChange(it * 1.5f + 0.5f) },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityDown) },
                    showDivider = false
                )
                SettingsSliderRow(
                    title = "← 往左",
                    value = (calibration.sensitivityLeft - 0.5f) / 1.5f,
                    onValueChange = { onSensitivityLeftChange(it * 1.5f + 0.5f) },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityLeft) },
                    showDivider = false
                )
                SettingsSliderRow(
                    title = "→ 往右",
                    value = (calibration.sensitivityRight - 0.5f) / 1.5f,
                    onValueChange = { onSensitivityRightChange(it * 1.5f + 0.5f) },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityRight) },
                    showDivider = false
                )

                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider)

                Text(
                    text = "位置偏移補正",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 12.dp)
                )

                SettingsSliderRow(
                    title = "水平偏移",
                    value = (calibration.offsetX + 0.3f) / 0.6f,
                    onValueChange = { onOffsetXChange(it * 0.6f - 0.3f) },
                    valueFormatter = {
                        val percent = (calibration.offsetX * 100).toInt()
                        when {
                            percent > 0 -> "右 +$percent%"
                            percent < 0 -> "左 $percent%"
                            else -> "0%"
                        }
                    },
                    showDivider = false
                )
                SettingsSliderRow(
                    title = "垂直偏移",
                    value = (calibration.offsetY + 0.3f) / 0.6f,
                    onValueChange = { onOffsetYChange(it * 0.6f - 0.3f) },
                    valueFormatter = {
                        val percent = (calibration.offsetY * 100).toInt()
                        when {
                            percent > 0 -> "下 +$percent%"
                            percent < 0 -> "上 $percent%"
                            else -> "0%"
                        }
                    },
                    showDivider = false
                )

                TextButton(
                    onClick = onReset,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 8.dp)
                ) {
                    Text("重置為預設值", color = IOSColors.Blue)
                }
            }
        }
    }
}

@Composable
private fun ProfileSection(
    hasCustomProfile: Boolean,
    onSave: () -> Unit,
    onLoad: () -> Unit,
    onReset: () -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "儲存設定",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "將當前設定儲存為自訂設定檔",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onSave) {
                Text("儲存", color = IOSColors.Blue)
            }
        }

        HorizontalDivider(
            color = FaceNaviTheme.extendedColors.divider,
            modifier = Modifier.padding(start = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "載入設定",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (hasCustomProfile) "已有儲存的設定檔" else "尚未儲存設定檔",
                    fontSize = 13.sp,
                    color = if (hasCustomProfile) IOSColors.Green else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onLoad, enabled = hasCustomProfile) {
                Text(
                    "載入",
                    color = if (hasCustomProfile) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        HorizontalDivider(
            color = FaceNaviTheme.extendedColors.divider,
            modifier = Modifier.padding(start = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "重置為預設值",
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "恢復所有設定為系統預設",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onReset) {
                Text("重置", color = IOSColors.Red)
            }
        }
    }
}

@Composable
private fun AboutSection() {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "版本",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "2.0.0",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider(
            color = FaceNaviTheme.extendedColors.divider,
            modifier = Modifier.padding(start = 16.dp)
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FaceNavi",
                fontSize = 16.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "非接觸式操作控制",
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
