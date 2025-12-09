package com.example.facenavi.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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
import com.example.facenavi.domain.model.ActionCategory
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.theme.IOSColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GestureMappingScreen(
    onNavigateBack: () -> Unit,
    viewModel: GestureMappingViewModel = hiltViewModel()
) {
    val mappings by viewModel.mappings.collectAsState()
    val dialogState by viewModel.dialogState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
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
                    text = "手勢映射",
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 說明文字
            Text(
                text = "設定臉部表情與系統操作的對應關係",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 14.sp
            )

            Spacer(modifier = Modifier.height(24.dp))

            // 映射列表
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(mappings, key = { it.id }) { mapping ->
                    MappingItem(
                        mapping = mapping,
                        onToggle = { viewModel.toggleMapping(mapping.id) },
                        onEdit = { viewModel.showEditDialog(mapping) },
                        onDelete = { viewModel.deleteMapping(mapping.id) }
                    )
                }

                // 底部間距
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }

        // 新增按鈕
        FloatingActionButton(
            onClick = { viewModel.showAddDialog() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
                .navigationBarsPadding(),
            containerColor = IOSColors.Blue
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = "新增映射",
                tint = Color.White
            )
        }

        // 重置按鈕
        TextButton(
            onClick = { viewModel.resetToDefaults() },
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(24.dp)
                .navigationBarsPadding()
        ) {
            Text("重置為預設", color = IOSColors.Red)
        }
    }

    // 對話框
    when (val state = dialogState) {
        is GestureMappingViewModel.DialogState.Add -> {
            MappingDialog(
                title = "新增映射",
                initialGesture = FaceGesture.BLINK_BOTH,
                initialAction = SystemAction.CLICK,
                initialActionParameter = null,
                onDismiss = { viewModel.hideDialog() },
                onConfirm = { gesture, action, actionParameter ->
                    viewModel.addMapping(gesture, action, actionParameter)
                }
            )
        }
        is GestureMappingViewModel.DialogState.Edit -> {
            MappingDialog(
                title = "編輯映射",
                initialGesture = state.mapping.gesture,
                initialAction = state.mapping.action,
                initialActionParameter = state.mapping.actionParameter,
                onDismiss = { viewModel.hideDialog() },
                onConfirm = { gesture, action, actionParameter ->
                    viewModel.updateMapping(
                        id = state.mapping.id,
                        gesture = gesture,
                        action = action,
                        enabled = state.mapping.enabled,
                        actionParameter = actionParameter
                    )
                }
            )
        }
        GestureMappingViewModel.DialogState.Hidden -> { /* 不顯示對話框 */ }
    }
}

