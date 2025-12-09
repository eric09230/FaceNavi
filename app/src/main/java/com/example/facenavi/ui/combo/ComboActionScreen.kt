package com.example.facenavi.ui.combo

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * 組合動作主畫面
 *
 * 整合列表、編輯器和位置選擇器三種模式
 */
@Composable
fun ComboActionScreen(
    viewModel: ComboActionViewModel = hiltViewModel(),
    onBack: () -> Unit
) {
    val comboActions by viewModel.comboActions.collectAsState()
    val editorMode by viewModel.editorMode.collectAsState()
    val editingComboAction by viewModel.editingComboAction.collectAsState()
    val positionPickerState by viewModel.positionPickerState.collectAsState()

    when (editorMode) {
        EditorMode.LIST -> {
            ComboActionListScreen(
                comboActions = comboActions,
                onAddNew = viewModel::startNewComboAction,
                onEdit = viewModel::startEditComboAction,
                onDelete = viewModel::deleteComboAction,
                onToggle = viewModel::toggleComboAction,
                onBack = onBack
            )
        }

        EditorMode.EDITOR -> {
            editingComboAction?.let { editing ->
                ComboActionEditorScreen(
                    editing = editing,
                    onNameChange = viewModel::updateName,
                    onDescriptionChange = viewModel::updateDescription,
                    onGestureChange = viewModel::updateGesture,
                    onAddStep = viewModel::addStep,
                    onUpdateStep = viewModel::updateStep,
                    onRemoveStep = viewModel::removeStep,
                    onMoveStep = viewModel::moveStep,
                    onUpdateStepDelay = viewModel::updateStepDelay,
                    onOpenPositionPicker = viewModel::openPositionPickerForNewStep,
                    onOpenPositionPickerForStep = viewModel::openPositionPickerForStep,
                    onSave = viewModel::saveComboAction,
                    onCancel = viewModel::cancelEditing,
                    canSave = viewModel.canSave()
                )
            }
        }

        EditorMode.POSITION_PICKER -> {
            PositionPickerScreen(
                initialPosition = positionPickerState?.initialPosition,
                onPositionSelected = viewModel::onPositionSelected,
                onCancel = viewModel::closePositionPicker
            )
        }
    }
}
