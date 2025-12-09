package com.example.facenavi.ui.calibration

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.facenavi.domain.model.CalibrationItem
import com.example.facenavi.domain.model.GestureCategory
import com.example.facenavi.ui.components.GlassCard
import androidx.compose.material3.MaterialTheme
import com.example.facenavi.ui.theme.IOSColors

/**
 * 手動選擇校正項目畫面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalibrationItemSelectorScreen(
    onNavigateBack: () -> Unit,
    onStartCalibration: (List<CalibrationItem>, Boolean) -> Unit,
    viewModel: ExpressionCalibrationViewModel = hiltViewModel()
) {
    val existingProfile by viewModel.existingProfile.collectAsState()

    // 選中的項目
    val selectedItems = remember { mutableStateListOf<CalibrationItem>() }
    var includeBaseline by remember { mutableStateOf(true) }

    // 依分類分組
    val groupedItems = remember {
        CalibrationItem.getGestureItems().groupBy { item ->
            item.gesture.category
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "選擇校正項目",
                        color = MaterialTheme.colorScheme.onSurface
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = {
                            if (selectedItems.isNotEmpty() || includeBaseline) {
                                onStartCalibration(selectedItems.toList(), includeBaseline)
                            }
                        },
                        enabled = selectedItems.isNotEmpty() || includeBaseline,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IOSColors.Blue
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        Text("開始")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "點選需要重新校正的項目",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }

            // Baseline 選項（建議每次都勾選）
            item {
                GlassCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { includeBaseline = !includeBaseline }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = includeBaseline,
                            onCheckedChange = { includeBaseline = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = IOSColors.Blue,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "放鬆狀態（基準值）",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(IOSColors.Green.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "建議",
                                        fontSize = 10.sp,
                                        color = IOSColors.Green
                                    )
                                }
                            }
                            Text(
                                text = "重新採集放鬆狀態數值",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 按分類顯示項目
            groupedItems.forEach { (category, items) ->
                item {
                    Text(
                        text = getCategoryDisplayName(category),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }

                items(items) { item ->
                    val isSelected = selectedItems.contains(item)
                    val existingResult = existingProfile?.gestureCalibrations?.get(item.gesture)

                    GlassCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (isSelected) {
                                        selectedItems.remove(item)
                                    } else {
                                        selectedItems.add(item)
                                    }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = isSelected,
                                onCheckedChange = {
                                    if (it) {
                                        selectedItems.add(item)
                                    } else {
                                        selectedItems.remove(item)
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = IOSColors.Blue,
                                    uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.displayName,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (existingResult != null && !existingResult.isSkipped) {
                                    Text(
                                        text = "目前閾值: ${String.format("%.2f", existingResult.calculatedThreshold)}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (existingResult?.isSkipped == true) {
                                    Text(
                                        text = "已跳過",
                                        fontSize = 12.sp,
                                        color = IOSColors.Yellow
                                    )
                                }
                            }

                            if (existingResult != null && !existingResult.isSkipped) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "已校正",
                                    tint = IOSColors.Green,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 底部空間
            item {
                Spacer(modifier = Modifier.height(16.dp))

                // 已選擇數量
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "已選擇: ${selectedItems.size} 項" +
                                if (includeBaseline) " + 放鬆狀態" else "",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

private fun getCategoryDisplayName(category: GestureCategory): String {
    return when (category) {
        GestureCategory.EYE_BLINK -> "眼睛眨眼"
        GestureCategory.EYE_DOUBLE_BLINK -> "連續眨眼"
        GestureCategory.EYE_DIRECTION -> "眼睛方向"
        GestureCategory.MOUTH -> "嘴巴"
        GestureCategory.EYEBROW -> "眉毛"
        GestureCategory.OTHER -> "其他"
        GestureCategory.SPECIAL -> "特殊"
    }
}
