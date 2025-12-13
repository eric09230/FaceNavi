package com.example.facenavi.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.components.SectionTitle
import com.example.facenavi.ui.theme.IOSColors
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun GestureTestScreen(
    onNavigateBack: () -> Unit,
    viewModel: GestureTestViewModel = hiltViewModel()
) {
    val sortedBlendshapes by viewModel.sortedBlendshapes.collectAsState()
    val currentGesture by viewModel.currentGesture.collectAsState()
    val detectedGestures by viewModel.detectedGestures.collectAsState()
    val recentGestures by viewModel.recentGestures.collectAsState()
    val hasData by viewModel.hasData.collectAsState()
    val isTestCameraRunning by viewModel.isTestCameraRunning.collectAsState()

    val lifecycleOwner = LocalLifecycleOwner.current
    val triggerThreshold = viewModel.triggerThreshold

    // 離開畫面時停止測試相機
    DisposableEffect(Unit) {
        onDispose {
            viewModel.stopTestCamera()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Header
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onNavigateBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "手勢測試",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 說明文字
        Text(
            text = "即時檢視臉部表情數值與觸發的手勢",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 沒有數據時顯示啟動相機按鈕
        AnimatedVisibility(
            visible = !hasData,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            GlassCard(
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isTestCameraRunning) "正在等待臉部數據..." else "未偵測到臉部數據",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (isTestCameraRunning)
                            "請將臉部對準相機"
                        else
                            "請先啟動臉部追蹤，或點擊下方按鈕獨立啟動測試相機",
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (isTestCameraRunning) {
                                viewModel.stopTestCamera()
                            } else {
                                viewModel.startTestCamera(lifecycleOwner)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isTestCameraRunning) IOSColors.Red else IOSColors.Blue
                        )
                    ) {
                        Icon(
                            imageVector = if (isTestCameraRunning) Icons.Default.Close else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isTestCameraRunning) "停止測試相機" else "啟動測試相機")
                    }
                }
            }
        }

        // 測試相機運行指示器
        AnimatedVisibility(
            visible = isTestCameraRunning && hasData,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(IOSColors.Green)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "測試相機運行中",
                        color = IOSColors.Green,
                        fontSize = 12.sp
                    )
                }
                TextButton(
                    onClick = { viewModel.stopTestCamera() }
                ) {
                    Text("停止", color = IOSColors.Red, fontSize = 12.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 當前手勢指示器（顯示所有偵測到的手勢）
        CurrentGesturesIndicator(
            primaryGesture = currentGesture,
            allGestures = detectedGestures
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Blendshapes 數值（按可信度排序）
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("表情數值（按強度排序）")
            Text(
                text = "閾值: %.2f".format(triggerThreshold),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.5f)
        ) {
            LazyColumn(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(sortedBlendshapes) { (name, value) ->
                    BlendshapeBar(
                        name = name,
                        value = value,
                        threshold = triggerThreshold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 歷史記錄
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitle("觸發歷史")
            IconButton(onClick = { viewModel.clearHistory() }) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "清除歷史",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(0.5f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (recentGestures.isEmpty()) {
                item {
                    Text(
                        text = "尚無觸發記錄，請做出手勢",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                }
            } else {
                items(recentGestures) { item ->
                    GestureHistoryItem(item = item)
                }
            }
        }
    }
}

/**
 * 當前手勢指示器 - 顯示所有同時偵測到的手勢
 */
@Composable
private fun CurrentGesturesIndicator(
    primaryGesture: FaceGesture,
    allGestures: Set<FaceGesture>
) {
    val hasGestures = allGestures.isNotEmpty() && allGestures.any { it != FaceGesture.NONE }

    val backgroundColor by animateColorAsState(
        targetValue = if (hasGestures) {
            IOSColors.Green.copy(alpha = 0.2f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(300),
        label = "backgroundColor"
    )

    val borderColor by animateColorAsState(
        targetValue = if (hasGestures) {
            IOSColors.Green
        } else {
            Color.Gray.copy(alpha = 0.3f)
        },
        animationSpec = tween(300),
        label = "borderColor"
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = backgroundColor,
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = androidx.compose.ui.graphics.SolidColor(borderColor)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = if (allGestures.size > 1) "偵測到的手勢 (${allGestures.size})" else "當前手勢",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (hasGestures) {
                // 主要手勢（較大顯示）
                Text(
                    text = primaryGesture.displayName,
                    color = IOSColors.Green,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )

                // 其他同時觸發的手勢
                val otherGestures = allGestures.filter { it != primaryGesture && it != FaceGesture.NONE }
                if (otherGestures.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "同時觸發:",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                        otherGestures.forEach { gesture ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = IOSColors.Blue.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = gesture.displayName,
                                    color = IOSColors.Blue,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = primaryGesture.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
            } else {
                Text(
                    text = "無",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun BlendshapeBar(
    name: String,
    value: Float,
    threshold: Float = 0.5f
) {
    val animatedValue by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = tween(100),
        label = "blendshapeValue"
    )

    val displayName = getBlendshapeDisplayName(name)
    val isTriggered = animatedValue >= threshold

    val barColor = when {
        isTriggered -> IOSColors.Green
        animatedValue > threshold * 0.7f -> IOSColors.Yellow
        else -> IOSColors.Blue.copy(alpha = 0.6f)
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 觸發指示圓點
                if (isTriggered) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(IOSColors.Green)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                }
                Text(
                    text = displayName,
                    color = if (isTriggered) IOSColors.Green else MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = if (isTriggered) FontWeight.Bold else FontWeight.Normal
                )
            }
            Text(
                text = "%.2f".format(animatedValue),
                color = if (isTriggered) IOSColors.Green else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = if (isTriggered) FontWeight.Bold else FontWeight.Normal
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color.Gray.copy(alpha = 0.2f))
        ) {
            // 數值條
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedValue)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
            // 閾值指示線（用 fillMaxWidth(threshold) 定位）
            Box(
                modifier = Modifier
                    .fillMaxWidth(threshold)
                    .fillMaxHeight(),
                contentAlignment = Alignment.CenterEnd
            ) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .fillMaxHeight()
                        .background(Color.White.copy(alpha = 0.7f))
                )
            }
        }
    }
}

@Composable
private fun GestureHistoryItem(item: GestureTestViewModel.GestureHistoryItem) {
    val timeFormat = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    GlassCard(
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 時間
            Text(
                text = timeFormat.format(Date(item.timestamp)),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.width(12.dp))

            // 手勢
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.gesture.displayName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            // 箭頭
            Text(
                text = "→",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.width(12.dp))

            // 動作
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.action.displayName,
                    color = if (item.action != com.example.facenavi.domain.model.SystemAction.NONE) {
                        IOSColors.Blue
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun getBlendshapeDisplayName(name: String): String {
    return when (name) {
        // 眼睛眨眼
        "eyeBlinkLeft" -> "左眼眨眼"
        "eyeBlinkRight" -> "右眼眨眼"
        // 眼睛方向
        "eyeLookUpLeft" -> "左眼看上"
        "eyeLookUpRight" -> "右眼看上"
        "eyeLookDownLeft" -> "左眼看下"
        "eyeLookDownRight" -> "右眼看下"
        "eyeLookInLeft" -> "左眼看內"
        "eyeLookInRight" -> "右眼看內"
        "eyeLookOutLeft" -> "左眼看外"
        "eyeLookOutRight" -> "右眼看外"
        "eyeSquintLeft" -> "左眼瞇眼"
        "eyeSquintRight" -> "右眼瞇眼"
        "eyeWideLeft" -> "左眼睜大"
        "eyeWideRight" -> "右眼睜大"
        // 嘴巴
        "jawOpen" -> "張嘴"
        "mouthSmileLeft" -> "左嘴角上揚"
        "mouthSmileRight" -> "右嘴角上揚"
        "mouthPucker" -> "嘟嘴"
        "mouthLeft" -> "嘴巴往左"
        "mouthRight" -> "嘴巴往右"
        // 眉毛
        "browOuterUpLeft" -> "左眉上揚"
        "browOuterUpRight" -> "右眉上揚"
        // 其他
        "cheekPuff" -> "鼓腮"
        "noseSneerLeft" -> "左側皺鼻"
        "noseSneerRight" -> "右側皺鼻"
        else -> name
    }
}
