package com.example.facenavi.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.domain.model.CursorControlMode
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme

/**
 * 游標控制模式設定區塊
 *
 * 允許使用者選擇不同的游標控制策略，並針對各策略調整參數。
 */
@Composable
fun CursorControlModeSection(
    // 當前選擇的模式
    selectedMode: CursorControlMode,
    onModeSelected: (CursorControlMode) -> Unit,
    // HeadPose 策略設定
    headPoseMaxAngle: Float,
    headPoseAverageFrames: Int,
    headPoseOutlierSigma: Float,
    onHeadPoseMaxAngleChange: (Float) -> Unit,
    onHeadPoseAverageFramesChange: (Int) -> Unit,
    // Landmark 策略設定
    landmarkSensitivityX: Float,
    landmarkSensitivityY: Float,
    landmarkAverageFrames: Int,
    onLandmarkSensitivityXChange: (Float) -> Unit,
    onLandmarkSensitivityYChange: (Float) -> Unit,
    onLandmarkAverageFramesChange: (Int) -> Unit,
    // 是否顯示實驗性模式
    showExperimentalModes: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        Text(
            text = "選擇游標控制方式",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "不同模式使用不同的追蹤演算法",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 模式選擇卡片
        CursorControlMode.getAvailableModes(showExperimentalModes).forEach { mode ->
            ModeOptionCard(
                mode = mode,
                isSelected = mode == selectedMode,
                onClick = { onModeSelected(mode) }
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 根據選擇的模式顯示詳細設定
        AnimatedVisibility(
            visible = selectedMode == CursorControlMode.HEAD_POSE_OPTIMIZED,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            HeadPoseModeSettings(
                maxAngle = headPoseMaxAngle,
                averageFrames = headPoseAverageFrames,
                onMaxAngleChange = onHeadPoseMaxAngleChange,
                onAverageFramesChange = onHeadPoseAverageFramesChange
            )
        }

        AnimatedVisibility(
            visible = selectedMode == CursorControlMode.LANDMARK_DIRECT,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            LandmarkModeSettings(
                sensitivityX = landmarkSensitivityX,
                sensitivityY = landmarkSensitivityY,
                averageFrames = landmarkAverageFrames,
                onSensitivityXChange = onLandmarkSensitivityXChange,
                onSensitivityYChange = onLandmarkSensitivityYChange,
                onAverageFramesChange = onLandmarkAverageFramesChange
            )
        }

        AnimatedVisibility(
            visible = selectedMode == CursorControlMode.TDDDFA_V2,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            TDDDFAModeSettings()
        }
    }
}

/**
 * 模式選項卡片
 */
@Composable
private fun ModeOptionCard(
    mode: CursorControlMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isSelected) IOSColors.Blue else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    val backgroundColor = if (isSelected) IOSColors.Blue.copy(alpha = 0.1f) else Color.Transparent

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = IOSColors.Blue,
                    unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = mode.displayName,
                        color = if (isSelected) IOSColors.Blue else MaterialTheme.colorScheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )

                    if (mode == CursorControlMode.HEAD_POSE_OPTIMIZED) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = IOSColors.Green.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "推薦",
                                color = IOSColors.Green,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    if (mode.isExperimental) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = IOSColors.Orange.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = "實驗",
                                color = IOSColors.Orange,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Text(
                    text = mode.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

/**
 * HeadPose 模式詳細設定
 */
@Composable
private fun HeadPoseModeSettings(
    maxAngle: Float,
    averageFrames: Int,
    onMaxAngleChange: (Float) -> Unit,
    onAverageFramesChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(top = 16.dp)) {
        HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "頭部追蹤設定",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(12.dp))

        // 有效角度範圍
        ThemedSliderItem(
            label = "有效角度範圍",
            value = (maxAngle - 5f) / 25f, // 5~30 -> 0~1
            onValueChange = { onMaxAngleChange(it * 25f + 5f) },
            valueFormatter = { "±${maxAngle.toInt()}°" }
        )

        Text(
            text = "較小的角度範圍可提高精度，但需要更小的頭部移動",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )

        // 平滑幀數
        ThemedSliderItem(
            label = "平滑幀數",
            value = (averageFrames - 1f) / 9f, // 1~10 -> 0~1
            onValueChange = { onAverageFramesChange((it * 9f + 1f).toInt()) },
            valueFormatter = { "$averageFrames 幀" }
        )

        Text(
            text = "更多幀數可減少抖動，但會增加延遲",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/**
 * Landmark 模式詳細設定
 */
@Composable
private fun LandmarkModeSettings(
    sensitivityX: Float,
    sensitivityY: Float,
    averageFrames: Int,
    onSensitivityXChange: (Float) -> Unit,
    onSensitivityYChange: (Float) -> Unit,
    onAverageFramesChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(top = 16.dp)) {
        HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "鼻尖追蹤設定",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(12.dp))

        // X 軸靈敏度
        ThemedSliderItem(
            label = "X 軸靈敏度",
            value = (sensitivityX - 0.5f) / 4.5f, // 0.5~5.0 -> 0~1
            onValueChange = { onSensitivityXChange(it * 4.5f + 0.5f) },
            valueFormatter = { "%.1fx".format(sensitivityX) }
        )

        // Y 軸靈敏度
        ThemedSliderItem(
            label = "Y 軸靈敏度",
            value = (sensitivityY - 0.5f) / 4.5f, // 0.5~5.0 -> 0~1
            onValueChange = { onSensitivityYChange(it * 4.5f + 0.5f) },
            valueFormatter = { "%.1fx".format(sensitivityY) }
        )

        Text(
            text = "較高的靈敏度可減少頭部移動幅度",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
        )

        // 平滑幀數
        ThemedSliderItem(
            label = "平滑幀數",
            value = (averageFrames - 1f) / 9f, // 1~10 -> 0~1
            onValueChange = { onAverageFramesChange((it * 9f + 1f).toInt()) },
            valueFormatter = { "$averageFrames 幀" }
        )

        Text(
            text = "更多幀數可減少抖動，但會增加延遲",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

/**
 * 3DDFA_V2 模式設定（尚未實作）
 */
@Composable
private fun TDDDFAModeSettings(
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(top = 16.dp)) {
        HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
        Spacer(modifier = Modifier.height(16.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = IOSColors.Orange.copy(alpha = 0.1f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "即將推出",
                    color = IOSColors.Orange,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "3DDFA_V2 模式需要下載額外的模型檔案（約 35MB），目前仍在開發中。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "此模式將提供：\n• 更高的姿態估計精度\n• 更穩定的大角度追蹤\n• 更低的誤差（< 5°）",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            }
        }
    }
}

/**
 * Themed slider item that uses MaterialTheme colors
 */
@Composable
private fun ThemedSliderItem(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueFormatter: () -> String,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            Text(
                text = valueFormatter(),
                color = IOSColors.Blue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = IOSColors.Blue,
                activeTrackColor = IOSColors.Blue,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}
