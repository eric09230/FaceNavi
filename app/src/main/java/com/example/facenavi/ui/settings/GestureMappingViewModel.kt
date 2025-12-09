package com.example.facenavi.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.facenavi.data.repository.GestureMappingRepository
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GestureMappingViewModel @Inject constructor(
    private val repository: GestureMappingRepository
) : ViewModel() {

    val mappings: StateFlow<List<GestureMapping>> = repository.mappingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    // 對話框狀態
    private val _dialogState = MutableStateFlow<DialogState>(DialogState.Hidden)
    val dialogState: StateFlow<DialogState> = _dialogState.asStateFlow()

    fun showAddDialog() {
        _dialogState.value = DialogState.Add
    }

    fun showEditDialog(mapping: GestureMapping) {
        _dialogState.value = DialogState.Edit(mapping)
    }

    fun hideDialog() {
        _dialogState.value = DialogState.Hidden
    }

    fun addMapping(gesture: FaceGesture, action: SystemAction, actionParameter: String? = null) {
        viewModelScope.launch {
            val mapping = GestureMapping(
                gesture = gesture,
                action = action,
                actionParameter = actionParameter,
                enabled = true,
                priority = 0
            )
            repository.addMapping(mapping)
            hideDialog()
        }
    }

    fun updateMapping(id: String, gesture: FaceGesture, action: SystemAction, enabled: Boolean, actionParameter: String? = null) {
        viewModelScope.launch {
            val mapping = GestureMapping(
                id = id,
                gesture = gesture,
                action = action,
                actionParameter = actionParameter,
                enabled = enabled,
                priority = 0
            )
            repository.updateMapping(mapping)
            hideDialog()
        }
    }

    fun deleteMapping(id: String) {
        viewModelScope.launch {
            repository.deleteMapping(id)
        }
    }

    fun toggleMapping(id: String) {
        viewModelScope.launch {
            repository.toggleMapping(id)
        }
    }

    fun resetToDefaults() {
        viewModelScope.launch {
            repository.resetToDefaults()
        }
    }

    sealed class DialogState {
        object Hidden : DialogState()
        object Add : DialogState()
        data class Edit(val mapping: GestureMapping) : DialogState()
    }
}
