package com.example.facenavi.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme
import kotlinx.coroutines.delay

/**
 * Simplified Home Screen - iOS style
 * Contains only:
 * 1. Cursor on/off toggle (main card)
 * 2. Calibration section (recenter, head calibration, expression calibration)
 */
@Composable
fun HomeScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToCalibration: () -> Unit,
    onNavigateToExpressionCalibration: () -> Unit,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    isServiceRunning: Boolean,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val calibration by viewModel.calibration.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()
    val isCursorEnabled by viewModel.isCursorEnabled.collectAsState()
    val diagnosticMode by viewModel.diagnosticMode.collectAsState()

    // Auto-dismiss toast
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2000)
            viewModel.clearToastMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp)
    ) {
        // =============================================
        // 1. Header (Title + Settings Icon)
        // =============================================
        Spacer(modifier = Modifier.height(40.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "FaceNavi",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            )
            IconButton(
                onClick = onNavigateToSettings,
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "Settings",
                    tint = IOSColors.Blue
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // =============================================
        // 2. Control Cards (Service + Cursor)
        // =============================================
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                // Service Toggle (Gesture Control)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Face,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = if (isServiceRunning) IOSColors.Green else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = "臉部追蹤",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isServiceRunning) "手勢偵測運作中" else "已停止",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isServiceRunning,
                        onCheckedChange = { enabled ->
                            if (enabled) onStartService() else onStopService()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = IOSColors.Green,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.LightGray
                        )
                    )
                }

                HorizontalDivider(
                    color = FaceNaviTheme.extendedColors.divider,
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(start = 64.dp)
                )

                // Cursor Toggle (only visible when service is running)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(32.dp),
                            tint = if (isServiceRunning && isCursorEnabled) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Column {
                            Text(
                                text = "游標顯示",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (!isServiceRunning) "需先開啟臉部追蹤"
                                       else if (isCursorEnabled) "游標可見"
                                       else "僅手勢模式",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = isCursorEnabled,
                        onCheckedChange = { enabled ->
                            viewModel.toggleCursor(enabled)
                        },
                        enabled = isServiceRunning,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = IOSColors.Blue,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.LightGray,
                            disabledCheckedThumbColor = Color.White.copy(alpha = 0.5f),
                            disabledCheckedTrackColor = IOSColors.Blue.copy(alpha = 0.3f),
                            disabledUncheckedThumbColor = Color.White.copy(alpha = 0.5f),
                            disabledUncheckedTrackColor = Color.LightGray.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // =============================================
        // 3. Calibration Section
        // =============================================
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                // Recenter Button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "重設中心點",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "將目前頭部位置設為中心",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = { viewModel.recenterCursor() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IOSColors.Blue
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("重設")
                    }
                }

                HorizontalDivider(
                    color = FaceNaviTheme.extendedColors.divider,
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(start = 16.dp)
                )

                // Head Calibration
                CalibrationRow(
                    title = "頭部校準",
                    subtitle = if (calibration.isCalibrated) "已校準" else "未校準 - 建議執行",
                    isCalibrated = calibration.isCalibrated,
                    onClick = onNavigateToCalibration
                )

                HorizontalDivider(
                    color = FaceNaviTheme.extendedColors.divider,
                    thickness = 0.5.dp,
                    modifier = Modifier.padding(start = 16.dp)
                )

                // Expression Calibration
                CalibrationRow(
                    title = "表情校正",
                    subtitle = "個人化表情偵測閾值",
                    isCalibrated = true, // Always show as info
                    onClick = onNavigateToExpressionCalibration,
                    showDivider = false
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Hint text
        Text(
            text = "請保持頭部姿勢自然，點擊「重設」按鈕重設游標中心。",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 14.sp,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // =============================================
        // 4. Developer Tools (Diagnostic Mode)
        // =============================================
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = if (diagnosticMode) IOSColors.Orange else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        Text(
                            text = "診斷模式",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (diagnosticMode) "輸出詳細日誌中..." else "排查游標問題",
                            fontSize = 13.sp,
                            color = if (diagnosticMode) IOSColors.Orange else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = diagnosticMode,
                    onCheckedChange = { viewModel.toggleDiagnosticMode() },
                    enabled = isServiceRunning,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = IOSColors.Orange,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.LightGray,
                        disabledCheckedThumbColor = Color.White.copy(alpha = 0.5f),
                        disabledCheckedTrackColor = IOSColors.Orange.copy(alpha = 0.3f),
                        disabledUncheckedThumbColor = Color.White.copy(alpha = 0.5f),
                        disabledUncheckedTrackColor = Color.LightGray.copy(alpha = 0.3f)
                    )
                )
            }
        }

        // Toast Message
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = expandVertically(),
            exit = shrinkVertically()
        ) {
            toastMessage?.let { message ->
                Spacer(modifier = Modifier.height(16.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = IOSColors.Green.copy(alpha = 0.15f)
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(16.dp),
                        color = IOSColors.Green,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun CalibrationRow(
    title: String,
    subtitle: String,
    isCalibrated: Boolean,
    onClick: () -> Unit,
    showDivider: Boolean = true
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isCalibrated) {
                    Text(
                        text = "●",
                        fontSize = 10.sp,
                        color = IOSColors.Orange
                    )
                }
                Text(
                    text = subtitle,
                    fontSize = 13.sp,
                    color = if (isCalibrated)
                        MaterialTheme.colorScheme.onSurfaceVariant
                    else
                        IOSColors.Orange
                )
            }
        }
        IconButton(onClick = onClick) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Navigate",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
