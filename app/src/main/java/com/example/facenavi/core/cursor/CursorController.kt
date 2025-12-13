package com.example.facenavi.core.cursor

import android.content.Context
import android.util.DisplayMetrics
import android.view.WindowManager
import com.example.facenavi.core.cursor.strategy.CursorControlStrategy
import com.example.facenavi.core.cursor.strategy.HeadPoseOptimizedStrategy
import com.example.facenavi.core.cursor.strategy.LandmarkDirectStrategy
import com.example.facenavi.core.cursor.strategy.TDDDFAStrategy
import com.example.facenavi.domain.model.CalibrationData
import com.example.facenavi.domain.model.CursorControlMode
import com.example.facenavi.domain.model.CursorPosition
import com.example.facenavi.domain.model.FaceData
import com.example.facenavi.domain.model.NormalizedCursorInput
import com.example.facenavi.domain.model.ResponseCurveConfig
import com.example.facenavi.domain.model.UserSettings
import com.example.facenavi.domain.model.VelocityControlConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CursorController @Inject constructor(
    @ApplicationContext context: Context
) {
    private val screenWidth: Int
    private val screenHeight: Int

    // ============ 游標控制模式與策略 ============
    private var _currentMode = CursorControlMode.DEFAULT
    val currentMode: CursorControlMode get() = _currentMode

    // ============ 診斷模式 ============
    private var _diagnosticMode = false
    val diagnosticMode: Boolean get() = _diagnosticMode
    private var diagnosticFrameCount = 0

    // 策略實例（懶初始化）
    private val headPoseStrategy = HeadPoseOptimizedStrategy()
    private val landmarkStrategy = LandmarkDirectStrategy()
    private val tddfaStrategy = TDDDFAStrategy()

    // 當前使用的策略
    private var currentStrategy: CursorControlStrategy = headPoseStrategy

    // OneEuroFilter 參數說明：
    // - minCutoff: 最小截止頻率 (Hz)，越高響應越快但抖動越多
    // - beta: 速度係數，越高則快速移動時延遲越低
    // - dCutoff: 導數截止頻率，用於平滑速度估計
    // 原始值 minCutoff=1.0, beta=0.007 太保守，導致游標飄動
    private val filterX = OneEuroFilter(
        minCutoff = 2.5,    // 提高基礎響應速度 (原 1.0)
        beta = 0.08,        // 讓速度對濾波更敏感 (原 0.007)
        dCutoff = 1.0
    )
    private val filterY = OneEuroFilter(
        minCutoff = 2.5,    // 提高基礎響應速度 (原 1.0)
        beta = 0.08,        // 讓速度對濾波更敏感 (原 0.007)
        dCutoff = 1.0
    )

    // ============ 響應曲線 (新版三層 FPS 風格) ============
    // 這是主要使用的曲線系統，提供死區 + 精準區 + 快速區
    private val responseCurve = ResponseCurve()
    private var responseCurveEnabled = true

    // ============ 速度控制模式 ============
    // 與位置控制不同，頭部偏移控制游標移動速度而非位置
    private val velocityProcessor = VelocityControlProcessor()
    private var velocityControlEnabled = false
    private var lastFrameTimeMs: Long = 0L

    // ============ 邊緣自動回中心 ============
    private var velocityConfig = VelocityControlConfig.DEFAULT
    private var edgeStartTimeMs: Long = 0L  // 開始停留在邊緣的時間
    private var isAtEdge: Boolean = false   // 是否目前在邊緣

    // ============ 舊版加速曲線 (保留向後兼容) ============
    // 這是舊的基於速度的加速系統，新版本中不再使用
    @Deprecated("Use responseCurve instead")
    private val accelerationCurve = AccelerationCurve()
    @Deprecated("Use responseCurveEnabled instead")
    private var accelerationEnabled = true

    private val _cursorPosition = MutableStateFlow(CursorPosition(0f, 0f))
    val cursorPosition: StateFlow<CursorPosition> = _cursorPosition

    // Calibration data for mapping head pose to screen coordinates
    private var calibrationData = CalibrationData.DEFAULT

    // Edge padding (percentage of screen to use as dead zone at edges)
    private val edgePadding = 0.05f  // 5% padding on each edge

    // 死區現在統一由 ResponseCurve 處理（config.deadZone）
    // 不再需要獨立的原始死區變數

    // 記錄上一次有效的頭部姿態
    private var lastValidYaw: Float = 0f
    private var lastValidPitch: Float = 0f
    private var isFirstFrame: Boolean = true

    // Track previous pose for velocity calculation
    private var lastYaw: Float = 0f
    private var lastPitch: Float = 0f
    private var lastTimestamp: Long = 0L

    // 追蹤最新的頭部姿態（用於重新定位中心點）
    private var currentHeadPose: com.example.facenavi.domain.model.HeadPose? = null

    // 追蹤最新的臉部資料（用於策略重新定位）
    private var currentFaceData: FaceData? = null

    init {
        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        windowManager.defaultDisplay.getRealMetrics(metrics)
        screenWidth = metrics.widthPixels
        screenHeight = metrics.heightPixels

        // Initialize cursor at screen center
        _cursorPosition.value = CursorPosition(
            screenWidth / 2f,
            screenHeight / 2f
        )
    }

    // ============ 游標控制模式相關方法 ============

    /**
     * 切換游標控制模式
     * @param mode 目標模式
     * @param recenterOnSwitch 切換時是否重新定位中心點
     */
    fun setControlMode(mode: CursorControlMode, recenterOnSwitch: Boolean = true) {
        if (_currentMode == mode) return

        android.util.Log.d("FaceNavi", "CursorController: Switching mode from $_currentMode to $mode")

        _currentMode = mode
        currentStrategy = when (mode) {
            CursorControlMode.HEAD_POSE_OPTIMIZED -> headPoseStrategy
            CursorControlMode.LANDMARK_DIRECT -> landmarkStrategy
            CursorControlMode.TDDDFA_V2 -> tddfaStrategy
        }

        // 重置濾波器
        resetFilters()

        // 如果有臉部資料且需要重新定位，則執行
        if (recenterOnSwitch) {
            currentFaceData?.let { faceData ->
                currentStrategy.recenter(faceData)
            }
        }
    }

    /**
     * 取得當前策略的顯示名稱
     */
    fun getCurrentModeName(): String = currentStrategy.getModeName()

    /**
     * 取得當前策略的描述
     */
    fun getCurrentModeDescription(): String = currentStrategy.getModeDescription()

    /**
     * 更新 HeadPose 策略的配置
     */
    fun updateHeadPoseStrategyConfig(maxAngle: Float, frameCount: Int, sigma: Float) {
        headPoseStrategy.updateConfig(maxAngle, frameCount, sigma)
    }

    /**
     * 更新 Landmark 策略的配置
     */
    fun updateLandmarkStrategyConfig(sensX: Float, sensY: Float, frameCount: Int) {
        landmarkStrategy.updateConfig(sensX, sensY, frameCount)
    }

    /**
     * Update calibration data from settings
     */
    fun setCalibrationData(data: CalibrationData) {
        val wasCalibrated = calibrationData.isCalibrated
        val centerChanged = calibrationData.yawCenter != data.yawCenter ||
                           calibrationData.pitchCenter != data.pitchCenter

        calibrationData = data

        // 如果校準資料的中心點改變了，重置濾波器以避免游標卡住
        if (centerChanged || (!wasCalibrated && data.isCalibrated)) {
            resetFilters()
            android.util.Log.d("FaceNavi", "CursorController: Calibration updated & filters reset - " +
                "yaw[${data.yawMin}, ${data.yawMax}] pitch[${data.pitchMin}, ${data.pitchMax}] " +
                "center(${data.yawCenter}, ${data.pitchCenter}) calibrated=${data.isCalibrated}")
        } else {
            android.util.Log.d("FaceNavi", "CursorController: Calibration updated - " +
                "yaw[${data.yawMin}, ${data.yawMax}] pitch[${data.pitchMin}, ${data.pitchMax}] " +
                "center(${data.yawCenter}, ${data.pitchCenter}) calibrated=${data.isCalibrated}")
        }
    }

    fun processFaceData(faceData: FaceData) {
        val headPose = faceData.headPose
        val currentTimestamp = faceData.timestamp

        // 儲存當前頭部姿態和臉部資料
        currentHeadPose = headPose
        currentFaceData = faceData

        // ============ 第一幀初始化 ============
        if (isFirstFrame) {
            lastValidYaw = headPose.yaw
            lastValidPitch = headPose.pitch
            lastYaw = headPose.yaw
            lastPitch = headPose.pitch
            lastFrameTimeMs = currentTimestamp
            isFirstFrame = false
            // 第一幀時初始化策略中心點
            currentStrategy.recenter(faceData)
        }

        // ============ 使用策略計算正規化輸入 ============
        val normalizedInput = currentStrategy.processInput(faceData)

        // ============ 根據模式選擇處理方式 ============
        if (velocityControlEnabled) {
            processWithVelocityControl(normalizedInput, currentTimestamp)
        } else {
            processWithPositionControl(normalizedInput, faceData.timestamp)
        }

        // Update tracking state
        lastYaw = headPose.yaw
        lastPitch = headPose.pitch
        lastTimestamp = currentTimestamp
        lastFrameTimeMs = currentTimestamp
    }

    /**
     * 位置控制模式處理（原有邏輯）
     * 頭部角度直接映射到游標位置
     */
    private fun processWithPositionControl(normalizedInput: NormalizedCursorInput, timestamp: Long) {
        diagnosticFrameCount++

        // ============ 套用響應曲線 (三層 FPS 風格) ============
        val (curvedX, curvedY) = responseCurve.apply2D(
            normalizedInput.x,
            normalizedInput.y
        )

        // ============ 轉換為螢幕座標 ============
        val usableWidth = screenWidth * (1f - 2 * edgePadding)
        val usableHeight = screenHeight * (1f - 2 * edgePadding)

        // 套用方向靈敏度
        val adjustedX = curvedX * (if (curvedX >= 0) calibrationData.sensitivityRight else calibrationData.sensitivityLeft)
        val adjustedY = curvedY * (if (curvedY >= 0) calibrationData.sensitivityDown else calibrationData.sensitivityUp)

        // 計算螢幕位置
        val screenCenterX = screenWidth / 2f
        val screenCenterY = screenHeight / 2f

        // 套用 rangeMultiplier
        val effectiveMultiplier = calibrationData.rangeMultiplier

        var rawX = screenCenterX + (adjustedX * effectiveMultiplier * usableWidth / 2f)
        var rawY = screenCenterY + (adjustedY * effectiveMultiplier * usableHeight / 2f)

        // 套用偏移補正
        rawX += calibrationData.offsetX * usableWidth
        rawY += calibrationData.offsetY * usableHeight

        // ============ 診斷日誌（每 10 幀輸出一次）============
        if (_diagnosticMode && diagnosticFrameCount % 10 == 0) {
            val config = responseCurve.getConfig()
            val inputMag = kotlin.math.sqrt(normalizedInput.x * normalizedInput.x + normalizedInput.y * normalizedInput.y)
            val outputMag = kotlin.math.sqrt(curvedX * curvedX + curvedY * curvedY)
            val zone = when {
                inputMag <= config.deadZone -> "死區"
                inputMag <= config.precisionThreshold -> "精準區"
                else -> "快速區"
            }
            android.util.Log.d("FaceNavi", "ResponseCurve診斷 | " +
                "輸入幅度=${String.format("%.3f", inputMag)} [$zone] | " +
                "曲線後=${String.format("%.3f", outputMag)} | " +
                "濾波前screen=(${String.format("%.0f", rawX)}, ${String.format("%.0f", rawY)})")
        }

        android.util.Log.v("FaceNavi", "CursorController[Position/${currentStrategy.getModeName()}]: " +
            "normalized(${String.format("%.3f", normalizedInput.x)}, ${String.format("%.3f", normalizedInput.y)}) " +
            "-> curved(${String.format("%.3f", curvedX)}, ${String.format("%.3f", curvedY)}) " +
            "-> screen(${String.format("%.1f", rawX)}, ${String.format("%.1f", rawY)})")

        // Apply smoothing filter
        val smoothX = filterX.filter(rawX.toDouble(), timestamp).toFloat()
        val smoothY = filterY.filter(rawY.toDouble(), timestamp).toFloat()

        // Guard against NaN or Infinity values
        if (!smoothX.isFinite() || !smoothY.isFinite()) {
            android.util.Log.w("FaceNavi", "CursorController: filtered values contain NaN/Infinity, skipping update")
            return
        }

        // Clamp to screen bounds
        val clampedX = smoothX.coerceIn(0f, screenWidth.toFloat())
        val clampedY = smoothY.coerceIn(0f, screenHeight.toFloat())

        _cursorPosition.value = CursorPosition(clampedX, clampedY)
    }

    /**
     * 速度控制模式處理（新邏輯）
     * 頭部角度控制游標移動速度，而非直接映射位置
     */
    private fun processWithVelocityControl(normalizedInput: NormalizedCursorInput, currentTimeMs: Long) {
        // 計算 delta time
        val deltaTimeMs = if (lastFrameTimeMs > 0) {
            (currentTimeMs - lastFrameTimeMs).coerceIn(1L, 100L)  // 限制在 1~100ms
        } else {
            33L  // 預設 30 FPS
        }
        val deltaTimeSec = deltaTimeMs / 1000f

        // 使用速度控制處理器
        val velocityResult = velocityProcessor.process(
            normalizedInput.x,
            normalizedInput.y,
            currentTimeMs
        )

        // 套用方向靈敏度到速度
        val adjustedVelX = velocityResult.velocityX *
            (if (velocityResult.velocityX >= 0) calibrationData.sensitivityRight else calibrationData.sensitivityLeft)
        val adjustedVelY = velocityResult.velocityY *
            (if (velocityResult.velocityY >= 0) calibrationData.sensitivityDown else calibrationData.sensitivityUp)

        // 計算新位置
        val currentPos = _cursorPosition.value
        var newX = currentPos.x + adjustedVelX * deltaTimeSec
        var newY = currentPos.y + adjustedVelY * deltaTimeSec

        // 套用偏移補正（只在有速度時）
        if (velocityResult.zone != VelocityControlConfig.SpeedZone.DEAD) {
            val usableWidth = screenWidth * (1f - 2 * edgePadding)
            val usableHeight = screenHeight * (1f - 2 * edgePadding)
            // 偏移補正會在每次更新時微調位置
            // 但這可能導致問題，暫時不套用偏移
        }

        // 速度控制模式下，使用較輕的平滑以保持響應性
        // 只對位置做輕微平滑
        val smoothX = filterX.filter(newX.toDouble(), currentTimeMs).toFloat()
        val smoothY = filterY.filter(newY.toDouble(), currentTimeMs).toFloat()

        // Guard against NaN or Infinity values
        if (!smoothX.isFinite() || !smoothY.isFinite()) {
            android.util.Log.w("FaceNavi", "CursorController: filtered values contain NaN/Infinity, skipping update")
            return
        }

        // Clamp to screen bounds
        val clampedX = smoothX.coerceIn(0f, screenWidth.toFloat())
        val clampedY = smoothY.coerceIn(0f, screenHeight.toFloat())

        android.util.Log.v("FaceNavi", "CursorController[Velocity/${currentStrategy.getModeName()}]: " +
            "normalized(${String.format("%.3f", normalizedInput.x)}, ${String.format("%.3f", normalizedInput.y)}) " +
            "-> zone=${velocityResult.zone}, vel(${String.format("%.1f", adjustedVelX)}, ${String.format("%.1f", adjustedVelY)}) " +
            "-> mult=${String.format("%.2f", velocityResult.speedMultiplier)} " +
            "-> pos(${String.format("%.1f", clampedX)}, ${String.format("%.1f", clampedY)})" +
            if (velocityResult.isDirectionLocked) " [LOCKED:${velocityResult.lockedDirection}]" else "")

        // ============ 邊緣自動回中心檢測 ============
        val finalPosition = checkEdgeReset(clampedX, clampedY, currentTimeMs)
        _cursorPosition.value = finalPosition
    }

    /**
     * 檢測游標是否在螢幕邊緣，並在停留超時後自動回中心
     *
     * @param x 當前 X 座標
     * @param y 當前 Y 座標
     * @param currentTimeMs 當前時間戳
     * @return 最終的游標位置（可能被重置到中心）
     */
    private fun checkEdgeReset(x: Float, y: Float, currentTimeMs: Long): CursorPosition {
        // 如果未啟用邊緣回中心，直接返回原位置
        if (!velocityConfig.edgeResetEnabled) {
            return CursorPosition(x, y)
        }

        val threshold = velocityConfig.edgeThresholdPx

        // 檢測是否在邊緣
        val atLeftEdge = x <= threshold
        val atRightEdge = x >= screenWidth - threshold
        val atTopEdge = y <= threshold
        val atBottomEdge = y >= screenHeight - threshold
        val currentlyAtEdge = atLeftEdge || atRightEdge || atTopEdge || atBottomEdge

        if (currentlyAtEdge) {
            if (!isAtEdge) {
                // 剛進入邊緣，開始計時
                isAtEdge = true
                edgeStartTimeMs = currentTimeMs
                android.util.Log.d("FaceNavi", "CursorController: Cursor entered edge at ($x, $y)")
            } else {
                // 持續在邊緣，檢查是否超時
                val dwellTime = currentTimeMs - edgeStartTimeMs
                if (dwellTime >= velocityConfig.edgeResetDelayMs) {
                    // 超時！重置到螢幕中心
                    isAtEdge = false
                    edgeStartTimeMs = 0L
                    resetFilters()
                    android.util.Log.d("FaceNavi", "CursorController: Edge timeout (${dwellTime}ms) - resetting to center")
                    return CursorPosition(screenWidth / 2f, screenHeight / 2f)
                }
            }
        } else {
            // 離開邊緣，重置計時
            if (isAtEdge) {
                android.util.Log.d("FaceNavi", "CursorController: Cursor left edge")
            }
            isAtEdge = false
            edgeStartTimeMs = 0L
        }

        return CursorPosition(x, y)
    }

    /**
     * Quick recenter - sets the current head position as the new center
     */
    fun recenter(currentPose: com.example.facenavi.domain.model.HeadPose) {
        calibrationData = calibrationData.copy(
            yawCenter = currentPose.yaw,
            pitchCenter = currentPose.pitch
        )
        resetFilters()
        android.util.Log.d("FaceNavi", "CursorController: Recentered to yaw=${currentPose.yaw}, pitch=${currentPose.pitch}")
    }

    /**
     * 重新定位：將當前頭部位置設為新的中心點，並重置濾波器
     * 如果尚未偵測到頭部，則只重置濾波器
     *
     * 對於速度控制模式：也會將游標位置重置到螢幕中心
     * （因為速度控制模式下，游標位置是累積的，需要明確重置）
     */
    fun recenterToCurrentPose() {
        currentHeadPose?.let { pose ->
            calibrationData = calibrationData.copy(
                yawCenter = pose.yaw,
                pitchCenter = pose.pitch
            )
            android.util.Log.d("FaceNavi", "CursorController: Recentered to current pose yaw=${pose.yaw}, pitch=${pose.pitch}")
        } ?: run {
            android.util.Log.d("FaceNavi", "CursorController: No head pose available, only resetting filters")
        }

        // 同時更新策略的中心點
        currentFaceData?.let { faceData ->
            currentStrategy.recenter(faceData)
            android.util.Log.d("FaceNavi", "CursorController: Strategy ${currentStrategy.getModeName()} recentered")
        }

        // 速度控制模式下，也要將游標重置到螢幕中心
        // 因為速度控制模式下游標位置是累積的，不會自動回到中心
        if (velocityControlEnabled) {
            _cursorPosition.value = CursorPosition(
                screenWidth / 2f,
                screenHeight / 2f
            )
            android.util.Log.d("FaceNavi", "CursorController: Velocity mode - cursor reset to center")
        }

        resetFilters()
    }

    fun resetFilters() {
        filterX.reset()
        filterY.reset()
        responseCurve.reset()
        velocityProcessor.reset()
        @Suppress("DEPRECATION")
        accelerationCurve.reset()
        lastTimestamp = 0L
        lastFrameTimeMs = 0L
        // 重置死區追蹤狀態
        isFirstFrame = true
        lastValidYaw = 0f
        lastValidPitch = 0f
        // 重置策略狀態
        currentStrategy.reset()
        // 重置邊緣回中心狀態
        isAtEdge = false
        edgeStartTimeMs = 0L
    }

    /**
     * Reset cursor to center of screen
     * Used for RESET_CENTER action
     */
    fun resetCenter() {
        _cursorPosition.value = CursorPosition(
            screenWidth / 2f,
            screenHeight / 2f
        )
        resetFilters()
        android.util.Log.d("FaceNavi", "CursorController: Reset to center")
    }

    /**
     * 直接設定游標位置
     * 用於組合動作的 MOVE_TO_POSITION 步驟
     */
    fun setCursorPosition(x: Float, y: Float) {
        val clampedX = x.coerceIn(0f, screenWidth.toFloat())
        val clampedY = y.coerceIn(0f, screenHeight.toFloat())
        _cursorPosition.value = CursorPosition(clampedX, clampedY)
        // 重置濾波器以避免從舊位置平滑過來
        resetFilters()
        android.util.Log.d("FaceNavi", "CursorController: Set position to ($clampedX, $clampedY)")
    }

    /**
     * 從 UserSettings 更新響應曲線設定
     */
    fun updateResponseCurveSettings(settings: UserSettings) {
        responseCurveEnabled = settings.responseCurveEnabled
        val config = settings.toResponseCurveConfig()
        responseCurve.updateConfig(config)
        android.util.Log.d("FaceNavi", "CursorController: Response curve updated - " +
            "enabled=$responseCurveEnabled, preset=${settings.responseCurvePreset}, " +
            "type=${settings.responseCurveType}, " +
            "precision(threshold=${config.precisionThreshold}, sens=${config.precisionSensitivity}), " +
            "fast(max=${config.fastMaxSensitivity})")
    }

    /**
     * 直接更新響應曲線設定（使用 ResponseCurveConfig）
     */
    fun updateResponseCurveConfig(config: ResponseCurveConfig) {
        responseCurveEnabled = config.enabled
        responseCurve.updateConfig(config)
        android.util.Log.d("FaceNavi", "CursorController: Response curve config updated - $config")
    }

    /**
     * 取得響應曲線 (供 UI 繪製曲線預覽)
     */
    fun getResponseCurve(): ResponseCurve = responseCurve

    /**
     * Update acceleration curve settings from UserSettings
     * @deprecated Use updateResponseCurveSettings instead
     */
    @Deprecated("Use updateResponseCurveSettings instead")
    fun updateAccelerationSettings(settings: UserSettings) {
        @Suppress("DEPRECATION")
        accelerationEnabled = settings.accelerationEnabled
        @Suppress("DEPRECATION")
        accelerationCurve.updateParameters(
            baseSensitivity = 1.0f,
            accelerationStrength = settings.accelerationStrength,
            accelerationThreshold = settings.accelerationThreshold,
            maxAcceleration = 3.0f,
            curveType = AccelerationCurve.CurveType.POWER
        )
        android.util.Log.d("FaceNavi", "CursorController: Legacy acceleration updated - " +
            "enabled=$accelerationEnabled, strength=${settings.accelerationStrength}, " +
            "threshold=${settings.accelerationThreshold}")
    }

    /**
     * 取得當前死區設定（從 ResponseCurve 取得）
     */
    fun getDeadZone(): Float = responseCurve.getConfig().deadZone

    fun getScreenDimensions(): Pair<Int, Int> = screenWidth to screenHeight

    // ============ 診斷模式相關方法 ============

    /**
     * 啟用/停用診斷模式
     * 診斷模式會在 logcat 輸出詳細的數據流資訊，幫助找出問題根源
     *
     * 使用方式：
     * 1. 啟用診斷模式
     * 2. 在 logcat 過濾 "FaceNavi" 並搜尋 "診斷"
     * 3. 觀察以下指標：
     *    - HeadPose診斷：原始數據跳動量（Δyaw, Δpitch）
     *    - ResponseCurve診斷：當前所在區域、輸入/輸出幅度
     *    - 最終位置變化
     *
     * 診斷指標解讀：
     * - Δyaw/Δpitch > 0.3° 且頻繁：原始數據抖動，需增加 averageFrameCount
     * - 輸入在「精準區」但輸出變化大：精準區靈敏度可能太高
     * - 輸入在「死區」但 cursor 還在動：死區太小
     */
    fun setDiagnosticMode(enabled: Boolean) {
        _diagnosticMode = enabled
        headPoseStrategy.diagnosticMode = enabled
        diagnosticFrameCount = 0
        android.util.Log.d("FaceNavi", "CursorController: 診斷模式 ${if (enabled) "已啟用" else "已停用"}")
        if (enabled) {
            val config = responseCurve.getConfig()
            android.util.Log.d("FaceNavi", "當前設定 | " +
                "HeadPose: maxAngle=${headPoseStrategy.maxEffectiveAngle}°, avgFrames=${headPoseStrategy.averageFrameCount} | " +
                "ResponseCurve: deadZone=${config.deadZone}, precisionThreshold=${config.precisionThreshold}, " +
                "precisionSens=${config.precisionSensitivity}, fastMax=${config.fastMaxSensitivity}")
        }
    }

    /**
     * 是否處於診斷模式
     */
    fun isDiagnosticMode(): Boolean = _diagnosticMode

    // ============ 速度控制模式相關方法 ============

    /**
     * 啟用/停用速度控制模式
     * @param enabled true = 速度控制，false = 位置控制
     */
    fun setVelocityControlEnabled(enabled: Boolean) {
        if (velocityControlEnabled == enabled) return

        velocityControlEnabled = enabled

        // 切換模式時重置處理器和濾波器
        velocityProcessor.reset()
        resetFilters()

        android.util.Log.d("FaceNavi", "CursorController: Velocity control ${if (enabled) "enabled" else "disabled"}")
    }

    /**
     * 是否啟用速度控制模式
     */
    fun isVelocityControlEnabled(): Boolean = velocityControlEnabled

    /**
     * 更新速度控制設定
     */
    fun updateVelocityControlConfig(config: VelocityControlConfig) {
        velocityProcessor.updateConfig(config)
        velocityControlEnabled = config.enabled
        velocityConfig = config  // 儲存設定供邊緣回中心使用
        // 重置邊緣計時狀態
        isAtEdge = false
        edgeStartTimeMs = 0L
        android.util.Log.d("FaceNavi", "CursorController: Velocity control config updated - " +
            "enabled=${config.enabled}, " +
            "speeds(slow=${config.slowSpeed}, med=${config.mediumSpeed}, fast=${config.fastSpeed}), " +
            "thresholds(dead=${config.deadZone}, slow=${config.slowThreshold}, fast=${config.fastThreshold}), " +
            "edgeReset(enabled=${config.edgeResetEnabled}, threshold=${config.edgeThresholdPx}px, delay=${config.edgeResetDelayMs}ms)")
    }

    /**
     * 取得速度控制處理器（供 UI 顯示狀態）
     */
    fun getVelocityProcessor(): VelocityControlProcessor = velocityProcessor

    /**
     * 取得當前速度區間
     */
    fun getCurrentSpeedZone(): VelocityControlConfig.SpeedZone = velocityProcessor.getCurrentZone()

    /**
     * 取得是否正在移動（速度控制模式）
     */
    fun isVelocityMoving(): Boolean = velocityProcessor.isCurrentlyMoving()

    /**
     * 取得移動持續時間（毫秒，速度控制模式）
     */
    fun getVelocityMovementDurationMs(): Long = velocityProcessor.getMovementDurationMs()
}
