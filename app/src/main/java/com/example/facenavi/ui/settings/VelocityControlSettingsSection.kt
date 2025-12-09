package com.example.facenavi.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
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
 * 速度控制模式設定區塊
 *
 * 提供:
 * - 模式開關（位置控制 vs 速度控制）
 * - 預設模式選擇（預設/精準/快速）
 * - 速度設定（慢速/中速/快速區域的速度）
 * - 閾值設定
 * - 方向鎖定設定
 * - 加速度曲線設定
 */
@Composable
fun VelocityControlSettingsSection(
    enabled: Boolean,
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
    onEnabledChange: (Boolean) -> Unit,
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
    var showInfo by remember { mutableStateOf(false) }

    Column(
        modifier = modifier.padding(16.dp)
    ) {
        // 標題與開關
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "速度控制模式",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        // 實驗標籤
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(IOSColors.Orange.copy(alpha = 0.2f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "新功能",
                                fontSize = 10.sp,
                                color = IOSColors.Orange
                            )
                        }
                    }
                    Text(
                        text = "持續移動，更穩定的控制",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showInfo = !showInfo }) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "說明",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onEnabledChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = IOSColors.Orange,
                        uncheckedThumbColor = Color.Gray,
                        uncheckedTrackColor = Color.LightGray
                    )
                )
            }
        }

        // 說明資訊
        AnimatedVisibility(
            visible = showInfo,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(12.dp)
            ) {
                Text(
                    text = "位置控制 vs 速度控制",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "位置控制：頭部角度直接映射到游標位置\n" +
                           "• 直覺，但對 MediaPipe 精度要求高\n" +
                           "• 容易因數據抖動導致游標不穩定",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "速度控制：頭部角度控制游標移動速度\n" +
                           "• 頭偏向一邊 → 游標持續往該方向移動\n" +
                           "• 頭回正 → 游標停止（停在當前位置）\n" +
                           "• 對精度要求低，更穩定",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )
            }
        }

        if (enabled) {
            Spacer(modifier = Modifier.height(16.dp))

            // 速度區間視覺化
            VelocityZonePreview(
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
                VelocityPresetChip(
                    text = "預設",
                    selected = preset == "DEFAULT",
                    onClick = {
                        onPresetChange("DEFAULT")
                        showAdvanced = false
                    },
                    modifier = Modifier.weight(1f)
                )
                VelocityPresetChip(
                    text = "精準",
                    selected = preset == "PRECISION",
                    onClick = {
                        onPresetChange("PRECISION")
                        showAdvanced = false
                    },
                    modifier = Modifier.weight(1f)
                )
                VelocityPresetChip(
                    text = "快速",
                    selected = preset == "FAST",
                    onClick = {
                        onPresetChange("FAST")
                        showAdvanced = false
                    },
                    modifier = Modifier.weight(1f)
                )
                VelocityPresetChip(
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

                    VelocitySlider(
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

                    VelocitySlider(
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

                    VelocitySlider(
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

                    VelocitySlider(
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

                    VelocitySlider(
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

                    VelocitySlider(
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "方向鎖定",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "減少斜向移動時的抖動",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = directionLockEnabled,
                            onCheckedChange = onDirectionLockEnabledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IOSColors.Green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color.LightGray
                            )
                        )
                    }

                    AnimatedVisibility(visible = directionLockEnabled) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            VelocitySlider(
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "加速度曲線",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "持續移動時逐漸加速",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = accelerationEnabled,
                            onCheckedChange = onAccelerationEnabledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IOSColors.Green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color.LightGray
                            )
                        )
                    }

                    AnimatedVisibility(visible = accelerationEnabled) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            VelocitySlider(
                                label = "最大加速倍率",
                                value = accelerationMaxMultiplier,
                                valueRange = 1.0f..VelocityControlConfig.ACCELERATION_MULTIPLIER_MAX,
                                valueFormatter = { "${String.format("%.1f", it)}x" },
                                color = IOSColors.Blue,
                                onValueChange = onAccelerationMaxMultiplierChange
                            )
                            Text(
                                text = "持續移動 ${1.5f + 3f} 秒後達到最大速度",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
                    Spacer(modifier = Modifier.height(16.dp))

                    // 邊緣自動回中心設定
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "邊緣自動回中心",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "游標停留在邊緣時自動回到螢幕中心",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = edgeResetEnabled,
                            onCheckedChange = onEdgeResetEnabledChange,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IOSColors.Green,
                                uncheckedThumbColor = Color.Gray,
                                uncheckedTrackColor = Color.LightGray
                            )
                        )
                    }

                    AnimatedVisibility(visible = edgeResetEnabled) {
                        Column {
                            Spacer(modifier = Modifier.height(8.dp))
                            VelocitySlider(
                                label = "邊緣檢測閾值",
                                value = edgeThresholdPx,
                                valueRange = VelocityControlConfig.EDGE_THRESHOLD_MIN..VelocityControlConfig.EDGE_THRESHOLD_MAX,
                                valueFormatter = { "${it.toInt()} px" },
                                color = IOSColors.Orange,
                                onValueChange = onEdgeThresholdChange
                            )
                            Text(
                                text = "游標距離螢幕邊緣小於此值時視為在邊緣",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            VelocitySlider(
                                label = "停留時間",
                                value = edgeResetDelayMs.toFloat(),
                                valueRange = VelocityControlConfig.EDGE_RESET_DELAY_MIN.toFloat()..VelocityControlConfig.EDGE_RESET_DELAY_MAX.toFloat(),
                                valueFormatter = { "${(it / 1000f).let { sec -> String.format("%.1f", sec) }} 秒" },
                                color = IOSColors.Orange,
                                onValueChange = { onEdgeResetDelayChange(it.toLong()) }
                            )
                            Text(
                                text = "在邊緣停留超過此時間後自動移回螢幕中心",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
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
}

/**
 * 速度區間預覽圖
 */
@Composable
private fun VelocityZonePreview(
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

        // 繪製速度標籤位置（由 Composable 繪製文字比較好，這裡只畫線條）
    }

    // 速度標籤
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        SpeedLabel("死區", "0", Color.Red.copy(alpha = 0.7f))
        SpeedLabel("慢速", "${slowSpeed.toInt()}", IOSColors.Green)
        SpeedLabel("中速", "${mediumSpeed.toInt()}", IOSColors.Blue)
        SpeedLabel("快速", "${fastSpeed.toInt()}", IOSColors.Orange)
    }
}

@Composable
private fun SpeedLabel(label: String, speed: String, color: Color) {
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

@Composable
private fun VelocityPresetChip(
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
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun VelocitySlider(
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
