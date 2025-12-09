# FaceNavi UI 設計指南

**版本**: 1.0
**設計理念**: iOS 風格 × 現代科技美學
**目標**: 打造極簡、直覺、科技感的無障礙控制介面

---

## 設計語言 (Design Language)

### 1. Glassmorphism (毛玻璃質感)
iOS 的精髓 - 深色半透明背景 + 模糊效果

```kotlin
object TechTheme {
    val Background = Color(0xFF0F0F13)  // 深灰幾近黑
    val SurfaceCard = Color(0xFF1C1C1E) // iOS 設定頁背景色
    val AccentBlue = Color(0xFF0A84FF)  // iOS Blue
    val AccentGreen = Color(0xFF30D158) // iOS Green
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF8E8E93)
}
```

### 2. Dark Mode (深色模式)
科技感的標配 - 使用深灰（而非純黑）搭配霓虹藍/綠

**顏色系統**:
- **背景**: `#0F0F13` (深灰)
- **卡片**: `#1C1C1E` (iOS 卡片色)
- **主要強調**: `#0A84FF` (iOS 藍)
- **成功狀態**: `#30D158` (iOS 綠)
- **文字主色**: `#FFFFFF`
- **文字次要**: `#8E8E93`

### 3. Rounded Corners (大圓角)
iOS 的卡片式設計

- **主要卡片**: `14.dp` 圓角
- **按鈕**: `12.dp` 圓角
- **指示器**: 完全圓形 (`CircleShape`)

### 4. Visual Feedback (視覺回饋)
按鈕和狀態要有明確的顏色指示

- **活躍狀態**: 綠色光點 + "Tracking..."
- **暫停狀態**: 紅色光點 + "Paused"
- **進度指示**: 圓形進度條 (0% → 100%)

---

## UI 元件實作

### Part A: 主控台畫面 (Dashboard UI)

#### 完整程式碼

```kotlin
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 1. 定義 iOS/科技風配色
object TechTheme {
    val Background = Color(0xFF0F0F13) // 深灰幾近黑
    val SurfaceCard = Color(0xFF1C1C1E) // iOS 設定頁背景色
    val AccentBlue = Color(0xFF0A84FF)  // iOS Blue
    val AccentGreen = Color(0xFF30D158) // iOS Green
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF8E8E93)
}

@Composable
fun FaceNaviDashboard() {
    // 模擬一些狀態變數
    var isSystemActive by remember { mutableStateOf(false) }
    var sensitivity by remember { mutableStateOf(0.5f) }
    var smoothFactor by remember { mutableStateOf(0.3f) }

    // 整體背景
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TechTheme.Background)
            .padding(24.dp)
    ) {
        // --- 頂部標題 ---
        Spacer(modifier = Modifier.height(40.dp))
        Text(
            text = "FaceNavi",
            color = TechTheme.TextPrimary,
            fontSize = 34.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp
        )
        Text(
            text = "Non-touch Interaction Control",
            color = TechTheme.TextSecondary,
            fontSize = 17.sp,
            modifier = Modifier.padding(top = 4.dp)
        )

        Spacer(modifier = Modifier.height(32.dp))

        // --- 核心開關卡片 (大卡片) ---
        GlassCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Cursor Active",
                        color = TechTheme.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // 狀態指示燈
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isSystemActive) TechTheme.AccentGreen else Color.Red)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isSystemActive) "Tracking..." else "Paused",
                            color = if (isSystemActive) TechTheme.AccentGreen else TechTheme.TextSecondary,
                            fontSize = 14.sp
                        )
                    }
                }
                // 仿 iOS 開關
                Switch(
                    checked = isSystemActive,
                    onCheckedChange = { isSystemActive = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TechTheme.AccentGreen,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.Gray
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- 參數調整區 (Section) ---
        SectionTitle("SENSITIVITY")

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                SettingSliderItem(
                    label = "Speed (X/Y Axis)",
                    value = sensitivity,
                    onValueChange = { sensitivity = it }
                )
                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)
                SettingSliderItem(
                    label = "Smoothing (Stabilizer)",
                    value = smoothFactor,
                    onValueChange = { smoothFactor = it }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // --- 動作與校正 ---
        SectionTitle("CALIBRATION")

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ActionButton(
                text = "Recenter",
                modifier = Modifier.weight(1f),
                isPrimary = true
            ) {}
            ActionButton(
                text = "Face Mesh",
                modifier = Modifier.weight(1f),
                isPrimary = false
            ) {}
        }
    }
}

// --- 以下是自定義元件 (Components) ---

@Composable
fun SectionTitle(title: String) {
    Text(
        text = title,
        color = TechTheme.TextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(start = 12.dp, bottom = 8.dp)
    )
}

@Composable
fun GlassCard(content: @Composable () -> Unit) {
    Surface(
        color = TechTheme.SurfaceCard,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        content()
    }
}

@Composable
fun SettingSliderItem(label: String, value: Float, onValueChange: (Float) -> Unit) {
    Column(modifier = Modifier.padding(vertical = 12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = label, color = TechTheme.TextPrimary, fontSize = 16.sp)
            Text(
                text = "${(value * 100).toInt()}%",
                color = TechTheme.TextSecondary,
                fontSize = 14.sp
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = TechTheme.AccentBlue,
                inactiveTrackColor = Color.Gray.copy(alpha = 0.3f)
            )
        )
    }
}

@Composable
fun ActionButton(
    text: String,
    modifier: Modifier = Modifier,
    isPrimary: Boolean,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(50.dp),
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (isPrimary) TechTheme.AccentBlue else TechTheme.SurfaceCard
        )
    ) {
        Text(
            text = text,
            color = if (isPrimary) Color.White else TechTheme.AccentBlue,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
```

