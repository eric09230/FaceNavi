package com.example.facenavi.ui.combo

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.domain.model.ActionCategory
import com.example.facenavi.domain.model.ComboStep
import com.example.facenavi.domain.model.ComboStepType
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureCategory
import com.example.facenavi.domain.model.SystemAction
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.theme.TechTheme

/**
 * 組合動作編輯器畫面
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComboActionEditorScreen(
    editing: EditingComboAction,
    onNameChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onGestureChange: (FaceGesture) -> Unit,
    onAddStep: (ComboStep) -> Unit,
    onUpdateStep: (Int, ComboStep) -> Unit,
    onRemoveStep: (Int) -> Unit,
    onMoveStep: (Int, Int) -> Unit,
    onUpdateStepDelay: (Int, Long) -> Unit,
    onOpenPositionPicker: () -> Unit,
    onOpenPositionPickerForStep: (Int) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    canSave: Boolean
) {
    var showGestureSelector by remember { mutableStateOf(false) }
    var showAddStepSheet by remember { mutableStateOf(false) }
    var editingStepIndex by remember { mutableStateOf<Int?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(TechTheme.Background)
    ) {
        // 頂部欄
        EditorTopBar(
            title = if (editing.isNew) "新增組合動作" else "編輯組合動作",
            onBack = onCancel,
            onSave = onSave,
            canSave = canSave
        )

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            // 基本資訊
            item {
                GlassCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "基本資訊",
                            color = TechTheme.TextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        // 名稱
                        OutlinedTextField(
                            value = editing.name,
                            onValueChange = onNameChange,
                            label = { Text("名稱") },
                            placeholder = { Text("例如：開啟 YouTube 播放") },
                            singleLine = true,
                            colors = textFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // 描述
                        OutlinedTextField(
                            value = editing.description,
                            onValueChange = onDescriptionChange,
                            label = { Text("描述（選填）") },
                            placeholder = { Text("簡短說明這個組合動作的用途") },
                            singleLine = true,
                            colors = textFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 觸發手勢
            item {
                GlassCard(
                    modifier = Modifier.clickable { showGestureSelector = true }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(TechTheme.AccentBlue.copy(alpha = 0.2f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = TechTheme.AccentBlue
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "觸發手勢",
                                color = TechTheme.TextSecondary,
                                fontSize = 12.sp
                            )
                            Text(
                                text = editing.gesture.displayName,
                                color = TechTheme.TextPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "選擇",
                            tint = TechTheme.TextSecondary
                        )
                    }
                }
            }

            // 動作序列標題
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "動作序列",
                        color = TechTheme.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = "${editing.steps.size} 個步驟",
                        color = TechTheme.TextSecondary,
                        fontSize = 14.sp
                    )
                }
            }

            // 步驟列表
            itemsIndexed(editing.steps) { index, step ->
                StepCard(
                    step = step,
                    index = index,
                    totalSteps = editing.steps.size,
                    onEdit = { editingStepIndex = index },
                    onDelete = { onRemoveStep(index) },
                    onMoveUp = { if (index > 0) onMoveStep(index, index - 1) },
                    onMoveDown = { if (index < editing.steps.size - 1) onMoveStep(index, index + 1) },
                    onEditPosition = { onOpenPositionPickerForStep(index) },
                    onDelayChange = { delay -> onUpdateStepDelay(index, delay) }
                )
            }

            // 新增步驟按鈕
            item {
                Button(
                    onClick = { showAddStepSheet = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TechTheme.AccentBlue.copy(alpha = 0.2f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = TechTheme.AccentBlue
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "新增步驟",
                        color = TechTheme.AccentBlue
                    )
                }
            }

            // 底部間距
            item {
                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }

    // 手勢選擇器
    if (showGestureSelector) {
        GestureSelectorSheet(
            selectedGesture = editing.gesture,
            onSelect = {
                onGestureChange(it)
                showGestureSelector = false
            },
            onDismiss = { showGestureSelector = false }
        )
    }

    // 新增步驟選擇器
    if (showAddStepSheet) {
        AddStepSheet(
            onAddMoveToPosition = {
                showAddStepSheet = false
                onOpenPositionPicker()
            },
            onAddSystemAction = { action, parameter ->
                onAddStep(
                    ComboStep(
                        type = ComboStepType.SYSTEM_ACTION,
                        systemAction = action,
                        parameter = parameter,
                        delayAfterMs = 100
                    )
                )
                showAddStepSheet = false
            },
            onAddWait = { duration ->
                onAddStep(ComboStep.wait(duration))
                showAddStepSheet = false
            },
            onDismiss = { showAddStepSheet = false }
        )
    }
}

@Composable
private fun EditorTopBar(
    title: String,
    onBack: () -> Unit,
    onSave: () -> Unit,
    canSave: Boolean
) {
    Surface(
        color = TechTheme.SurfaceCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = TechTheme.TextPrimary
                )
            }
            Text(
                text = title,
                color = TechTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onSave,
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(
                    containerColor = TechTheme.AccentGreen,
                    disabledContainerColor = TechTheme.TextSecondary.copy(alpha = 0.3f)
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("儲存", color = Color.White)
            }
        }
    }
}

@Composable
private fun StepCard(
    step: ComboStep,
    index: Int,
    totalSteps: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onEditPosition: () -> Unit,
    onDelayChange: (Long) -> Unit
) {
    var showDelaySlider by remember { mutableStateOf(false) }

    GlassCard {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 步驟編號
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(TechTheme.AccentBlue)
                ) {
                    Text(
                        text = "${index + 1}",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // 步驟資訊
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = step.type.displayName,
                        color = TechTheme.TextSecondary,
                        fontSize = 12.sp
                    )
                    Text(
                        text = step.getDescription(),
                        color = TechTheme.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 操作按鈕
                Row {
                    if (index > 0) {
                        IconButton(
                            onClick = onMoveUp,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = "上移",
                                tint = TechTheme.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (index < totalSteps - 1) {
                        IconButton(
                            onClick = onMoveDown,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "下移",
                                tint = TechTheme.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    if (step.type == ComboStepType.MOVE_TO_POSITION) {
                        IconButton(
                            onClick = onEditPosition,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = "編輯位置",
                                tint = TechTheme.AccentCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "刪除",
                            tint = TechTheme.AccentRed,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // 延遲設定
            if (step.type != ComboStepType.WAIT) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDelaySlider = !showDelaySlider }
                        .padding(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = TechTheme.TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "延遲: ${step.delayAfterMs}ms",
                        color = TechTheme.TextSecondary,
                        fontSize = 12.sp
                    )
                }

                if (showDelaySlider) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Slider(
                        value = step.delayAfterMs.toFloat(),
                        onValueChange = { onDelayChange(it.toLong()) },
                        valueRange = 0f..2000f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = TechTheme.AccentBlue,
                            activeTrackColor = TechTheme.AccentBlue
                        )
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GestureSelectorSheet(
    selectedGesture: FaceGesture,
    onSelect: (FaceGesture) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    val gestures = FaceGesture.getMappableGestures()
        .filter { it != FaceGesture.DWELL }
        .groupBy { it.category }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TechTheme.SurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "選擇觸發手勢",
                color = TechTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(16.dp))

            gestures.forEach { (category, gestureList) ->
                Text(
                    text = category.displayName,
                    color = TechTheme.TextSecondary,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                gestureList.forEach { gesture ->
                    Surface(
                        color = if (gesture == selectedGesture)
                            TechTheme.AccentBlue.copy(alpha = 0.2f)
                        else
                            Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(gesture) }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(
                                text = gesture.displayName,
                                color = TechTheme.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (gesture == selectedGesture) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = TechTheme.AccentBlue
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddStepSheet(
    onAddMoveToPosition: () -> Unit,
    onAddSystemAction: (SystemAction, String?) -> Unit,
    onAddWait: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    var showActionSelector by remember { mutableStateOf(false) }
    var showWaitInput by remember { mutableStateOf(false) }
    var showAppSelector by remember { mutableStateOf(false) }
    var waitDuration by remember { mutableFloatStateOf(500f) }

    // 顯示獨立的 App 選擇器
    if (showAppSelector) {
        com.example.facenavi.ui.components.AppSelectorSheet(
            onSelect = { app ->
                onAddSystemAction(SystemAction.LAUNCH_APP, app.packageName)
            },
            onDismiss = {
                showAppSelector = false
                showActionSelector = true
            }
        )
        return
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TechTheme.SurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = "新增步驟",
                color = TechTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (!showActionSelector && !showWaitInput) {
                // 步驟類型選擇
                StepTypeOption(
                    icon = Icons.Default.LocationOn,
                    title = "移動到位置",
                    description = "將游標移動到指定的螢幕位置",
                    onClick = onAddMoveToPosition
                )
                Spacer(modifier = Modifier.height(8.dp))
                StepTypeOption(
                    icon = Icons.Default.PlayArrow,
                    title = "系統操作",
                    description = "執行點擊、滾動、導航等操作",
                    onClick = { showActionSelector = true }
                )
                Spacer(modifier = Modifier.height(8.dp))
                StepTypeOption(
                    icon = Icons.Default.Refresh,
                    title = "等待",
                    description = "等待指定時間後執行下一步",
                    onClick = { showWaitInput = true }
                )
            } else if (showActionSelector) {
                // 系統操作選擇 - 按分類顯示所有操作
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "選擇操作",
                        color = TechTheme.TextSecondary,
                        fontSize = 14.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { showActionSelector = false }) {
                        Text("返回", color = TechTheme.AccentBlue)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                // 按分類顯示所有系統操作
                LazyColumn(
                    modifier = Modifier.height(400.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    ActionCategory.entries
                        .filter { it != ActionCategory.NONE }
                        .forEach { category ->
                            val actionsInCategory = SystemAction.entries
                                .filter { it.category == category && it != SystemAction.NONE }

                            if (actionsInCategory.isNotEmpty()) {
                                // 分類標題
                                item {
                                    Text(
                                        text = category.displayName,
                                        color = getCategoryColor(category),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    )
                                }

                                // 分類中的動作
                                items(actionsInCategory) { action ->
                                    Surface(
                                        color = TechTheme.CardBackground,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                // LAUNCH_APP 需要先選擇 App
                                                if (action == SystemAction.LAUNCH_APP) {
                                                    showActionSelector = false
                                                    showAppSelector = true
                                                } else {
                                                    onAddSystemAction(action, null)
                                                }
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(12.dp)
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = action.displayName,
                                                    color = TechTheme.TextPrimary,
                                                    fontSize = 14.sp
                                                )
                                                Text(
                                                    text = action.description,
                                                    color = TechTheme.TextSecondary,
                                                    fontSize = 11.sp
                                                )
                                            }
                                            // LAUNCH_APP 顯示箭頭提示
                                            if (action == SystemAction.LAUNCH_APP) {
                                                Icon(
                                                    imageVector = Icons.Default.PlayArrow,
                                                    contentDescription = null,
                                                    tint = TechTheme.TextSecondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                }
            } else if (showWaitInput) {
                // 等待時間輸入
                Text(
                    text = "等待時間: ${waitDuration.toLong()}ms",
                    color = TechTheme.TextPrimary,
                    fontSize = 16.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value = waitDuration,
                    onValueChange = { waitDuration = it },
                    valueRange = 100f..5000f,
                    steps = 48,
                    colors = SliderDefaults.colors(
                        thumbColor = TechTheme.AccentBlue,
                        activeTrackColor = TechTheme.AccentBlue
                    )
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { showWaitInput = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TechTheme.CardBackground
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("返回", color = TechTheme.TextSecondary)
                    }
                    Button(
                        onClick = { onAddWait(waitDuration.toLong()) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TechTheme.AccentBlue
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("確定", color = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun StepTypeOption(
    icon: ImageVector,
    title: String,
    description: String,
    onClick: () -> Unit
) {
    Surface(
        color = TechTheme.CardBackground,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(16.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(TechTheme.AccentBlue.copy(alpha = 0.2f))
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TechTheme.AccentBlue
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = TechTheme.TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = description,
                    color = TechTheme.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun textFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = TechTheme.AccentBlue,
    unfocusedBorderColor = TechTheme.TextSecondary.copy(alpha = 0.3f),
    focusedLabelColor = TechTheme.AccentBlue,
    unfocusedLabelColor = TechTheme.TextSecondary,
    cursorColor = TechTheme.AccentBlue,
    focusedTextColor = TechTheme.TextPrimary,
    unfocusedTextColor = TechTheme.TextPrimary
)

@Composable
private fun getCategoryColor(category: ActionCategory): Color {
    return when (category) {
        ActionCategory.BASIC -> TechTheme.AccentBlue
        ActionCategory.SCROLL -> TechTheme.AccentGreen
        ActionCategory.NAVIGATION -> TechTheme.AccentYellow
        ActionCategory.MEDIA -> Color(0xFFE91E63)
        ActionCategory.SYSTEM -> Color(0xFFFF9800)
        ActionCategory.CURSOR -> TechTheme.AccentCyan
        ActionCategory.MODE -> Color(0xFF9C27B0)
        ActionCategory.APP -> Color(0xFF00BCD4)
        ActionCategory.NONE -> TechTheme.TextSecondary
    }
}
