package com.example.facenavi.ui.calibration

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.facenavi.domain.model.CalibrationItem
import com.example.facenavi.domain.model.ExpressionCalibrationState
import com.example.facenavi.domain.model.PeakDetectorStatus
import com.example.facenavi.ui.components.GlassCard
import androidx.compose.material3.MaterialTheme
import com.example.facenavi.ui.theme.IOSColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 表情校正精靈主畫面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpressionCalibrationScreen(
    onNavigateBack: () -> Unit,
    onNavigateToSelector: () -> Unit,
    onNavigateToGestureTest: () -> Unit,
    viewModel: ExpressionCalibrationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val currentBlendshapes by viewModel.currentBlendshapes.collectAsState()
    val hasExisting by viewModel.hasExistingCalibration.collectAsState()
    val existingProfile by viewModel.existingProfile.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (state) {
                            is ExpressionCalibrationState.Intro -> "表情校正"
                            is ExpressionCalibrationState.BaselineCapture -> "放鬆狀態校正"
                            is ExpressionCalibrationState.GestureCapture -> {
                                val s = state as ExpressionCalibrationState.GestureCapture
                                "${s.itemIndex + 1}/${s.totalItems} ${s.item.displayName}"
                            }
                            is ExpressionCalibrationState.Complete -> "校正完成"
                            is ExpressionCalibrationState.Error -> "錯誤"
                        },
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (state is ExpressionCalibrationState.Intro || state is ExpressionCalibrationState.Complete) {
                            onNavigateBack()
                        } else {
                            viewModel.cancelCalibration()
                        }
                    }) {
                        Icon(
                            imageVector = if (state is ExpressionCalibrationState.Intro || state is ExpressionCalibrationState.Complete) {
                                Icons.AutoMirrored.Filled.ArrowBack
                            } else {
                                Icons.Default.Close
                            },
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val currentState = state) {
                is ExpressionCalibrationState.Intro -> IntroContent(
                    hasExisting = hasExisting,
                    lastCalibrationTime = existingProfile?.calibratedAt,
                    onStartFull = { viewModel.startFullCalibration() },
                    onStartSelective = onNavigateToSelector
                )

                is ExpressionCalibrationState.BaselineCapture -> BaselineCaptureContent(
                    state = currentState,
                    blendshapes = currentBlendshapes
                )

                is ExpressionCalibrationState.GestureCapture -> GestureCaptureContent(
                    state = currentState,
                    blendshapes = currentBlendshapes,
                    onSkip = { viewModel.skipCurrentItem() },
                    onRedo = { viewModel.redoCurrentItem() }
                )

                is ExpressionCalibrationState.Complete -> CompleteContent(
                    state = currentState,
                    onDone = onNavigateBack,
                    onTestGesture = onNavigateToGestureTest
                )

                is ExpressionCalibrationState.Error -> ErrorContent(
                    message = currentState.message,
                    canRetry = currentState.canRetry,
                    onRetry = { viewModel.startFullCalibration() },
                    onBack = onNavigateBack
                )
            }
        }
    }
}

/**
 * 介紹畫面
 */
