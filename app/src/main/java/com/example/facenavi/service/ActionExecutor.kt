package com.example.facenavi.service

import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.facenavi.core.gesture.EyeControlModeManager
import com.example.facenavi.core.gesture.GestureProcessor
import com.example.facenavi.data.repository.GestureMappingRepository
import com.example.facenavi.domain.model.FaceGesture
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.ScreenPosition
import com.example.facenavi.domain.model.SystemAction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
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
 * 動作執行器
 *
 * 負責將手勢映射到對應的系統操作並執行。
 *
 * 二次開發指南：
 * 1. 訂閱 GestureProcessor.gestureFlow 接收手勢事件
 * 2. 透過 GestureMappingRepository 查詢對應的操作
 * 3. 將操作發送到 FaceNaviAccessibilityService 執行
 * 4. 特殊操作（如 PAUSE_CURSOR, TOGGLE_EYE_CONTROL_MODE）在此處理
 */
@Singleton
class ActionExecutor @Inject constructor(
    @ApplicationContext private val context: Context,
    private val gestureProcessor: GestureProcessor,
    private val gestureMappingRepository: GestureMappingRepository,
    private val eyeControlModeManager: EyeControlModeManager,
    private val comboActionExecutor: ComboActionExecutor
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // 當前游標位置（由 OverlayService 更新）
    private var currentCursorX: Float = 0f
    private var currentCursorY: Float = 0f

    // 執行的操作事件（用於 UI 回饋）
    private val _executedActionFlow = MutableSharedFlow<ExecutedAction>(extraBufferCapacity = 64)
    val executedActionFlow: SharedFlow<ExecutedAction> = _executedActionFlow.asSharedFlow()

    // 游標移動請求（供 OverlayService 訂閱）
    private val _cursorMoveRequest = MutableSharedFlow<ScreenPosition>(extraBufferCapacity = 64)
    val cursorMoveRequest: SharedFlow<ScreenPosition> = _cursorMoveRequest.asSharedFlow()

    // 組合動作執行狀態（供 OverlayService 訂閱以暫停臉部控制）
    val isComboExecuting: StateFlow<Boolean> = comboActionExecutor.isExecuting

    // 暫停狀態
    private val _isPaused = MutableStateFlow(false)
    val isPaused: StateFlow<Boolean> = _isPaused.asStateFlow()

    // 游標暫停回調（由 OverlayService 設定）
    var onPauseCursor: (() -> Unit)? = null
    var onResetCenter: (() -> Unit)? = null

    /**
     * 開始監聯手勢事件
     */
    fun start() {
        // 監聽手勢事件
        scope.launch {
            gestureProcessor.gestureFlow.collect { gesture ->
                if (!_isPaused.value) {
                    processGesture(gesture)
                }
            }
        }

        // 監聽組合動作的步驟執行事件
        scope.launch {
            comboActionExecutor.stepExecutionFlow.collect { stepExecution ->
                Log.d(TAG, "Executing combo step: ${stepExecution.action.displayName}")
                executeStepAction(stepExecution)
            }
        }

        // 監聽組合動作的游標移動請求，轉發給 OverlayService
        scope.launch {
            comboActionExecutor.cursorMoveRequest.collect { position ->
                Log.d(TAG, "Combo action cursor move: (${position.x}, ${position.y})")
                _cursorMoveRequest.emit(position)
            }
        }
    }

    /**
     * 處理手勢事件
     */
    private suspend fun processGesture(gesture: FaceGesture) {
        // 先檢查是否有對應的組合動作
        val hasCombo = comboActionExecutor.executeForGesture(gesture)
        if (hasCombo) {
            Log.d(TAG, "Gesture ${gesture.displayName} triggered combo action")
            return
        }

        // 沒有組合動作，使用普通映射
        val mappings = gestureMappingRepository.mappingsFlow.first()
        val mapping = gestureMappingRepository.getMappingForGesture(gesture, mappings)

        if (mapping != null) {
            executeAction(mapping)
        }
    }

    /**
     * 執行組合動作的單個步驟
     */
    private fun executeStepAction(stepExecution: StepExecution) {
        val action = stepExecution.action

        when (action) {
            SystemAction.PAUSE_CURSOR -> onPauseCursor?.invoke()
            SystemAction.RESET_CENTER -> onResetCenter?.invoke()
            SystemAction.TOGGLE_EYE_CONTROL_MODE -> eyeControlModeManager.toggle()
            SystemAction.LAUNCH_APP -> stepExecution.parameter?.let { launchApp(it) }
            SystemAction.NONE -> { /* no-op */ }
            else -> {
                // 發送到 AccessibilityService，使用步驟中的游標位置
                scope.launch {
                    FaceNaviAccessibilityService.actionFlow.emit(
                        Pair(action, Pair(stepExecution.x, stepExecution.y))
                    )
                }
            }
        }
    }

    /**
     * 執行操作
     */
    private fun executeAction(mapping: GestureMapping) {
        val action = mapping.action

        Log.d(TAG, "Executing action: ${action.displayName} (gesture: ${mapping.gesture.displayName})")

        when (action) {
            // 內部處理的操作
            SystemAction.PAUSE_CURSOR -> {
                onPauseCursor?.invoke()
                emitExecutedAction(action, mapping.gesture)
            }
            SystemAction.RESET_CENTER -> {
                onResetCenter?.invoke()
                emitExecutedAction(action, mapping.gesture)
            }
            SystemAction.TOGGLE_EYE_CONTROL_MODE -> {
                // 已在 GestureProcessor 中處理，但仍需發送回饋
                emitExecutedAction(action, mapping.gesture)
            }
            SystemAction.LAUNCH_APP -> {
                val packageName = mapping.actionParameter
                if (packageName != null) {
                    launchApp(packageName)
                    emitExecutedAction(action, mapping.gesture, packageName)
                } else {
                    Log.w(TAG, "LAUNCH_APP missing packageName parameter")
                }
            }
            SystemAction.NONE -> {
                // 無操作
            }
            // 需要發送到 AccessibilityService 的操作
            else -> {
                sendToAccessibilityService(action)
                emitExecutedAction(action, mapping.gesture)
            }
        }
    }

    /**
     * 更新游標位置
     */
    fun updateCursorPosition(x: Float, y: Float) {
        currentCursorX = x
        currentCursorY = y
        // 同步給 ComboActionExecutor
        comboActionExecutor.updateCursorPosition(x, y)
    }

    /**
     * 發送操作到 AccessibilityService
     */
    private fun sendToAccessibilityService(action: SystemAction) {
        scope.launch {
            FaceNaviAccessibilityService.actionFlow.emit(
                Pair(action, Pair(currentCursorX, currentCursorY))
            )
        }
    }

    /**
     * 啟動 App
     */
    private fun launchApp(packageName: String) {
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (intent != null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                Log.d(TAG, "Launched app: $packageName")
            } else {
                Log.w(TAG, "Cannot find launch intent for: $packageName")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error launching app $packageName: ${e.message}", e)
        }
    }

    /**
     * 發送執行完成的事件
     */
    private fun emitExecutedAction(action: SystemAction, gesture: FaceGesture, parameter: String? = null) {
        _executedActionFlow.tryEmit(
            ExecutedAction(
                action = action,
                gesture = gesture,
                parameter = parameter,
                timestamp = System.currentTimeMillis()
            )
        )
    }

    /**
     * 暫停/恢復動作執行
     */
    fun setPaused(paused: Boolean) {
        _isPaused.value = paused
    }

    /**
     * 手動執行操作（供測試或 UI 使用）
     */
    fun executeManually(action: SystemAction, parameter: String? = null) {
        when (action) {
            SystemAction.PAUSE_CURSOR -> onPauseCursor?.invoke()
            SystemAction.RESET_CENTER -> onResetCenter?.invoke()
            SystemAction.TOGGLE_EYE_CONTROL_MODE -> eyeControlModeManager.toggle()
            SystemAction.LAUNCH_APP -> parameter?.let { launchApp(it) }
            SystemAction.NONE -> { /* no-op */ }
            else -> sendToAccessibilityService(action)
        }
    }

    /**
     * 執行完成的動作資訊
     */
    data class ExecutedAction(
        val action: SystemAction,
        val gesture: FaceGesture,
        val parameter: String? = null,
        val timestamp: Long
    )

    companion object {
        private const val TAG = "ActionExecutor"
    }
}