---

### Part B: 懸浮游標設計 (Cursor UI)

這段程式碼用於繪製螢幕上的「漂浮小圓點」，包含科技感與停留點擊動畫。

#### 設計規格

**游標狀態**:
1. **移動中 (Moving)**: 半透明白色圓點
2. **停留倒數 (Hovering)**: 圓點周圍出現圓形進度條，白色 → 綠色
3. **點擊觸發 (Clicked)**: 圓點縮小並擴散波紋效果
4. **暫停/鎖定 (Paused)**: 紅色禁止符號或灰色

#### 完整程式碼

```kotlin
@Composable
fun TechCursor(
    isHovering: Boolean,      // 是否正在停留
    dwellProgress: Float      // 0.0 -> 1.0 (停留進度)
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(60.dp) // 游標整體觸控大小
    ) {
        // 1. 外部進度圈 (只有在停留時出現)
        if (isHovering) {
            CircularProgressIndicator(
                progress = dwellProgress,
                modifier = Modifier.size(40.dp),
                color = TechTheme.AccentGreen, // 充滿時變綠色
                strokeWidth = 3.dp,
                trackColor = Color.Transparent
            )
        }

        // 2. 核心游標點 (科技感光暈)
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White,
                            TechTheme.AccentBlue.copy(alpha = 0.5f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        // 3. 中心實心點
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(Color.White, CircleShape)
        )
    }
}
```

#### 進階版：帶點擊波紋效果

```kotlin
@Composable
fun TechCursorWithRipple(
    isHovering: Boolean,
    dwellProgress: Float,
    isClicked: Boolean = false
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(60.dp)
    ) {
        // 點擊波紋效果
        if (isClicked) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                TechTheme.AccentGreen.copy(alpha = 0.3f),
                                Color.Transparent
                            )
                        ),
                        shape = CircleShape
                    )
            )
        }

        // 停留進度圈
        if (isHovering) {
            CircularProgressIndicator(
                progress = dwellProgress,
                modifier = Modifier.size(40.dp),
                color = Color.White.copy(alpha = 0.3f + dwellProgress * 0.7f),
                strokeWidth = 3.dp,
                trackColor = Color.Transparent
            )
        }

        // 核心光暈 + 實心點
        Box(
            modifier = Modifier
                .size(16.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White,
                            TechTheme.AccentBlue.copy(alpha = 0.5f),
                            Color.Transparent
                        )
                    ),
                    shape = CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(8.dp)
                .background(Color.White, CircleShape)
        )
    }
}
```

---

## 整合到現有專案

### 步驟 1: 更新 Theme

將 `TechTheme` 整合到 `ui/theme/` 目錄：

```kotlin
// ui/theme/Color.kt
package com.example.facenavi.ui.theme

import androidx.compose.ui.graphics.Color

object TechTheme {
    val Background = Color(0xFF0F0F13)
    val SurfaceCard = Color(0xFF1C1C1E)
    val AccentBlue = Color(0xFF0A84FF)
    val AccentGreen = Color(0xFF30D158)
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFF8E8E93)
}
```

### 步驟 2: 替換 MainActivity

將現有的 `MainActivity.kt` 中的 `MainScreen()` 替換為 `FaceNaviDashboard()`：

```kotlin
// MainActivity.kt
@Composable
fun MainScreen() {
    FaceNaviDashboard()
}
```

### 步驟 3: 更新 CursorOverlay

替換 `ui/overlay/CursorOverlay.kt`：

```kotlin
// ui/overlay/CursorOverlay.kt
@Composable
fun CursorOverlay(cursorPositionFlow: StateFlow<CursorPosition>) {
    val position by cursorPositionFlow.collectAsState()

    Canvas(modifier = Modifier.fillMaxSize()) {
        // 繪製游標
        drawCircle(
            color = Color.White,
            radius = 8.dp.toPx(),
            center = Offset(position.x, position.y)
        )
    }
}
```

將來可以替換為 `TechCursor` 元件以獲得更好的視覺效果。

---

## 動畫建議

### 1. 平滑移動動畫

```kotlin
val animatedX by animateFloatAsState(
    targetValue = cursorPosition.x,
    animationSpec = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )
)
```

### 2. 停留倒數動畫

```kotlin
LaunchedEffect(isHovering) {
    if (isHovering) {
        animate(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        ) { value, _ ->
            dwellProgress = value
        }
    } else {
        dwellProgress = 0f
    }
}
```

### 3. 點擊波紋動畫

```kotlin
val scale by animateFloatAsState(
    targetValue = if (isClicked) 1.5f else 1f,
    animationSpec = tween(durationMillis = 300)
)
```

---

## 設計原則總結

### ✓ 保持一致性
- 所有圓角統一使用 `12-14.dp`
- 顏色系統嚴格遵守 TechTheme 定義
- 間距使用 4 的倍數 (4, 8, 12, 16, 24, 32, 40)

### ✓ 提供視覺回饋
- 每個互動都應有視覺響應
- 狀態變更要有顏色/動畫提示
- 使用進度指示器告知用戶操作進度

### ✓ 極簡主義
- 移除不必要的裝飾元素
- 文字清晰簡潔
- 留白充足，避免擁擠

### ✓ 無障礙友好
- 高對比度文字 (白色 on 深灰)
- 大按鈕觸控區域 (最小 48.dp)
- 清晰的狀態指示

---

## 參考資源

- [iOS Human Interface Guidelines](https://developer.apple.com/design/human-interface-guidelines/)
- [Material Design 3](https://m3.material.io/)
- [Jetpack Compose Documentation](https://developer.android.com/jetpack/compose)

---

**最後更新**: 2024-12-04
**作者**: FaceNavi Team
