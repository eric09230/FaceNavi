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
import com.example.facenavi.core.cursor.DiscreteNavigationMode
import com.example.facenavi.ui.components.ios.SettingsSliderRow
import com.example.facenavi.ui.theme.IOSColors
import com.example.facenavi.ui.theme.FaceNaviTheme

/**
 * 離散導航設定區塊
 *
 * 當吸附到元素後，使用方向手勢（轉頭→回正）在相鄰元素間導航。
 * 解決密集區域難以精準選擇的問題。
 */
@Composable
fun DiscreteNavigationSection(
    viewModel: SettingsViewModel
) {
    val snappingConfig by viewModel.snappingConfig.collectAsState()

    // 只在吸附啟用時顯示此區塊
    if (!snappingConfig.enabled) return

    Column(modifier = Modifier.padding(16.dp)) {
        // 說明文字
        Text(
            text = "離散導航",
            color = MaterialTheme.colorScheme.onSurface,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "吸附後使用「轉頭→回正」手勢切換元素",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 12.dp)
        )

        // 模式選擇按鈕
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiscreteNavigationMode.entries.forEach { mode ->
                DiscreteModeButton(
                    mode = mode,
                    isSelected = snappingConfig.discreteNavigationMode == mode,
                    onClick = { viewModel.updateDiscreteNavigationMode(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 當模式不是 OFF 時，顯示詳細設定
        if (snappingConfig.discreteNavigationMode != DiscreteNavigationMode.OFF) {
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)

            // 自動模式設定
            if (snappingConfig.discreteNavigationMode == DiscreteNavigationMode.AUTO) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "自動模式設定",
                    color = IOSColors.Blue,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))

                // 密集區域判定半徑
                SettingsSliderRow(
                    title = "密集判定半徑",
                    value = (snappingConfig.densityRadiusDp - 40f) / 120f,
                    onValueChange = {
                        viewModel.updateDiscreteDensityRadius(it * 120f + 40f)
                    },
                    valueFormatter = { "${snappingConfig.densityRadiusDp.toInt()}dp" },
                    showDivider = false
                )

                Text(
                    text = "此範圍內有足夠鄰居時進入離散模式",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )

                // 密集區域閾值
                SettingsSliderRow(
                    title = "鄰居數量閾值",
                    value = (snappingConfig.densityThreshold - 1f) / 4f,
                    onValueChange = {
                        viewModel.updateDiscreteDensityThreshold((it * 4f + 1f).toInt())
                    },
                    valueFormatter = { "${snappingConfig.densityThreshold} 個" },
                    showDivider = false
                )

                Text(
                    text = "周圍鄰居數量 >= 此值時視為密集區域",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
                )

                HorizontalDivider(color = FaceNaviTheme.extendedColors.divider, thickness = 0.5.dp)
            }

            // 方向手勢設定
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "方向手勢設定",
                color = IOSColors.Blue,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(8.dp))

            // 轉頭觸發角度
            SettingsSliderRow(
                title = "轉頭觸發角度",
                value = (snappingConfig.directionTurnThreshold - 5f) / 15f,
                onValueChange = {
                    viewModel.updateDirectionTurnThreshold(it * 15f + 5f)
                },
                valueFormatter = { "${snappingConfig.directionTurnThreshold.toInt()}°" },
                showDivider = false
            )

            Text(
                text = "頭部需要轉動超過此角度才開始追蹤",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )

            // 回正判定角度
            SettingsSliderRow(
                title = "回正判定角度",
                value = (snappingConfig.directionReturnThreshold - 2f) / 8f,
                onValueChange = {
                    viewModel.updateDirectionReturnThreshold(it * 8f + 2f)
                },
                valueFormatter = { "${snappingConfig.directionReturnThreshold.toInt()}°" },
                showDivider = false
            )

            Text(
                text = "頭部回到此範圍內視為回正，觸發切換",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp, bottom = 8.dp)
            )

            // 冷卻時間
            SettingsSliderRow(
                title = "切換冷卻時間",
                value = (snappingConfig.directionCooldownMs - 100f) / 900f,
                onValueChange = {
                    viewModel.updateDirectionCooldownMs((it * 900f + 100f).toLong())
                },
                valueFormatter = { "${snappingConfig.directionCooldownMs}ms" },
                showDivider = false
            )

            Text(
                text = "切換後需等待此時間才能再次切換",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun DiscreteModeButton(
    mode: DiscreteNavigationMode,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (isSelected) IOSColors.Blue.copy(alpha = 0.15f) else Color.Transparent,
            contentColor = if (isSelected) IOSColors.Blue else MaterialTheme.colorScheme.onSurfaceVariant
        ),
        border = ButtonDefaults.outlinedButtonBorder(enabled = true).copy(
            brush = androidx.compose.ui.graphics.SolidColor(
                if (isSelected) IOSColors.Blue else Color.Gray.copy(alpha = 0.3f)
            )
        )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = mode.displayName,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
            Text(
                text = when (mode) {
                    DiscreteNavigationMode.OFF -> "連續吸附"
                    DiscreteNavigationMode.AUTO -> "自動切換"
                    DiscreteNavigationMode.ALWAYS -> "方向導航"
                },
                fontSize = 10.sp,
                color = if (isSelected) IOSColors.Blue.copy(alpha = 0.8f)
                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
            )
        }
    }
}
