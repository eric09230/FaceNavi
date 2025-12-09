package com.example.facenavi.ui.combo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.data.repository.ComboActionRepository
import com.example.facenavi.domain.model.ComboAction
import com.example.facenavi.domain.model.ComboStep
import com.example.facenavi.domain.model.ComboStepType
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.ScreenPosition
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

/**
 * 組合動作 ViewModel
 *
 * 管理組合動作的列表和編輯狀態
 */
@HiltViewModel
class ComboActionViewModel @Inject constructor(
    private val comboActionRepository: ComboActionRepository
) : ViewModel() {

    // 所有組合動作列表
    val comboActions = comboActionRepository.comboActionsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 當前編輯的組合動作
    private val _editingComboAction = MutableStateFlow<EditingComboAction?>(null)
    val editingComboAction: StateFlow<EditingComboAction?> = _editingComboAction.asStateFlow()

    // 編輯器模式
    private val _editorMode = MutableStateFlow(EditorMode.LIST)
    val editorMode: StateFlow<EditorMode> = _editorMode.asStateFlow()

    // 位置選擇器狀態
    private val _positionPickerState = MutableStateFlow<PositionPickerState?>(null)
    val positionPickerState: StateFlow<PositionPickerState?> = _positionPickerState.asStateFlow()

    // ==================== 列表操作 ====================

    /**
     * 刪除組合動作
     */
    fun deleteComboAction(id: String) {
        viewModelScope.launch {
            comboActionRepository.deleteComboAction(id)
        }
    }

    /**
     * 切換組合動作啟用狀態
     */
    fun toggleComboAction(id: String) {
        viewModelScope.launch {
            comboActionRepository.toggleComboAction(id)
        }
    }

    // ==================== 編輯器操作 ====================

    /**
     * 開始建立新的組合動作
     */
    fun startNewComboAction() {
        _editingComboAction.value = EditingComboAction(
            id = UUID.randomUUID().toString(),
            name = "",
            description = "",
            gesture = FaceGesture.MOUTH_OPEN,
            steps = mutableListOf(),
            isNew = true
        )
        _editorMode.value = EditorMode.EDITOR
    }

    /**
     * 開始編輯現有的組合動作
     */
    fun startEditComboAction(comboAction: ComboAction) {
        _editingComboAction.value = EditingComboAction(
            id = comboAction.id,
            name = comboAction.name,
            description = comboAction.description,
            gesture = comboAction.gesture,
            steps = comboAction.steps.toMutableList(),
            isNew = false
        )
        _editorMode.value = EditorMode.EDITOR
    }

    /**
     * 更新名稱
     */
    fun updateName(name: String) {
        _editingComboAction.value = _editingComboAction.value?.copy(name = name)
    }

    /**
     * 更新描述
     */
    fun updateDescription(description: String) {
        _editingComboAction.value = _editingComboAction.value?.copy(description = description)
    }

    /**
     * 更新觸發手勢
     */
    fun updateGesture(gesture: FaceGesture) {
        _editingComboAction.value = _editingComboAction.value?.copy(gesture = gesture)
    }

    /**
     * 新增步驟
     */
    fun addStep(step: ComboStep) {
        _editingComboAction.value?.let { editing ->
            val newSteps = editing.steps.toMutableList().apply { add(step) }
            _editingComboAction.value = editing.copy(steps = newSteps)
        }
    }

    /**
     * 更新步驟
     */
    fun updateStep(index: Int, step: ComboStep) {
        _editingComboAction.value?.let { editing ->
            if (index in editing.steps.indices) {
                val newSteps = editing.steps.toMutableList().apply { set(index, step) }
                _editingComboAction.value = editing.copy(steps = newSteps)
            }
        }
    }

    /**
     * 刪除步驟
     */
    fun removeStep(index: Int) {
        _editingComboAction.value?.let { editing ->
            if (index in editing.steps.indices) {
                val newSteps = editing.steps.toMutableList().apply { removeAt(index) }
                _editingComboAction.value = editing.copy(steps = newSteps)
            }
        }
    }

    /**
     * 移動步驟順序
     */
    fun moveStep(fromIndex: Int, toIndex: Int) {
        _editingComboAction.value?.let { editing ->
            if (fromIndex in editing.steps.indices && toIndex in editing.steps.indices) {
                val newSteps = editing.steps.toMutableList().apply {
                    val item = removeAt(fromIndex)
                    add(toIndex, item)
                }
                _editingComboAction.value = editing.copy(steps = newSteps)
            }
        }
    }

    /**
     * 更新步驟延遲時間
     */
    fun updateStepDelay(index: Int, delayMs: Long) {
        _editingComboAction.value?.let { editing ->
            if (index in editing.steps.indices) {
                val step = editing.steps[index]
                val newSteps = editing.steps.toMutableList().apply {
                    set(index, step.copy(delayAfterMs = delayMs))
                }
                _editingComboAction.value = editing.copy(steps = newSteps)
            }
        }
    }

    // ==================== 位置選擇器 ====================

    /**
     * 開啟位置選擇器（新增步驟用）
     */
    fun openPositionPickerForNewStep() {
        _positionPickerState.value = PositionPickerState(
            stepIndex = null,
            initialPosition = null
        )
        _editorMode.value = EditorMode.POSITION_PICKER
    }

    /**
     * 開啟位置選擇器（編輯步驟用）
     */
    fun openPositionPickerForStep(stepIndex: Int) {
        _editingComboAction.value?.let { editing ->
            if (stepIndex in editing.steps.indices) {
                val step = editing.steps[stepIndex]
                _positionPickerState.value = PositionPickerState(
                    stepIndex = stepIndex,
                    initialPosition = step.position
                )
                _editorMode.value = EditorMode.POSITION_PICKER
            }
        }
    }

    /**
     * 位置選擇完成
     */
    fun onPositionSelected(position: ScreenPosition) {
        _positionPickerState.value?.let { state ->
            if (state.stepIndex != null) {
                // 更新現有步驟
                _editingComboAction.value?.let { editing ->
                    val step = editing.steps[state.stepIndex]
                    updateStep(state.stepIndex, step.copy(position = position))
                }
            } else {
                // 新增移動步驟
                addStep(ComboStep.moveToPosition(position, delayAfterMs = 100))
            }
        }
        closePositionPicker()
    }

    /**
     * 關閉位置選擇器
     */
    fun closePositionPicker() {
        _positionPickerState.value = null
        _editorMode.value = EditorMode.EDITOR
    }

    // ==================== 儲存/取消 ====================

    /**
     * 儲存組合動作
     */
    fun saveComboAction() {
        viewModelScope.launch {
            _editingComboAction.value?.let { editing ->
                if (editing.name.isBlank()) return@launch
                if (editing.steps.isEmpty()) return@launch

                val comboAction = ComboAction(
                    id = editing.id,
                    name = editing.name,
                    description = editing.description,
                    gesture = editing.gesture,
                    steps = editing.steps,
                    enabled = true
                )

                if (editing.isNew) {
                    comboActionRepository.addComboAction(comboAction)
                } else {
                    comboActionRepository.updateComboAction(comboAction)
                }

                cancelEditing()
            }
        }
    }

    /**
     * 取消編輯
     */
    fun cancelEditing() {
        _editingComboAction.value = null
        _positionPickerState.value = null
        _editorMode.value = EditorMode.LIST
    }

    /**
     * 返回列表
     */
    fun backToList() {
        _editorMode.value = EditorMode.LIST
    }

    /**
     * 檢查是否可以儲存
     */
    fun canSave(): Boolean {
        val editing = _editingComboAction.value ?: return false
        return editing.name.isNotBlank() && editing.steps.isNotEmpty()
    }
}

/**
 * 編輯中的組合動作
 */
data class EditingComboAction(
    val id: String,
    val name: String,
    val description: String,
    val gesture: FaceGesture,
    val steps: List<ComboStep>,
    val isNew: Boolean
)

/**
 * 編輯器模式
 */
enum class EditorMode {
    LIST,           // 列表模式
    EDITOR,         // 編輯模式
    POSITION_PICKER // 位置選擇模式
}

/**
 * 位置選擇器狀態
 */
data class PositionPickerState(
    val stepIndex: Int?,            // null = 新增步驟，非 null = 編輯步驟
    val initialPosition: ScreenPosition?
)
