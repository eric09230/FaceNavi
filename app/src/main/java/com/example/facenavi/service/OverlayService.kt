package com.example.facenavi.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.facenavi.core.cursor.CursorController
import com.example.facenavi.core.cursor.TargetSnapper
import com.example.facenavi.core.dwell.DwellDetector
import com.example.facenavi.core.dwell.DwellState
import com.example.facenavi.core.gesture.EyeControlModeManager
import com.example.facenavi.core.gesture.GestureProcessor
import com.example.facenavi.core.playback.VideoPlaybackStateManager
import com.example.facenavi.core.vision.FaceDetector
import com.example.facenavi.data.repository.GestureMappingRepository
import com.example.facenavi.data.repository.SettingsRepository
import com.example.facenavi.data.source.camera.CameraSource
import com.example.facenavi.domain.model.CameraFpsMode
import com.example.facenavi.domain.model.CursorPosition
import com.example.facenavi.domain.model.GestureMapping
import com.example.facenavi.domain.model.SnapTarget
import com.example.facenavi.domain.model.SystemAction
import com.example.facenavi.service.receiver.ScreenStateReceiver
import com.example.facenavi.ui.overlay.CursorOverlay
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Overlay Service
 *
 * 負責管理游標顯示、臉部追蹤、手勢處理與動作執行的主要服務。
 *
 * 二次開發指南：
 * 1. 相機管道：CameraSource -> FaceDetector -> CursorController/GestureProcessor
 * 2. 手勢映射：GestureProcessor -> GestureMappingRepository -> ActionExecutor
 * 3. 游標顯示：CursorOverlay 根據 cursorPositionFlow 和 eyeControlModeFlow 繪製
 * 4. 停留點擊：DwellDetector 處理游標停留觸發的點擊
 */
@AndroidEntryPoint
class OverlayService : Service(), LifecycleOwner, SavedStateRegistryOwner {

    @Inject lateinit var cameraSource: CameraSource
    @Inject lateinit var faceDetector: FaceDetector
    @Inject lateinit var cursorController: CursorController
    @Inject lateinit var gestureProcessor: GestureProcessor
    @Inject lateinit var dwellDetector: DwellDetector
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var gestureMappingRepository: GestureMappingRepository
    @Inject lateinit var eyeControlModeManager: EyeControlModeManager
    @Inject lateinit var actionExecutor: ActionExecutor
    @Inject lateinit var targetSnapper: TargetSnapper
    @Inject lateinit var videoPlaybackStateManager: VideoPlaybackStateManager

    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private val screenStateReceiver = ScreenStateReceiver()

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    // Service's own coroutine scope that survives activity lifecycle
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // Current gesture mappings (cached for quick access)
    private var currentMappings: List<GestureMapping> = emptyList()

    // Cursor pause state
    private var isCursorPaused = false

    // 組合動作執行中暫停臉部控制
    private var isComboExecuting = false

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    companion object {
        val cursorPositionFlow = MutableStateFlow(CursorPosition(0f, 0f))
        val dwellProgressFlow = MutableStateFlow(0f)
        val dwellStateFlow = MutableStateFlow(DwellState.IDLE)
        val eyeControlModeFlow = MutableStateFlow(false)

        /** 校準模式：true 時隱藏游標，避免使用者本能地想「移動游標對準校準點」 */
        val calibrationModeFlow = MutableStateFlow(false)

        /** 游標顯示開關：false 時隱藏游標但保持手勢偵測運作 */
        val cursorEnabledFlow = MutableStateFlow(true)

        /** 當前吸附的目標 (供 UI 顯示高亮用) */
        val snappedTargetFlow = MutableStateFlow<SnapTarget?>(null)

        /** 是否正在吸附中 */
        val isSnappingFlow = MutableStateFlow(false)

        /** 吸附時是否隱藏游標圓點 */
        val shouldHideCursorFlow = MutableStateFlow(false)

        /** 是否處於離散導航模式 */
        val isInDiscreteModeFlow = MutableStateFlow(false)

        /** 影片播放時自動隱藏游標 */
        val videoAutoHideCursorFlow = MutableStateFlow(false)

        private const val CHANNEL_ID = "facenavi_overlay"
        private const val NOTIFICATION_ID = 1
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, createNotification())

        // Register screen state receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        registerReceiver(screenStateReceiver, filter)

        // Setup ActionExecutor callbacks
        setupActionExecutorCallbacks()

