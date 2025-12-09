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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.facenavi.domain.model.ComboAction
import com.example.facenavi.ui.components.GlassCard
import com.example.facenavi.ui.theme.TechTheme

/**
 * 組合動作列表畫面
 */
@Composable
fun ComboActionListScreen(
    comboActions: List<ComboAction>,
    onAddNew: () -> Unit,
    onEdit: (ComboAction) -> Unit,
    onDelete: (String) -> Unit,
    onToggle: (String) -> Unit,
    onBack: () -> Unit
) {
    var deleteConfirmId by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            ListTopBar(onBack = onBack)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddNew,
                containerColor = TechTheme.AccentBlue,
                contentColor = Color.White
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "新增組合動作"
                )
            }
        },
        containerColor = TechTheme.Background
    ) { paddingValues ->
        if (comboActions.isEmpty()) {
            // 空狀態
            EmptyState(
                onAddNew = onAddNew,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            )
        } else {
            // 列表
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = paddingValues.calculateTopPadding() + 8.dp,
                    bottom = paddingValues.calculateBottomPadding() + 80.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(comboActions, key = { it.id }) { comboAction ->
                    ComboActionCard(
                        comboAction = comboAction,
                        onEdit = { onEdit(comboAction) },
                        onDelete = { deleteConfirmId = comboAction.id },
                        onToggle = { onToggle(comboAction.id) }
                    )
                }
            }
        }
    }

    // 刪除確認對話框
    deleteConfirmId?.let { id ->
        val comboAction = comboActions.find { it.id == id }
        AlertDialog(
            onDismissRequest = { deleteConfirmId = null },
            title = { Text("確認刪除", color = TechTheme.TextPrimary) },
            text = {
                Text(
                    "確定要刪除「${comboAction?.name}」嗎？此操作無法復原。",
                    color = TechTheme.TextSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(id)
                        deleteConfirmId = null
                    }
                ) {
                    Text("刪除", color = TechTheme.AccentRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmId = null }) {
                    Text("取消", color = TechTheme.TextSecondary)
                }
            },
            containerColor = TechTheme.SurfaceCard
        )
    }
}

@Composable
private fun ListTopBar(onBack: () -> Unit) {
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
                text = "組合動作",
                color = TechTheme.TextPrimary,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun EmptyState(
    onAddNew: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier.padding(32.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(TechTheme.AccentBlue.copy(alpha = 0.2f))
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = null,
                tint = TechTheme.AccentBlue,
                modifier = Modifier.size(40.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "尚無組合動作",
            color = TechTheme.TextPrimary,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "組合動作可以讓一個手勢觸發多個操作\n例如：移動到指定位置 + 點擊",
            color = TechTheme.TextSecondary,
            fontSize = 14.sp,
            lineHeight = 20.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAddNew,
            colors = ButtonDefaults.buttonColors(
                containerColor = TechTheme.AccentBlue
            ),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Add,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("建立第一個組合動作")
        }
    }
}

@Composable
private fun ComboActionCard(
    comboAction: ComboAction,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggle: () -> Unit
) {
    GlassCard(
        modifier = Modifier.clickable(onClick = onEdit)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 狀態指示
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(
                            if (comboAction.enabled) TechTheme.AccentGreen
                            else TechTheme.TextSecondary
                        )
                )
                Spacer(modifier = Modifier.width(12.dp))

                // 名稱和描述
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = comboAction.name,
                        color = TechTheme.TextPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (comboAction.description.isNotBlank()) {
                        Text(
                            text = comboAction.description,
                            color = TechTheme.TextSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 開關
                Switch(
                    checked = comboAction.enabled,
                    onCheckedChange = { onToggle() },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = TechTheme.AccentGreen,
                        uncheckedThumbColor = TechTheme.TextSecondary,
                        uncheckedTrackColor = TechTheme.CardBackground
                    )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 觸發手勢和步驟資訊
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                // 觸發手勢
                Surface(
                    color = TechTheme.AccentBlue.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = comboAction.gesture.displayName,
                        color = TechTheme.AccentBlue,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 步驟數量
                Text(
                    text = "${comboAction.steps.size} 個步驟",
                    color = TechTheme.TextSecondary,
                    fontSize = 12.sp
                )

                Spacer(modifier = Modifier.weight(1f))

                // 操作按鈕
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "編輯",
                        tint = TechTheme.TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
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

            // 步驟預覽
            if (comboAction.steps.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = comboAction.getStepsDescription(),
                    color = TechTheme.TextSecondary,
                    fontSize = 11.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
            }
        }
    }
}
