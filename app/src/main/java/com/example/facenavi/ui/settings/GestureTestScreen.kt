package com.example.facenavi.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
    val blendshapes by viewModel.blendshapes.collectAsState()
    val currentGesture by viewModel.currentGesture.collectAsState()
    val recentGestures by viewModel.recentGestures.collectAsState()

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

        Spacer(modifier = Modifier.height(24.dp))

        // 當前手勢指示器
        CurrentGestureIndicator(gesture = currentGesture)

        Spacer(modifier = Modifier.height(24.dp))

        // Blendshapes 數值
        SectionTitle("表情數值")

        GlassCard(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                viewModel.getKeyBlendshapes().forEach { name ->
                    val value = blendshapes[name] ?: 0f
                    BlendshapeBar(name = name, value = value)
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
            modifier = Modifier.weight(1f),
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

@Composable
private fun CurrentGestureIndicator(gesture: FaceGesture) {
    val backgroundColor by animateColorAsState(
        targetValue = if (gesture != FaceGesture.NONE) {
            IOSColors.Green.copy(alpha = 0.2f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(300),
        label = "backgroundColor"
    )

    val borderColor by animateColorAsState(
        targetValue = if (gesture != FaceGesture.NONE) {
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
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "當前手勢",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = gesture.displayName,
                color = if (gesture != FaceGesture.NONE) IOSColors.Green else MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            if (gesture != FaceGesture.NONE) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = gesture.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun BlendshapeBar(name: String, value: Float) {
    val animatedValue by animateFloatAsState(
        targetValue = value.coerceIn(0f, 1f),
        animationSpec = tween(100),
        label = "blendshapeValue"
    )

    val displayName = getBlendshapeDisplayName(name)
    val barColor = when {
        animatedValue > 0.7f -> IOSColors.Green
        animatedValue > 0.4f -> IOSColors.Yellow
        else -> IOSColors.Blue.copy(alpha = 0.6f)
    }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = displayName,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp
            )
            Text(
                text = "%.2f".format(animatedValue),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp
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
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedValue)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(barColor)
            )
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
        "eyeBlinkLeft" -> "左眼眨眼"
        "eyeBlinkRight" -> "右眼眨眼"
        "jawOpen" -> "張嘴"
        "mouthSmileLeft" -> "左嘴角上揚"
        "mouthSmileRight" -> "右嘴角上揚"
        "cheekPuff" -> "鼓腮"
        "mouthPucker" -> "嘟嘴"
        "mouthLeft" -> "嘴巴往左"
        "mouthRight" -> "嘴巴往右"
        "browOuterUpLeft" -> "左眉上揚"
        "browOuterUpRight" -> "右眉上揚"
        "eyeWideLeft" -> "左眼睜大"
        "eyeWideRight" -> "右眼睜大"
        else -> name
    }
}
