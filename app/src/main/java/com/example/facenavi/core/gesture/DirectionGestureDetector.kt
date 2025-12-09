package com.example.facenavi.core.gesture

import com.example.facenavi.domain.model.HeadPose
import javax.inject.Inject
import javax.inject.Singleton

/**
 * 方向事件
 */
enum class DirectionEvent {
    LEFT, RIGHT, UP, DOWN
}

/**
 * 方向手势检测器
 *
 * 检测「转头→回正」方向手势，用于离散导航模式。
 *
 * 状态机流程：
 * IDLE → 转头超过阈值 → TURNING_* → 回正 → 触发事件 → COOLDOWN → IDLE
 *
 * 使用方式：
 * 1. 每帧调用 process(headPose)
 * 2. 返回 DirectionEvent 表示触发了方向手势
 * 3. 返回 null 表示没有手势
 *
 * 二次开发指南：
 * - turnThreshold: 调整转头触发灵敏度（越小越敏感）
 * - returnThreshold: 调整回正判定范围（越大越容易触发）
 * - cooldownMs: 调整连续触发间隔
 */
@Singleton
class DirectionGestureDetector @Inject constructor() {

    // ============ 配置参数 ============

    /** 转头触发阈值（度）- 头部需要转动超过此角度才开始追踪 */
    var turnThreshold: Float = 10f

    /** 回正阈值（度）- 头部回到中心此范围内视为回正 */
    var returnThreshold: Float = 5f

    /** 冷却时间（毫秒）- 触发后需等待此时间才能再次触发 */
    var cooldownMs: Long = 300L

    // ============ 状态追踪 ============

    private enum class State {
        IDLE,           // 等待转头
        TURNING_RIGHT,  // 正在向右转
        TURNING_LEFT,   // 正在向左转
        TURNING_UP,     // 正在向上抬头
        TURNING_DOWN,   // 正在向下低头
        COOLDOWN        // 冷却中
    }

    private var state: State = State.IDLE
    private var cooldownEndTime: Long = 0L

    /** 中心点参考（用于计算相对偏移）*/
    private var centerYaw: Float = 0f
    private var centerPitch: Float = 0f

    /** 是否已设置中心点 */
    private var isCenterSet: Boolean = false

    // ============ 公开方法 ============

    /**
     * 处理头部姿态，检测方向手势
     *
     * @param headPose 当前头部姿态
     * @return 方向事件，如果没有手势则返回 null
     */
    fun process(headPose: HeadPose): DirectionEvent? {
        val currentTime = System.currentTimeMillis()

        // 检查冷却
        if (state == State.COOLDOWN) {
            if (currentTime >= cooldownEndTime) {
                state = State.IDLE
            } else {
                return null
            }
        }

        // 如果尚未设置中心点，使用当前位置作为中心
        if (!isCenterSet) {
            recenter(headPose)
        }

        // 计算相对于中心的偏移
        val relativeYaw = headPose.yaw - centerYaw
        val relativePitch = headPose.pitch - centerPitch

        return when (state) {
            State.IDLE -> {
                // 检测是否开始转头
                detectTurnStart(relativeYaw, relativePitch)
            }
            State.TURNING_RIGHT -> {
                // 检测是否回正（触发向右事件）
                if (isReturned(relativeYaw, relativePitch)) {
                    enterCooldown(currentTime)
                    DirectionEvent.RIGHT
                } else {
                    null
                }
            }
            State.TURNING_LEFT -> {
                if (isReturned(relativeYaw, relativePitch)) {
                    enterCooldown(currentTime)
                    DirectionEvent.LEFT
                } else {
                    null
                }
            }
            State.TURNING_UP -> {
                if (isReturned(relativeYaw, relativePitch)) {
                    enterCooldown(currentTime)
                    DirectionEvent.UP
                } else {
                    null
                }
            }
            State.TURNING_DOWN -> {
                if (isReturned(relativeYaw, relativePitch)) {
                    enterCooldown(currentTime)
                    DirectionEvent.DOWN
                } else {
                    null
                }
            }
            State.COOLDOWN -> null
        }
    }

    /**
     * 重新设置中心点
     *
     * 当用户点击「重新定位」时应调用此方法
     */
    fun recenter(headPose: HeadPose) {
        centerYaw = headPose.yaw
        centerPitch = headPose.pitch
        isCenterSet = true
        state = State.IDLE
    }

    /**
     * 重置状态
     */
    fun reset() {
        state = State.IDLE
        cooldownEndTime = 0L
        isCenterSet = false
        centerYaw = 0f
        centerPitch = 0f
    }

    /**
     * 更新配置参数
     */
    fun updateConfig(
        turnThreshold: Float = this.turnThreshold,
        returnThreshold: Float = this.returnThreshold,
        cooldownMs: Long = this.cooldownMs
    ) {
        this.turnThreshold = turnThreshold
        this.returnThreshold = returnThreshold
        this.cooldownMs = cooldownMs
    }

    /**
     * 获取当前状态（用于调试/UI显示）
     */
    fun getCurrentState(): String = state.name

    /**
     * 是否处于活动状态（正在追踪转头动作）
     */
    fun isTracking(): Boolean = state in listOf(
        State.TURNING_RIGHT,
        State.TURNING_LEFT,
        State.TURNING_UP,
        State.TURNING_DOWN
    )

    // ============ 私有方法 ============

    /**
     * 检测转头开始
     */
    private fun detectTurnStart(relativeYaw: Float, relativePitch: Float): DirectionEvent? {
        // 优先检测水平方向（yaw），因为通常更常用
        when {
            relativeYaw > turnThreshold -> {
                state = State.TURNING_RIGHT
            }
            relativeYaw < -turnThreshold -> {
                state = State.TURNING_LEFT
            }
            relativePitch < -turnThreshold -> {
                // pitch 负值 = 抬头
                state = State.TURNING_UP
            }
            relativePitch > turnThreshold -> {
                // pitch 正值 = 低头
                state = State.TURNING_DOWN
            }
        }
        return null
    }

    /**
     * 检测是否已回正
     */
    private fun isReturned(relativeYaw: Float, relativePitch: Float): Boolean {
        return kotlin.math.abs(relativeYaw) <= returnThreshold &&
                kotlin.math.abs(relativePitch) <= returnThreshold
    }

    /**
     * 进入冷却状态
     */
    private fun enterCooldown(currentTime: Long) {
        state = State.COOLDOWN
        cooldownEndTime = currentTime + cooldownMs
    }
}
