package com.example.facenavi.ui.overlay

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.example.facenavi.core.dwell.DwellState
import com.example.facenavi.domain.model.CursorPosition
import com.example.facenavi.domain.model.SnapTarget
import com.example.facenavi.ui.theme.TechTheme
import kotlinx.coroutines.flow.StateFlow

/**
 * 游標覆蓋層
 *
 * 二次開發指南：
 * 1. 普通模式：紅/白/青色游標
 * 2. 眼睛控制模式：藍色游標 + 呼吸光暈效果
 * 3. 停留進度：黃色弧形進度條
 * 4. 點擊回饋：綠色波紋動畫
 * 5. 校準模式：隱藏游標，避免干擾使用者
 * 6. 吸附時可隱藏游標圓點，避免遮擋按鈕內容
 */
@Composable
fun CursorOverlay(
    cursorPositionFlow: StateFlow<CursorPosition>,
    dwellProgressFlow: StateFlow<Float>,
    dwellStateFlow: StateFlow<DwellState>,
    eyeControlModeFlow: StateFlow<Boolean> = kotlinx.coroutines.flow.MutableStateFlow(false),
    calibrationModeFlow: StateFlow<Boolean> = kotlinx.coroutines.flow.MutableStateFlow(false),
    snappedTargetFlow: StateFlow<SnapTarget?> = kotlinx.coroutines.flow.MutableStateFlow(null),
    isSnappingFlow: StateFlow<Boolean> = kotlinx.coroutines.flow.MutableStateFlow(false),
    shouldHideCursorFlow: StateFlow<Boolean> = kotlinx.coroutines.flow.MutableStateFlow(false),
    cursorEnabledFlow: StateFlow<Boolean> = kotlinx.coroutines.flow.MutableStateFlow(true),
    videoAutoHideCursorFlow: StateFlow<Boolean> = kotlinx.coroutines.flow.MutableStateFlow(false)
) {
    val position by cursorPositionFlow.collectAsState()
    val dwellProgress by dwellProgressFlow.collectAsState()
    val dwellState by dwellStateFlow.collectAsState()
    val isEyeControlMode by eyeControlModeFlow.collectAsState()
    val isCalibrationMode by calibrationModeFlow.collectAsState()
    val snappedTarget by snappedTargetFlow.collectAsState()
    val isSnapping by isSnappingFlow.collectAsState()
    val shouldHideCursor by shouldHideCursorFlow.collectAsState()
    val isCursorEnabled by cursorEnabledFlow.collectAsState()
    val isVideoAutoHide by videoAutoHideCursorFlow.collectAsState()

    // 校準模式、游標關閉、或影片自動隱藏時隱藏游標
    if (isCalibrationMode || !isCursorEnabled || isVideoAutoHide) {
        return
    }

    // 狀態欄高度補償 (約 25dp，實際根據設備而定)
    val density = LocalDensity.current
    val statusBarOffsetPx = with(density) { 25.dp.toPx() }

    // Smooth cursor movement animation
    val animatedX by animateFloatAsState(
        targetValue = position.x,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cursor_x"
    )
    val animatedY by animateFloatAsState(
        targetValue = position.y,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "cursor_y"
    )

    // Ripple animation on click
    var showRipple by remember { mutableStateOf(false) }
    val rippleScale by animateFloatAsState(
        targetValue = if (showRipple) 2.5f else 1f,
        animationSpec = tween(300),
        finishedListener = { showRipple = false },
        label = "ripple"
    )

    // Eye control mode glow animation (pulsing)
    val infiniteTransition = rememberInfiniteTransition(label = "eye_mode_glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.3f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_alpha"
    )
    val glowRadiusDp by infiniteTransition.animateFloat(
        initialValue = 40f,
        targetValue = 55f,
        animationSpec = infiniteRepeatable(
            animation = tween(800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_radius"
    )

    LaunchedEffect(dwellState) {
        if (dwellState == DwellState.TRIGGERED) {
            showRipple = true
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(animatedX, animatedY)

        // 顏色定義
        val eyeModeBlue = Color(0xFF0A84FF)  // iOS 藍色
        val eyeModeGlow = Color(0xFF00BFFF)  // 天空藍
        val snapHighlightColor = Color(0xFF30D158)  // 吸附高亮綠色

        // ===== 0. 吸附目標高亮框 =====
        // 坐標系說明：
        // - AccessibilityService bounds: 絕對螢幕座標（從螢幕最頂部算起，包含狀態欄）
        // - Overlay Canvas: 繪製座標從狀態欄下方開始
        // - 因此繪製綠框時需要減去狀態欄高度
        if (isSnapping && snappedTarget != null) {
            val bounds = snappedTarget!!.bounds
            val padding = 4.dp.toPx()

            // 補償狀態欄偏移
            val adjustedTop = bounds.top.toFloat() - statusBarOffsetPx
            val adjustedBottom = bounds.bottom.toFloat() - statusBarOffsetPx

            // 高亮框背景
            drawRoundRect(
                color = snapHighlightColor.copy(alpha = 0.15f),
                topLeft = Offset(bounds.left.toFloat() - padding, adjustedTop - padding),
                size = Size(bounds.width().toFloat() + padding * 2, (adjustedBottom - adjustedTop) + padding * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx())
            )

            // 高亮框邊框
            drawRoundRect(
                color = snapHighlightColor,
                topLeft = Offset(bounds.left.toFloat() - padding, adjustedTop - padding),
                size = Size(bounds.width().toFloat() + padding * 2, (adjustedBottom - adjustedTop) + padding * 2),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(8.dp.toPx()),
                style = Stroke(width = 2.dp.toPx())
            )
        }

        // ===== 1. 點擊波紋效果 =====
        if (showRipple) {
            val rippleColor = if (isEyeControlMode) eyeModeBlue else TechTheme.AccentGreen
            drawCircle(
                color = rippleColor.copy(alpha = 0.3f / rippleScale),
                radius = 20.dp.toPx() * rippleScale,
                center = center
            )
        }

        // ===== 2. 停留進度圈 =====
        if (dwellState == DwellState.HOVERING) {
            val progressRadius = 20.dp.toPx()
            // 進度條底色 (可選)
            drawArc(
                color = Color.White.copy(alpha = 0.2f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(center.x - progressRadius, center.y - progressRadius),
                size = Size(progressRadius * 2, progressRadius * 2),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
            // 進度條
            drawArc(
                color = TechTheme.AccentGreen,
                startAngle = -90f,
                sweepAngle = 360f * dwellProgress,
                useCenter = false,
                topLeft = Offset(center.x - progressRadius, center.y - progressRadius),
                size = Size(progressRadius * 2, progressRadius * 2),
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // ===== 3. 游標圓點 (吸附時可隱藏) =====
        // 如果吸附中且設定為隱藏游標，則跳過繪製游標圓點
        if (shouldHideCursor) {
            return@Canvas
        }

        if (isEyeControlMode) {
            // ===== 眼睛控制模式 =====

            // 呼吸光暈效果
            val glowRadiusPx = glowRadiusDp.dp.toPx() * 0.5f  // 縮小光暈
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        eyeModeGlow.copy(alpha = glowAlpha * 0.6f),
                        eyeModeGlow.copy(alpha = 0f)
                    ),
                    center = center,
                    radius = glowRadiusPx
                ),
                radius = glowRadiusPx,
                center = center
            )

            // 核心光暈 (漸層)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        eyeModeBlue.copy(alpha = 0.5f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = 8.dp.toPx()
                ),
                radius = 8.dp.toPx(),
                center = center
            )

            // 中心實心點
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = center
            )

        } else {
            // ===== 普通模式 (科技感設計) =====

            // 核心光暈 (白色 → 藍色漸層)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White,
                        TechTheme.AccentBlue.copy(alpha = 0.5f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = 8.dp.toPx()
                ),
                radius = 8.dp.toPx(),
                center = center
            )

            // 中心實心點
            drawCircle(
                color = Color.White,
                radius = 4.dp.toPx(),
                center = center
            )
        }
    }
}
