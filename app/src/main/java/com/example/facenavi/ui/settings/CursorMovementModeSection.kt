package com.example.facenavi.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme

/**
 * 游標移動方式選擇區塊
 *
 * 位置控制和速度控制是互斥的兩種模式：
 * - 位置控制：頭部角度直接映射到游標位置（使用回應曲線）
 * - 速度控制：頭部角度控制游標移動速度
 */
enum class CursorMovementMode {
    POSITION,  // 位置控制（回應曲線）
    VELOCITY   // 速度控制
}

@Composable
fun CursorMovementModeSection(
    // 當前選擇的模式
    currentMode: CursorMovementMode,
    onModeChange: (CursorMovementMode) -> Unit,

    // ========== 位置控制（回應曲線）參數 ==========
    responseCurveEnabled: Boolean,
    responseCurvePreset: String,
    responseCurveDeadZone: Float,
    responseCurvePrecisionThreshold: Float,
    responseCurvePrecisionSensitivity: Float,
    responseCurveFastMaxSensitivity: Float,
    responseCurveCurveType: String,
    onResponseCurvePresetChange: (String) -> Unit,
    onResponseCurveDeadZoneChange: (Float) -> Unit,
    onResponseCurvePrecisionThresholdChange: (Float) -> Unit,
    onResponseCurvePrecisionSensitivityChange: (Float) -> Unit,
    onResponseCurveFastMaxSensitivityChange: (Float) -> Unit,
    onResponseCurveCurveTypeChange: (String) -> Unit,

    // ========== 速度控制參數 ==========
    velocityControlEnabled: Boolean,
    velocityControlPreset: String,
    velocityDeadZone: Float,
    velocitySlowThreshold: Float,
    velocityFastThreshold: Float,
    velocitySlowSpeed: Float,
    velocityMediumSpeed: Float,
    velocityFastSpeed: Float,
    velocityDirectionLockEnabled: Boolean,
    velocityDirectionLockRatio: Float,
    velocityAccelerationEnabled: Boolean,
    velocityAccelerationMaxMultiplier: Float,
    velocityEdgeResetEnabled: Boolean,
    velocityEdgeThresholdPx: Float,
    velocityEdgeResetDelayMs: Long,
    onVelocityControlPresetChange: (String) -> Unit,
    onVelocityDeadZoneChange: (Float) -> Unit,
    onVelocitySlowThresholdChange: (Float) -> Unit,
    onVelocityFastThresholdChange: (Float) -> Unit,
    onVelocitySlowSpeedChange: (Float) -> Unit,
    onVelocityMediumSpeedChange: (Float) -> Unit,
    onVelocityFastSpeedChange: (Float) -> Unit,
    onVelocityDirectionLockEnabledChange: (Boolean) -> Unit,
    onVelocityDirectionLockRatioChange: (Float) -> Unit,
    onVelocityAccelerationEnabledChange: (Boolean) -> Unit,
    onVelocityAccelerationMaxMultiplierChange: (Float) -> Unit,
    onVelocityEdgeResetEnabledChange: (Boolean) -> Unit,
    onVelocityEdgeThresholdChange: (Float) -> Unit,
    onVelocityEdgeResetDelayChange: (Long) -> Unit,

    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.padding(16.dp)) {
        // 標題
        Text(
            text = "游標移動方式",
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = "選擇適合您的控制模式",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 模式選擇器
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MovementModeCard(
                title = "位置控制",
                subtitle = "頭部角度 → 游標位置",
                description = "直覺，精確控制",
                isSelected = currentMode == CursorMovementMode.POSITION,
                accentColor = IOSColors.Blue,
                onClick = { onModeChange(CursorMovementMode.POSITION) },
                modifier = Modifier.weight(1f)
            )

            MovementModeCard(
                title = "速度控制",
                subtitle = "頭部角度 → 移動速度",
                description = "穩定，易上手",
                isSelected = currentMode == CursorMovementMode.VELOCITY,
                accentColor = IOSColors.Orange,
                onClick = { onModeChange(CursorMovementMode.VELOCITY) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)

        // 根據選擇的模式顯示對應的設定
        AnimatedVisibility(
            visible = currentMode == CursorMovementMode.POSITION,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            // 位置控制（回應曲線）設定
            ResponseCurveSettingsContent(
                preset = responseCurvePreset,
                deadZone = responseCurveDeadZone,
                precisionThreshold = responseCurvePrecisionThreshold,
                precisionSensitivity = responseCurvePrecisionSensitivity,
                fastMaxSensitivity = responseCurveFastMaxSensitivity,
                curveType = responseCurveCurveType,
                onPresetChange = onResponseCurvePresetChange,
                onDeadZoneChange = onResponseCurveDeadZoneChange,
                onPrecisionThresholdChange = onResponseCurvePrecisionThresholdChange,
                onPrecisionSensitivityChange = onResponseCurvePrecisionSensitivityChange,
                onFastMaxSensitivityChange = onResponseCurveFastMaxSensitivityChange,
                onCurveTypeChange = onResponseCurveCurveTypeChange
            )
        }

        AnimatedVisibility(
            visible = currentMode == CursorMovementMode.VELOCITY,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            // 速度控制設定
            VelocityControlSettingsContent(
                preset = velocityControlPreset,
                deadZone = velocityDeadZone,
                slowThreshold = velocitySlowThreshold,
                fastThreshold = velocityFastThreshold,
                slowSpeed = velocitySlowSpeed,
                mediumSpeed = velocityMediumSpeed,
                fastSpeed = velocityFastSpeed,
                directionLockEnabled = velocityDirectionLockEnabled,
                directionLockRatio = velocityDirectionLockRatio,
                accelerationEnabled = velocityAccelerationEnabled,
                accelerationMaxMultiplier = velocityAccelerationMaxMultiplier,
                edgeResetEnabled = velocityEdgeResetEnabled,
                edgeThresholdPx = velocityEdgeThresholdPx,
                edgeResetDelayMs = velocityEdgeResetDelayMs,
                onPresetChange = onVelocityControlPresetChange,
                onDeadZoneChange = onVelocityDeadZoneChange,
                onSlowThresholdChange = onVelocitySlowThresholdChange,
                onFastThresholdChange = onVelocityFastThresholdChange,
                onSlowSpeedChange = onVelocitySlowSpeedChange,
                onMediumSpeedChange = onVelocityMediumSpeedChange,
                onFastSpeedChange = onVelocityFastSpeedChange,
                onDirectionLockEnabledChange = onVelocityDirectionLockEnabledChange,
                onDirectionLockRatioChange = onVelocityDirectionLockRatioChange,
                onAccelerationEnabledChange = onVelocityAccelerationEnabledChange,
                onAccelerationMaxMultiplierChange = onVelocityAccelerationMaxMultiplierChange,
                onEdgeResetEnabledChange = onVelocityEdgeResetEnabledChange,
                onEdgeThresholdChange = onVelocityEdgeThresholdChange,
                onEdgeResetDelayChange = onVelocityEdgeResetDelayChange
            )
        }
    }
}

@Composable
private fun MovementModeCard(
    title: String,
    subtitle: String,
    description: String,
    isSelected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isSelected) accentColor.copy(alpha = 0.15f)
                else MaterialTheme.colorScheme.surfaceVariant
            )
            .border(
                width = 2.dp,
                color = if (isSelected) accentColor else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            // 選中指示器
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (isSelected) accentColor
                        else MaterialTheme.colorScheme.surfaceVariant
                    )
                    .border(
                        width = 2.dp,
                        color = if (isSelected) accentColor else Color.Gray.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = description,
                fontSize = 10.sp,
                color = if (isSelected) accentColor.copy(alpha = 0.8f)
                       else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                textAlign = TextAlign.Center
            )
        }
    }
}
