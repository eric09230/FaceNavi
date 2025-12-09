package com.example.facenavi.ui.combo

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.domain.model.ScreenPosition
import com.example.facenavi.ui.theme.TechTheme
import kotlin.math.roundToInt

/**
 * 位置選擇器畫面
 *
 * 提供一個全螢幕的拖曳介面，讓使用者選擇目標位置。
 * 中間有一個可拖曳的藍色虛擬點，使用者拖曳到目標位置後點擊確定。
 *
 * @param initialPosition 初始位置（如果是編輯模式）
 * @param onPositionSelected 使用者確定位置時的回調
 * @param onCancel 使用者取消時的回調
 */
@Composable
fun PositionPickerScreen(
    initialPosition: ScreenPosition? = null,
    onPositionSelected: (ScreenPosition) -> Unit,
    onCancel: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current

    // 螢幕尺寸
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }

    // 點的位置
    var offsetX by remember {
        mutableFloatStateOf(initialPosition?.x ?: (screenWidthPx / 2))
    }
    var offsetY by remember {
        mutableFloatStateOf(initialPosition?.y ?: (screenHeightPx / 2))
    }

    // 拖曳狀態
    var isDragging by remember { mutableStateOf(false) }

    // 動畫效果
    val pointScale by animateFloatAsState(
        targetValue = if (isDragging) 1.3f else 1f,
        animationSpec = tween(150),
        label = "pointScale"
    )
    val glowAlpha by animateFloatAsState(
        targetValue = if (isDragging) 0.6f else 0.3f,
        animationSpec = tween(150),
        label = "glowAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TechTheme.Background.copy(alpha = 0.95f))
    ) {
        // 網格背景（輔助定位）
        GridBackground()

        // 頂部提示
        TopHintBar()

        // 可拖曳的虛擬點
        DraggablePoint(
            offsetX = offsetX,
            offsetY = offsetY,
            scale = pointScale,
            glowAlpha = glowAlpha,
            isDragging = isDragging,
            onDragStart = { isDragging = true },
            onDrag = { dragX, dragY ->
                offsetX = (offsetX + dragX).coerceIn(0f, screenWidthPx)
                offsetY = (offsetY + dragY).coerceIn(0f, screenHeightPx)
            },
            onDragEnd = { isDragging = false }
        )

        // 十字準心（顯示當前位置）
        Crosshair(
            offsetX = offsetX,
            offsetY = offsetY,
            screenWidth = screenWidthPx,
            screenHeight = screenHeightPx
        )

        // 底部控制面板
        BottomControlPanel(
            offsetX = offsetX,
            offsetY = offsetY,
            screenWidth = screenWidthPx,
            screenHeight = screenHeightPx,
            onResetCenter = {
                offsetX = screenWidthPx / 2
                offsetY = screenHeightPx / 2
            },
            onConfirm = {
                onPositionSelected(ScreenPosition(offsetX, offsetY))
            },
            onCancel = onCancel,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun GridBackground() {
    // 簡單的網格背景，幫助使用者定位
    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(0.1f)
    ) {
        // 這裡可以畫網格線，先用簡單的方式表示
    }
}

@Composable
private fun TopHintBar() {
    Surface(
        color = TechTheme.SurfaceCard.copy(alpha = 0.9f),
        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = "拖曳下方的點到目標位置",
                color = TechTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "放開手指後可微調位置",
                color = TechTheme.TextSecondary,
                fontSize = 14.sp
            )
        }
    }
}

@Composable
private fun DraggablePoint(
    offsetX: Float,
    offsetY: Float,
    scale: Float,
    glowAlpha: Float,
    isDragging: Boolean,
    onDragStart: () -> Unit,
    onDrag: (Float, Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val density = LocalDensity.current
    val pointSizeDp = 48.dp
    val pointSizePx = with(density) { pointSizeDp.toPx() }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    (offsetX - pointSizePx / 2).roundToInt(),
                    (offsetY - pointSizePx / 2).roundToInt()
                )
            }
            .size((pointSizeDp.value * scale).dp)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.x, dragAmount.y)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        // 外圈光暈
        Box(
            modifier = Modifier
                .size((pointSizeDp.value * scale * 1.8f).dp)
                .alpha(glowAlpha)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            TechTheme.AccentBlue.copy(alpha = 0.6f),
                            TechTheme.AccentBlue.copy(alpha = 0.2f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // 中心點
        Box(
            modifier = Modifier
                .size((pointSizeDp.value * scale * 0.6f).dp)
                .shadow(8.dp, CircleShape)
                .clip(CircleShape)
                .background(TechTheme.AccentBlue)
                .border(
                    width = 3.dp,
                    color = Color.White,
                    shape = CircleShape
                )
        )

        // 拖曳時顯示的提示
        if (isDragging) {
            Box(
                modifier = Modifier
                    .size((pointSizeDp.value * scale * 0.3f).dp)
                    .background(Color.White, CircleShape)
            )
        }
    }
}

@Composable
private fun Crosshair(
    offsetX: Float,
    offsetY: Float,
    screenWidth: Float,
    screenHeight: Float
) {
    val density = LocalDensity.current

    // 水平線
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(1.dp)
            .offset {
                IntOffset(0, offsetY.roundToInt())
            }
            .alpha(0.3f)
            .background(TechTheme.AccentCyan)
    )

    // 垂直線
    Box(
        modifier = Modifier
            .width(1.dp)
            .fillMaxSize()
            .offset {
                IntOffset(offsetX.roundToInt(), 0)
            }
            .alpha(0.3f)
            .background(TechTheme.AccentCyan)
    )
}

@Composable
private fun BottomControlPanel(
    offsetX: Float,
    offsetY: Float,
    screenWidth: Float,
    screenHeight: Float,
    onResetCenter: () -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = TechTheme.SurfaceCard.copy(alpha = 0.95f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 座標顯示
            Row(
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                CoordinateDisplay(label = "X", value = offsetX.toInt())
                CoordinateDisplay(label = "Y", value = offsetY.toInt())
                CoordinateDisplay(
                    label = "X%",
                    value = ((offsetX / screenWidth) * 100).toInt(),
                    suffix = "%"
                )
                CoordinateDisplay(
                    label = "Y%",
                    value = ((offsetY / screenHeight) * 100).toInt(),
                    suffix = "%"
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 按鈕列
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // 取消按鈕
                Button(
                    onClick = onCancel,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TechTheme.CardBackground
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = TechTheme.TextSecondary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "取消",
                        color = TechTheme.TextSecondary
                    )
                }

                // 重置中心按鈕
                IconButton(
                    onClick = onResetCenter,
                    modifier = Modifier
                        .size(48.dp)
                        .background(TechTheme.CardBackground, RoundedCornerShape(12.dp))
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "重置中心",
                        tint = TechTheme.AccentCyan
                    )
                }

                // 確定按鈕
                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TechTheme.AccentBlue
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "確定",
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun CoordinateDisplay(
    label: String,
    value: Int,
    suffix: String = ""
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            color = TechTheme.TextSecondary,
            fontSize = 12.sp
        )
        Text(
            text = "$value$suffix",
            color = TechTheme.TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
