package com.example.facenavi.core.cursor

import com.example.facenavi.domain.model.VelocityControlConfig
import com.example.facenavi.domain.model.VelocityControlConfig.SpeedZone
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 速度控制處理器
 *
 * 將頭部偏移轉換為游標移動速度，而非直接映射到位置。
 *
 * 特點：
 * 1. 三級速度區間（慢速/中速/快速）+ 死區
 * 2. 遲滯效應：進入和離開區間有不同閾值，避免邊界抖動
 * 3. 方向鎖定：減少斜向移動時的抖動
 * 4. 加速度曲線：持續移動會逐漸加速
 *
 * 使用方式：
 * ```kotlin
 * val processor = VelocityControlProcessor(config)
 *
 * // 每幀呼叫
 * val velocity = processor.process(normalizedX, normalizedY, deltaTimeMs)
 * cursorX += velocity.first * deltaTimeMs / 1000f
 * cursorY += velocity.second * deltaTimeMs / 1000f
 * ```
 */
class VelocityControlProcessor(
    private var config: VelocityControlConfig = VelocityControlConfig.DEFAULT
) {
    // ============ 狀態追蹤 ============

    /** 當前速度區間 */
    private var currentZone: SpeedZone = SpeedZone.DEAD

    /** 持續移動開始時間（毫秒） */
    private var movementStartTimeMs: Long = 0L

    /** 是否正在移動 */
    private var isMoving: Boolean = false

    /** 上一次處理的時間戳 */
    private var lastProcessTimeMs: Long = 0L

    // ============ 方向鎖定狀態 ============

    /** 鎖定的方向 (null = 未鎖定) */
    private var lockedDirection: LockedDirection? = null

    /** 方向鎖定開始時間 */
    private var directionLockStartMs: Long = 0L

    /** 方向鎖定類型 */
    enum class LockedDirection {
        HORIZONTAL,  // 水平鎖定（只允許左右移動）
        VERTICAL     // 垂直鎖定（只允許上下移動）
    }

    // ============ 輸出結果 ============

    /**
     * 速度控制結果
     *
     * @property velocityX X 軸速度 (px/秒)，正值=右，負值=左
     * @property velocityY Y 軸速度 (px/秒)，正值=下，負值=上
     * @property zone 當前速度區間
     * @property speedMultiplier 當前速度倍率（加速度曲線）
     * @property isDirectionLocked 是否方向鎖定中
     * @property lockedDirection 鎖定的方向 (null = 未鎖定)
     */
    data class VelocityResult(
        val velocityX: Float,
        val velocityY: Float,
        val zone: SpeedZone,
        val speedMultiplier: Float,
        val isDirectionLocked: Boolean,
        val lockedDirection: LockedDirection?
    )

    /**
     * 處理輸入，計算速度向量
     *
     * @param inputX X 軸正規化輸入 (-1 ~ +1)，正值=頭轉右
     * @param inputY Y 軸正規化輸入 (-1 ~ +1)，正值=頭低下
     * @param currentTimeMs 當前時間戳（毫秒）
     * @return 速度向量結果
     */
    fun process(inputX: Float, inputY: Float, currentTimeMs: Long): VelocityResult {
        // 計算輸入幅度和方向
        val magnitude = sqrt(inputX * inputX + inputY * inputY)
        val angle = atan2(inputY.toDouble(), inputX.toDouble())
        var dirX = cos(angle).toFloat()
        var dirY = sin(angle).toFloat()

        // ============ 步驟 1: 判斷速度區間（含遲滯） ============
        val newZone = determineZoneWithHysteresis(magnitude)

        // ============ 步驟 2: 追蹤移動狀態 ============
        if (newZone == SpeedZone.DEAD) {
            // 進入死區，停止移動
            if (isMoving) {
                isMoving = false
                lockedDirection = null
                directionLockStartMs = 0L
            }
            currentZone = newZone
            return VelocityResult(0f, 0f, SpeedZone.DEAD, 0f, false, null)
        }

        // 開始移動或繼續移動
        if (!isMoving) {
            isMoving = true
            movementStartTimeMs = currentTimeMs
        }
        currentZone = newZone

        // ============ 步驟 3: 方向鎖定 ============
        if (config.directionLockEnabled) {
            val lockResult = applyDirectionLock(dirX, dirY, currentTimeMs)
            dirX = lockResult.first
            dirY = lockResult.second
        }

        // ============ 步驟 4: 計算基礎速度 ============
        val baseSpeed = when (newZone) {
            SpeedZone.DEAD -> 0f
            SpeedZone.SLOW -> config.slowSpeed
            SpeedZone.MEDIUM -> config.mediumSpeed
            SpeedZone.FAST -> config.fastSpeed
        }

        // ============ 步驟 5: 套用加速度曲線 ============
        val speedMultiplier = if (config.accelerationEnabled) {
            calculateAccelerationMultiplier(currentTimeMs)
        } else {
            1.0f
        }

        val finalSpeed = baseSpeed * speedMultiplier

        // ============ 步驟 6: 計算最終速度向量 ============
        val velocityX = dirX * finalSpeed
        val velocityY = dirY * finalSpeed

        lastProcessTimeMs = currentTimeMs

        return VelocityResult(
            velocityX = velocityX,
            velocityY = velocityY,
            zone = newZone,
            speedMultiplier = speedMultiplier,
            isDirectionLocked = lockedDirection != null,
            lockedDirection = lockedDirection
        )
    }

    /**
     * 判斷速度區間（含遲滯效應）
     *
     * 遲滯邏輯：
     * - 進入更高區間：使用較高的閾值
     * - 離開當前區間：使用較低的閾值
     * - 這避免了在閾值邊界上的抖動
     */
    private fun determineZoneWithHysteresis(magnitude: Float): SpeedZone {
        return when (currentZone) {
            SpeedZone.DEAD -> {
                // 從死區出發，需要超過 deadZone 才能進入慢速區
                when {
                    magnitude >= config.fastThreshold -> SpeedZone.FAST
                    magnitude >= config.slowThreshold -> SpeedZone.MEDIUM
                    magnitude >= config.deadZone -> SpeedZone.SLOW
                    else -> SpeedZone.DEAD
                }
            }
            SpeedZone.SLOW -> {
                // 在慢速區
                when {
                    magnitude >= config.fastThreshold -> SpeedZone.FAST
                    magnitude >= config.slowThreshold -> SpeedZone.MEDIUM
                    magnitude < config.deadZoneExit -> SpeedZone.DEAD  // 遲滯：需要低於 deadZoneExit 才回到死區
                    else -> SpeedZone.SLOW
                }
            }
            SpeedZone.MEDIUM -> {
                // 在中速區
                when {
                    magnitude >= config.fastThreshold -> SpeedZone.FAST
                    magnitude < config.deadZoneExit -> SpeedZone.DEAD
                    magnitude < config.slowThresholdExit -> SpeedZone.SLOW  // 遲滯：需要低於 slowThresholdExit 才回到慢速區
                    else -> SpeedZone.MEDIUM
                }
            }
            SpeedZone.FAST -> {
                // 在快速區
                when {
                    magnitude < config.deadZoneExit -> SpeedZone.DEAD
                    magnitude < config.slowThresholdExit -> SpeedZone.SLOW
                    magnitude < config.fastThresholdExit -> SpeedZone.MEDIUM  // 遲滯：需要低於 fastThresholdExit 才回到中速區
                    else -> SpeedZone.FAST
                }
            }
        }
    }

    /**
     * 套用方向鎖定
     *
     * 當移動明顯偏向某一軸時，鎖定該方向以減少抖動。
     * 鎖定後需要維持一段時間才會解除，避免快速切換。
     *
     * @return 處理後的方向向量 (dirX, dirY)
     */
    private fun applyDirectionLock(dirX: Float, dirY: Float, currentTimeMs: Long): Pair<Float, Float> {
        val absX = abs(dirX)
        val absY = abs(dirY)
        val ratio = config.directionLockRatio

        // 檢查是否應該鎖定新方向
        val shouldLockHorizontal = absX > absY * ratio
        val shouldLockVertical = absY > absX * ratio

        // 如果已經鎖定，檢查是否應該維持
        if (lockedDirection != null) {
            val lockDuration = currentTimeMs - directionLockStartMs

            // 鎖定持續時間內，維持鎖定
            if (lockDuration < config.directionLockDurationMs) {
                return when (lockedDirection) {
                    LockedDirection.HORIZONTAL -> dirX to 0f
                    LockedDirection.VERTICAL -> 0f to dirY
                    null -> dirX to dirY
                }
            }

            // 超過持續時間，檢查是否需要解除或切換
            when (lockedDirection) {
                LockedDirection.HORIZONTAL -> {
                    if (shouldLockVertical) {
                        // 切換到垂直
                        lockedDirection = LockedDirection.VERTICAL
                        directionLockStartMs = currentTimeMs
                        return 0f to dirY
                    } else if (!shouldLockHorizontal && !shouldLockVertical) {
                        // 解除鎖定（斜向移動）
                        lockedDirection = null
                        return dirX to dirY
                    }
                    // 維持水平鎖定
                    directionLockStartMs = currentTimeMs
                    return dirX to 0f
                }
                LockedDirection.VERTICAL -> {
                    if (shouldLockHorizontal) {
                        // 切換到水平
                        lockedDirection = LockedDirection.HORIZONTAL
                        directionLockStartMs = currentTimeMs
                        return dirX to 0f
                    } else if (!shouldLockHorizontal && !shouldLockVertical) {
                        // 解除鎖定（斜向移動）
                        lockedDirection = null
                        return dirX to dirY
                    }
                    // 維持垂直鎖定
                    directionLockStartMs = currentTimeMs
                    return 0f to dirY
                }
                null -> { /* 不應該到達這裡 */ }
            }
        }

        // 尚未鎖定，檢查是否應該開始鎖定
        if (shouldLockHorizontal) {
            lockedDirection = LockedDirection.HORIZONTAL
            directionLockStartMs = currentTimeMs
            return dirX to 0f
        } else if (shouldLockVertical) {
            lockedDirection = LockedDirection.VERTICAL
            directionLockStartMs = currentTimeMs
            return 0f to dirY
        }

        // 不鎖定，保持原始方向
        return dirX to dirY
    }

    /**
     * 計算加速度倍率
     *
     * 加速度曲線：
     * 1. 啟動期 (0 ~ rampUpMs): 從 startMultiplier 漸增到 1.0
     * 2. 穩定期 (rampUpMs ~ accelerationStartMs): 維持 1.0
     * 3. 加速期 (accelerationStartMs ~ maxTimeMs): 從 1.0 漸增到 maxMultiplier
     * 4. 最大期 (maxTimeMs+): 維持 maxMultiplier
     */
    private fun calculateAccelerationMultiplier(currentTimeMs: Long): Float {
        val movementDuration = currentTimeMs - movementStartTimeMs

        val rampUpMs = config.accelerationRampUpMs
        val startMs = config.accelerationStartMs
        val maxTimeMs = config.accelerationMaxTimeMs
        val startMult = config.accelerationStartMultiplier
        val maxMult = config.accelerationMaxMultiplier

        return when {
            // 啟動期：漸增到 1.0
            movementDuration < rampUpMs -> {
                val t = movementDuration.toFloat() / rampUpMs
                // 使用 ease-out 曲線讓加速更自然
                val eased = 1f - (1f - t) * (1f - t)
                startMult + (1f - startMult) * eased
            }
            // 穩定期：維持 1.0
            movementDuration < startMs -> {
                1.0f
            }
            // 加速期：從 1.0 漸增到 maxMultiplier
            movementDuration < startMs + maxTimeMs -> {
                val t = (movementDuration - startMs).toFloat() / maxTimeMs
                // 使用 ease-in-out 曲線
                val eased = t * t * (3f - 2f * t)
                1f + (maxMult - 1f) * eased
            }
            // 最大期：維持 maxMultiplier
            else -> {
                maxMult
            }
        }
    }

    /**
     * 更新設定
     */
    fun updateConfig(newConfig: VelocityControlConfig) {
        config = newConfig.validated()
    }

    /**
     * 取得當前設定
     */
    fun getConfig(): VelocityControlConfig = config

    /**
     * 取得當前速度區間
     */
    fun getCurrentZone(): SpeedZone = currentZone

    /**
     * 取得是否正在移動
     */
    fun isCurrentlyMoving(): Boolean = isMoving

    /**
     * 取得移動持續時間（毫秒）
     */
    fun getMovementDurationMs(): Long {
        return if (isMoving && movementStartTimeMs > 0) {
            lastProcessTimeMs - movementStartTimeMs
        } else {
            0L
        }
    }

    /**
     * 重置所有狀態
     */
    fun reset() {
        currentZone = SpeedZone.DEAD
        movementStartTimeMs = 0L
        isMoving = false
        lastProcessTimeMs = 0L
        lockedDirection = null
        directionLockStartMs = 0L
    }

    companion object {
        /**
         * 建立預設的速度控制處理器
         */
        fun createDefault() = VelocityControlProcessor(VelocityControlConfig.DEFAULT)

        /**
         * 建立精準模式的速度控制處理器
         */
        fun createPrecision() = VelocityControlProcessor(VelocityControlConfig.PRECISION)

        /**
         * 建立快速模式的速度控制處理器
         */
        fun createFast() = VelocityControlProcessor(VelocityControlConfig.FAST)
    }
}
