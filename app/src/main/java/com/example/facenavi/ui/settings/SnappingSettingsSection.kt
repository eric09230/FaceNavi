package com.example.facenavi.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.domain.model.SnappingMode
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.components.SectionTitle
import com.example.facenavi.ui.components.SettingSliderItem
import com.example.facenavi.ui.theme.TechTheme

/**
 * 目標吸附設定區塊
 *
 * 提供以下設定選項：
 * 1. 啟用/停用吸附功能
 * 2. 吸附模式選擇（硬吸附/磁鐵模式）
 * 3. 吸附半徑調整
 * 4. 吸附黏性（脫離倍數）
 * 5. 磁鐵模式強度
 * 6. 吸附時是否隱藏游標
 */
@Composable
fun SnappingSettingsSection(
    viewModel: SettingsViewModel
) {
    val snappingConfig by viewModel.snappingConfig.collectAsState()

    SectionTitle("目標吸附")

    GlassCard {
        Column(modifier = Modifier.padding(16.dp)) {
            // 吸附功能開關
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "啟用目標吸附",
                        color = TechTheme.TextPrimary,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "游標自動吸附到可點擊元素",
                        color = TechTheme.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                Switch(
                    checked = snappingConfig.enabled,
                    onCheckedChange = { viewModel.toggleSnapping(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TechTheme.AccentGreen,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = Color.Gray
                    )
                )
            }

            if (snappingConfig.enabled) {
                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                Spacer(modifier = Modifier.height(12.dp))

                // 吸附模式選擇
                Text(
                    text = "吸附模式",
                    color = TechTheme.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SnappingModeButton(
                        mode = SnappingMode.HARD,
                        isSelected = snappingConfig.mode == SnappingMode.HARD,
                        onClick = { viewModel.updateSnappingMode(SnappingMode.HARD) },
                        modifier = Modifier.weight(1f)
                    )
                    SnappingModeButton(
                        mode = SnappingMode.MAGNET,
                        isSelected = snappingConfig.mode == SnappingMode.MAGNET,
                        onClick = { viewModel.updateSnappingMode(SnappingMode.MAGNET) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 吸附半徑滑桿
                SettingSliderItem(
                    label = "吸附半徑",
                    value = (snappingConfig.snapRadiusDp - 40f) / 120f, // 40-160dp -> 0-1
                    onValueChange = {
                        viewModel.updateSnappingRadius(it * 120f + 40f)
                    },
                    valueFormatter = { "${snappingConfig.snapRadiusDp.toInt()}dp" }
                )

                Text(
                    text = "半徑越大，吸附範圍越廣",
                    color = TechTheme.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 吸附黏性（脫離倍數）
                SettingSliderItem(
                    label = "吸附黏性",
                    value = (snappingConfig.exitRadiusMultiplier - 1.0f) / 2.0f, // 1.0-3.0 -> 0-1
                    onValueChange = {
                        viewModel.updateSnappingExitMultiplier(it * 2.0f + 1.0f)
                    },
                    valueFormatter = { "%.1fx".format(snappingConfig.exitRadiusMultiplier) }
                )

                Text(
                    text = "數值越高，吸附後越不容易脫離",
                    color = TechTheme.TextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )

                // 磁鐵模式特有設定
                if (snappingConfig.mode == SnappingMode.MAGNET) {
                    Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                    SettingSliderItem(
                        label = "磁鐵強度",
                        value = snappingConfig.magnetStrength / 1.0f, // 0-1.0 -> 0-1
                        onValueChange = {
                            viewModel.updateSnappingMagnetStrength(it)
                        },
                        valueFormatter = { "${(snappingConfig.magnetStrength * 100).toInt()}%" }
                    )

                    Text(
                        text = "吸引力強度，越高越快被吸到中心",
                        color = TechTheme.TextSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                    )
                }

                Divider(color = Color.Black.copy(alpha = 0.2f), thickness = 0.5.dp)

                // 吸附時隱藏游標開關
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "吸附時隱藏游標",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "避免游標圓點遮擋按鈕內容",
                            color = TechTheme.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                    Switch(
                        checked = snappingConfig.hideCursorWhenSnapped,
                        onCheckedChange = { viewModel.updateSnappingHideCursor(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = TechTheme.AccentBlue,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.Gray
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun SnappingModeButton(
    mode: SnappingMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(72.dp),
        enabled = enabled,
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) TechTheme.AccentBlue.copy(alpha = 0.2f) else Color.Transparent,
            contentColor = if (isSelected) TechTheme.AccentBlue else TechTheme.TextSecondary,
            disabledContainerColor = Color.Transparent,
            disabledContentColor = TechTheme.TextSecondary.copy(alpha = 0.4f)
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled = enabled).copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                when {
                    !enabled -> Color.Gray.copy(alpha = 0.2f)
                    isSelected -> TechTheme.AccentBlue
                    else -> Color.Gray.copy(alpha = 0.3f)
                }
            )
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = mode.displayName,
                fontSize = 14.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = mode.description,
                fontSize = 10.sp,
                color = when {
                    !enabled -> TechTheme.TextSecondary.copy(alpha = 0.4f)
                    isSelected -> TechTheme.AccentBlue.copy(alpha = 0.8f)
                    else -> TechTheme.TextSecondary.copy(alpha = 0.6f)
                }
            )
        }
    }
}
