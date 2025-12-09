package com.example.facenavi.service

import android.util.Log
import com.example.facenavi.data.repository.ComboActionRepository
import com.example.facenavi.domain.model.ComboAction
import com.example.facenavi.domain.model.ComboStep
import com.example.facenavi.domain.model.ComboStepType
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.ScreenPosition
import com.example.facenavi.domain.model.SystemAction
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 組合動作執行器
 *
 * 負責執行組合動作的步驟序列。
 * 每個步驟依序執行，支援延遲和不同類型的操作。
 *
 * 二次開發指南：
 * 1. executeComboAction()：執行指定的組合動作
 * 2. cancelExecution()：取消正在執行的組合動作
 * 3. isExecuting：當前是否正在執行組合動作
 * 4. executionProgress：執行進度 (0.0 ~ 1.0)
 */
@Singleton
class ComboActionExecutor @Inject constructor(
    private val comboActionRepository: ComboActionRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var executionJob: Job? = null

    // 當前游標位置（由 OverlayService 更新）
    private var currentCursorX: Float = 0f
    private var currentCursorY: Float = 0f

    // 執行狀態
    private val _isExecuting = MutableStateFlow(false)
    val isExecuting: StateFlow<Boolean> = _isExecuting.asStateFlow()

    // 執行進度 (0.0 ~ 1.0)
    private val _executionProgress = MutableStateFlow(0f)
    val executionProgress: StateFlow<Float> = _executionProgress.asStateFlow()

    // 當前執行的組合動作
    private val _currentComboAction = MutableStateFlow<ComboAction?>(null)
    val currentComboAction: StateFlow<ComboAction?> = _currentComboAction.asStateFlow()

    // 當前執行的步驟索引
    private val _currentStepIndex = MutableStateFlow(-1)
    val currentStepIndex: StateFlow<Int> = _currentStepIndex.asStateFlow()

    // 步驟執行事件（用於通知 ActionExecutor）
    private val _stepExecutionFlow = MutableSharedFlow<StepExecution>(extraBufferCapacity = 64)
    val stepExecutionFlow: SharedFlow<StepExecution> = _stepExecutionFlow.asSharedFlow()

    // 游標移動請求（通知 OverlayService 移動游標）
    private val _cursorMoveRequest = MutableSharedFlow<ScreenPosition>(extraBufferCapacity = 64)
    val cursorMoveRequest: SharedFlow<ScreenPosition> = _cursorMoveRequest.asSharedFlow()

    // 執行完成回調
    var onExecutionComplete: ((ComboAction) -> Unit)? = null

    /**
     * 更新游標位置
     */
    fun updateCursorPosition(x: Float, y: Float) {
        currentCursorX = x
        currentCursorY = y
    }

    /**
     * 檢查手勢是否有對應的組合動作
     */
    suspend fun hasComboActionForGesture(gesture: FaceGesture): Boolean {
        val comboActions = comboActionRepository.getComboActions()
        return comboActionRepository.hasComboActionForGesture(gesture, comboActions)
    }

    /**
     * 根據手勢取得並執行組合動作
     * @return true 如果找到並開始執行組合動作
     */
    suspend fun executeForGesture(gesture: FaceGesture): Boolean {
        if (_isExecuting.value) {
            Log.d(TAG, "Already executing combo action, ignoring gesture: ${gesture.displayName}")
            return false
        }

        val comboActions = comboActionRepository.getComboActions()
        val comboAction = comboActionRepository.getComboActionForGesture(gesture, comboActions)

        return if (comboAction != null) {
            executeComboAction(comboAction)
            true
        } else {
            false
        }
    }

    /**
     * 執行組合動作
     */
    fun executeComboAction(comboAction: ComboAction) {
        if (_isExecuting.value) {
            Log.w(TAG, "Already executing, cancelling previous execution")
            cancelExecution()
        }

        executionJob = scope.launch {
            try {
                _isExecuting.value = true
                _currentComboAction.value = comboAction
                _executionProgress.value = 0f

                Log.d(TAG, "Starting combo action: ${comboAction.name}")

                val totalSteps = comboAction.steps.size
                comboAction.steps.forEachIndexed { index, step ->
                    _currentStepIndex.value = index
                    _executionProgress.value = index.toFloat() / totalSteps

                    Log.d(TAG, "Executing step ${index + 1}/$totalSteps: ${step.getDescription()}")

                    executeStep(step)

                    // 步驟完成後的延遲
                    if (step.delayAfterMs > 0) {
                        delay(step.delayAfterMs)
                    }
                }

                _executionProgress.value = 1f
                Log.d(TAG, "Combo action completed: ${comboAction.name}")

                onExecutionComplete?.invoke(comboAction)

            } catch (e: Exception) {
                Log.e(TAG, "Error executing combo action: ${e.message}", e)
            } finally {
                _isExecuting.value = false
                _currentComboAction.value = null
                _currentStepIndex.value = -1
            }
        }
    }

    /**
     * 取消正在執行的組合動作
     */
    fun cancelExecution() {
        executionJob?.cancel()
        executionJob = null
        _isExecuting.value = false
        _currentComboAction.value = null
        _currentStepIndex.value = -1
        _executionProgress.value = 0f
        Log.d(TAG, "Combo action execution cancelled")
    }

    /**
     * 執行單個步驟
     */
    private suspend fun executeStep(step: ComboStep) {
        when (step.type) {
            ComboStepType.MOVE_TO_POSITION -> {
                step.position?.let { position ->
                    // 發送游標移動請求
                    _cursorMoveRequest.emit(position)
                    // 更新內部記錄的游標位置
                    currentCursorX = position.x
                    currentCursorY = position.y
                    // 給一點時間讓游標移動完成
                    delay(50)
                }
            }

            ComboStepType.MOVE_RELATIVE -> {
                step.relativeOffset?.let { offset ->
                    val newPosition = ScreenPosition(
                        x = currentCursorX + offset.dx,
                        y = currentCursorY + offset.dy
                    )
                    _cursorMoveRequest.emit(newPosition)
                    currentCursorX = newPosition.x
                    currentCursorY = newPosition.y
                    delay(50)
                }
            }

            ComboStepType.SYSTEM_ACTION -> {
                step.systemAction?.let { action ->
                    // 發送步驟執行事件
                    _stepExecutionFlow.emit(
                        StepExecution(
                            action = action,
                            x = currentCursorX,
                            y = currentCursorY,
                            parameter = step.parameter
                        )
                    )
                }
            }

            ComboStepType.WAIT -> {
                delay(step.waitDurationMs)
            }
        }
    }

    companion object {
        private const val TAG = "ComboActionExecutor"
    }
}

/**
 * 步驟執行事件
 */
data class StepExecution(
    val action: SystemAction,
    val x: Float,
    val y: Float,
    val parameter: String? = null
)
