package com.example.facenavi.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.facenavi.ui.components.ActionButton
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.components.SectionTitle
import com.example.facenavi.ui.components.SettingSliderItem
import com.example.facenavi.ui.components.StatusIndicator
import com.example.facenavi.ui.theme.TechTheme
import kotlinx.coroutines.delay

@Composable
fun DashboardScreen(
    onNavigateToSettings: () -> Unit,
    onNavigateToCalibration: () -> Unit,
    onStartService: () -> Unit,
    onStopService: () -> Unit,
    isServiceRunning: Boolean,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val calibration by viewModel.calibration.collectAsState()
    val hasCustomProfile by viewModel.hasCustomProfile.collectAsState()
    val toastMessage by viewModel.toastMessage.collectAsState()

    // 顯示 Toast 訊息
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2000)
            viewModel.clearToastMessage()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // Header
        Spacer(modifier = Modifier.height(24.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "FaceNavi",
                    color = TechTheme.TextPrimary,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "非接觸式操作控制",
                    color = TechTheme.TextSecondary,
                    fontSize = 17.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            IconButton(onClick = onNavigateToSettings) {
                Icon(
                    imageVector = Icons.Default.Settings,
                    contentDescription = "設定",
                    tint = TechTheme.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // Cursor Active Card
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
                        text = "游標狀態",
                        color = TechTheme.TextPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StatusIndicator(isActive = isServiceRunning)
                }

                Switch(
                    checked = isServiceRunning,
                    onCheckedChange = {
                        android.util.Log.d("FaceNavi", "Dashboard Switch clicked: $it")
                        if (it) {
                            android.util.Log.d("FaceNavi", "Calling onStartService")
                            onStartService()
                        } else {
                            android.util.Log.d("FaceNavi", "Calling onStopService")
                            onStopService()
                        }
                    },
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

        // Sensitivity Section - 開關式
        SectionTitle("靈敏度")

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                // 開關列
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "自訂靈敏度",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (settings.customSensitivityEnabled) "已啟用自訂設定" else "使用預設值",
                            color = TechTheme.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = settings.customSensitivityEnabled,
                        onCheckedChange = { viewModel.updateCustomSensitivityEnabled(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TechTheme.AccentGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.Gray
                        )
                    )
                }

                // 只有開啟時才顯示滑桿
                AnimatedVisibility(
                    visible = settings.customSensitivityEnabled,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)
                        SettingSliderItem(
                            label = "速度 (X 軸)",
                            value = (settings.sensitivityX - 50f) / 450f, // 50-500 -> 0-1
                            onValueChange = { viewModel.updateSensitivityX(50f + it * 450f) }
                        )
                        Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)
                        SettingSliderItem(
                            label = "速度 (Y 軸)",
                            value = (settings.sensitivityY - 50f) / 450f, // 50-500 -> 0-1
                            onValueChange = { viewModel.updateSensitivityY(50f + it * 450f) }
                        )
                        Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)
                        SettingSliderItem(
                            label = "平滑度 (穩定器)",
                            value = settings.smoothingFactor,
                            onValueChange = { viewModel.updateSmoothing(it) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Calibration Section
        SectionTitle("校準")

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (calibration.isCalibrated) "已校準" else "未校準",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (calibration.isCalibrated)
                                "Yaw: %.2f 至 %.2f".format(calibration.yawMin, calibration.yawMax)
                            else
                                "執行校準以提高準確度",
                            color = TechTheme.TextSecondary,
                            fontSize = 12.sp
                        )
                    }

                    TextButton(onClick = onNavigateToCalibration) {
                        Text(
                            text = if (calibration.isCalibrated) "重新校準" else "校準",
                            color = TechTheme.AccentBlue
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Quick Actions - 重新定位
        ActionButton(
            text = "重新定位",
            modifier = Modifier.fillMaxWidth(),
            isPrimary = true,
            onClick = {
                android.util.Log.d("FaceNavi", "Recenter button clicked")
                viewModel.recenterCursor()
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 設定檔區塊
        SectionTitle("設定檔")

        GlassCard {
            Column(modifier = Modifier.padding(16.dp)) {
                // 儲存設定
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "儲存為我的設定",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "將當前設定儲存為自訂設定檔",
                            color = TechTheme.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    TextButton(onClick = { viewModel.saveAsCustomProfile() }) {
                        Text("儲存", color = TechTheme.AccentBlue)
                    }
                }

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 載入設定
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "載入我的設定",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (hasCustomProfile) "已有儲存的設定檔" else "尚未儲存設定檔",
                            color = if (hasCustomProfile) TechTheme.AccentGreen else TechTheme.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    TextButton(
                        onClick = { viewModel.loadCustomProfile() },
                        enabled = hasCustomProfile
                    ) {
                        Text(
                            "載入",
                            color = if (hasCustomProfile) TechTheme.AccentBlue else TechTheme.TextSecondary
                        )
                    }
                }

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 重置為預設
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "重置為預設值",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "恢復所有設定為系統預設",
                            color = TechTheme.TextSecondary,
                            fontSize = 12.sp
                        )
                    }
                    TextButton(onClick = { viewModel.resetToDefaults() }) {
                        Text("重置", color = TechTheme.AccentRed)
                    }
                }
            }
        }

        // Toast 訊息顯示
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
                        containerColor = TechTheme.AccentGreen.copy(alpha = 0.2f)
                    )
                ) {
                    Text(
                        text = message,
                        modifier = Modifier.padding(16.dp),
                        color = TechTheme.AccentGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        // Bottom spacing for navigation bar
        Spacer(modifier = Modifier.height(16.dp))
    }
}
