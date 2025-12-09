package com.example.facenavi.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.domain.model.MediaPipePreset
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme

/**
 * MediaPipe 臉部辨識設定區塊
 */
@Composable
fun MediaPipeSettingsSection(
    preset: MediaPipePreset,
    detectionConfidence: Float,
    presenceConfidence: Float,
    trackingConfidence: Float,
    gpuEnabled: Boolean,
    adaptiveEnabled: Boolean,
    blendshapeSmoothingEnabled: Boolean,
    blendshapeMinCutoff: Float,
    blendshapeBeta: Float,
    onPresetChange: (MediaPipePreset) -> Unit,
    onDetectionConfidenceChange: (Float) -> Unit,
    onPresenceConfidenceChange: (Float) -> Unit,
    onTrackingConfidenceChange: (Float) -> Unit,
    onGpuEnabledChange: (Boolean) -> Unit,
    onAdaptiveEnabledChange: (Boolean) -> Unit,
    onBlendshapeSmoothingEnabledChange: (Boolean) -> Unit,
    onBlendshapeMinCutoffChange: (Float) -> Unit,
    onBlendshapeBetaChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvanced by remember { mutableStateOf(preset == MediaPipePreset.CUSTOM) }

    Column(modifier = modifier.padding(16.dp)) {
        // 標題
        Text(
            text = "臉部辨識設定",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "MediaPipe Face Landmarker 參數",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 預設模式選擇
        Text(
            text = "預設模式",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MediaPipePresetChip(
                text = MediaPipePreset.DEFAULT.displayName,
                selected = preset == MediaPipePreset.DEFAULT,
                onClick = {
                    onPresetChange(MediaPipePreset.DEFAULT)
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            MediaPipePresetChip(
                text = MediaPipePreset.HIGH_ACCURACY.displayName,
                selected = preset == MediaPipePreset.HIGH_ACCURACY,
                onClick = {
                    onPresetChange(MediaPipePreset.HIGH_ACCURACY)
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            MediaPipePresetChip(
                text = MediaPipePreset.LOW_LIGHT.displayName,
                selected = preset == MediaPipePreset.LOW_LIGHT,
                onClick = {
                    onPresetChange(MediaPipePreset.LOW_LIGHT)
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            MediaPipePresetChip(
                text = MediaPipePreset.CUSTOM.displayName,
                selected = preset == MediaPipePreset.CUSTOM,
                onClick = {
                    onPresetChange(MediaPipePreset.CUSTOM)
                    showAdvanced = true
                },
                modifier = Modifier.weight(1f)
            )
        }

        // 當前模式描述
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = preset.description,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
        )

        // 開關設定
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(12.dp))

        // 自適應閾值開關
        SettingToggleRow(
            title = "自適應閾值",
            description = "根據光線自動調整信心閾值",
            checked = adaptiveEnabled,
            onCheckedChange = onAdaptiveEnabledChange
        )

        Spacer(modifier = Modifier.height(8.dp))

        // GPU 加速開關
        SettingToggleRow(
            title = "GPU 加速",
            description = "使用 GPU 加速運算（部分裝置不支援）",
            checked = gpuEnabled,
            onCheckedChange = onGpuEnabledChange
        )

        // 進階設定（自訂模式）
        AnimatedVisibility(
            visible = showAdvanced || preset == MediaPipePreset.CUSTOM,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "信心閾值設定",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
                Text(
                    text = "閾值越高過濾越嚴格，減少誤判但可能漏檢",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // 偵測信心閾值
                ConfidenceSlider(
                    label = "偵測信心",
                    value = detectionConfidence,
                    onValueChange = onDetectionConfidenceChange
                )

                // 存在信心閾值
                ConfidenceSlider(
                    label = "存在信心",
                    value = presenceConfidence,
                    onValueChange = onPresenceConfidenceChange
                )

                // 追蹤信心閾值
                ConfidenceSlider(
                    label = "追蹤信心",
                    value = trackingConfidence,
                    onValueChange = onTrackingConfidenceChange
                )
            }
        }

        // 顯示/隱藏進階設定按鈕（非自訂模式時）
        if (preset != MediaPipePreset.CUSTOM) {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = { showAdvanced = !showAdvanced },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = if (showAdvanced) "隱藏進階設定" else "顯示進階設定",
                    color = IOSColors.Blue,
                    fontSize = 14.sp
                )
            }
        }

        // Blendshape 平滑設定
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(12.dp))

        // Blendshape 平滑開關
        SettingToggleRow(
            title = "手勢平滑",
            description = "減少眨眼/張嘴偵測抖動",
            checked = blendshapeSmoothingEnabled,
            onCheckedChange = onBlendshapeSmoothingEnabledChange
        )

        // Blendshape 參數（只在啟用時顯示）
        AnimatedVisibility(
            visible = blendshapeSmoothingEnabled,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(modifier = Modifier.padding(top = 12.dp)) {
                // 最小截止頻率
                BlendshapeSlider(
                    label = "平滑程度",
                    value = blendshapeMinCutoff,
                    valueRange = 0.5f..2.0f,
                    valueFormatter = {
                        when {
                            it <= 0.7f -> "高平滑"
                            it <= 1.3f -> "適中"
                            else -> "低延遲"
                        }
                    },
                    onValueChange = onBlendshapeMinCutoffChange
                )

                // 速度係數
                BlendshapeSlider(
                    label = "靈敏度",
                    value = blendshapeBeta,
                    valueRange = 0.0f..1.0f,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    onValueChange = onBlendshapeBetaChange
                )
            }
        }
    }
}

@Composable
private fun MediaPipePresetChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) IOSColors.Blue else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = IOSColors.Green,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = Color.LightGray
            )
        )
    }
}

@Composable
private fun ConfidenceSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${(value * 100).toInt()}%",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = IOSColors.Blue
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0.1f..1.0f,
            steps = 8,
            colors = SliderDefaults.colors(
                thumbColor = IOSColors.Blue,
                activeTrackColor = IOSColors.Blue,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun BlendshapeSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueFormatter: (Float) -> String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(vertical = 4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueFormatter(value),
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = IOSColors.Green
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = IOSColors.Green,
                activeTrackColor = IOSColors.Green,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