        createOverlay()
        startFaceTracking()
    }

    /**
     * Setup ActionExecutor callbacks for PAUSE_CURSOR and RESET_CENTER
     */
    private fun setupActionExecutorCallbacks() {
        actionExecutor.onPauseCursor = {
            isCursorPaused = !isCursorPaused
            android.util.Log.d("FaceNavi", "Cursor paused: $isCursorPaused")
        }

        actionExecutor.onResetCenter = {
            cursorController.resetCenter()
            android.util.Log.d("FaceNavi", "Center reset")
        }

        // Start ActionExecutor
        actionExecutor.start()
    }

    /**
     * Start the face tracking pipeline in the service's own coroutine scope.
     * This runs independently of the Activity lifecycle.
     */
    private fun startFaceTracking() {
        android.util.Log.d("FaceNavi", "OverlayService: Starting face tracking pipeline")

        // Load settings and apply to controllers
        serviceScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                dwellDetector.updateSettings(
                    settings.dwellEnabled,
                    settings.dwellTimeMs,
                    settings.dwellRadiusPx
                )
                // 更新游標控制模式
                cursorController.setControlMode(settings.cursorControlMode, recenterOnSwitch = false)
                // 更新 HeadPose 策略配置
                cursorController.updateHeadPoseStrategyConfig(
                    settings.headPoseMaxAngle,
                    settings.headPoseAverageFrames,
                    settings.headPoseOutlierSigma
                )
                // 更新 Landmark 策略配置
                cursorController.updateLandmarkStrategyConfig(
                    settings.landmarkSensitivityX,
                    settings.landmarkSensitivityY,
                    settings.landmarkAverageFrames
                )
                // 更新響應曲線設定（包含死區）- 這是主要的控制設定
                cursorController.updateResponseCurveSettings(settings)
                // 更新速度控制設定（重要：如果啟用速度控制，這會覆蓋位置控制模式）
                cursorController.updateVelocityControlConfig(settings.toVelocityControlConfig())
                // 保留舊的加速設定呼叫以向後兼容
                @Suppress("DEPRECATION")
                cursorController.updateAccelerationSettings(settings)
            }
        }

        serviceScope.launch {
            settingsRepository.calibrationFlow.collect { calibration ->
                cursorController.setCalibrationData(calibration)
            }
        }

        // Load gesture mappings
        serviceScope.launch {
            gestureMappingRepository.mappingsFlow.collect { mappings ->
                currentMappings = mappings
                android.util.Log.d("FaceNavi", "OverlayService: Loaded ${mappings.size} gesture mappings")
            }
        }

        // Eye Control Mode state -> UI
        serviceScope.launch {
            eyeControlModeManager.isActive.collect { isActive ->
                eyeControlModeFlow.value = isActive
                android.util.Log.d("FaceNavi", "Eye Control Mode: $isActive")
            }
        }

        // Start camera with FPS from settings
        serviceScope.launch {
            val settings = settingsRepository.settingsFlow.first()
            val targetFps = when (settings.cameraFpsMode) {
                CameraFpsMode.CUSTOM -> settings.customFps
                else -> settings.cameraFpsMode.targetFps
            }
            cameraSource.start(this@OverlayService, targetFps)
            android.util.Log.d("FaceNavi", "OverlayService: Camera started with $targetFps FPS")
        }

        // Listen for FPS setting changes and update camera
        serviceScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                val targetFps = when (settings.cameraFpsMode) {
                    CameraFpsMode.CUSTOM -> settings.customFps
                    else -> settings.cameraFpsMode.targetFps
                }
                cameraSource.updateTargetFps(this@OverlayService, targetFps)
            }
        }

        // Camera -> FaceDetector
        serviceScope.launch {
            cameraSource.frameFlow.collect { (bitmap, timestamp) ->
                faceDetector.processImage(bitmap, timestamp)
            }
        }

        // FaceData -> CursorController + GestureProcessor + DiscreteNavigation
        serviceScope.launch {
            faceDetector.faceDataFlow.collect { faceData ->
                faceData?.let {
                    // Only process cursor if enabled, not paused, and not executing combo action
                    if (cursorEnabledFlow.value && !isCursorPaused && !isComboExecuting) {
                        cursorController.processFaceData(it)

                        // Process discrete navigation with head pose
                        // If direction gesture triggers target switch, update cursor position
                        it.headPose?.let { headPose ->
                            targetSnapper.processHeadPoseForDiscrete(headPose)?.let { newPosition ->
                                // Direction gesture triggered - update cursor position
                                cursorPositionFlow.value = newPosition
                                snappedTargetFlow.value = targetSnapper.currentSnappedTarget.value
                                dwellDetector.onCursorMoved(newPosition)
                                actionExecutor.updateCursorPosition(newPosition.x, newPosition.y)
                            }
                        }
                    }
                    // Always process gestures (even when cursor is disabled)
                    gestureProcessor.processGesture(it)
                }
            }
        }

        // CursorController -> TargetSnapper -> OverlayService + DwellDetector + ActionExecutor
        serviceScope.launch {
            cursorController.cursorPosition.collect { rawPosition ->
                // 應用吸附邏輯
                val snappedPosition = targetSnapper.applySnapping(rawPosition)

                // 更新 UI
                cursorPositionFlow.value = snappedPosition
                snappedTargetFlow.value = targetSnapper.currentSnappedTarget.value
                isSnappingFlow.value = targetSnapper.isSnapping.value
                shouldHideCursorFlow.value = targetSnapper.shouldHideCursor.value

                // 通知其他元件使用吸附後的位置
                dwellDetector.onCursorMoved(snappedPosition)
                actionExecutor.updateCursorPosition(snappedPosition.x, snappedPosition.y)
            }
        }

        // 監聽 AccessibilityService 的可點擊元素更新
        serviceScope.launch {
            FaceNaviAccessibilityService.clickableTargets.collect { targets ->
                targetSnapper.updateTargets(targets)
                android.util.Log.d("FaceNavi", "OverlayService: Updated ${targets.size} snap targets")
            }
        }

        // 監聽吸附設定變更
        serviceScope.launch {
            settingsRepository.snappingConfigFlow.collect { config ->
                targetSnapper.updateConfig(config)
                android.util.Log.d("FaceNavi", "OverlayService: Snapping config updated - enabled: ${config.enabled}")
            }
        }

        // 監聽離散導航模式狀態
        serviceScope.launch {
            targetSnapper.isInDiscreteMode.collect { isDiscrete ->
                isInDiscreteModeFlow.value = isDiscrete
                android.util.Log.d("FaceNavi", "OverlayService: Discrete navigation mode: $isDiscrete")
            }
        }

        // DwellDetector progress -> OverlayService
        serviceScope.launch {
            dwellDetector.dwellProgress.collect { progress ->
                dwellProgressFlow.value = progress
            }
        }

        // DwellDetector state -> UI update
        serviceScope.launch {
            dwellDetector.dwellState.collect { state ->
                dwellStateFlow.value = state
            }
        }

        // DwellDetector triggered -> Click
        serviceScope.launch {
            dwellDetector.dwellTriggered.collect { position ->
                android.util.Log.d("FaceNavi", "OverlayService: Dwell TRIGGERED at (${position.x}, ${position.y})")
                FaceNaviAccessibilityService.actionFlow.emit(
                    SystemAction.CLICK to (position.x to position.y)
                )
            }
        }

        // Gesture -> Action mapping (handled by ActionExecutor now)
        // GestureProcessor.gestureFlow is collected by ActionExecutor.start()

        // 訂閱組合動作執行狀態，執行中暫停臉部控制
        serviceScope.launch {
            actionExecutor.isComboExecuting.collect { executing ->
                isComboExecuting = executing
                android.util.Log.d("FaceNavi", "Combo action executing: $executing")
            }
        }

        // 訂閱來自組合動作的游標移動請求
        serviceScope.launch {
            actionExecutor.cursorMoveRequest.collect { position ->
                android.util.Log.d("FaceNavi", "Combo action cursor move to: (${position.x}, ${position.y})")
                cursorController.setCursorPosition(position.x, position.y)
            }
        }

        // 啟動影片播放狀態管理器
        videoPlaybackStateManager.start(serviceScope)

        // 監聽影片播放自動隱藏游標設定
        serviceScope.launch {
            settingsRepository.settingsFlow.collect { settings ->
                videoPlaybackStateManager.setEnabled(settings.videoAutoHideCursorEnabled)
            }
        }

        // 訂閱影片播放狀態，自動隱藏/顯示游標
        serviceScope.launch {
            videoPlaybackStateManager.shouldAutoHideCursor.collect { shouldHide ->
                videoAutoHideCursorFlow.value = shouldHide
                android.util.Log.d("FaceNavi", "Video auto-hide cursor: $shouldHide")
            }
        }

        android.util.Log.d("FaceNavi", "OverlayService: Face tracking pipeline started")
    }

    private fun createOverlay() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
        }

        overlayView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@OverlayService)
            setViewTreeSavedStateRegistryOwner(this@OverlayService)

            setContent {
                CursorOverlay(
                    cursorPositionFlow = cursorPositionFlow,
                    dwellProgressFlow = dwellProgressFlow,
                    dwellStateFlow = dwellStateFlow,
                    eyeControlModeFlow = eyeControlModeFlow,
                    calibrationModeFlow = calibrationModeFlow,
                    snappedTargetFlow = snappedTargetFlow,
                    isSnappingFlow = isSnappingFlow,
                    shouldHideCursorFlow = shouldHideCursorFlow,
                    cursorEnabledFlow = cursorEnabledFlow,
                    videoAutoHideCursorFlow = videoAutoHideCursorFlow
                )
            }
        }

        windowManager.addView(overlayView, params)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "FaceNavi Cursor",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("FaceNavi")
            .setContentText("臉部游標控制中")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .build()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        android.util.Log.d("FaceNavi", "OverlayService: onDestroy called")

        // Stop camera and cancel all coroutines
        cameraSource.stop()
        serviceScope.cancel()

        // Unregister screen state receiver
        try {
            unregisterReceiver(screenStateReceiver)
        } catch (e: IllegalArgumentException) {
            // Receiver already unregistered
        }

        // Safely remove overlay view - may already be removed by system
        overlayView?.let { view ->
            try {
                if (view.isAttachedToWindow) {
                    windowManager.removeView(view)
                }
            } catch (e: IllegalArgumentException) {
                // View already removed from WindowManager
                android.util.Log.w("FaceNavi", "OverlayService: View already removed", e)
            } catch (e: Exception) {
                android.util.Log.e("FaceNavi", "OverlayService: Error removing view", e)
            }
        }
        overlayView = null

        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
    }

    fun updateCursorPosition(position: CursorPosition) {
        cursorPositionFlow.value = position
    }
}
