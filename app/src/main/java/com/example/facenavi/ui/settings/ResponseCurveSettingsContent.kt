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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.core.cursor.ResponseCurve
import com.example.facenavi.domain.model.ResponseCurveConfig
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme

/**
 * 位置控制（回應曲線）設定內容
 * 不包含開關，由父元件控制模式選擇
 */
@Composable
fun ResponseCurveSettingsContent(
    preset: String,
    deadZone: Float,
    precisionThreshold: Float,
    precisionSensitivity: Float,
    fastMaxSensitivity: Float,
    curveType: String,
    onPresetChange: (String) -> Unit,
    onDeadZoneChange: (Float) -> Unit,
    onPrecisionThresholdChange: (Float) -> Unit,
    onPrecisionSensitivityChange: (Float) -> Unit,
    onFastMaxSensitivityChange: (Float) -> Unit,
    onCurveTypeChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAdvanced by remember { mutableStateOf(preset == "CUSTOM") }

    // 建立預覽用的 ResponseCurve
    val previewCurve = remember(deadZone, precisionThreshold, precisionSensitivity, fastMaxSensitivity, curveType) {
        ResponseCurve(
            ResponseCurveConfig(
                deadZone = deadZone,
                precisionThreshold = precisionThreshold,
                precisionSensitivity = precisionSensitivity,
                fastMaxSensitivity = fastMaxSensitivity,
                curveType = try {
                    ResponseCurveConfig.CurveType.valueOf(curveType)
                } catch (e: Exception) {
                    ResponseCurveConfig.CurveType.SMOOTH
                },
                enabled = true
            )
        )
    }

    Column(modifier = modifier.padding(top = 16.dp)) {
        // 模式說明
        Text(
            text = "FPS 遊戲風格的三層控制曲線",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp)
        )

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
            RCPresetChip(
                text = "平衡",
                selected = preset == "DEFAULT",
                onClick = {
                    onPresetChange("DEFAULT")
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            RCPresetChip(
                text = "精準",
                selected = preset == "PRECISION",
                onClick = {
                    onPresetChange("PRECISION")
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            RCPresetChip(
                text = "快速",
                selected = preset == "FAST",
                onClick = {
                    onPresetChange("FAST")
                    showAdvanced = false
                },
                modifier = Modifier.weight(1f)
            )
            RCPresetChip(
                text = "自訂",
                selected = preset == "CUSTOM",
                onClick = {
                    onPresetChange("CUSTOM")
                    showAdvanced = true
                },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 曲線預覽
        Text(
            text = "曲線預覽",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        RCCurvePreview(
            curve = previewCurve,
            deadZone = deadZone,
            precisionThreshold = precisionThreshold,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
        )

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

                Text(
                    text = "進階設定",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                // 死區
                RCSettingSlider(
                    label = "死區",
                    value = deadZone,
                    valueRange = ResponseCurveConfig.DEAD_ZONE_MIN..ResponseCurveConfig.DEAD_ZONE_MAX,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    onValueChange = {
                        onDeadZoneChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                // 精準區閾值
                RCSettingSlider(
                    label = "精準區範圍",
                    value = precisionThreshold,
                    valueRange = ResponseCurveConfig.PRECISION_THRESHOLD_MIN..ResponseCurveConfig.PRECISION_THRESHOLD_MAX,
                    valueFormatter = { "${(it * 100).toInt()}%" },
                    onValueChange = {
                        onPrecisionThresholdChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                // 精準區靈敏度
                RCSettingSlider(
                    label = "精準區靈敏度",
                    value = precisionSensitivity,
                    valueRange = ResponseCurveConfig.PRECISION_SENSITIVITY_MIN..ResponseCurveConfig.PRECISION_SENSITIVITY_MAX,
                    valueFormatter = {
                        if (it < 0.1f) "${String.format("%.2f", it)}x"
                        else "${String.format("%.1f", it)}x"
                    },
                    onValueChange = {
                        onPrecisionSensitivityChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                // 快速區最大靈敏度
                RCSettingSlider(
                    label = "快速區最大靈敏度",
                    value = fastMaxSensitivity,
                    valueRange = ResponseCurveConfig.FAST_MAX_SENSITIVITY_MIN..ResponseCurveConfig.FAST_MAX_SENSITIVITY_MAX,
                    valueFormatter = {
                        if (it < 1.0f) "${String.format("%.2f", it)}x"
                        else "${String.format("%.1f", it)}x"
                    },
                    onValueChange = {
                        onFastMaxSensitivityChange(it)
                        if (preset != "CUSTOM") onPresetChange("CUSTOM")
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 曲線類型選擇
                Text(
                    text = "曲線類型",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResponseCurveConfig.CurveType.entries.forEach { type ->
                        RCCurveTypeChip(
                            text = type.displayName,
                            selected = curveType == type.name,
                            onClick = {
                                onCurveTypeChange(type.name)
                                if (preset != "CUSTOM") onPresetChange("CUSTOM")
                            },
                            modifier = Modifier.weight(1f)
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
                    color = IOSColors.Blue,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun RCPresetChip(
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
private fun RCCurveTypeChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (selected) IOSColors.Blue.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 1.dp,
                color = if (selected) IOSColors.Blue else Color.Transparent,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
            color = if (selected) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RCSettingSlider(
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
                color = IOSColors.Blue
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = IOSColors.Blue,
                activeTrackColor = IOSColors.Blue,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun RCCurvePreview(
    curve: ResponseCurve,
    deadZone: Float,
    precisionThreshold: Float,
    modifier: Modifier = Modifier
) {
    val curvePoints = remember(curve) { curve.getCurvePoints(100) }
    val maxOutput = curve.getConfig().fastMaxSensitivity
    val backgroundColor = MaterialTheme.colorScheme.surfaceVariant

    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(backgroundColor)
            .padding(8.dp)
    ) {
        val width = size.width
        val height = size.height
        val padding = 20f

        val graphWidth = width - padding * 2
        val graphHeight = height - padding * 2

        // 繪製網格線
        val gridColor = Color.Gray.copy(alpha = 0.2f)
        for (i in 0..4) {
            val x = padding + (graphWidth * i / 4)
            drawLine(gridColor, Offset(x, padding), Offset(x, height - padding))
            val y = padding + (graphHeight * i / 4)
            drawLine(gridColor, Offset(padding, y), Offset(width - padding, y))
        }

        // 繪製死區線
        val deadZoneX = padding + (deadZone * graphWidth)
        drawLine(
            Color.Red.copy(alpha = 0.5f),
            Offset(deadZoneX, padding),
            Offset(deadZoneX, height - padding),
            strokeWidth = 2f
        )

        // 繪製精準區閾值線
        val precisionX = padding + (precisionThreshold * graphWidth)
        drawLine(
            Color.Yellow.copy(alpha = 0.5f),
            Offset(precisionX, padding),
            Offset(precisionX, height - padding),
            strokeWidth = 2f
        )

        // 繪製曲線
        val path = Path()
        curvePoints.forEachIndexed { index, (input, output) ->
            val x = padding + (input * graphWidth)
            val y = height - padding - ((output / maxOutput) * graphHeight)

            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }

        drawPath(
            path = path,
            color = IOSColors.Blue,
            style = Stroke(width = 3f)
        )

        // 繪製 1:1 參考線
        drawLine(
            Color.White.copy(alpha = 0.3f),
            Offset(padding, height - padding),
            Offset(width - padding, padding),
            strokeWidth = 1f
        )
    }
}
