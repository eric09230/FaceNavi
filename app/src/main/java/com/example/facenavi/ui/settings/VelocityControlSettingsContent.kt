package com.example.facenavi.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.domain.model.VelocityControlConfig
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme

/**
 * 速度控制設定內容
 * 不包含開關，由父元件控制模式選擇
 */
@Composable
fun VelocityControlSettingsContent(
    preset: String,
    deadZone: Float,
    slowThreshold: Float,
    fastThreshold: Float,
    slowSpeed: Float,
    mediumSpeed: Float,
    fastSpeed: Float,
    directionLockEnabled: Boolean,
    directionLockRatio: Float,
    accelerationEnabled: Boolean,
    accelerationMaxMultiplier: Float,
    edgeResetEnabled: Boolean,
    edgeThresholdPx: Float,
    edgeResetDelayMs: Long,
    onPresetChange: (String) -> Unit,
    onDeadZoneChange: (Float) -> Unit,
    onSlowThresholdChange: (Float) -> Unit,
    onFastThresholdChange: (Float) -> Unit,
    onSlowSpeedChange: (Float) -> Unit,
    onMediumSpeedChange: (Float) -> Unit,
    onFastSpeedChange: (Float) -> Unit,
    onDirectionLockEnabledChange: (Boolean) -> Unit,
    onDirectionLockRatioChange: (Float) -> Unit,
    onAccelerationEnabledChange: (Boolean) -> Unit,
    onAccelerationMaxMultiplierChange: (Float) -> Unit,
    onEdgeResetEnabledChange: (Boolean) -> Unit,
    onEdgeThresholdChange: (Float) -> Unit,
    onEdgeResetDelayChange: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvanced by remember { mutableStateOf(preset == "CUSTOM") }

    Column(modifier = modifier.padding(top = 16.dp)) {
        // 模式說明
        Text(
            text = "頭部偏移控制游標移動速度，回正後停止",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // 速度區間視覺化
        VCZonePreview(
            deadZone = deadZone,
            slowThreshold = slowThreshold,
            fastThreshold = fastThreshold,
            slowSpeed = slowSpeed,
            mediumSpeed = mediumSpeed,
            fastSpeed = fastSpeed,
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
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
            VCPresetChip(
                text = "預設",
                selected = preset == "DEFAULT",
                onClick = {
                    onPresetChange("DEFAULT")
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            VCPresetChip(
                text = "精準",
                selected = preset == "PRECISION",
                onClick = {
                    onPresetChange("PRECISION")
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            VCPresetChip(
                text = "快速",
                selected = preset == "FAST",
                onClick = {
                    onPresetChange("FAST")
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            VCPresetChip(
                text = "自訂",
                selected = preset == "CUSTOM",
                onClick = {
                    onPresetChange("CUSTOM")
                    showAdvanced = true
                },
                modifier = Modifier.weight(1f)
            )
        }

        // 進階設定
        AnimatedVisibility(
            visible = showAdvanced || preset == "CUSTOM",
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column {
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // 速度設定
                Text(
                    text = "移動速度 (px/秒)",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                VCSlider(
                    label = "慢速區",
                    value = slowSpeed,
                    valueRange = VelocityControlConfig.SPEED_MIN..400f,
                    valueFormatter = { "${it.toInt()}" },
                    color = IOSColors.Green,
                    onValueChange = {
                        onSlowSpeedChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                VCSlider(
                    label = "中速區",
                    value = mediumSpeed,
                    valueRange = 100f..600f,
                    valueFormatter = { "${it.toInt()}" },
                    color = IOSColors.Blue,
                    onValueChange = {
                        onMediumSpeedChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                VCSlider(
                    label = "快速區",
                    value = fastSpeed,
                    valueRange = 200f..VelocityControlConfig.SPEED_MAX,
                    valueFormatter = { "${it.toInt()}" },
                    color = IOSColors.Orange,
                    onValueChange = {
                        onFastSpeedChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))

                // 閾值設定
                Text(
                    text = "區間閾值",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 8.dp)
                )

                VCSlider(
                    label = "死區",
                    value = deadZone,
                    valueRange = VelocityControlConfig.DEAD_ZONE_MIN..VelocityControlConfig.DEAD_ZONE_MAX,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    color = Color.Red.copy(alpha = 0.7f),
                    onValueChange = {
                        onDeadZoneChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                VCSlider(
                    label = "慢速區上限",
                    value = slowThreshold,
                    valueRange = VelocityControlConfig.THRESHOLD_MIN..0.5f,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    color = IOSColors.Green,
                    onValueChange = {
                        onSlowThresholdChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                VCSlider(
                    label = "中速區上限",
                    value = fastThreshold,
                    valueRange = 0.25f..VelocityControlConfig.THRESHOLD_MAX,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    color = IOSColors.Blue,
                    onValueChange = {
                        onFastThresholdChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // 方向鎖定設定
                VCToggleRow(
                    title = "方向鎖定",
                    description = "減少斜向移動時的抖動",
                    checked = directionLockEnabled,
                    onCheckedChange = onDirectionLockEnabledChange
                )

                AnimatedVisibility(visible = directionLockEnabled) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        VCSlider(
                            label = "鎖定靈敏度",
                            value = directionLockRatio,
                            valueRange = VelocityControlConfig.DIRECTION_LOCK_RATIO_MIN..VelocityControlConfig.DIRECTION_LOCK_RATIO_MAX,
                            valueFormatter = { "${String.format("%.1f", it)}x" },
                            color = IOSColors.Green,
                            onValueChange = onDirectionLockRatioChange
                        )
                        Text(
                            text = "數值越低越容易鎖定單一方向",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // 加速度曲線設定
                VCToggleRow(
                    title = "加速度曲線",
                    description = "持續移動時逐漸加速",
                    checked = accelerationEnabled,
                    onCheckedChange = onAccelerationEnabledChange
                )

                AnimatedVisibility(visible = accelerationEnabled) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        VCSlider(
                            label = "最大加速倍率",
                            value = accelerationMaxMultiplier,
                            valueRange = 1.0f..VelocityControlConfig.ACCELERATION_MULTIPLIER_MAX,
                            valueFormatter = { "${String.format("%.1f", it)}x" },
                            color = IOSColors.Blue,
                            onValueChange = onAccelerationMaxMultiplierChange
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
                Spacer(modifier = Modifier.height(16.dp))

                // 邊緣自動回中心設定
                VCToggleRow(
                    title = "邊緣自動回中心",
                    description = "游標停留在邊緣時自動回到螢幕中心",
                    checked = edgeResetEnabled,
                    onCheckedChange = onEdgeResetEnabledChange
                )

                AnimatedVisibility(visible = edgeResetEnabled) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        VCSlider(
                            label = "邊緣檢測閾值",
                            value = edgeThresholdPx,
                            valueRange = VelocityControlConfig.EDGE_THRESHOLD_MIN..VelocityControlConfig.EDGE_THRESHOLD_MAX,
                            valueFormatter = { "${it.toInt()} px" },
                            color = IOSColors.Orange,
                            onValueChange = onEdgeThresholdChange
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        VCSlider(
                            label = "停留時間",
                            value = edgeResetDelayMs.toFloat(),
                            valueRange = VelocityControlConfig.EDGE_RESET_DELAY_MIN.toFloat()..VelocityControlConfig.EDGE_RESET_DELAY_MAX.toFloat(),
                            valueFormatter = { "${String.format("%.1f", it / 1000f)} 秒" },
                            color = IOSColors.Orange,
                            onValueChange = { onEdgeResetDelayChange(it.toLong()) }
                        )
                    }
                }
            }
        }

        // 顯示/隱藏進階設定按鈕
        if (preset != "CUSTOM") {
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = { showAdvanced = !showAdvanced },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Text(
                    text = if (showAdvanced) "隱藏進階設定" else "顯示進階設定",
                    color = IOSColors.Orange,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun VCPresetChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (selected) IOSColors.Orange else MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun VCToggleRow(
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
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
private fun VCSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    valueFormatter: (Float) -> String,
    color: Color,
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
                color = color
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = color,
                activeTrackColor = color,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun VCZonePreview(
    deadZone: Float,
    slowThreshold: Float,
    fastThreshold: Float,
    slowSpeed: Float,
    mediumSpeed: Float,
    fastSpeed: Float,
    modifier: Modifier = Modifier
) {
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant
    val lineColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)

    Column {
        Canvas(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(backgroundColor)
                .padding(8.dp)
        ) {
            val width = size.width
            val height = size.height
            val barHeight = 30f
            val barY = height / 2 - barHeight / 2

            // 繪製區間背景條
            val zones = listOf(
                Triple(0f, deadZone, Color.Red.copy(alpha = 0.3f)),
                Triple(deadZone, slowThreshold, IOSColors.Green.copy(alpha = 0.5f)),
                Triple(slowThreshold, fastThreshold, IOSColors.Blue.copy(alpha = 0.5f)),
                Triple(fastThreshold, 1f, IOSColors.Orange.copy(alpha = 0.5f))
            )

            zones.forEach { (start, end, color) ->
                drawRect(
                    color = color,
                    topLeft = Offset(start * width, barY),
                    size = androidx.compose.ui.geometry.Size((end - start) * width, barHeight)
                )
            }

            // 繪製分隔線
            listOf(deadZone, slowThreshold, fastThreshold).forEach { threshold ->
                drawLine(
                    color = lineColor,
                    start = Offset(threshold * width, barY - 10),
                    end = Offset(threshold * width, barY + barHeight + 10),
                    strokeWidth = 2f,
                    cap = StrokeCap.Round
                )
            }
        }

        // 速度標籤
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            VCSpeedLabel("死區", "0", Color.Red.copy(alpha = 0.7f))
            VCSpeedLabel("慢速", "${slowSpeed.toInt()}", IOSColors.Green)
            VCSpeedLabel("中速", "${mediumSpeed.toInt()}", IOSColors.Blue)
            VCSpeedLabel("快速", "${fastSpeed.toInt()}", IOSColors.Orange)
        }
    }
}

@Composable
private fun VCSpeedLabel(label: String, speed: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = color
        )
        Text(
            text = speed,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
