package com.example.facenavi.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.domain.model.CameraFpsMode
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.components.SectionTitle
import com.example.facenavi.ui.components.SettingSliderItem
import com.example.facenavi.ui.theme.TechTheme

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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Header with back button
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = TechTheme.TextPrimary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "設定",
                color = TechTheme.TextPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Gesture Mapping Section
        SectionTitle("手勢設定")

        GlassCard {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                // 手勢映射
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToGestureMapping() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "手勢映射",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "設定臉部表情對應的操作",
                            color = TechTheme.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TechTheme.TextSecondary
                    )
                }

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 手勢測試
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToGestureTest() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "手勢測試",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "即時檢視臉部表情數值",
                            color = TechTheme.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TechTheme.TextSecondary
                    )
                }

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 組合動作
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToComboAction() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "組合動作",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "設定一個手勢觸發多個連續動作",
                            color = TechTheme.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TechTheme.TextSecondary
                    )
                }

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 表情校正
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToExpressionCalibration() }
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "表情校正",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "校正個人化表情閾值，提高偵測準確度",
                            color = TechTheme.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = TechTheme.TextSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Dwell Click Section
        SectionTitle("停留點擊")

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                // Dwell Click Enable Switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "啟用停留點擊",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "游標停留時自動點擊",
                            color = TechTheme.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Switch(
                        checked = settings.dwellEnabled,
                        onCheckedChange = { viewModel.toggleDwell(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TechTheme.AccentGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.Gray
                        )
                    )
                }

                if (settings.dwellEnabled) {
                    Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                    // Dwell Time Slider
                    SettingSliderItem(
                        label = "停留時間",
                        value = (settings.dwellTimeMs - 500f) / 1500f, // 500-2000ms -> 0-1
                        onValueChange = {
                            viewModel.updateDwellTime((it * 1500f + 500f).toLong())
                        },
                        valueFormatter = { "${settings.dwellTimeMs}ms" }
                    )

                    Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                    // Dwell Radius Slider
                    SettingSliderItem(
                        label = "停留半徑",
                        value = (settings.dwellRadiusPx - 30f) / 120f, // 30-150px -> 0-1
                        onValueChange = {
                            viewModel.updateDwellRadius(it * 120f + 30f)
                        },
                        valueFormatter = { "${settings.dwellRadiusPx.toInt()}px" }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Cursor Control Mode Section
        CursorControlModeSection(
            selectedMode = settings.cursorControlMode,
            onModeSelected = { viewModel.updateCursorControlMode(it) },
            // HeadPose 策略設定
            headPoseMaxAngle = settings.headPoseMaxAngle,
            headPoseAverageFrames = settings.headPoseAverageFrames,
            headPoseOutlierSigma = settings.headPoseOutlierSigma,
            onHeadPoseMaxAngleChange = { viewModel.updateHeadPoseMaxAngle(it) },
            onHeadPoseAverageFramesChange = { viewModel.updateHeadPoseAverageFrames(it) },
            // Landmark 策略設定
            landmarkSensitivityX = settings.landmarkSensitivityX,
            landmarkSensitivityY = settings.landmarkSensitivityY,
            landmarkAverageFrames = settings.landmarkAverageFrames,
            onLandmarkSensitivityXChange = { viewModel.updateLandmarkSensitivityX(it) },
            onLandmarkSensitivityYChange = { viewModel.updateLandmarkSensitivityY(it) },
            onLandmarkAverageFramesChange = { viewModel.updateLandmarkAverageFrames(it) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Target Snapping Section
        SnappingSettingsSection(viewModel = viewModel)

        Spacer(modifier = Modifier.height(24.dp))

        // Discrete Navigation Section (for dense UI areas)
        DiscreteNavigationSection(viewModel = viewModel)

        Spacer(modifier = Modifier.height(24.dp))

        // Response Curve Section (FPS-game style 3-zone control) - 位置控制模式使用
        ResponseCurveSettingsSection(
            enabled = settings.responseCurveEnabled,
            preset = settings.responseCurvePreset,
            deadZone = settings.responseCurveDeadZone,
            precisionThreshold = settings.responseCurvePrecisionThreshold,
            precisionSensitivity = settings.responseCurvePrecisionSensitivity,
            fastMaxSensitivity = settings.responseCurveFastMaxSensitivity,
            curveType = settings.responseCurveType,
            onEnabledChange = { viewModel.toggleResponseCurve(it) },
            onPresetChange = { viewModel.updateResponseCurvePreset(it) },
            onDeadZoneChange = { viewModel.updateResponseCurveDeadZone(it) },
            onPrecisionThresholdChange = { viewModel.updateResponseCurvePrecisionThreshold(it) },
            onPrecisionSensitivityChange = { viewModel.updateResponseCurvePrecisionSensitivity(it) },
            onFastMaxSensitivityChange = { viewModel.updateResponseCurveFastMaxSensitivity(it) },
            onCurveTypeChange = { viewModel.updateResponseCurveCurveType(it) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Velocity Control Section (速度控制模式 - 頭部偏移控制游標移動速度)
        VelocityControlSettingsSection(
            enabled = settings.velocityControlEnabled,
            preset = settings.velocityControlPreset,
            deadZone = settings.velocityDeadZone,
            slowThreshold = settings.velocitySlowThreshold,
            fastThreshold = settings.velocityFastThreshold,
            slowSpeed = settings.velocitySlowSpeed,
            mediumSpeed = settings.velocityMediumSpeed,
            fastSpeed = settings.velocityFastSpeed,
            directionLockEnabled = settings.velocityDirectionLockEnabled,
            directionLockRatio = settings.velocityDirectionLockRatio,
            accelerationEnabled = settings.velocityAccelerationEnabled,
            accelerationMaxMultiplier = settings.velocityAccelerationMaxMultiplier,
            edgeResetEnabled = settings.velocityEdgeResetEnabled,
            edgeThresholdPx = settings.velocityEdgeThresholdPx,
            edgeResetDelayMs = settings.velocityEdgeResetDelayMs,
            onEnabledChange = { viewModel.toggleVelocityControl(it) },
            onPresetChange = { viewModel.updateVelocityControlPreset(it) },
            onDeadZoneChange = { viewModel.updateVelocityDeadZone(it) },
            onSlowThresholdChange = { viewModel.updateVelocitySlowThreshold(it) },
            onFastThresholdChange = { viewModel.updateVelocityFastThreshold(it) },
            onSlowSpeedChange = { viewModel.updateVelocitySlowSpeed(it) },
            onMediumSpeedChange = { viewModel.updateVelocityMediumSpeed(it) },
            onFastSpeedChange = { viewModel.updateVelocityFastSpeed(it) },
            onDirectionLockEnabledChange = { viewModel.toggleVelocityDirectionLock(it) },
            onDirectionLockRatioChange = { viewModel.updateVelocityDirectionLockRatio(it) },
            onAccelerationEnabledChange = { viewModel.toggleVelocityAcceleration(it) },
            onAccelerationMaxMultiplierChange = { viewModel.updateVelocityAccelerationMaxMultiplier(it) },
            onEdgeResetEnabledChange = { viewModel.toggleVelocityEdgeReset(it) },
            onEdgeThresholdChange = { viewModel.updateVelocityEdgeThreshold(it) },
            onEdgeResetDelayChange = { viewModel.updateVelocityEdgeResetDelay(it) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Camera FPS Section
        SectionTitle("相機設定")

        // 自訂 FPS 輸入狀態
        var customFpsInput by remember { mutableStateOf(settings.customFps.toString()) }
        var showFpsError by remember { mutableStateOf(false) }

        // 當 settings 改變時更新輸入框
        LaunchedEffect(settings.customFps) {
            customFpsInput = settings.customFps.toString()
        }

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "幀率 (FPS)",
                    color = TechTheme.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "較低的幀率可以省電並降低發熱",
                    color = TechTheme.TextSecondary,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(top = 2.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // FPS 模式選擇按鈕
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FpsModeButton(
                        label = "效能",
                        fps = "30",
                        isSelected = settings.cameraFpsMode == CameraFpsMode.PERFORMANCE,
                        onClick = { viewModel.updateCameraFpsMode(CameraFpsMode.PERFORMANCE) },
                        modifier = Modifier.weight(1f)
                    )
                    FpsModeButton(
                        label = "平衡",
                        fps = "20",
                        isSelected = settings.cameraFpsMode == CameraFpsMode.BALANCED,
                        onClick = { viewModel.updateCameraFpsMode(CameraFpsMode.BALANCED) },
                        modifier = Modifier.weight(1f)
                    )
                    FpsModeButton(
                        label = "省電",
                        fps = "15",
                        isSelected = settings.cameraFpsMode == CameraFpsMode.POWER_SAVING,
                        onClick = { viewModel.updateCameraFpsMode(CameraFpsMode.POWER_SAVING) },
                        modifier = Modifier.weight(1f)
                    )
                    FpsModeButton(
                        label = "自訂",
                        fps = if (settings.cameraFpsMode == CameraFpsMode.CUSTOM) settings.customFps.toString() else "?",
                        isSelected = settings.cameraFpsMode == CameraFpsMode.CUSTOM,
                        onClick = { viewModel.updateCameraFpsMode(CameraFpsMode.CUSTOM) },
                        modifier = Modifier.weight(1f)
                    )
                }

                // 自訂 FPS 輸入框（僅在自訂模式下顯示）
                if (settings.cameraFpsMode == CameraFpsMode.CUSTOM) {
                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "自訂幀率：",
                            color = TechTheme.TextPrimary,
                            fontSize = 14.sp
                        )

                        OutlinedTextField(
                            value = customFpsInput,
                            onValueChange = { input ->
                                // 只允許數字
                                if (input.isEmpty() || input.all { it.isDigit() }) {
                                    customFpsInput = input
                                    showFpsError = false
                                }
                            },
                            modifier = Modifier.width(80.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            isError = showFpsError,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = TechTheme.AccentBlue,
                                unfocusedBorderColor = Color.Gray.copy(alpha = 0.5f),
                                focusedTextColor = TechTheme.TextPrimary,
                                unfocusedTextColor = TechTheme.TextPrimary,
                                cursorColor = TechTheme.AccentBlue,
                                errorBorderColor = TechTheme.AccentRed
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )

                        Text(
                            text = "FPS",
                            color = TechTheme.TextSecondary,
                            fontSize = 14.sp
                        )

                        Button(
                            onClick = {
                                val fps = customFpsInput.toIntOrNull()
                                if (fps != null && fps >= CameraFpsMode.MIN_FPS && fps <= CameraFpsMode.MAX_FPS) {
                                    viewModel.updateCustomFps(fps)
                                    showFpsError = false
                                } else {
                                    showFpsError = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = TechTheme.AccentBlue
                            ),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text("套用", fontSize = 13.sp)
                        }
                    }

                    if (showFpsError) {
                        Text(
                            text = "請輸入 ${CameraFpsMode.MIN_FPS}-${CameraFpsMode.MAX_FPS} 之間的數值",
                            color = TechTheme.AccentRed,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    Text(
                        text = "提示：超過相機上限的數值會自動調整",
                        color = TechTheme.TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                // 目前設定顯示
                Spacer(modifier = Modifier.height(12.dp))
                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(12.dp))

                val currentFps = when (settings.cameraFpsMode) {
                    CameraFpsMode.CUSTOM -> settings.customFps
                    else -> settings.cameraFpsMode.targetFps
                }
                Text(
                    text = "目前設定：$currentFps FPS（每幀約 ${1000 / currentFps}ms）",
                    color = TechTheme.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // MediaPipe Face Detection Section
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

        Spacer(modifier = Modifier.height(24.dp))

        // Calibration Section
        SectionTitle("校準")

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "頭部移動範圍",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = if (calibration.isCalibrated)
                                "已依據您的移動範圍校準"
                            else
                                "未校準 - 使用預設值",
                            color = TechTheme.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Button(
                        onClick = onNavigateToCalibration,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TechTheme.AccentBlue
                        )
                    ) {
                        Text(if (calibration.isCalibrated) "重新校準" else "校準")
                    }
                }

                Divider(
                    color = Color.Black.copy(alpha = 0.2f),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )

                // Range Multiplier - Comfort Level
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Text(
                        text = "移動舒適度",
                        color = TechTheme.TextPrimary,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "數值越高 = 需要的頭部移動越少",
                        color = TechTheme.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Preset buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ComfortLevelButton(
                            label = "精確",
                            description = "完整範圍",
                            isSelected = calibration.rangeMultiplier == CalibrationData.MULTIPLIER_PRECISE,
                            onClick = { viewModel.updateRangeMultiplier(CalibrationData.MULTIPLIER_PRECISE) },
                            modifier = Modifier.weight(1f)
                        )
                        ComfortLevelButton(
                            label = "平衡",
                            description = "預設",
                            isSelected = calibration.rangeMultiplier == CalibrationData.MULTIPLIER_BALANCED,
                            onClick = { viewModel.updateRangeMultiplier(CalibrationData.MULTIPLIER_BALANCED) },
                            modifier = Modifier.weight(1f)
                        )
                        ComfortLevelButton(
                            label = "舒適",
                            description = "易於觸及",
                            isSelected = calibration.rangeMultiplier == CalibrationData.MULTIPLIER_COMFORT,
                            onClick = { viewModel.updateRangeMultiplier(CalibrationData.MULTIPLIER_COMFORT) },
                            modifier = Modifier.weight(1f)
                        )
                        ComfortLevelButton(
                            label = "靈敏",
                            description = "易飄動",
                            isSelected = calibration.rangeMultiplier == CalibrationData.MULTIPLIER_SENSITIVE,
                            onClick = { viewModel.updateRangeMultiplier(CalibrationData.MULTIPLIER_SENSITIVE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (calibration.isCalibrated) {
                    Divider(
                        color = Color.Black.copy(alpha = 0.2f),
                        thickness = 0.5.dp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )

                    // Show calibration values
                    Text(
                        text = "校準數值：",
                        color = TechTheme.TextSecondary,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Yaw: %.3f 至 %.3f (中心: %.3f)".format(
                            calibration.yawMin, calibration.yawMax, calibration.yawCenter
                        ),
                        color = TechTheme.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "Pitch: %.3f 至 %.3f (中心: %.3f)".format(
                            calibration.pitchMin, calibration.pitchMax, calibration.pitchCenter
                        ),
                        color = TechTheme.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "範圍倍數: %.1fx".format(calibration.rangeMultiplier),
                        color = TechTheme.TextSecondary,
                        fontSize = 12.sp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    TextButton(
                        onClick = { viewModel.clearCalibration() }
                    ) {
                        Text("重置為預設", color = TechTheme.AccentRed)
                    }
                }
            }
        }

        // 死區設定已整合到響應曲線設定中，不再需要獨立的區塊

        Spacer(modifier = Modifier.height(24.dp))

        // 游標位置微調 Section
        SectionTitle("游標位置微調")

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "如果某個方向特別難到達，可以在此調整",
                    color = TechTheme.TextSecondary,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 方向靈敏度
                Text(
                    text = "方向靈敏度",
                    color = TechTheme.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "數值越高 = 該方向越容易到達",
                    color = TechTheme.TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 往上靈敏度
                SettingSliderItem(
                    label = "↑ 往上",
                    value = (calibration.sensitivityUp - 0.5f) / 1.5f, // 0.5-2.0 -> 0-1
                    onValueChange = {
                        viewModel.updateSensitivityUp(it * 1.5f + 0.5f)
                    },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityUp) }
                )

                // 往下靈敏度
                SettingSliderItem(
                    label = "↓ 往下",
                    value = (calibration.sensitivityDown - 0.5f) / 1.5f,
                    onValueChange = {
                        viewModel.updateSensitivityDown(it * 1.5f + 0.5f)
                    },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityDown) }
                )

                // 往左靈敏度
                SettingSliderItem(
                    label = "← 往左",
                    value = (calibration.sensitivityLeft - 0.5f) / 1.5f,
                    onValueChange = {
                        viewModel.updateSensitivityLeft(it * 1.5f + 0.5f)
                    },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityLeft) }
                )

                // 往右靈敏度
                SettingSliderItem(
                    label = "→ 往右",
                    value = (calibration.sensitivityRight - 0.5f) / 1.5f,
                    onValueChange = {
                        viewModel.updateSensitivityRight(it * 1.5f + 0.5f)
                    },
                    valueFormatter = { "%.1fx".format(calibration.sensitivityRight) }
                )

                Divider(
                    color = Color.Black.copy(alpha = 0.2f),
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(vertical = 12.dp)
                )

                // 偏移補正
                Text(
                    text = "位置偏移補正",
                    color = TechTheme.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "整體移動游標位置",
                    color = TechTheme.TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 水平偏移
                SettingSliderItem(
                    label = "水平偏移",
                    value = (calibration.offsetX + 0.3f) / 0.6f, // -0.3 ~ +0.3 -> 0-1
                    onValueChange = {
                        viewModel.updateOffsetX(it * 0.6f - 0.3f)
                    },
                    valueFormatter = {
                        val percent = (calibration.offsetX * 100).toInt()
                        when {
                            percent > 0 -> "右 +$percent%"
                            percent < 0 -> "左 $percent%"
                            else -> "0%"
                        }
                    }
                )

                // 垂直偏移
                SettingSliderItem(
                    label = "垂直偏移",
                    value = (calibration.offsetY + 0.3f) / 0.6f,
                    onValueChange = {
                        viewModel.updateOffsetY(it * 0.6f - 0.3f)
                    },
                    valueFormatter = {
                        val percent = (calibration.offsetY * 100).toInt()
                        when {
                            percent > 0 -> "下 +$percent%"
                            percent < 0 -> "上 $percent%"
                            else -> "0%"
                        }
                    }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 重置按鈕
                TextButton(
                    onClick = { viewModel.resetOffsetAndSensitivity() },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("重置為預設值", color = TechTheme.AccentBlue)
                }
            }
        }

        // Bottom spacing
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun ComfortLevelButton(
    label: String,
    description: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) TechTheme.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
            contentColor = if (isSelected) TechTheme.AccentBlue else TechTheme.TextSecondary
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (isSelected) TechTheme.AccentBlue else Color.Gray.copy(alpha = 0.3f)
            )
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = description,
                fontSize = 9.sp,
                color = if (isSelected) TechTheme.AccentBlue.copy(alpha = 0.8f) else TechTheme.TextSecondary.copy(alpha = 0.6f)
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
        modifier = modifier.height(64.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) TechTheme.AccentGreen.copy(alpha = 0.2f) else Color.Transparent,
            contentColor = if (isSelected) TechTheme.AccentGreen else TechTheme.TextSecondary
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (isSelected) TechTheme.AccentGreen else Color.Gray.copy(alpha = 0.3f)
            )
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = "${fps} FPS",
                fontSize = 10.sp,
                color = if (isSelected) TechTheme.AccentGreen.copy(alpha = 0.8f) else TechTheme.TextSecondary.copy(alpha = 0.6f)
            )
        }
    }
}