@Composable
private fun MappingItem(
    mapping: GestureMapping,
    onToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 手勢資訊
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = mapping.gesture.displayName,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 動作分類標籤
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(getCategoryColor(mapping.action.category).copy(alpha = 0.2f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = mapping.action.category.displayName,
                            color = getCategoryColor(mapping.action.category),
                            fontSize = 10.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = mapping.action.displayName,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 14.sp
                    )
                }
            }

            // 刪除按鈕
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "刪除",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 啟用開關
            Switch(
                checked = mapping.enabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = IOSColors.Green,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color.Gray
                )
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MappingDialog(
    title: String,
    initialGesture: FaceGesture,
    initialAction: SystemAction,
    initialActionParameter: String?,
    onDismiss: () -> Unit,
    onConfirm: (FaceGesture, SystemAction, String?) -> Unit
) {
    var selectedGesture by remember { mutableStateOf(initialGesture) }
    var selectedAction by remember { mutableStateOf(initialAction) }
    var selectedActionParameter by remember { mutableStateOf(initialActionParameter) }
    var gestureExpanded by remember { mutableStateOf(false) }
    var actionExpanded by remember { mutableStateOf(false) }
    var showAppSelector by remember { mutableStateOf(false) }

    // 顯示 App 選擇器
    if (showAppSelector) {
        com.example.facenavi.ui.components.AppSelectorSheet(
            onSelect = { app ->
                selectedAction = SystemAction.LAUNCH_APP
                selectedActionParameter = app.packageName
                showAppSelector = false
            },
            onDismiss = { showAppSelector = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 手勢選擇
                Column {
                    Text(
                        text = "手勢",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    ExposedDropdownMenuBox(
                        expanded = gestureExpanded,
                        onExpandedChange = { gestureExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = selectedGesture.displayName,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = gestureExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = IOSColors.Blue,
                                unfocusedBorderColor = Color.Gray
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = gestureExpanded,
                            onDismissRequest = { gestureExpanded = false }
                        ) {
                            FaceGesture.entries
                                .filter { it != FaceGesture.NONE && it != FaceGesture.DWELL }
                                .forEach { gesture ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(gesture.displayName)
                                                Text(
                                                    text = gesture.description,
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedGesture = gesture
                                            gestureExpanded = false
                                        }
                                    )
                                }
                        }
                    }
                }

                // 動作選擇
                Column {
                    Text(
                        text = "動作",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    // 顯示當前選擇的動作
                    val actionDisplayText = if (selectedAction == SystemAction.LAUNCH_APP && selectedActionParameter != null) {
                        "啟動 App: ${selectedActionParameter?.substringAfterLast('.') ?: ""}"
                    } else {
                        selectedAction.displayName
                    }

                    ExposedDropdownMenuBox(
                        expanded = actionExpanded,
                        onExpandedChange = { actionExpanded = it }
                    ) {
                        OutlinedTextField(
                            value = actionDisplayText,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = actionExpanded) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
                                focusedBorderColor = IOSColors.Blue,
                                unfocusedBorderColor = Color.Gray
                            )
                        )
                        ExposedDropdownMenu(
                            expanded = actionExpanded,
                            onDismissRequest = { actionExpanded = false }
                        ) {
                            // 按分類顯示
                            ActionCategory.entries
                                .filter { it != ActionCategory.NONE }
                                .forEach { category ->
                                    val actionsInCategory = SystemAction.entries
                                        .filter { it.category == category }

                                    if (actionsInCategory.isNotEmpty()) {
                                        // 分類標題
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = category.displayName,
                                                    fontWeight = FontWeight.Bold,
                                                    color = getCategoryColor(category)
                                                )
                                            },
                                            onClick = {},
                                            enabled = false
                                        )

                                        // 分類中的動作
                                        actionsInCategory.forEach { action ->
                                            DropdownMenuItem(
                                                text = {
                                                    Column(modifier = Modifier.padding(start = 16.dp)) {
                                                        Text(action.displayName)
                                                        Text(
                                                            text = action.description,
                                                            fontSize = 12.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                },
                                                onClick = {
                                                    if (action == SystemAction.LAUNCH_APP) {
                                                        // 顯示 App 選擇器
                                                        actionExpanded = false
                                                        showAppSelector = true
                                                    } else {
                                                        selectedAction = action
                                                        selectedActionParameter = null
                                                        actionExpanded = false
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                        }
                    }
                }

                // 顯示已選擇的 App 資訊
                if (selectedAction == SystemAction.LAUNCH_APP && selectedActionParameter != null) {
                    Surface(
                        color = IOSColors.Blue.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "已選擇的 App",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )
                                Text(
                                    text = selectedActionParameter ?: "",
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 14.sp
                                )
                            }
                            TextButton(onClick = { showAppSelector = true }) {
                                Text("更換", color = IOSColors.Blue)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(selectedGesture, selectedAction, selectedActionParameter) },
                enabled = selectedAction != SystemAction.LAUNCH_APP || selectedActionParameter != null
            ) {
                Text("確認", color = IOSColors.Blue)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        containerColor = MaterialTheme.colorScheme.surface
    )
}

@Composable
private fun getCategoryColor(category: ActionCategory): Color {
    return when (category) {
        ActionCategory.BASIC -> IOSColors.Blue
        ActionCategory.SCROLL -> IOSColors.Green
        ActionCategory.NAVIGATION -> IOSColors.Yellow
        ActionCategory.MEDIA -> Color(0xFFE91E63)
        ActionCategory.SYSTEM -> Color(0xFFFF9800) // Orange
        ActionCategory.CURSOR -> IOSColors.Cyan
        ActionCategory.MODE -> Color(0xFF9C27B0) // Purple
        ActionCategory.APP -> Color(0xFF00BCD4) // Cyan
        ActionCategory.NONE -> MaterialTheme.colorScheme.onSurfaceVariant
    }
}
