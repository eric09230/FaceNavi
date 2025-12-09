package com.example.facenavi.ui.calibration

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.facenavi.domain.model.CalibrationMode
import com.example.facenavi.domain.model.CalibrationPoint
import com.example.facenavi.domain.model.CalibrationQuality
import androidx.compose.material3.MaterialTheme
import com.example.facenavi.ui.theme.IOSColors

@Composable
fun CalibrationScreen(
    onCalibrationComplete: () -> Unit,
    onSkip: () -> Unit,
    viewModel: CalibrationViewModel = hiltViewModel()
) {
    val calibrationState by viewModel.calibrationState.collectAsState()
    val currentHeadPose by viewModel.currentHeadPose.collectAsState()
    val isFaceDetected by viewModel.isFaceDetected.collectAsState()

    // Navigate when complete
    LaunchedEffect(calibrationState.isComplete) {
        if (calibrationState.isComplete) {
            onCalibrationComplete()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Show different content based on state
        when {
            calibrationState.showQualityResult && calibrationState.quality != null -> {
                // Show quality result screen
                QualityResultScreen(
                    quality = calibrationState.quality!!,
                    onAccept = { viewModel.acceptAutoCalibration() },
                    onRetry = { viewModel.retryAutoCalibration() },
                    onSkip = {
                        viewModel.skipCalibration()
                        onSkip()
                    }
                )
            }
            calibrationState.mode == CalibrationMode.AUTO -> {
                // Auto calibration mode
                AutoCalibrationContent(
                    isAutoCalibrating = calibrationState.isAutoCalibrating,
                    autoProgress = calibrationState.autoProgress,
                    isFaceDetected = isFaceDetected,
                    currentHeadPose = currentHeadPose,
                    onStartAutoCalibration = { viewModel.startAutoCalibration() },
                    onCancelAutoCalibration = { viewModel.cancelAutoCalibration() },
                    onSwitchToManual = { viewModel.setCalibrationMode(CalibrationMode.MANUAL) },
                    onSkip = {
                        viewModel.skipCalibration()
                        onSkip()
                    }
                )
            }
            else -> {
                // Manual calibration mode (existing UI)
                ManualCalibrationContent(
                    calibrationState = calibrationState,
                    currentHeadPose = currentHeadPose,
                    isFaceDetected = isFaceDetected,
                    onStartRecording = { viewModel.startRecording() },
                    onCancelRecording = { viewModel.cancelRecording() },
                    onNextPoint = { viewModel.nextPoint() },
                    onPreviousPoint = { viewModel.previousPoint() },
                    onSwitchToAuto = { viewModel.setCalibrationMode(CalibrationMode.AUTO) },
                    onSkip = {
                        viewModel.skipCalibration()
                        onSkip()
                    }
                )
            }
        }
    }
}

// ==================== Auto Calibration UI ====================

@Composable
private fun AutoCalibrationContent(
    isAutoCalibrating: Boolean,
    autoProgress: Float,
    isFaceDetected: Boolean,
    currentHeadPose: com.example.facenavi.domain.model.HeadPose?,
    onStartAutoCalibration: () -> Unit,
    onCancelAutoCalibration: () -> Unit,
    onSwitchToManual: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        // Header
        Text(
            text = "自動校準",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Mode tabs
        CalibrationModeTabs(
            selectedMode = CalibrationMode.AUTO,
            onModeSelected = { if (it == CalibrationMode.MANUAL) onSwitchToManual() },
            enabled = !isAutoCalibrating
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Face detection status
        FaceDetectionStatus(
            isDetected = isFaceDetected,
            headPose = currentHeadPose
        )

        Spacer(modifier = Modifier.weight(1f))

        // Auto calibration progress card
        AutoCalibrationCard(
            isCalibrating = isAutoCalibrating,
            progress = autoProgress
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Action buttons
        if (isAutoCalibrating) {
            Button(
                onClick = onCancelAutoCalibration,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IOSColors.Red
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("取消", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Button(
                onClick = onStartAutoCalibration,
                enabled = isFaceDetected,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IOSColors.Blue,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    "開始自動校準",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!isAutoCalibrating) {
            TextButton(onClick = onSkip) {
                Text("跳過校準", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun AutoCalibrationCard(
    isCalibrating: Boolean,
    progress: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isCalibrating) {
                // Circular progress indicator
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(120.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.size(120.dp),
                        color = IOSColors.Green,
                        trackColor = Color.Gray.copy(alpha = 0.3f),
                        strokeWidth = 8.dp
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        color = MaterialTheme.colorScheme.onSurface,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "自然地移動頭部",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium
                )

                Text(
                    text = "緩慢環顧螢幕",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "剩餘 ${((1 - progress) * 20).toInt()} 秒",
                    color = IOSColors.Blue,
                    fontSize = 14.sp
                )
            } else {
                // Instructions before starting
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = null,
                    tint = IOSColors.Blue,
                    modifier = Modifier.size(64.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "自動校準",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "自然地移動頭部 20 秒。\n系統將自動偵測您的移動範圍。",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }
        }
    }
}

// ==================== Quality Result Screen ====================

@Composable
private fun QualityResultScreen(
    quality: CalibrationQuality,
    onAccept: () -> Unit,
    onRetry: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(48.dp))

        Text(
            text = "校準完成",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold
        )

        Spacer(modifier = Modifier.weight(0.5f))

        // Quality score card
        QualityScoreCard(quality = quality)

        Spacer(modifier = Modifier.weight(1f))

        // Action buttons
        if (quality.isAcceptable) {
            Button(
                onClick = onAccept,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IOSColors.Green
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("接受並繼續", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (quality.isAcceptable) MaterialTheme.colorScheme.surface else IOSColors.Blue
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                "重試",
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (quality.isAcceptable) IOSColors.Blue else Color.White
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = onSkip) {
            Text("使用預設設定跳過", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
private fun QualityScoreCard(quality: CalibrationQuality) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Overall score with stars
            Text(
                text = "品質分數",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "${(quality.overallScore * 100).toInt()}%",
                color = when {
                    quality.overallScore >= 0.7f -> IOSColors.Green
                    quality.overallScore >= 0.5f -> IOSColors.Blue
                    else -> IOSColors.Red
                },
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )

            // Star rating
            Row {
                repeat(5) { index ->
                    Icon(
                        imageVector = Icons.Default.Star,
                        contentDescription = null,
                        tint = if (index < quality.getStarRating())
                            Color(0xFFFFD700) // Gold
                        else
                            Color.Gray.copy(alpha = 0.3f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Individual scores
            QualityScoreBar(
                label = "穩定性",
                score = quality.stabilityScore,
                color = IOSColors.Blue
            )

            Spacer(modifier = Modifier.height(12.dp))

            QualityScoreBar(
                label = "範圍",
                score = quality.rangeScore,
                color = IOSColors.Green
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Recommendation
            Text(
                text = quality.recommendation,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun QualityScoreBar(
    label: String,
    score: Float,
    color: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )
            Text(
                text = "${(score * 100).toInt()}%",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 14.sp
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        LinearProgressIndicator(
            progress = { score },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = color,
            trackColor = Color.Gray.copy(alpha = 0.3f),
        )
    }
}

// ==================== Mode Tabs ====================

@Composable
private fun CalibrationModeTabs(
    selectedMode: CalibrationMode,
    onModeSelected: (CalibrationMode) -> Unit,
    enabled: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        CalibrationMode.entries.forEach { mode ->
            val isSelected = mode == selectedMode

            TextButton(
                onClick = { if (enabled) onModeSelected(mode) },
                enabled = enabled,
                modifier = Modifier.padding(horizontal = 8.dp)
            ) {
                Text(
                    text = when (mode) {
                        CalibrationMode.AUTO -> "自動"
                        CalibrationMode.MANUAL -> "手動"
                    },
                    color = if (isSelected) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 16.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }

            if (mode != CalibrationMode.entries.last()) {
                Text(
                    text = "|",
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
    }
}

// ==================== Manual Calibration UI (existing) ====================

@Composable
private fun ManualCalibrationContent(
    calibrationState: com.example.facenavi.domain.model.CalibrationState,
    currentHeadPose: com.example.facenavi.domain.model.HeadPose?,
    isFaceDetected: Boolean,
    onStartRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onNextPoint: () -> Unit,
    onPreviousPoint: () -> Unit,
    onSwitchToAuto: () -> Unit,
    onSkip: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize()) {
        // Target indicator at the appropriate corner
        CalibrationTarget(
            point = calibrationState.currentPoint,
            progress = calibrationState.progress,
            isRecording = calibrationState.isRecording
        )

        // Main content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            // Header
            Text(
                text = "手動校準",
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Mode tabs
            CalibrationModeTabs(
                selectedMode = CalibrationMode.MANUAL,
                onModeSelected = { if (it == CalibrationMode.AUTO) onSwitchToAuto() },
                enabled = !calibrationState.isRecording
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Progress indicator
            CalibrationProgress(
                currentPoint = calibrationState.currentPoint,
                recordedPoints = calibrationState.recordedPoints.keys
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Face detection status
            FaceDetectionStatus(
                isDetected = isFaceDetected,
                headPose = currentHeadPose
            )

            Spacer(modifier = Modifier.weight(1f))

            // Instructions card
            InstructionCard(
                point = calibrationState.currentPoint,
                isRecording = calibrationState.isRecording,
                progress = calibrationState.progress
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Action buttons
            CalibrationActions(
                isRecording = calibrationState.isRecording,
                isFaceDetected = isFaceDetected,
                hasRecordedCurrentPoint = calibrationState.recordedPoints.containsKey(calibrationState.currentPoint),
                isFirstPoint = calibrationState.currentPoint == CalibrationPoint.CENTER,
                onStartRecording = onStartRecording,
                onCancelRecording = onCancelRecording,
                onNextPoint = onNextPoint,
                onPreviousPoint = onPreviousPoint,
                onSkip = onSkip
            )

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun CalibrationTarget(
    point: CalibrationPoint,
    progress: Float,
    isRecording: Boolean
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp
    val screenHeight = configuration.screenHeightDp.dp

    val density = LocalDensity.current

    // Calculate target position based on calibration point
    val (xFraction, yFraction) = when (point) {
        CalibrationPoint.CENTER -> 0.5f to 0.4f
        CalibrationPoint.TOP_LEFT -> 0.15f to 0.15f
        CalibrationPoint.TOP_RIGHT -> 0.85f to 0.15f
        CalibrationPoint.BOTTOM_LEFT -> 0.15f to 0.75f
        CalibrationPoint.BOTTOM_RIGHT -> 0.85f to 0.75f
    }

    // Pulsing animation
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )

    val targetColor = when {
        isRecording -> IOSColors.Green
        else -> IOSColors.Blue
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
        ) {
            val centerX = size.width * xFraction
            val centerY = size.height * yFraction
            val baseRadius = 30.dp.toPx()
            val radius = if (isRecording) baseRadius else baseRadius * pulseScale

            // Outer glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        targetColor.copy(alpha = 0.4f),
                        targetColor.copy(alpha = 0f)
                    ),
                    center = Offset(centerX, centerY),
                    radius = radius * 2
                ),
                radius = radius * 2,
                center = Offset(centerX, centerY)
            )

            // Progress arc (when recording)
            if (isRecording && progress > 0) {
                drawArc(
                    color = IOSColors.Green,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    topLeft = Offset(centerX - radius, centerY - radius),
                    size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Main circle
            drawCircle(
                color = targetColor,
                radius = radius * 0.6f,
                center = Offset(centerX, centerY)
            )

            // Inner dot
            drawCircle(
                color = Color.White,
                radius = radius * 0.2f,
                center = Offset(centerX, centerY)
            )
        }
    }
}

@Composable
private fun CalibrationProgress(
    currentPoint: CalibrationPoint,
    recordedPoints: Set<CalibrationPoint>
) {
    val points = CalibrationPoint.entries

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        points.forEachIndexed { index, point ->
            val isCompleted = recordedPoints.contains(point)
            val isCurrent = point == currentPoint

            // Dot
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isCompleted -> IOSColors.Green
                            isCurrent -> IOSColors.Blue
                            else -> Color.Gray.copy(alpha = 0.3f)
                        }
                    )
            )

            // Connector line (except for last)
            if (index < points.size - 1) {
                Box(
                    modifier = Modifier
                        .width(24.dp)
                        .height(2.dp)
                        .align(Alignment.CenterVertically)
                        .background(
                            if (isCompleted) IOSColors.Green.copy(alpha = 0.5f)
                            else Color.Gray.copy(alpha = 0.2f)
                        )
                )
            }
        }
    }
}

@Composable
private fun FaceDetectionStatus(
    isDetected: Boolean,
    headPose: com.example.facenavi.domain.model.HeadPose?
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Face icon with status
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDetected) IOSColors.Green.copy(alpha = 0.2f)
                        else IOSColors.Red.copy(alpha = 0.2f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = null,
                    tint = if (isDetected) IOSColors.Green else IOSColors.Red,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isDetected) "已偵測到臉部" else "未偵測到臉部",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )

                if (isDetected && headPose != null) {
                    Text(
                        text = "Yaw: %.2f  Pitch: %.2f".format(headPose.yaw, headPose.pitch),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                } else {
                    Text(
                        text = "請將臉部對準鏡頭",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                }
            }

            // Status indicator
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(
                        if (isDetected) IOSColors.Green else IOSColors.Red
                    )
            )
        }
    }
}

@Composable
private fun InstructionCard(
    point: CalibrationPoint,
    isRecording: Boolean,
    progress: Float
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "步驟 ${CalibrationPoint.entries.indexOf(point) + 1} / ${CalibrationPoint.entries.size}",
                color = IOSColors.Blue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = point.displayName,
                color = MaterialTheme.colorScheme.onSurface,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (isRecording) {
                    "請保持不動... ${(progress * 100).toInt()}%"
                } else {
                    point.instruction
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 16.sp,
                textAlign = TextAlign.Center
            )

            if (isRecording) {
                Spacer(modifier = Modifier.height(16.dp))

                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = IOSColors.Green,
                    trackColor = Color.Gray.copy(alpha = 0.3f),
                )
            }
        }
    }
}

@Composable
private fun CalibrationActions(
    isRecording: Boolean,
    isFaceDetected: Boolean,
    hasRecordedCurrentPoint: Boolean,
    isFirstPoint: Boolean,
    onStartRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onNextPoint: () -> Unit,
    onPreviousPoint: () -> Unit,
    onSkip: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isRecording) {
            // Cancel button during recording
            Button(
                onClick = onCancelRecording,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IOSColors.Red
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("取消", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }
        } else if (hasRecordedCurrentPoint) {
            // Next button after recording
            Button(
                onClick = onNextPoint,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IOSColors.Green
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("下一步", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Re-record button
            TextButton(onClick = onStartRecording) {
                Text(
                    "重新記錄此點",
                    color = IOSColors.Blue,
                    fontSize = 14.sp
                )
            }
        } else {
            // Record button
            Button(
                onClick = onStartRecording,
                enabled = isFaceDetected,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = IOSColors.Blue,
                    disabledContainerColor = Color.Gray.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text(
                    "記錄位置",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Bottom row: Back and Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (!isFirstPoint && !isRecording) {
                TextButton(onClick = onPreviousPoint) {
                    Text("返回", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                Spacer(modifier = Modifier.width(1.dp))
            }

            if (!isRecording) {
                TextButton(onClick = onSkip) {
                    Text("跳過校準", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