@Composable
private fun IntroContent(
    hasExisting: Boolean,
    lastCalibrationTime: Long?,
    onStartFull: () -> Unit,
    onStartSelective: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(32.dp))

        // 圖標
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(IOSColors.Blue.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "🎭",
                fontSize = 40.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "表情校正精靈",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "根據你的臉部特徵調整偵測靈敏度\n讓手勢識別更精準",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        // 說明卡片
        GlassCard {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "校正流程",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(12.dp))

                CalibrationStep(number = "1", text = "放鬆狀態採集 (10秒，直視畫面不眨眼)")
                CalibrationStep(number = "2", text = "依序做出 19 種表情")
                CalibrationStep(number = "3", text = "每個表情重複 5 次，做完要放鬆")
                CalibrationStep(number = "4", text = "系統自動計算個人化閾值")

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "預計時間：約 4 分鐘",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (hasExisting && lastCalibrationTime != null) {
            Spacer(modifier = Modifier.height(16.dp))

            GlassCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = IOSColors.Green,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "已有校正資料",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "上次校正：${formatTime(lastCalibrationTime)}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 按鈕
        Button(
            onClick = onStartFull,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IOSColors.Blue
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = if (hasExisting) "完整重新校正" else "開始校正",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (hasExisting) {
            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = onStartSelective,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "手動選擇校正項目",
                    fontSize = 16.sp,
                    color = IOSColors.Blue
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun CalibrationStep(number: String, text: String) {
    Row(
        modifier = Modifier.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(IOSColors.Blue.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = IOSColors.Blue
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * 放鬆狀態採集畫面
 */
@Composable
private fun BaselineCaptureContent(
    state: ExpressionCalibrationState.BaselineCapture,
    blendshapes: Map<String, Float>
) {
    val progress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(100),
        label = "progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // 圖標
        Box(
            modifier = Modifier
                .size(120.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "😐",
                fontSize = 64.sp
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "放鬆狀態校正",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "請保持面無表情\n放鬆臉部所有肌肉",
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // 重要提示卡片
        GlassCard {
            Column(
                modifier = Modifier.padding(12.dp)
            ) {
                Text(
                    text = "⚠️ 注意事項",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = IOSColors.Yellow
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "• 眼睛直視上方的 😐 圖示\n• 不要眨眼、不要張嘴、不要做任何表情\n• 這 10 秒會記錄你的「自然放鬆」狀態",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 進度條
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = IOSColors.Blue,
            trackColor = MaterialTheme.colorScheme.surface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "採集中: ${String.format("%.1f", state.elapsedSeconds)}s / ${state.totalSeconds.toInt()}s",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 即時數據顯示
        GlassCard {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "即時數據",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                // 顯示幾個關鍵的 blendshapes
                val keyBlendshapes = listOf(
                    "eyeBlinkLeft", "eyeBlinkRight",
                    "jawOpen", "mouthPucker"
                )

                keyBlendshapes.forEach { name ->
                    val value = blendshapes[name] ?: 0f
                    BlendshapeBar(name = name, value = value)
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 提示
        Text(
            text = "💡 這會作為你的基準值，後續表情閾值會根據此調整",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * 表情採集畫面
 */
@Composable
private fun GestureCaptureContent(
    state: ExpressionCalibrationState.GestureCapture,
    blendshapes: Map<String, Float>,
    onSkip: () -> Unit,
    onRedo: () -> Unit
) {
    val progress by animateFloatAsState(
        targetValue = state.progress,
        animationSpec = tween(100),
        label = "progress"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        // 表情圖標
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = getGestureEmoji(state.item),
                fontSize = 48.sp
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = state.item.displayName,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = state.item.instruction,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 進度條
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = IOSColors.Green,
            trackColor = MaterialTheme.colorScheme.surface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "已偵測: ${state.collectedPeaks.size}/5",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // 偵測狀態指示
        AnimatedVisibility(
            visible = state.peakDetectorStatus == PeakDetectorStatus.RISING,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = "偵測中...",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = IOSColors.Blue,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        AnimatedVisibility(
            visible = state.peakDetectorStatus == PeakDetectorStatus.CAPTURED,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Text(
                text = "✓ 已記錄",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = IOSColors.Green,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 即時數據
        GlassCard {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "即時數據",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                state.item.gesture.requiredBlendshapes.forEach { name ->
                    val value = blendshapes[name] ?: 0f
                    BlendshapeBar(
                        name = name,
                        value = value,
                        isHighlighted = value > 0.3f
                    )
                }

                // 已採集峰值
                if (state.collectedPeaks.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "已採集峰值",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.collectedPeaks.forEachIndexed { index, peak ->
                            Text(
                                text = "#${index + 1}: ${String.format("%.2f", peak.value)}",
                                fontSize = 12.sp,
                                color = IOSColors.Green
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // 操作按鈕
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onSkip,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "跳過此項目",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            OutlinedButton(
                onClick = onRedo,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    tint = IOSColors.Blue,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "重做",
                    color = IOSColors.Blue
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * 完成畫面
 */
@Composable
private fun CompleteContent(
    state: ExpressionCalibrationState.Complete,
    onDone: () -> Unit,
    onTestGesture: () -> Unit
) {
    val profile = state.profile

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // 成功圖標
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(IOSColors.Green.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = IOSColors.Green,
                modifier = Modifier.size(40.dp)
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "校正完成！",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 結果摘要
        GlassCard {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "已校正項目",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${profile.completedCount} 項",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IOSColors.Green
                    )
                }

                if (profile.skippedCount > 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "已跳過項目",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${profile.skippedCount} 項",
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 校正結果列表
        GlassCard {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .padding(16.dp)
            ) {
                items(profile.gestureCalibrations.entries.toList()) { (gesture, result) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gesture.displayName,
                            fontSize = 13.sp,
                            color = if (result.isSkipped) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (!result.isSkipped) {
                                Text(
                                    text = String.format("%.2f", result.baselineValue),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = " → ",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (result.isSkipped) "跳過" else String.format("%.2f", result.calculatedThreshold),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (result.isSkipped) MaterialTheme.colorScheme.onSurfaceVariant else IOSColors.Green
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "💡 新的閾值已立即套用",
            fontSize = 14.sp,
            color = IOSColors.Green
        )

        Spacer(modifier = Modifier.weight(1f))

        // 按鈕
        Button(
            onClick = onDone,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = IOSColors.Blue
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = "完成",
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onTestGesture
        ) {
            Text(
                text = "前往手勢測試驗證效果",
                color = IOSColors.Blue
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

/**
 * 錯誤畫面
 */
@Composable
private fun ErrorContent(
    message: String,
    canRetry: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Close,
            contentDescription = null,
            tint = IOSColors.Red,
            modifier = Modifier.size(64.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        Text(
            text = "發生錯誤",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = message,
            fontSize = 16.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(32.dp))

        if (canRetry) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = IOSColors.Blue
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("重試")
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        TextButton(onClick = onBack) {
            Text(
                text = "返回",
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Blendshape 數值條
 */
@Composable
private fun BlendshapeBar(
    name: String,
    value: Float,
    isHighlighted: Boolean = false
) {
    val animatedValue by animateFloatAsState(
        targetValue = value,
        animationSpec = tween(50),
        label = "blendshape"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = name.take(16),
            fontSize = 11.sp,
            color = if (isHighlighted) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(100.dp)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(MaterialTheme.colorScheme.background)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedValue.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        if (isHighlighted) IOSColors.Blue
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                    )
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Text(
            text = String.format("%.2f", animatedValue),
            fontSize = 11.sp,
            color = if (isHighlighted) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(36.dp)
        )
    }
}

// ==================== 輔助函數 ====================

private fun getGestureEmoji(item: CalibrationItem): String {
    return when (item) {
        CalibrationItem.BASELINE -> "😐"
        CalibrationItem.BLINK_BOTH -> "😌"
        CalibrationItem.BLINK_LEFT -> "😉"
        CalibrationItem.BLINK_RIGHT -> "😉"
        CalibrationItem.LOOK_UP -> "🙄"
        CalibrationItem.LOOK_DOWN -> "😔"
        CalibrationItem.LOOK_LEFT -> "👀"
        CalibrationItem.LOOK_RIGHT -> "👀"
        CalibrationItem.SQUINT -> "😑"
        CalibrationItem.WIDE_EYES -> "😳"
        CalibrationItem.MOUTH_OPEN -> "😮"
        CalibrationItem.MOUTH_PUCKER -> "😗"
        CalibrationItem.MOUTH_LEFT -> "😏"
        CalibrationItem.MOUTH_RIGHT -> "😏"
        CalibrationItem.MOUTH_SMILE_LEFT -> "😏"
        CalibrationItem.MOUTH_SMILE_RIGHT -> "😏"
        CalibrationItem.EYEBROW_LEFT -> "🤨"
        CalibrationItem.EYEBROW_RIGHT -> "🤨"
        CalibrationItem.CHEEK_PUFF -> "🐡"
        CalibrationItem.NOSE_WRINKLE -> "🐽"
    }
}

private fun formatTime(timestamp: Long): String {
    return SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault())
        .format(Date(timestamp))
}
